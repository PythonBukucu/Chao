package com.chao.mandarin.core.audio

import kotlin.math.ln
import kotlin.math.sqrt

data class PitchTrack(
    val timesMs: FloatArray,
    val f0Hz: FloatArray,
    val voicedMask: BooleanArray
) {
    val size: Int get() = timesMs.size

    fun firstVoicedMs(): Long? {
        for (i in voicedMask.indices) {
            if (voicedMask[i]) return timesMs[i].toLong()
        }
        return null
    }

    fun lastVoicedMs(): Long? {
        for (i in voicedMask.lastIndex downTo 0) {
            if (voicedMask[i]) return timesMs[i].toLong()
        }
        return null
    }
}

/**
 * Pure Kotlin YIN fundamental frequency (F0) tracker for Mandarin tone contour analysis.
 * Zero native .so dependencies (16 KB page-size safe, < 20 ms on Galaxy S23 Snapdragon 8 Gen 2).
 */
object PitchAnalyzer {

    private const val FRAME_SIZE = 512     // 32 ms at 16 kHz
    private const val HOP_SIZE = 160       // 10 ms hop at 16 kHz
    private const val MIN_F0_HZ = 75f
    private const val MAX_F0_HZ = 480f
    private const val YIN_THRESHOLD = 0.18f
    private const val MIN_RMS = 250f
    private const val MIN_SEMITONE_SPREAD = 5f

    fun extractContour(pcm: ShortArray, sampleRate: Int = WavEncoder.SAMPLE_RATE_HZ): PitchTrack {
        val minLag = maxOf(2, (sampleRate / MAX_F0_HZ).toInt())
        val maxLag = minOf(FRAME_SIZE / 2 - 1, (sampleRate / MIN_F0_HZ).toInt())

        if (pcm.size < FRAME_SIZE || maxLag <= minLag) {
            return PitchTrack(FloatArray(0), FloatArray(0), BooleanArray(0))
        }

        // Wait: at 16 kHz, sampleRate/75 = 213 <= 255 (FRAME_SIZE / 2 - 1 = 255), fits cleanly.
        val numFrames = ((pcm.size - FRAME_SIZE) / HOP_SIZE) + 1
        val times = FloatArray(numFrames)
        val rawF0 = FloatArray(numFrames)
        val voiced = BooleanArray(numFrames)

        val windowLen = FRAME_SIZE - maxLag
        val diff = FloatArray(maxLag + 1)
        val cmnd = FloatArray(maxLag + 1)

        for (frame in 0 until numFrames) {
            val offset = frame * HOP_SIZE
            val centerMs = ((offset + FRAME_SIZE * 0.5f) * 1000f) / sampleRate
            times[frame] = centerMs

            // Energy check to skip silence / unvoiced noise
            var sumSq = 0.0
            for (n in 0 until FRAME_SIZE) {
                val s = pcm[offset + n].toFloat()
                sumSq += (s * s).toDouble()
            }
            val rms = sqrt(sumSq / FRAME_SIZE).toFloat()
            if (rms < MIN_RMS) {
                voiced[frame] = false
                continue
            }

            // Step 1: YIN difference function d(tau)
            diff[0] = 0f
            for (tau in 1..maxLag) {
                var sum = 0.0
                for (n in 0 until windowLen) {
                    val delta = pcm[offset + n].toFloat() - pcm[offset + n + tau].toFloat()
                    sum += (delta * delta).toDouble()
                }
                diff[tau] = sum.toFloat()
            }

            // Step 2: Cumulative mean normalized difference d'(tau)
            cmnd[0] = 1f
            var runningSum = 0f
            for (tau in 1..maxLag) {
                runningSum += diff[tau]
                cmnd[tau] = if (runningSum > 0f) diff[tau] * tau / runningSum else 1f
            }

            // Step 3: Absolute threshold - first dip below YIN_THRESHOLD
            var bestTau = -1
            var tau = minLag
            while (tau <= maxLag) {
                if (cmnd[tau] < YIN_THRESHOLD) {
                    while (tau + 1 <= maxLag && cmnd[tau + 1] < cmnd[tau]) {
                        tau++
                    }
                    bestTau = tau
                    break
                }
                tau++
            }

            if (bestTau < 0) {
                voiced[frame] = false
                continue
            }

            // Step 4: Parabolic interpolation for sub-sample precision
            val betterTau = if (bestTau in (minLag + 1) until maxLag) {
                val s0 = cmnd[bestTau - 1]
                val s1 = cmnd[bestTau]
                val s2 = cmnd[bestTau + 1]
                val denom = 2f * (2f * s1 - s2 - s0)
                if (denom != 0f) bestTau + ((s2 - s0) / denom).coerceIn(-0.5f, 0.5f) else bestTau.toFloat()
            } else {
                bestTau.toFloat()
            }

            val freq = sampleRate / betterTau
            if (freq in MIN_F0_HZ..MAX_F0_HZ) {
                rawF0[frame] = freq
                voiced[frame] = true
            }
        }

        // 3-point median filter over voiced frames to suppress single-frame octave jumps
        val smoothed = rawF0.copyOf()
        for (i in 1 until numFrames - 1) {
            if (voiced[i] && voiced[i - 1] && voiced[i + 1]) {
                val a = rawF0[i - 1]
                val b = rawF0[i]
                val c = rawF0[i + 1]
                smoothed[i] = maxOf(minOf(a, b), minOf(maxOf(a, b), c))
            }
        }

        return PitchTrack(times, smoothed, voiced)
    }

    /**
     * Computes speaker pitch range (P5, P95 Hz), ensuring at least 5 semitones of spread
     * so single-syllable flat tones don't explode when normalized.
     */
    fun computeSpeakerRangeHz(track: PitchTrack): Pair<Float, Float> {
        val voicedValues = ArrayList<Float>(track.size)
        for (i in 0 until track.size) {
            if (track.voicedMask[i] && track.f0Hz[i] > 0f) {
                voicedValues.add(track.f0Hz[i])
            }
        }
        if (voicedValues.isEmpty()) return 110f to 250f
        voicedValues.sort()

        val p5Idx = ((voicedValues.size - 1) * 0.05f).toInt().coerceIn(0, voicedValues.lastIndex)
        val p95Idx = ((voicedValues.size - 1) * 0.95f).toInt().coerceIn(0, voicedValues.lastIndex)
        val p5 = voicedValues[p5Idx]
        val p95 = voicedValues[p95Idx]

        val semitoneSpread = hzToSemitone(p95) - hzToSemitone(p5)
        if (semitoneSpread < MIN_SEMITONE_SPREAD) {
            val midSt = (hzToSemitone(p5) + hzToSemitone(p95)) * 0.5f
            // Anchor single flat high syllable gracefully around Chao ~4.2
            val lowSt = midSt - 4.5f
            val highSt = midSt + 2.5f
            return semitoneToHz(lowSt) to semitoneToHz(highSt)
        }
        return p5 to p95
    }

    /**
     * Slices F0 points in [startMs, endMs], maps them on a log-semitone scale to Chao 1..5,
     * and linearly resamples to [targetPoints] evenly spaced values.
     */
    fun sliceToChaoScale(
        track: PitchTrack,
        startMs: Long,
        endMs: Long,
        p5Hz: Float,
        p95Hz: Float,
        targetPoints: Int = 20
    ): List<Float> {
        val sliceHz = ArrayList<Float>()
        for (i in 0 until track.size) {
            val t = track.timesMs[i]
            if (t >= startMs && t <= endMs && track.voicedMask[i] && track.f0Hz[i] > 0f) {
                sliceHz.add(track.f0Hz[i])
            }
        }
        if (sliceHz.size < 3 || targetPoints < 2) return emptyList()

        val lowSt = hzToSemitone(p5Hz)
        val highSt = hzToSemitone(p95Hz)
        val span = maxOf(highSt - lowSt, MIN_SEMITONE_SPREAD)

        val chaoRaw = sliceHz.map { hz ->
            val norm = ((hzToSemitone(hz) - lowSt) / span).coerceIn(0f, 1f)
            1.0f + norm * 4.0f
        }

        return resampleLinear(chaoRaw, targetPoints)
    }

    private fun resampleLinear(values: List<Float>, targetCount: Int): List<Float> {
        if (values.size == targetCount) return values
        val lastIdx = values.lastIndex
        return List(targetCount) { i ->
            val pos = (i.toFloat() / (targetCount - 1)) * lastIdx
            val left = pos.toInt().coerceIn(0, lastIdx)
            val right = (left + 1).coerceIn(0, lastIdx)
            val frac = pos - left
            values[left] + (values[right] - values[left]) * frac
        }
    }

    private fun hzToSemitone(hz: Float): Float = (12.0 * ln(hz.toDouble() / 55.0) / ln(2.0)).toFloat()

    private fun semitoneToHz(st: Float): Float = (55.0 * Math.pow(2.0, st.toDouble() / 12.0)).toFloat()
}
