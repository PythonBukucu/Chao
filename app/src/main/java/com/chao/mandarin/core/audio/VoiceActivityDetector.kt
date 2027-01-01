package com.chao.mandarin.core.audio

import kotlin.math.log10
import kotlin.math.sqrt

enum class MicVadPhase {
    IDLE,
    WAITING_FOR_VOICE,
    SPEAKING,
    TRAILING_SILENCE
}

enum class VadFrameAction {
    CONTINUE,
    AUTO_STOP_SPEECH_COMPLETE,
    AUTO_CANCEL_NO_SPEECH
}

data class MicLiveState(
    val isRecording: Boolean = false,
    val phase: MicVadPhase = MicVadPhase.IDLE,
    val visualLevel: Float = 0f,
    val waveformBars: List<Float> = DEFAULT_IDLE_BARS,
    val hasDetectedSpeech: Boolean = false,
    val silenceProgress: Float = 0f
) {
    companion object {
        const val BAR_COUNT = 7
        const val MIN_BAR_LEVEL = 0.12f
        val DEFAULT_IDLE_BARS: List<Float> = List(BAR_COUNT) { MIN_BAR_LEVEL }
    }
}

/**
 * Pure-Kotlin adaptive Voice Activity Detector (VAD) + perceptual dBFS level meter
 * tuned for Galaxy S23 VOICE_RECOGNITION 16 kHz mono PCM input.
 */
class VoiceActivityDetector(
    private val silenceTimeoutMs: Long = DEFAULT_SILENCE_TIMEOUT_MS,
    private val noSpeechTimeoutMs: Long = DEFAULT_NO_SPEECH_TIMEOUT_MS,
    private val sampleRateHz: Int = WavEncoder.SAMPLE_RATE_HZ
) {
    private var noiseFloorRms = 180f
    private var smoothedVisual = 0f
    private var bars = MutableList(MicLiveState.BAR_COUNT) { MicLiveState.MIN_BAR_LEVEL }

    private var elapsedMs = 0L
    private var voicedStreakMs = 0L
    private var dipStreakMs = 0L
    private var trailingSilenceMs = 0L
    private var hasDetectedSpeech = false
    private var phase = MicVadPhase.WAITING_FOR_VOICE

    fun reset() {
        noiseFloorRms = 180f
        smoothedVisual = 0f
        bars = MutableList(MicLiveState.BAR_COUNT) { MicLiveState.MIN_BAR_LEVEL }
        elapsedMs = 0L
        voicedStreakMs = 0L
        dipStreakMs = 0L
        trailingSilenceMs = 0L
        hasDetectedSpeech = false
        phase = MicVadPhase.WAITING_FOR_VOICE
    }

    fun processPcmFrame(samples: ShortArray, readCount: Int): Pair<MicLiveState, VadFrameAction> {
        if (readCount <= 0) {
            return snapshot(0f) to VadFrameAction.CONTINUE
        }
        var sumSq = 0.0
        for (i in 0 until readCount) {
            val s = samples[i].toDouble()
            sumSq += s * s
        }
        val rms = sqrt(sumSq / readCount).toFloat()
        val frameMs = ((readCount * 1_000L) / sampleRateHz.coerceAtLeast(1)).coerceAtLeast(1L)
        return processRmsFrame(rms, frameMs)
    }

    fun processRmsFrame(rms: Float, frameMs: Long): Pair<MicLiveState, VadFrameAction> {
        val safeRms = rms.coerceAtLeast(0f)
        val safeFrameMs = frameMs.coerceAtLeast(1L)
        elapsedMs += safeFrameMs

        val onsetThreshold = maxOf(MIN_ONSET_RMS, noiseFloorRms * ONSET_MULTIPLIER)
        val holdThreshold = maxOf(MIN_HOLD_RMS, noiseFloorRms * HOLD_MULTIPLIER)

        // Update perceptual dBFS visual level relative to adaptive noise floor
        val dbfs = 20f * log10(maxOf(safeRms, 1f) / 32_768f)
        val noiseDb = 20f * log10(maxOf(noiseFloorRms, 1f) / 32_768f)
        val targetVisual = ((dbfs - (noiseDb + 3f)) / 25f).coerceIn(0f, 1f)
        val alpha = if (targetVisual > smoothedVisual) ATTACK_ALPHA else RELEASE_ALPHA
        smoothedVisual = (smoothedVisual + (targetVisual - smoothedVisual) * alpha).coerceIn(0f, 1f)

        val newBar = maxOf(MicLiveState.MIN_BAR_LEVEL, smoothedVisual)
        bars.removeAt(0)
        bars.add(newBar)

        // Tap-transient guard on start: adapt noise floor without triggering speech onset
        if (elapsedMs <= TAP_GUARD_MS) {
            noiseFloorRms = (noiseFloorRms * 0.90f + safeRms * 0.10f).coerceIn(NOISE_FLOOR_MIN, NOISE_FLOOR_MAX)
            phase = MicVadPhase.WAITING_FOR_VOICE
            return snapshot(0f) to VadFrameAction.CONTINUE
        }

        if (!hasDetectedSpeech) {
            if (safeRms >= onsetThreshold) {
                voicedStreakMs += safeFrameMs
                dipStreakMs = 0L
                if (voicedStreakMs >= ONSET_CONFIRM_MS) {
                    hasDetectedSpeech = true
                    trailingSilenceMs = 0L
                    phase = MicVadPhase.SPEAKING
                    return snapshot(0f) to VadFrameAction.CONTINUE
                }
            } else {
                // Adapt ambient noise floor slowly while waiting for speech
                noiseFloorRms = (noiseFloorRms * 0.90f + safeRms * 0.10f)
                    .coerceIn(NOISE_FLOOR_MIN, NOISE_FLOOR_MAX)
                if (voicedStreakMs > 0L) {
                    dipStreakMs += safeFrameMs
                    if (dipStreakMs > MAX_ONSET_DIP_MS) {
                        voicedStreakMs = 0L
                        dipStreakMs = 0L
                    }
                }
            }

            phase = MicVadPhase.WAITING_FOR_VOICE
            if (elapsedMs >= noSpeechTimeoutMs) {
                return snapshot(0f) to VadFrameAction.AUTO_CANCEL_NO_SPEECH
            }
            return snapshot(0f) to VadFrameAction.CONTINUE
        }

        // Speech already detected: monitor hold vs trailing silence
        if (safeRms >= holdThreshold) {
            trailingSilenceMs = 0L
            phase = MicVadPhase.SPEAKING
            return snapshot(0f) to VadFrameAction.CONTINUE
        }

        trailingSilenceMs += safeFrameMs
        val silenceProgress: Float
        if (trailingSilenceMs <= SYLLABLE_GAP_GRACE_MS) {
            phase = MicVadPhase.SPEAKING
            silenceProgress = 0f
        } else {
            phase = MicVadPhase.TRAILING_SILENCE
            val denom = (silenceTimeoutMs - SYLLABLE_GAP_GRACE_MS).coerceAtLeast(1L).toFloat()
            silenceProgress = ((trailingSilenceMs - SYLLABLE_GAP_GRACE_MS) / denom).coerceIn(0f, 1f)
        }

        val action = if (trailingSilenceMs >= silenceTimeoutMs) {
            VadFrameAction.AUTO_STOP_SPEECH_COMPLETE
        } else {
            VadFrameAction.CONTINUE
        }
        return snapshot(silenceProgress) to action
    }

    private fun snapshot(silenceProgress: Float): MicLiveState = MicLiveState(
        isRecording = true,
        phase = phase,
        visualLevel = smoothedVisual,
        waveformBars = bars.toList(),
        hasDetectedSpeech = hasDetectedSpeech,
        silenceProgress = silenceProgress
    )

    companion object {
        const val DEFAULT_SILENCE_TIMEOUT_MS = 1_350L
        const val DEFAULT_NO_SPEECH_TIMEOUT_MS = 8_000L

        private const val TAP_GUARD_MS = 130L
        private const val ONSET_CONFIRM_MS = 180L
        private const val MAX_ONSET_DIP_MS = 70L
        private const val SYLLABLE_GAP_GRACE_MS = 250L

        private const val MIN_ONSET_RMS = 360f
        private const val MIN_HOLD_RMS = 250f
        private const val ONSET_MULTIPLIER = 2.35f
        private const val HOLD_MULTIPLIER = 1.65f
        private const val NOISE_FLOOR_MIN = 100f
        private const val NOISE_FLOOR_MAX = 1_100f

        private const val ATTACK_ALPHA = 0.70f
        private const val RELEASE_ALPHA = 0.35f
    }
}
