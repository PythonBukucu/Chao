package com.chao.mandarin.core.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.chao.mandarin.domain.model.AudioSourceMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

data class RecordedAudio(
    val pcmSamples: ShortArray,
    val wavBytes: ByteArray,
    val durationMs: Long,
    val localWavFile: File
)

/**
 * Galaxy S23 optimized 16 kHz / 16-bit mono PCM audio recorder with adaptive VAD
 * auto-endpointing and live perceptual waveform feedback.
 * Prefers AudioSource.VOICE_RECOGNITION to avoid aggressive Samsung AGC distorting Mandarin F0 tones.
 */
@Singleton
class AudioRecorderManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val maxSamples = WavEncoder.SAMPLE_RATE_HZ * MAX_DURATION_SECONDS

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private var pcmBufferStream: ByteArrayOutputStream? = null
    private val terminalDispatched = AtomicBoolean(false)

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _micLiveState = MutableStateFlow(MicLiveState())
    val micLiveState: StateFlow<MicLiveState> = _micLiveState.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startRecording(
        sourceMode: AudioSourceMode = AudioSourceMode.VOICE_RECOGNITION,
        autoStopOnSilence: Boolean = true,
        silenceTimeoutMs: Long = VoiceActivityDetector.DEFAULT_SILENCE_TIMEOUT_MS,
        noSpeechTimeoutMs: Long = VoiceActivityDetector.DEFAULT_NO_SPEECH_TIMEOUT_MS,
        onAutoStop: (() -> Unit)? = null,
        onNoSpeechTimeout: (() -> Unit)? = null
    ): Boolean {
        if (_isRecording.value) return true

        val minBufSize = AudioRecord.getMinBufferSize(
            WavEncoder.SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufSize <= 0) return false
        val bufferSize = maxOf(minBufSize * 2, 4_096)

        val preferredSource = when (sourceMode) {
            AudioSourceMode.VOICE_RECOGNITION -> MediaRecorder.AudioSource.VOICE_RECOGNITION
            AudioSourceMode.UNPROCESSED -> MediaRecorder.AudioSource.UNPROCESSED
        }

        val recorder = createRecorder(preferredSource, bufferSize)
            ?: if (preferredSource != MediaRecorder.AudioSource.VOICE_RECOGNITION) {
                createRecorder(MediaRecorder.AudioSource.VOICE_RECOGNITION, bufferSize)
            } else {
                null
            }
            ?: return false

        val stream = ByteArrayOutputStream(WavEncoder.SAMPLE_RATE_HZ * 2 * 4)
        pcmBufferStream = stream
        audioRecord = recorder
        terminalDispatched.set(false)

        return try {
            recorder.startRecording()
            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                recorder.release()
                audioRecord = null
                pcmBufferStream = null
                return false
            }
            val vad = VoiceActivityDetector(
                silenceTimeoutMs = silenceTimeoutMs,
                noSpeechTimeoutMs = noSpeechTimeoutMs,
                sampleRateHz = WavEncoder.SAMPLE_RATE_HZ
            )
            _isRecording.value = true
            _amplitude.value = 0f
            _micLiveState.value = MicLiveState(
                isRecording = true,
                phase = MicVadPhase.WAITING_FOR_VOICE
            )

            recordingJob = scope.launch {
                val tempBuf = ShortArray(1_024)
                val byteBuf = ByteArray(tempBuf.size * 2)
                var totalSamples = 0
                var lastHasSpeech = false

                while (isActive && _isRecording.value && totalSamples < maxSamples) {
                    val read = recorder.read(tempBuf, 0, tempBuf.size)
                    if (read > 0) {
                        var bi = 0
                        for (i in 0 until read) {
                            val s = tempBuf[i].toInt()
                            byteBuf[bi++] = (s and 0xFF).toByte()
                            byteBuf[bi++] = ((s ushr 8) and 0xFF).toByte()
                        }
                        synchronized(stream) {
                            stream.write(byteBuf, 0, bi)
                        }
                        totalSamples += read

                        val (liveState, action) = vad.processPcmFrame(tempBuf, read)
                        lastHasSpeech = liveState.hasDetectedSpeech
                        if (_isRecording.value && !terminalDispatched.get()) {
                            _amplitude.value = liveState.visualLevel
                            _micLiveState.value = liveState
                        }

                        if (autoStopOnSilence && action == VadFrameAction.AUTO_STOP_SPEECH_COMPLETE) {
                            if (terminalDispatched.compareAndSet(false, true)) {
                                if (onAutoStop != null) {
                                    _isRecording.value = false
                                    scope.launch(Dispatchers.Main) {
                                        onAutoStop()
                                    }
                                } else {
                                    cleanupAfterNoSpeech(recorder)
                                }
                            }
                            break
                        }

                        if (autoStopOnSilence && action == VadFrameAction.AUTO_CANCEL_NO_SPEECH) {
                            if (terminalDispatched.compareAndSet(false, true)) {
                                cleanupAfterNoSpeech(recorder)
                                if (onNoSpeechTimeout != null) {
                                    scope.launch(Dispatchers.Main) {
                                        onNoSpeechTimeout()
                                    }
                                }
                            }
                            break
                        }
                    }
                }

                if (totalSamples >= maxSamples && _isRecording.value) {
                    if (terminalDispatched.compareAndSet(false, true)) {
                        if (lastHasSpeech && onAutoStop != null) {
                            _isRecording.value = false
                            scope.launch(Dispatchers.Main) {
                                onAutoStop()
                            }
                        } else {
                            cleanupAfterNoSpeech(recorder)
                            if (onNoSpeechTimeout != null) {
                                scope.launch(Dispatchers.Main) {
                                    onNoSpeechTimeout()
                                }
                            }
                        }
                    }
                }
            }
            true
        } catch (_: Exception) {
            runCatching { recorder.release() }
            audioRecord = null
            pcmBufferStream = null
            _isRecording.value = false
            _amplitude.value = 0f
            _micLiveState.value = MicLiveState()
            false
        }
    }

    private fun cleanupAfterNoSpeech(recorder: AudioRecord) {
        _isRecording.value = false
        _amplitude.value = 0f
        _micLiveState.value = MicLiveState()
        runCatching { recorder.stop() }
        runCatching { recorder.release() }
        audioRecord = null
        recordingJob = null
        pcmBufferStream = null
    }

    suspend fun stopRecording(): RecordedAudio? = withContext(Dispatchers.IO) {
        terminalDispatched.set(true)
        val recorder = audioRecord ?: run {
            _isRecording.value = false
            _amplitude.value = 0f
            _micLiveState.value = MicLiveState()
            return@withContext null
        }
        val job = recordingJob
        val stream = pcmBufferStream

        _isRecording.value = false
        _amplitude.value = 0f
        _micLiveState.value = MicLiveState()

        runCatching { recorder.stop() }
        job?.join()
        runCatching { recorder.release() }

        audioRecord = null
        recordingJob = null
        pcmBufferStream = null

        val rawBytes = stream?.let { synchronized(it) { it.toByteArray() } } ?: return@withContext null
        if (rawBytes.size < 3_200) return@withContext null // < 100 ms

        val rawPcm = ShortArray(rawBytes.size / 2)
        var pos = 0
        for (i in rawPcm.indices) {
            val lo = rawBytes[pos++].toInt() and 0xFF
            val hi = rawBytes[pos++].toInt()
            rawPcm[i] = ((hi shl 8) or lo).toShort()
        }

        val trimmed = WavEncoder.trimSilence(rawPcm)
        val wavBytes = WavEncoder.encodePcm16ToWav(trimmed, WavEncoder.SAMPLE_RATE_HZ)
        val durationMs = (trimmed.size * 1_000L) / WavEncoder.SAMPLE_RATE_HZ

        val recordingsDir = File(context.cacheDir, "recordings").apply { mkdirs() }
        val localFile = File(recordingsDir, "last_attempt.wav")
        localFile.writeBytes(wavBytes)

        RecordedAudio(
            pcmSamples = trimmed,
            wavBytes = wavBytes,
            durationMs = durationMs,
            localWavFile = localFile
        )
    }

    fun cancelRecording() {
        terminalDispatched.set(true)
        val recorder = audioRecord
        _isRecording.value = false
        _amplitude.value = 0f
        _micLiveState.value = MicLiveState()
        recordingJob?.cancel()
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        audioRecord = null
        recordingJob = null
        pcmBufferStream = null
    }

    @SuppressLint("MissingPermission")
    private fun createRecorder(source: Int, bufferSize: Int): AudioRecord? = runCatching {
        val rec = AudioRecord(
            source,
            WavEncoder.SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )
        if (rec.state == AudioRecord.STATE_INITIALIZED) rec else {
            rec.release()
            null
        }
    }.getOrNull()

    companion object {
        private const val MAX_DURATION_SECONDS = 30
    }
}
