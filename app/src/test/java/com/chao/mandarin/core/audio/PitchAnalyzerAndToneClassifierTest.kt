package com.chao.mandarin.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class PitchAnalyzerAndToneClassifierTest {

    private val sampleRate = 16_000

    private fun synthesizePitchWave(durationMs: Int, freqAt: (Float) -> Float): ShortArray {
        val count = (sampleRate * durationMs) / 1_000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / maxOf(1, count - 1)
            val freq = freqAt(t).toDouble()
            phase += (2.0 * PI * freq) / sampleRate
            out[i] = (sin(phase) * 12_000.0).toInt().toShort()
        }
        return out
    }

    @Test
    fun tone1_flat220Hz_detectedAsTone1WithHighScore() {
        val pcm = synthesizePitchWave(400) { 220f }
        val track = PitchAnalyzer.extractContour(pcm, sampleRate)
        val (p5, p95) = PitchAnalyzer.computeSpeakerRangeHz(track)
        val contour = PitchAnalyzer.sliceToChaoScale(track, 0L, 400L, p5, p95)

        val result = MandarinToneClassifier.classify(contour, expectedSpokenTone = 1)
        assertEquals(1, result.detectedTone)
        assertTrue("Expected >= 80, got ${result.toneScoreForExpected}", result.toneScoreForExpected >= 80)
    }

    @Test
    fun tone2_rising140To240Hz_detectedAsTone2WithHighScore() {
        val pcm = synthesizePitchWave(400) { t -> 140f + 100f * t }
        val track = PitchAnalyzer.extractContour(pcm, sampleRate)
        val (p5, p95) = PitchAnalyzer.computeSpeakerRangeHz(track)
        val contour = PitchAnalyzer.sliceToChaoScale(track, 0L, 400L, p5, p95)

        val result = MandarinToneClassifier.classify(contour, expectedSpokenTone = 2)
        assertEquals(2, result.detectedTone)
        assertTrue("Expected >= 80, got ${result.toneScoreForExpected}", result.toneScoreForExpected >= 80)
    }

    @Test
    fun tone3_dipping150To105To165Hz_detectedAsTone3WithHighScore() {
        val pcm = synthesizePitchWave(500) { t ->
            if (t <= 0.45f) 150f - 45f * (t / 0.45f)
            else 105f + 60f * ((t - 0.45f) / 0.55f)
        }
        val track = PitchAnalyzer.extractContour(pcm, sampleRate)
        val (p5, p95) = PitchAnalyzer.computeSpeakerRangeHz(track)
        val contour = PitchAnalyzer.sliceToChaoScale(track, 0L, 500L, p5, p95)

        val result = MandarinToneClassifier.classify(contour, expectedSpokenTone = 3, isHalfThird = false)
        assertEquals(3, result.detectedTone)
        assertTrue("Expected >= 80, got ${result.toneScoreForExpected}", result.toneScoreForExpected >= 80)
    }

    @Test
    fun halfThird_low125To105Hz_acceptedWithHighScoreInSpeakerRange() {
        val pcm = synthesizePitchWave(300) { t -> 125f - 20f * t }
        val track = PitchAnalyzer.extractContour(pcm, sampleRate)
        // Simulate phrase-level speaker range (100..240 Hz)
        val contour = PitchAnalyzer.sliceToChaoScale(track, 0L, 300L, p5Hz = 100f, p95Hz = 240f)

        val result = MandarinToneClassifier.classify(contour, expectedSpokenTone = 3, isHalfThird = true)
        assertEquals(3, result.detectedTone)
        assertTrue("Expected >= 80, got ${result.toneScoreForExpected}", result.toneScoreForExpected >= 80)
    }

    @Test
    fun tone4_falling260To120Hz_detectedAsTone4WithHighScore() {
        val pcm = synthesizePitchWave(400) { t -> 260f - 140f * t }
        val track = PitchAnalyzer.extractContour(pcm, sampleRate)
        val (p5, p95) = PitchAnalyzer.computeSpeakerRangeHz(track)
        val contour = PitchAnalyzer.sliceToChaoScale(track, 0L, 400L, p5, p95)

        val result = MandarinToneClassifier.classify(contour, expectedSpokenTone = 4)
        assertEquals(4, result.detectedTone)
        assertTrue("Expected >= 80, got ${result.toneScoreForExpected}", result.toneScoreForExpected >= 80)
    }

    @Test
    fun mismatch_expectedTone4SpokenFlat220Hz_penalizedBelow60() {
        val pcm = synthesizePitchWave(400) { 220f }
        val track = PitchAnalyzer.extractContour(pcm, sampleRate)
        val (p5, p95) = PitchAnalyzer.computeSpeakerRangeHz(track)
        val contour = PitchAnalyzer.sliceToChaoScale(track, 0L, 400L, p5, p95)

        val result = MandarinToneClassifier.classify(contour, expectedSpokenTone = 4)
        assertEquals(1, result.detectedTone)
        assertTrue("Expected < 60, got ${result.toneScoreForExpected}", result.toneScoreForExpected < 60)
    }
}
