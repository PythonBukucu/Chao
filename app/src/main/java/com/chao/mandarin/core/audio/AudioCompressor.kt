package com.chao.mandarin.core.audio

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.zip.GZIPOutputStream

data class CompressedAudio(
    val file: File,
    val mimeType: String,
    val extension: String,
    val sha256: String,
    val sizeBytes: Long
)

/**
 * Compresses 16 kHz mono 16-bit PCM WAV recordings to lightweight AAC/M4A (~24 kbps, ~1/10 size)
 * using Android MediaCodec + MediaMuxer, with a safe GZIP WAV fallback and SHA-256 checksums.
 */
object AudioCompressor {
    private const val SAMPLE_RATE = 16_000
    private const val CHANNEL_COUNT = 1
    private const val BIT_RATE = 24_000
    private const val WAV_HEADER_BYTES = 44
    private const val TIMEOUT_US = 10_000L

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun compressWavToM4a(wavFile: File, outputDir: File, baseName: String): CompressedAudio {
        outputDir.mkdirs()
        val m4aFile = File(outputDir, "$baseName.m4a")
        val aacResult = runCatching {
            encodePcmWavToM4a(wavFile, m4aFile)
            check(m4aFile.exists() && m4aFile.length() > 128L) { "M4A output too small" }
            CompressedAudio(
                file = m4aFile,
                mimeType = "audio/mp4",
                extension = "m4a",
                sha256 = sha256Hex(m4aFile),
                sizeBytes = m4aFile.length()
            )
        }
        if (aacResult.isSuccess) return aacResult.getOrThrow()

        runCatching { if (m4aFile.exists()) m4aFile.delete() }

        // Safe lossless fallback if a device AAC codec edge-case rejects the input
        val gzFile = File(outputDir, "$baseName.wav.gz")
        val gzResult = runCatching {
            wavFile.inputStream().buffered().use { input ->
                GZIPOutputStream(gzFile.outputStream().buffered()).use { gzip ->
                    input.copyTo(gzip)
                }
            }
            check(gzFile.exists() && gzFile.length() > 0L)
            CompressedAudio(
                file = gzFile,
                mimeType = "application/gzip",
                extension = "wav.gz",
                sha256 = sha256Hex(gzFile),
                sizeBytes = gzFile.length()
            )
        }
        if (gzResult.isSuccess) return gzResult.getOrThrow()

        runCatching { if (gzFile.exists()) gzFile.delete() }
        return CompressedAudio(
            file = wavFile,
            mimeType = "audio/wav",
            extension = "wav",
            sha256 = sha256Hex(wavFile),
            sizeBytes = wavFile.length()
        )
    }

    private fun encodePcmWavToM4a(wavFile: File, outputFile: File) {
        val raw = wavFile.readBytes()
        val pcmOffset = if (raw.size > WAV_HEADER_BYTES &&
            raw[0] == 'R'.code.toByte() && raw[1] == 'I'.code.toByte()
        ) {
            WAV_HEADER_BYTES
        } else {
            0
        }
        val pcmLength = raw.size - pcmOffset
        require(pcmLength > 0) { "Empty PCM payload" }

        val format = MediaFormat.createAudioFormat(
            MediaFormat.MIMETYPE_AUDIO_AAC,
            SAMPLE_RATE,
            CHANNEL_COUNT
        ).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val bufferInfo = MediaCodec.BufferInfo()
            var readCursor = pcmOffset
            var inputDone = false
            var outputDone = false
            var totalSamplesWritten = 0L

            while (!outputDone) {
                if (!inputDone) {
                    val inputIdx = encoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inputIdx >= 0) {
                        val inBuf: ByteBuffer? = encoder.getInputBuffer(inputIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val remaining = raw.size - readCursor
                            if (remaining <= 0) {
                                val eosPtsUs = (totalSamplesWritten * 1_000_000L) / SAMPLE_RATE
                                encoder.queueInputBuffer(
                                    inputIdx,
                                    0,
                                    0,
                                    eosPtsUs,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                val chunk = minOf(remaining, inBuf.capacity())
                                val evenChunk = chunk - (chunk % 2)
                                if (evenChunk <= 0) {
                                    inputDone = true
                                    encoder.queueInputBuffer(inputIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                } else {
                                    inBuf.put(raw, readCursor, evenChunk)
                                    val ptsUs = (totalSamplesWritten * 1_000_000L) / SAMPLE_RATE
                                    encoder.queueInputBuffer(inputIdx, 0, evenChunk, ptsUs, 0)
                                    readCursor += evenChunk
                                    totalSamplesWritten += (evenChunk / 2L)
                                }
                            }
                        }
                    }
                }

                val outIdx = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                        if (outBuf != null && bufferInfo.size > 0 && !isConfig && muxerStarted) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            if (muxerStarted) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }
}
