package com.chao.mandarin.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ScoreStatus {
    GOOD,
    UNCERTAIN,
    NEEDS_REVIEW,
    UNSCORED
}

@Serializable
enum class VoiceGender {
    FEMALE,
    MALE
}

@Serializable
data class CharPronunciationScore(
    val char: Char,
    val pinyin: String,
    val lexicalTone: Int,
    val expectedSpokenTone: Int,
    val heardTone: Int? = null,
    val accuracyScore: Int? = null,
    val initialScore: Int? = null,
    val finalScore: Int? = null,
    val toneScore: Int? = null,
    val status: ScoreStatus = ScoreStatus.UNSCORED,
    val contourPoints: List<Float> = emptyList(),
    val idealContourPoints: List<Float> = emptyList(),
    val sandhiRuleApplied: String? = null,
    val isHalfThird: Boolean = false
)

@Serializable
data class ChineseSegment(
    val hanzi: String,
    val pinyin: String,
    val lexicalTones: List<Int> = emptyList(),
    val glossTr: String = "",
    val glossEn: String = "",
    val charScores: List<CharPronunciationScore> = emptyList(),
    val isPunctuation: Boolean = false
) {
    fun localizedGloss(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> glossTr.ifBlank { glossEn }
        AppLanguage.ENGLISH -> glossEn.ifBlank { glossTr }
    }
}
