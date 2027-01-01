package com.chao.mandarin.core.audio

import kotlin.math.abs

/**
 * Pure Kotlin PCM16 <-> RIFF/WAVE encoder/decoder and silence trimmer.
 * No native libraries required (16 KB page-size safe on Android 15/16).
 */
object WavEncoder {
    const val SAMPLE_RATE_HZ = 16_000
    const val WAV_HEADER_SIZE = 44

    fun encodePcm16ToWav(pcm: ShortArray, sampleRate: Int = SAMPLE_RATE_HZ): ByteArray {
        val dataSize = pcm.size * 2
        val totalSize = WAV_HEADER_SIZE + dataSize
        val out = ByteArray(totalSize)

        val byteRate = sampleRate * 2 // mono * 16-bit / 8

        // RIFF chunk descriptor
        out[0] = 'R'.code.toByte()
        out[1] = 'I'.code.toByte()
        out[2] = 'F'.code.toByte()
        out[3] = 'F'.code.toByte()
        writeIntLE(out, 4, totalSize - 8)
        out[8] = 'W'.code.toByte()
        out[9] = 'A'.code.toByte()
        out[10] = 'V'.code.toByte()
        out[11] = 'E'.code.toByte()

        // fmt sub-chunk
        out[12] = 'f'.code.toByte()
        out[13] = 'm'.code.toByte()
        out[14] = 't'.code.toByte()
        out[15] = ' '.code.toByte()
        writeIntLE(out, 16, 16) // PCM sub-chunk size
        writeShortLE(out, 20, 1) // AudioFormat = PCM
        writeShortLE(out, 22, 1) // NumChannels = 1 (mono)
        writeIntLE(out, 24, sampleRate)
        writeIntLE(out, 28, byteRate)
        writeShortLE(out, 32, 2) // BlockAlign
        writeShortLE(out, 34, 16) // BitsPerSample

        // data sub-chunk
        out[36] = 'd'.code.toByte()
        out[37] = 'a'.code.toByte()
        out[38] = 't'.code.toByte()
        out[39] = 'a'.code.toByte()
        writeIntLE(out, 40, dataSize)

        var pos = WAV_HEADER_SIZE
        for (sample in pcm) {
            val v = sample.toInt()
            out[pos++] = (v and 0xFF).toByte()
            out[pos++] = ((v ushr 8) and 0xFF).toByte()
        }
        return out
    }

    fun decodeWavToPcm16(wav: ByteArray): ShortArray {
        if (wav.size <= WAV_HEADER_SIZE) return ShortArray(0)
        // Locate "data" chunk safely in case extra chunks exist
        var dataOffset = 12
        var dataLength = -1
        while (dataOffset + 8 <= wav.size) {
            val id = String(wav, dataOffset, 4, Charsets.US_ASCII)
            val chunkSize = readIntLE(wav, dataOffset + 4)
            if (chunkSize < 0) break
            if (id == "data") {
                dataOffset += 8
                dataLength = minOf(chunkSize, wav.size - dataOffset)
                break
            }
            dataOffset += 8 + chunkSize
        }
        if (dataLength <= 0) {
            dataOffset = WAV_HEADER_SIZE
            dataLength = wav.size - WAV_HEADER_SIZE
        }
        val sampleCount = dataLength / 2
        val pcm = ShortArray(sampleCount)
        var pos = dataOffset
        for (i in 0 until sampleCount) {
            val lo = wav[pos++].toInt() and 0xFF
            val hi = wav[pos++].toInt()
            pcm[i] = ((hi shl 8) or lo).toShort()
        }
        return pcm
    }

    fun trimSilence(
        pcm: ShortArray,
        thresholdAbs: Int = 350,
        padSamples: Int = 1_600
    ): ShortArray {
        if (pcm.isEmpty()) return pcm
        var first = -1
        var last = -1
        for (i in pcm.indices) {
            if (abs(pcm[i].toInt()) >= thresholdAbs) {
                first = i
                break
            }
        }
        if (first < 0) return pcm
        for (i in pcm.lastIndex downTo first) {
            if (abs(pcm[i].toInt()) >= thresholdAbs) {
                last = i
                break
            }
        }
        val start = maxOf(0, first - padSamples)
        val end = minOf(pcm.size, last + 1 + padSamples)
        return pcm.copyOfRange(start, end)
    }

    private fun writeIntLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }

    private fun readIntLE(buf: ByteArray, offset: Int): Int =
        (buf[offset].toInt() and 0xFF) or
            ((buf[offset + 1].toInt() and 0xFF) shl 8) or
            ((buf[offset + 2].toInt() and 0xFF) shl 16) or
            ((buf[offset + 3].toInt() and 0xFF) shl 24)
}
