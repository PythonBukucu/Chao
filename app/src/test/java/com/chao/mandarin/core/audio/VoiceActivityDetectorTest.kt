package com.chao.mandarin.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceActivityDetectorTest {

    @Test
    fun tapGuard_ignoresLoudStartClickAndAdaptsFloor() {
        val vad = VoiceActivityDetector(silenceTimeoutMs = 1_350L, noSpeechTimeoutMs = 8_000L)
        // First 128 ms (2 * 64 ms) loud tap transient should not trigger speech detection
        val (s1, a1) = vad.processRmsFrame(rms = 2_000f, frameMs = 64L)
        val (s2, a2) = vad.processRmsFrame(rms = 2_000f, frameMs = 64L)
        assertEquals(VadFrameAction.CONTINUE, a1)
        assertEquals(VadFrameAction.CONTINUE, a2)
        assertFalse(s1.hasDetectedSpeech)
        assertFalse(s2.hasDetectedSpeech)
        assertEquals(MicVadPhase.WAITING_FOR_VOICE, s2.phase)
    }

    @Test
    fun speakingThenTrailingSilence_triggersAutoStopOnceSilenceTimeoutReached() {
        val vad = VoiceActivityDetector(silenceTimeoutMs = 1_350L, noSpeechTimeoutMs = 8_000L)

        // Quiet ambient floor past tap guard (256 ms)
        repeat(4) {
            val (state, action) = vad.processRmsFrame(rms = 150f, frameMs = 64L)
            assertEquals(VadFrameAction.CONTINUE, action)
            assertFalse(state.hasDetectedSpeech)
        }

        // Sustained voice (5 * 64 = 320 ms >= 180 ms confirmation)
        var lastState = MicLiveState()
        repeat(5) {
            val (state, action) = vad.processRmsFrame(rms = 1_500f, frameMs = 64L)
            assertEquals(VadFrameAction.CONTINUE, action)
            lastState = state
        }
        assertTrue(lastState.hasDetectedSpeech)
        assertEquals(MicVadPhase.SPEAKING, lastState.phase)
        assertTrue(lastState.visualLevel > 0.3f)
        assertEquals(MicLiveState.BAR_COUNT, lastState.waveformBars.size)

        // Brief 192 ms dip stays in SPEAKING (natural inter-syllable gap <= 250 ms)
        repeat(3) {
            val (state, action) = vad.processRmsFrame(rms = 120f, frameMs = 64L)
            assertEquals(VadFrameAction.CONTINUE, action)
            assertEquals(MicVadPhase.SPEAKING, state.phase)
            assertEquals(0f, state.silenceProgress, 0.001f)
        }

        // Next silence frames enter TRAILING_SILENCE with growing silenceProgress until >= 1350 ms
        var stopped = false
        var sawTrailing = false
        var maxProgress = 0f
        repeat(25) {
            if (!stopped) {
                val (state, action) = vad.processRmsFrame(rms = 120f, frameMs = 64L)
                if (state.phase == MicVadPhase.TRAILING_SILENCE) {
                    sawTrailing = true
                    maxProgress = maxOf(maxProgress, state.silenceProgress)
                }
                if (action == VadFrameAction.AUTO_STOP_SPEECH_COMPLETE) {
                    stopped = true
                }
            }
        }
        assertTrue("Expected TRAILING_SILENCE phase before auto-stop", sawTrailing)
        assertTrue("Expected silenceProgress to approach 1.0", maxProgress > 0.8f)
        assertTrue("Expected AUTO_STOP_SPEECH_COMPLETE action", stopped)
    }

    @Test
    fun noSpeech_triggersAutoCancelAfterTimeout() {
        val vad = VoiceActivityDetector(silenceTimeoutMs = 1_350L, noSpeechTimeoutMs = 8_000L)
        var canceled = false
        for (i in 0 until 130) {
            val (state, action) = vad.processRmsFrame(rms = 140f, frameMs = 64L)
            assertFalse(state.hasDetectedSpeech)
            if (action == VadFrameAction.AUTO_CANCEL_NO_SPEECH) {
                canceled = true
                break
            }
        }
        assertTrue("Expected AUTO_CANCEL_NO_SPEECH after ~8 seconds of silence", canceled)
    }

    @Test
    fun quietVoiceOnS23_producesVisiblePerceptualLevel() {
        val vad = VoiceActivityDetector()
        // Ambient floor ~120 RMS
        repeat(4) { vad.processRmsFrame(120f, 64L) }
        // Moderate speech RMS ~800 (previously only 0.10 linear) produces strong visual bar level (~0.40 after 2 frames)
        vad.processRmsFrame(800f, 64L)
        val (state, _) = vad.processRmsFrame(800f, 64L)
        assertTrue("Expected perceptual visualLevel > 0.38, got ${state.visualLevel}", state.visualLevel > 0.38f)
    }

    @Test
    fun processPcmFrame_handlesSilenceAndSineWave() {
        val vad = VoiceActivityDetector()
        val silence = ShortArray(1_024)
        val (s0, a0) = vad.processPcmFrame(silence, silence.size)
        assertEquals(VadFrameAction.CONTINUE, a0)
        assertFalse(s0.hasDetectedSpeech)

        val loud = ShortArray(1_024) { if (it % 2 == 0) 3_000 else -3_000 }
        // Past tap guard (2 more frames) then 3 loud frames
        vad.processPcmFrame(silence, silence.size)
        vad.processPcmFrame(silence, silence.size)
        var state = s0
        repeat(4) {
            state = vad.processPcmFrame(loud, loud.size).first
        }
        assertTrue(state.hasDetectedSpeech)
        assertEquals(MicVadPhase.SPEAKING, state.phase)
    }
}
