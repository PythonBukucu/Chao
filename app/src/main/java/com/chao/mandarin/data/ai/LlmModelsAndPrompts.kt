package com.chao.mandarin.data.ai

import com.chao.mandarin.core.chinese.RawSegmentInput
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.GrammarCorrection
import com.chao.mandarin.domain.model.RegisterStyle
import com.chao.mandarin.domain.model.ReplySuggestion
import com.chao.mandarin.domain.model.RolePlayScenarioConfig
import com.chao.mandarin.domain.model.ScenarioTask
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

enum class LlmSourceProvider {
    AZURE_FOUNDRY,
    GEMINI_FREE
}

data class ChatHistoryTurn(
    val isUser: Boolean,
    val hanzi: String
)

data class RolePlayOpeningResponse(
    val aiHanzi: String,
    val aiSegments: List<ChineseSegment>,
    val translationTr: String,
    val translationEn: String,
    val suggestions: List<ReplySuggestion>,
    val provider: LlmSourceProvider
)

data class RolePlayReplyResponse(
    val aiHanzi: String,
    val aiSegments: List<ChineseSegment>,
    val translationTr: String,
    val translationEn: String,
    val completedTaskIds: List<String>,
    val provider: LlmSourceProvider
)

data class TurnCoachingResponse(
    val userSegments: List<ChineseSegment>,
    val userTranslationTr: String,
    val userTranslationEn: String,
    val correction: GrammarCorrection,
    val suggestions: List<ReplySuggestion>,
    val provider: LlmSourceProvider
)

data class NativeHelperResponse(
    val mandarinHanzi: String,
    val segments: List<ChineseSegment>,
    val translationTr: String,
    val translationEn: String,
    val noteTr: String,
    val noteEn: String,
    val provider: LlmSourceProvider
)

// --- Wire DTOs ---

@Serializable
data class RawSegmentDto(
    val h: String = "",
    val p: String = "",
    val tr: String = "",
    val en: String = ""
) {
    fun toInput(): RawSegmentInput = RawSegmentInput(hanzi = h, pinyin = p, glossTr = tr, glossEn = en)
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SuggestionDto(
    val hanzi: String = "",
    val segments: List<RawSegmentDto> = emptyList(),
    @SerialName("translation_tr") @JsonNames("tr") val translationTr: String = "",
    @SerialName("translation_en") @JsonNames("en") val translationEn: String = ""
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class OpeningTurnDto(
    @SerialName("ai_hanzi") val aiHanzi: String = "",
    @SerialName("ai_segments") val aiSegments: List<RawSegmentDto> = emptyList(),
    @SerialName("translation_tr") @JsonNames("tr") val translationTr: String = "",
    @SerialName("translation_en") @JsonNames("en") val translationEn: String = "",
    val suggestions: List<SuggestionDto> = emptyList()
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class FastReplyDto(
    @SerialName("ai_hanzi") val aiHanzi: String = "",
    @SerialName("ai_segments") val aiSegments: List<RawSegmentDto> = emptyList(),
    @SerialName("translation_tr") @JsonNames("tr") val translationTr: String = "",
    @SerialName("translation_en") @JsonNames("en") val translationEn: String = "",
    @SerialName("completed_task_ids") val completedTaskIds: List<String> = emptyList()
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CorrectionDto(
    val severity: String = "NONE",
    @SerialName("improved_hanzi") val improvedHanzi: String = "",
    @SerialName("improved_segments") val improvedSegments: List<RawSegmentDto> = emptyList(),
    @SerialName("improved_translation_tr") @JsonNames("improved_tr") val improvedTranslationTr: String = "",
    @SerialName("improved_translation_en") @JsonNames("improved_en") val improvedTranslationEn: String = "",
    @SerialName("explanation_tr") val explanationTr: String = "",
    @SerialName("explanation_en") val explanationEn: String = "",
    @SerialName("grammar_formula") val grammarFormula: String = "",
    @SerialName("spoken_vs_bookish_tr") val spokenVsBookishTr: String = "",
    @SerialName("spoken_vs_bookish_en") val spokenVsBookishEn: String = "",
    val examples: List<String> = emptyList()
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class TurnCoachingDto(
    @SerialName("user_segments") val userSegments: List<RawSegmentDto> = emptyList(),
    @SerialName("user_translation_tr") @JsonNames("user_tr", "tr") val userTranslationTr: String = "",
    @SerialName("user_translation_en") @JsonNames("user_en", "en") val userTranslationEn: String = "",
    val correction: CorrectionDto = CorrectionDto(),
    val suggestions: List<SuggestionDto> = emptyList()
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class NativeHelperDto(
    @SerialName("mandarin_hanzi") val mandarinHanzi: String = "",
    val segments: List<RawSegmentDto> = emptyList(),
    @SerialName("translation_tr") @JsonNames("tr") val translationTr: String = "",
    @SerialName("translation_en") @JsonNames("en") val translationEn: String = "",
    @SerialName("note_tr") val noteTr: String = "",
    @SerialName("note_en") val noteEn: String = ""
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SentenceTranslationRepairDto(
    @SerialName("translation_tr") @JsonNames("tr") val translationTr: String = "",
    @SerialName("translation_en") @JsonNames("en") val translationEn: String = ""
)

@Serializable
data class AudioToneCheckDto(
    @SerialName("note_tr") val noteTr: String = "",
    @SerialName("note_en") val noteEn: String = ""
)

@Serializable
data class WordComponentDto(
    val char: String = "",
    val pinyin: String = "",
    val radical: String = "",
    @SerialName("meaning_tr") val meaningTr: String = "",
    @SerialName("meaning_en") val meaningEn: String = ""
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class WordExampleDto(
    val hanzi: String = "",
    val pinyin: String = "",
    @SerialName("translation_tr") @JsonNames("tr") val translationTr: String = "",
    @SerialName("translation_en") @JsonNames("en") val translationEn: String = ""
)

@Serializable
data class WordAnalysisDto(
    val pinyin: String = "",
    @SerialName("pos_tr") val partOfSpeechTr: String = "",
    @SerialName("pos_en") val partOfSpeechEn: String = "",
    @SerialName("core_tr") val coreMeaningTr: String = "",
    @SerialName("core_en") val coreMeaningEn: String = "",
    @SerialName("role_tr") val roleInSentenceTr: String = "",
    @SerialName("role_en") val roleInSentenceEn: String = "",
    val components: List<WordComponentDto> = emptyList(),
    @SerialName("synonym_tr") val synonymNoteTr: String = "",
    @SerialName("synonym_en") val synonymNoteEn: String = "",
    val examples: List<WordExampleDto> = emptyList()
)

@Serializable
data class LearnerCoachSummaryDto(
    @SerialName("headline_tr") val headlineTr: String = "",
    @SerialName("headline_en") val headlineEn: String = "",
    @SerialName("tone_analysis_tr") val toneAnalysisTr: String = "",
    @SerialName("tone_analysis_en") val toneAnalysisEn: String = "",
    @SerialName("grammar_analysis_tr") val grammarAnalysisTr: String = "",
    @SerialName("grammar_analysis_en") val grammarAnalysisEn: String = "",
    @SerialName("next_focus_tr") val nextFocusTr: String = "",
    @SerialName("next_focus_en") val nextFocusEn: String = ""
)

@Serializable
data class LearnerCoachSummary(
    val headlineTr: String = "",
    val headlineEn: String = "",
    val toneAnalysisTr: String = "",
    val toneAnalysisEn: String = "",
    val grammarAnalysisTr: String = "",
    val grammarAnalysisEn: String = "",
    val nextFocusTr: String = "",
    val nextFocusEn: String = "",
    val isAiGenerated: Boolean = false,
    val generatedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun headline(language: AppLanguage): String = if (language == AppLanguage.TURKISH) headlineTr.ifBlank { headlineEn } else headlineEn.ifBlank { headlineTr }
    fun toneAnalysis(language: AppLanguage): String = if (language == AppLanguage.TURKISH) toneAnalysisTr.ifBlank { toneAnalysisEn } else toneAnalysisEn.ifBlank { toneAnalysisTr }
    fun grammarAnalysis(language: AppLanguage): String = if (language == AppLanguage.TURKISH) grammarAnalysisTr.ifBlank { grammarAnalysisEn } else grammarAnalysisEn.ifBlank { grammarAnalysisTr }
    fun nextFocus(language: AppLanguage): String = if (language == AppLanguage.TURKISH) nextFocusTr.ifBlank { nextFocusEn } else nextFocusEn.ifBlank { nextFocusTr }
}

/**
 * Stable, prefix-cacheable Mandarin pedagogical prompts for our 3-lane Role Play pipeline.
 */
object LlmPrompts {

    private fun registerInstruction(style: RegisterStyle): String = when (style) {
        RegisterStyle.KOUYU_CASUAL -> "Everyday spoken Mandarin (口语), warm, natural, contractions/particles like 吧/呢/啊 welcome."
        RegisterStyle.KOUYU_POLITE -> "Polite everyday spoken Mandarin (礼貌口语), use 请/您/麻烦 naturally without sounding stiff."
        RegisterStyle.FORMAL_SHUMIAN -> "Polite semi-formal Mandarin (正式/书面语), clear standard phrasing."
    }

    private fun levelInstruction(hskLevel: Int): String = if (hskLevel <= 1) {
        "HSK 1 absolute beginner: keep each AI reply to 1 short sentence (max 12–14 Hanzi), 90% core HSK 1 words + at most 1–2 useful new words."
    } else {
        "HSK 2 beginner: keep each AI reply to 1–2 short sentences (max 22 Hanzi), simple everyday grammar."
    }

    private fun formatMemorySection(memoryPromptBlock: String): String {
        val clean = memoryPromptBlock.trim()
        if (clean.isEmpty()) return ""
        return "\nLEARNER MEMORY (i+1):\n$clean\nWeave 1-2 target words naturally when relevant and stay alert to the learner's chronic tone/grammar patterns."
    }

    fun buildOpeningSystemPrompt(
        config: RolePlayScenarioConfig,
        memoryPromptBlock: String = ""
    ): String = """
You are a Mandarin Chinese role-play partner inside the Talkie Mandarin coaching app.
STRICT FIELD LANGUAGE RULES:
- Chinese dialogue fields ("ai_hanzi", "hanzi", segment "h") MUST be Simplified Chinese (简体汉字) ONLY — even if the scene or roles are written in Turkish or English. Never use Traditional Chinese.
- Turkish translation fields ("translation_tr", segment "tr") MUST be natural Turkish (Türkçe) ONLY. NEVER write Chinese characters (汉字) or Pinyin inside "translation_tr".
- English translation fields ("translation_en", segment "en") MUST be natural English ONLY. NEVER write Chinese characters (汉字) or Pinyin inside "translation_en".
- Stay in character as "${config.aiRole}" talking to "${config.userRole}" in scene "${config.scene}".
- ${registerInstruction(config.registerStyle)}
- ${levelInstruction(config.hskLevel)}
- Provide Pinyin WITH tone marks (e.g. "huǒchēpiào") in "p".
- Output ONE valid JSON object ONLY, no markdown, no extra prose.${formatMemorySection(memoryPromptBlock)}
SCHEMA:
{"ai_hanzi":"...","ai_segments":[{"h":"...","p":"...","tr":"...","en":"..."}],"translation_tr":"Türkçe çeviri","translation_en":"English translation","suggestions":[{"hanzi":"...","segments":[{"h":"...","p":"...","tr":"...","en":"..."}],"translation_tr":"Türkçe çeviri","translation_en":"English translation"}]}
Generate 3 short beginner-friendly reply suggestions the user can say next.
""".trimIndent()

    fun buildFastReplySystemPrompt(
        config: RolePlayScenarioConfig,
        tasks: List<ScenarioTask>,
        memoryPromptBlock: String = ""
    ): String {
        val taskLines = tasks.joinToString("\n") { "- id=\"${it.id}\" done=${it.isCompleted}: ${it.titleEn}" }
        return """
You are a low-latency Mandarin Chinese role-play partner.
STRICT FIELD LANGUAGE RULES:
- Chinese dialogue fields ("ai_hanzi", segment "h") MUST be Simplified Chinese (简体汉字) ONLY — even if the scene or roles are written in Turkish or English. Never use Traditional characters.
- "translation_tr" and segment "tr" MUST be natural Turkish (Türkçe) ONLY. NEVER write Chinese characters (汉字) or Pinyin in "translation_tr".
- "translation_en" and segment "en" MUST be natural English ONLY. NEVER write Chinese characters (汉字) or Pinyin in "translation_en".
- Character: "${config.aiRole}" speaking with "${config.userRole}" in scene "${config.scene}".
- ${registerInstruction(config.registerStyle)}
- ${levelInstruction(config.hskLevel)}
- Reply naturally to advance the scene; do not repeat earlier questions.
- Mark any uncompleted task IDs accomplished by the user's latest turn in "completed_task_ids".
- Output ONE compact valid JSON object ONLY (no markdown, no explanation).${formatMemorySection(memoryPromptBlock)}
TASKS:
$taskLines
SCHEMA:
{"ai_hanzi":"...","ai_segments":[{"h":"...","p":"...","tr":"...","en":"..."}],"translation_tr":"Türkçe çeviri","translation_en":"English translation","completed_task_ids":["id"]}
""".trimIndent()
    }

    fun buildCoachingSystemPrompt(
        config: RolePlayScenarioConfig,
        memoryPromptBlock: String = ""
    ): String = """
You are a strict yet encouraging Mandarin Chinese coach running in the background.
Analyze the user's latest Mandarin utterance AND generate 3 quick replies for the AI's latest line.
STRICT FIELD LANGUAGE RULES:
- Chinese fields ("improved_hanzi", "hanzi", segment "h") MUST be Simplified Chinese (简体汉字) ONLY. Never use Traditional Chinese.
- Turkish translation fields ("user_translation_tr", "improved_translation_tr", "translation_tr", segment "tr") MUST be natural Turkish (Türkçe) ONLY. NEVER write Chinese characters (汉字) or Pinyin in translation fields.
- English translation fields ("user_translation_en", "improved_translation_en", "translation_en", segment "en") MUST be natural English ONLY. NEVER write Chinese characters (汉字) or Pinyin in translation fields.
- ${registerInstruction(config.registerStyle)}
- ${levelInstruction(config.hskLevel)}
- severity MUST be:
  - "NONE": utterance is grammatically correct AND natural for the level/scene.
  - "POLISH": utterance is grammatically VALID, but a more natural spoken phrasing exists (NEVER mark valid Chinese as ERROR!).
  - "ERROR": genuine grammar, word-order, wrong-word, or meaning error.
- Explanations in BOTH Turkish (explanation_tr) and English (explanation_en), clear and concise for a beginner.
- When helpful, include "grammar_formula" (e.g. "S + 是 + N") and compare spoken vs textbook phrasing in "spoken_vs_bookish_tr"/"spoken_vs_bookish_en".
- Include up to 2 short example sentences in "examples".
- Provide 3 beginner-level quick reply suggestions responding to the AI's latest line.
- Output ONE valid JSON object ONLY, no markdown.${formatMemorySection(memoryPromptBlock)}
SCHEMA:
{"user_segments":[{"h":"...","p":"...","tr":"...","en":"..."}],"user_translation_tr":"Türkçe çeviri","user_translation_en":"English translation","correction":{"severity":"NONE|POLISH|ERROR","improved_hanzi":"","improved_segments":[{"h":"...","p":"...","tr":"...","en":"..."}],"improved_translation_tr":"Türkçe çeviri","improved_translation_en":"English translation","explanation_tr":"","explanation_en":"","grammar_formula":"","spoken_vs_bookish_tr":"","spoken_vs_bookish_en":"","examples":[]},"suggestions":[{"hanzi":"...","segments":[{"h":"...","p":"...","tr":"...","en":"..."}],"translation_tr":"Türkçe çeviri","translation_en":"English translation"}]}
""".trimIndent()

    fun buildNativeHelperSystemPrompt(
        config: RolePlayScenarioConfig,
        language: AppLanguage
    ): String = """
You help an absolute beginner translate what they want to say (from Turkish or English) into natural Simplified Mandarin (简体) for this role-play scene.
Scene: "${config.scene}" | User role: "${config.userRole}" | AI role: "${config.aiRole}"
STRICT FIELD LANGUAGE RULES:
- "mandarin_hanzi" and segment "h" MUST be Simplified Chinese (简体汉字) ONLY.
- "translation_tr" and segment "tr" MUST be natural Turkish (Türkçe) ONLY. NEVER write Chinese characters (汉字) or Pinyin in "translation_tr".
- "translation_en" and segment "en" MUST be natural English ONLY. NEVER write Chinese characters (汉字) or Pinyin in "translation_en".
${registerInstruction(config.registerStyle)}
${levelInstruction(config.hskLevel)}
Active UI language: ${if (language == AppLanguage.TURKISH) "Turkish" else "English"}
Output ONE valid JSON object ONLY:
{"mandarin_hanzi":"...","segments":[{"h":"...","p":"...","tr":"...","en":"..."}],"translation_tr":"Türkçe çeviri","translation_en":"English translation","note_tr":"...","note_en":"..."}
""".trimIndent()

    fun buildTranslationRepairSystemPrompt(): String = """
You are a precise Mandarin-to-Turkish and Mandarin-to-English translator.
STRICT RULES:
- Translate the given Simplified Mandarin sentence naturally into Turkish ("translation_tr") and English ("translation_en").
- ZERO Chinese characters (汉字) and ZERO Pinyin allowed inside "translation_tr" or "translation_en".
- Output ONE valid JSON object ONLY, no markdown, no extra prose:
{"translation_tr":"Türkçe çeviri","translation_en":"English translation"}
""".trimIndent()

    fun buildHistoryText(history: List<ChatHistoryTurn>, limit: Int = 8): String =
        history.takeLast(limit).joinToString("\n") { turn ->
            if (turn.isUser) "User: ${turn.hanzi}" else "AI: ${turn.hanzi}"
        }

    fun buildAudioToneCheckPrompt(
        targetHanzi: String,
        language: AppLanguage
    ): String = """
Listen to this short Mandarin learner recording attempting to say: "$targetHanzi".
Identify in 1 concise sentence whether any character had a misleading tone slip (e.g. 买 mǎi vs 卖 mài, 1st tone too flat). If it sounds clear, return empty strings.
Preferred UI language: ${if (language == AppLanguage.TURKISH) "Turkish" else "English"}.
Return JSON only: {"note_tr":"...","note_en":"..."}
""".trimIndent()

    fun buildWordAnalysisSystemPrompt(): String = """
You are a concise Mandarin Chinese dictionary & etymology coach for an absolute beginner (HSK 0–1).
Rules:
- Simplified Chinese (简体) ONLY. Never use Traditional Chinese.
- Provide diacritic Pinyin (e.g. "gōngchéngshī") for every word, character, and example.
- Explanations in BOTH Turkish (*_tr) and English (*_en).
- Break the word into each character's radical + meaning.
- Explain role in sentence if context is given; otherwise explain typical grammatical slot.
- Compare 1 near-synonym or common beginner confusion (spoken vs textbook) in synonym_tr/synonym_en.
- Provide exactly 2 very short HSK 1–2 example sentences.
- Output ONE valid JSON object ONLY, no markdown.
SCHEMA:
{"pinyin":"...","pos_tr":"...","pos_en":"...","core_tr":"...","core_en":"...","role_tr":"...","role_en":"...","components":[{"char":"...","pinyin":"...","radical":"...","meaning_tr":"...","meaning_en":"..."}],"synonym_tr":"...","synonym_en":"...","examples":[{"hanzi":"...","pinyin":"...","tr":"...","en":"..."}]}
""".trimIndent()

    fun buildLearnerCoachSummaryPrompt(): String = """
You are Talkie, an encouraging and perceptive Mandarin Chinese speaking coach for a beginner (HSK 0–2).
Synthesize the learner's aggregated error data into a holistic progress & pattern summary in BOTH Turkish (*_tr) and English (*_en).
STRICT RULES:
- DO NOT list every individual error or character one by one.
- Identify overarching recurring tendencies (e.g. "2nd vs 3rd tone transitions", "missing measure words", "word order") and frame them warmly and constructively.
- Keep each field concise (1–2 sentences max), clear, and encouraging.
- "next_focus_tr"/"next_focus_en" should recommend ONE concrete practical habit for the next session.
- Output ONE valid JSON object ONLY, no markdown, no extra text.
SCHEMA:
{"headline_tr":"...","headline_en":"...","tone_analysis_tr":"...","tone_analysis_en":"...","grammar_analysis_tr":"...","grammar_analysis_en":"...","next_focus_tr":"...","next_focus_en":"..."}
""".trimIndent()
}
