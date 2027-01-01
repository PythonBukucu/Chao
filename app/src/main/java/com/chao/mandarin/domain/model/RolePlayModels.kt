package com.chao.mandarin.domain.model

import com.chao.mandarin.core.chinese.TranslationSanitizer
import kotlinx.serialization.Serializable

@Serializable
enum class RegisterStyle(val dbValue: String) {
    KOUYU_CASUAL("kouyu"),
    KOUYU_POLITE("polite"),
    FORMAL_SHUMIAN("formal");

    companion object {
        fun fromDb(value: String?): RegisterStyle =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: KOUYU_CASUAL
    }
}

@Serializable
enum class CorrectionSeverity {
    NONE,
    POLISH,
    ERROR
}

@Serializable
data class GrammarCorrection(
    val severity: CorrectionSeverity = CorrectionSeverity.NONE,
    val improvedHanzi: String = "",
    val improvedSegments: List<ChineseSegment> = emptyList(),
    val improvedTranslationTr: String = "",
    val improvedTranslationEn: String = "",
    val explanationTr: String = "",
    val explanationEn: String = "",
    val grammarFormula: String = "",
    val spokenVsBookishTr: String = "",
    val spokenVsBookishEn: String = "",
    val examples: List<String> = emptyList(),
    val audioToneNote: String? = null
) {
    fun improvedTranslation(language: AppLanguage): String =
        TranslationSanitizer.selectCleanTranslation(
            tr = improvedTranslationTr,
            en = improvedTranslationEn,
            language = language,
            sourceHanzi = improvedHanzi
        )

    fun explanation(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> explanationTr.ifBlank { explanationEn }
        AppLanguage.ENGLISH -> explanationEn.ifBlank { explanationTr }
    }

    fun spokenVsBookish(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> spokenVsBookishTr.ifBlank { spokenVsBookishEn }
        AppLanguage.ENGLISH -> spokenVsBookishEn.ifBlank { spokenVsBookishTr }
    }
}

@Serializable
data class ScenarioTask(
    val id: String,
    val titleTr: String,
    val titleEn: String,
    val isCompleted: Boolean = false
) {
    fun title(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> titleTr.ifBlank { titleEn }
        AppLanguage.ENGLISH -> titleEn.ifBlank { titleTr }
    }
}

@Serializable
data class ReplySuggestion(
    val id: String,
    val hanzi: String,
    val segments: List<ChineseSegment>,
    val translationTr: String,
    val translationEn: String
) {
    fun translation(language: AppLanguage): String =
        TranslationSanitizer.selectCleanTranslation(
            tr = translationTr,
            en = translationEn,
            language = language,
            sourceHanzi = hanzi
        )
}

@Serializable
data class RolePlayScenarioConfig(
    val presetId: String? = null,
    val scene: String,
    val sceneSubtitleTr: String = "",
    val sceneSubtitleEn: String = "",
    val userRole: String,
    val aiRole: String,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val registerStyle: RegisterStyle = RegisterStyle.KOUYU_CASUAL,
    val hskLevel: Int = 1,
    val tasks: List<ScenarioTask> = emptyList()
)
