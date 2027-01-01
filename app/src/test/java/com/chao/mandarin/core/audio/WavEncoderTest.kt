package com.chao.mandarin.core.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WavEncoderTest {

    @Test
    fun encodePcm16ToWav_writesValid44ByteRiffHeaderAndRoundTrips() {
        val pcm = shortArrayOf(0, 1200, -1200, 16000, -16000, 32767, -32768)
        val wav = WavEncoder.encodePcm16ToWav(pcm, sampleRate = 16_000)

        assertEquals(WavEncoder.WAV_HEADER_SIZE + pcm.size * 2, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))

        // Mono (1), 16-bit PCM (1), 16000 Hz
        assertEquals(1, readShortLE(wav, 20))
        assertEquals(1, readShortLE(wav, 22))
        assertEquals(16_000, readIntLE(wav, 24))
        assertEquals(32_000, readIntLE(wav, 28))
        assertEquals(2, readShortLE(wav, 32))
        assertEquals(16, readShortLE(wav, 34))
        assertEquals(pcm.size * 2, readIntLE(wav, 40))

        val decoded = WavEncoder.decodeWavToPcm16(wav)
        assertArrayEquals(pcm, decoded)
    }

    @Test
    fun trimSilence_removesLeadingAndTrailingSilenceWithPadding() {
        val leading = ShortArray(5_000) { 0 }
        val speech = ShortArray(1_000) { 2_000 }
        val trailing = ShortArray(5_000) { 0 }
        val combined = leading + speech + trailing

        val trimmed = WavEncoder.trimSilence(combined, thresholdAbs = 350, padSamples = 400)
        assertEquals(1_000 + 800, trimmed.size)
        assertEquals(0, trimmed[0].toInt())
        assertEquals(2_000, trimmed[400].toInt())
        assertEquals(2_000, trimmed[1_399].toInt())
        assertEquals(0, trimmed.last().toInt())
    }

    @Test
    fun decodeWavToPcm16_returnsEmptyForTooShortInput() {
        assertTrue(WavEncoder.decodeWavToPcm16(ByteArray(12)).isEmpty())
    }

    private fun readShortLE(buf: ByteArray, offset: Int): Int =
        (buf[offset].toInt() and 0xFF) or ((buf[offset + 1].toInt() and 0xFF) shl 8)

    private fun readIntLE(buf: ByteArray, offset: Int): Int =
        (buf[offset].toInt() and 0xFF) or
            ((buf[offset + 1].toInt() and 0xFF) shl 8) or
            ((buf[offset + 2].toInt() and 0xFF) shl 16) or
            ((buf[offset + 3].toInt() and 0xFF) shl 24)
}
