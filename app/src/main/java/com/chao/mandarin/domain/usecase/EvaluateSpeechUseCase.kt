package com.chao.mandarin.domain.usecase

import com.chao.mandarin.core.audio.MandarinToneClassifier
import com.chao.mandarin.core.audio.PitchAnalyzer
import com.chao.mandarin.core.audio.RecordedAudio
import com.chao.mandarin.core.chinese.PinyinToneUtils
import com.chao.mandarin.core.chinese.ToneSandhiEngine
import com.chao.mandarin.data.ai.AlignedCharTiming
import com.chao.mandarin.data.ai.AzureSpeechClient
import com.chao.mandarin.data.local.SecretStoreRepository
import com.chao.mandarin.domain.model.CharPronunciationScore
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.ScoreStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

data class SpeechEvaluationOutput(
    val overallScore: Int,
    val accuracyScore: Int,
    val toneScore: Int,
    val fluencyScore: Int?,
    val recognizedText: String,
    val scoredSegments: List<ChineseSegment>,
    val usedAzureSpeech: Boolean,
    val localAudioFile: File?,
    val infoNote: String? = null
)

/**
 * 3-layer pronunciation & tone evaluation pipeline:
 * 1. Canonical Tone Sandhi resolution (3+3, 不, 一, half-third)
 * 2. Azure Speech zh-CN word/phoneme alignment & accuracy (when key configured)
 * 3. On-device Kotlin YIN F0 contour extraction & Mandarin tone classification
 *
 * Works gracefully offline / without API key using local F0 energy segmentation.
 */
@Singleton
class EvaluateSpeechUseCase @Inject constructor(
    private val azureSpeechClient: AzureSpeechClient,
    private val secretStoreRepository: SecretStoreRepository
) {
    suspend operator fun invoke(
        recordedAudio: RecordedAudio,
        targetSegments: List<ChineseSegment>
    ): SpeechEvaluationOutput = withContext(Dispatchers.Default) {
        val spokenSegments = targetSegments.filter { !it.isPunctuation && it.hanzi.isNotBlank() }
        val targetChars = mutableListOf<Char>()
        val syllableInputs = mutableListOf<ToneSandhiEngine.SyllableInput>()
        val charPinyins = mutableListOf<String>()

        for (seg in spokenSegments) {
            val pinyinParts = seg.pinyin.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            seg.hanzi.forEachIndexed { idx, ch ->
                val tone = seg.lexicalTones.getOrNull(idx)
                    ?: pinyinParts.getOrNull(idx)?.let(PinyinToneUtils::extractToneNumber)
                    ?: PinyinToneUtils.extractToneNumber(seg.pinyin)
                targetChars.add(ch)
                syllableInputs.add(ToneSandhiEngine.SyllableInput(hanzi = ch, lexicalTone = tone))
                charPinyins.add(pinyinParts.getOrNull(idx) ?: seg.pinyin)
            }
        }

        val resolvedTones = ToneSandhiEngine.resolvePhrase(syllableInputs)
        val pitchTrack = PitchAnalyzer.extractContour(recordedAudio.pcmSamples)
        val (p5Hz, p95Hz) = PitchAnalyzer.computeSpeakerRangeHz(pitchTrack)

        val credentials = secretStoreRepository.credentials.first()
        val referenceText = spokenSegments.joinToString("") { it.hanzi }

        var usedAzure = false
        var infoNote: String? = null
        var fluencyScore: Int? = null
        var recognizedText = ""
        val alignedTimings: List<AlignedCharTiming>

        if (credentials.hasAzureSpeech && referenceText.isNotBlank()) {
            val azureResult = azureSpeechClient.assessPronunciation(
                key = credentials.azureSpeechKey,
                region = credentials.azureSpeechRegion,
                wavBytes = recordedAudio.wavBytes,
                referenceText = referenceText
            )
            if (azureResult.isSuccess) {
                val res = azureResult.getOrThrow()
                usedAzure = true
                fluencyScore = res.fluencyScore
                recognizedText = res.recognizedText
                alignedTimings = AzureSpeechClient.alignWordsToTargetChars(res.words, targetChars)
            } else {
                infoNote = azureResult.exceptionOrNull()?.message
                alignedTimings = buildLocalTimingFallback(targetChars, pitchTrack, recordedAudio.durationMs)
            }
        } else {
            infoNote = "local_f0_only"
            alignedTimings = buildLocalTimingFallback(targetChars, pitchTrack, recordedAudio.durationMs)
        }

        var cursor = 0
        val allAccuracy = mutableListOf<Int>()
        val allTone = mutableListOf<Int>()
        val allFused = mutableListOf<Int>()

        val scoredSegments = targetSegments.map { seg ->
            if (seg.isPunctuation || seg.hanzi.isBlank()) {
                seg
            } else {
                val charScores = seg.hanzi.mapIndexed { _, ch ->
                    val idx = cursor++
                    val resolved = resolvedTones.getOrNull(idx)
                        ?: ToneSandhiEngine.ResolvedTone(ch, 5, 5)
                    val timing = alignedTimings.getOrNull(idx)
                        ?: AlignedCharTiming(ch, idx * 250L, (idx + 1) * 250L, 70, "None")
                    val durationMs = maxOf(60L, timing.endMs - timing.startMs)
                    val contour = PitchAnalyzer.sliceToChaoScale(
                        track = pitchTrack,
                        startMs = timing.startMs,
                        endMs = timing.endMs,
                        p5Hz = p5Hz,
                        p95Hz = p95Hz
                    )
                    val toneResult = MandarinToneClassifier.classify(
                        contour = contour,
                        expectedSpokenTone = resolved.expectedSpokenTone,
                        isHalfThird = resolved.isHalfThird,
                        durationMs = durationMs
                    )

                    val azureAcc = if (usedAzure) timing.accuracyScore else null
                    val fusedScore = when {
                        azureAcc != null && timing.errorType.equals("Omission", ignoreCase = true) -> 0
                        azureAcc != null &&
                            toneResult.detectedTone != 0 &&
                            toneResult.detectedTone != resolved.expectedSpokenTone &&
                            toneResult.confidence >= 0.70f -> {
                            (azureAcc * 0.45 + toneResult.toneScoreForExpected * 0.55).roundToInt()
                        }
                        azureAcc != null -> {
                            (azureAcc * 0.65 + toneResult.toneScoreForExpected * 0.35).roundToInt()
                        }
                        else -> toneResult.toneScoreForExpected
                    }.coerceIn(0, 100)

                    val status = when {
                        fusedScore >= 80 -> ScoreStatus.GOOD
                        fusedScore >= 60 -> ScoreStatus.UNCERTAIN
                        else -> ScoreStatus.NEEDS_REVIEW
                    }

                    allAccuracy.add(azureAcc ?: fusedScore)
                    allTone.add(toneResult.toneScoreForExpected)
                    allFused.add(fusedScore)

                    CharPronunciationScore(
                        char = ch,
                        pinyin = charPinyins.getOrNull(idx) ?: seg.pinyin,
                        lexicalTone = resolved.lexicalTone,
                        expectedSpokenTone = resolved.expectedSpokenTone,
                        heardTone = toneResult.detectedTone.takeIf { it in 1..5 },
                        accuracyScore = azureAcc,
                        toneScore = toneResult.toneScoreForExpected,
                        status = status,
                        contourPoints = toneResult.contourPoints,
                        idealContourPoints = toneResult.idealReferencePoints,
                        sandhiRuleApplied = resolved.sandhiRuleApplied,
                        isHalfThird = resolved.isHalfThird
                    )
                }
                seg.copy(charScores = charScores)
            }
        }

        val overall = if (allFused.isNotEmpty()) allFused.average().roundToInt() else 0
        val avgAcc = if (allAccuracy.isNotEmpty()) allAccuracy.average().roundToInt() else overall
        val avgTone = if (allTone.isNotEmpty()) allTone.average().roundToInt() else overall

        SpeechEvaluationOutput(
            overallScore = overall,
            accuracyScore = avgAcc,
            toneScore = avgTone,
            fluencyScore = fluencyScore,
            recognizedText = recognizedText,
            scoredSegments = scoredSegments,
            usedAzureSpeech = usedAzure,
            localAudioFile = recordedAudio.localWavFile,
            infoNote = infoNote
        )
    }

    private fun buildLocalTimingFallback(
        targetChars: List<Char>,
        track: com.chao.mandarin.core.audio.PitchTrack,
        totalDurationMs: Long
    ): List<AlignedCharTiming> {
        if (targetChars.isEmpty()) return emptyList()
        val start = track.firstVoicedMs() ?: 0L
        val end = track.lastVoicedMs() ?: maxOf(start + 300L, totalDurationMs)
        val span = maxOf(200L, end - start)
        val step = span / targetChars.size
        return targetChars.mapIndexed { idx, ch ->
            val cStart = start + idx * step
            val cEnd = if (idx == targetChars.lastIndex) end else cStart + step
            AlignedCharTiming(
                char = ch,
                startMs = cStart,
                endMs = cEnd,
                accuracyScore = 75,
                errorType = "None"
            )
        }
    }
}
