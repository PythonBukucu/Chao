package com.chao.mandarin.data.ai

import com.chao.mandarin.core.chinese.ChineseSegmentNormalizer
import com.chao.mandarin.core.chinese.TranslationSanitizer
import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.CorrectionSeverity
import com.chao.mandarin.domain.model.GrammarCorrection
import com.chao.mandarin.domain.model.LlmProviderType
import com.chao.mandarin.domain.model.ReplySuggestion
import com.chao.mandarin.domain.model.RolePlayScenarioConfig
import com.chao.mandarin.domain.model.ScenarioTask
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Abstraction over remote LLM calls so [SmartFreeLlmRouter] can be unit tested deterministically.
 */
interface LlmGateway {
    suspend fun callFoundry(
        credentials: ApiCredentials,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): Result<String>

    suspend fun callGemini(
        credentials: ApiCredentials,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): Result<String>
}

@Singleton
class DefaultLlmGateway @Inject constructor(
    private val foundryClient: AzureFoundryLlmClient,
    private val geminiClient: GeminiLlmClient
) : LlmGateway {
    override suspend fun callFoundry(
        credentials: ApiCredentials,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): Result<String> = foundryClient.completeJson(
        endpoint = credentials.azureFoundryEndpoint,
        apiKey = credentials.azureFoundryKey,
        deployment = credentials.azureFoundryDeployment,
        systemPrompt = systemPrompt,
        userPrompt = userPrompt,
        maxTokens = maxTokens
    )

    override suspend fun callGemini(
        credentials: ApiCredentials,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): Result<String> = geminiClient.completeJson(
        apiKey = credentials.geminiApiKey,
        model = credentials.geminiModel,
        systemPrompt = systemPrompt,
        userPrompt = userPrompt,
        maxOutputTokens = maxTokens
    )
}

/**
 * Option B primary $0 LLM router (Google AI Studio Free Tier `gemini-3.5-flash-lite` default)
 * with optional Azure AI Foundry fallback and JSON segment normalization.
 */
@Singleton
class SmartFreeLlmRouter @Inject constructor(
    private val gateway: LlmGateway,
    private val json: Json
) {
    suspend fun routeJson(
        providerMode: LlmProviderType,
        credentials: ApiCredentials,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int = 700
    ): Result<Pair<String, LlmSourceProvider>> {
        val candidates: List<LlmSourceProvider> = when (providerMode) {
            LlmProviderType.AUTO_HYBRID -> buildList {
                if (credentials.hasAzureFoundry) add(LlmSourceProvider.AZURE_FOUNDRY)
                if (credentials.hasGemini) add(LlmSourceProvider.GEMINI_FREE)
            }
            LlmProviderType.AZURE_FOUNDRY -> buildList {
                if (credentials.hasAzureFoundry) add(LlmSourceProvider.AZURE_FOUNDRY)
                if (credentials.hasGemini) add(LlmSourceProvider.GEMINI_FREE)
            }
            LlmProviderType.GEMINI_FREE -> buildList {
                if (credentials.hasGemini) add(LlmSourceProvider.GEMINI_FREE)
                if (credentials.hasAzureFoundry) add(LlmSourceProvider.AZURE_FOUNDRY)
            }
        }

        if (candidates.isEmpty()) {
            return Result.failure(IllegalStateException("No LLM API key configured"))
        }

        var lastError: Throwable? = null
        for ((index, provider) in candidates.withIndex()) {
            val attempt = when (provider) {
                LlmSourceProvider.AZURE_FOUNDRY -> gateway.callFoundry(credentials, systemPrompt, userPrompt, maxTokens)
                LlmSourceProvider.GEMINI_FREE -> gateway.callGemini(credentials, systemPrompt, userPrompt, maxTokens)
            }
            if (attempt.isSuccess) {
                val cleaned = LlmJsonCleaner.extractJsonObject(attempt.getOrThrow())
                return Result.success(cleaned to provider)
            }
            val err = attempt.exceptionOrNull()
            lastError = err
            // When user explicitly pinned a provider, still fail over on HTTP 429/5xx or network error
            val isExplicitMode = providerMode != LlmProviderType.AUTO_HYBRID
            if (isExplicitMode && index == 0 && !shouldFailoverOnExplicitMode(err)) {
                break
            }
        }
        return Result.failure(lastError ?: IllegalStateException("LLM request failed"))
    }

    suspend fun translateMandarinSentence(
        providerMode: LlmProviderType,
        credentials: ApiCredentials,
        hanzi: String
    ): Result<Pair<String, String>> {
        val cleanHanzi = hanzi.trim()
        if (cleanHanzi.isEmpty()) return Result.success("" to "")
        val system = LlmPrompts.buildTranslationRepairSystemPrompt()
        val user = "Mandarin sentence to translate:\n$cleanHanzi"
        return routeJson(providerMode, credentials, system, user, maxTokens = 180).mapCatching { (raw, _) ->
            val dto = json.decodeFromString(SentenceTranslationRepairDto.serializer(), raw)
            val cleanTr = TranslationSanitizer.sanitizeSentenceTranslation(dto.translationTr, cleanHanzi)
            val cleanEn = TranslationSanitizer.sanitizeSentenceTranslation(dto.translationEn, cleanHanzi)
            cleanTr to cleanEn
        }
    }

    private suspend fun ensureCleanTranslations(
        providerMode: LlmProviderType,
        credentials: ApiCredentials,
        hanzi: String,
        rawTr: String,
        rawEn: String
    ): Pair<String, String> {
        val cleanTr = TranslationSanitizer.sanitizeSentenceTranslation(rawTr, hanzi)
        val cleanEn = TranslationSanitizer.sanitizeSentenceTranslation(rawEn, hanzi)
        if (hanzi.isBlank() || (cleanTr.isNotBlank() && cleanEn.isNotBlank())) {
            return cleanTr to cleanEn
        }
        if (cleanTr.isNotBlank()) {
            return cleanTr to cleanEn
        }
        val repaired = translateMandarinSentence(providerMode, credentials, hanzi).getOrNull()
        val finalTr = cleanTr.ifBlank { repaired?.first.orEmpty() }
        val finalEn = cleanEn.ifBlank { repaired?.second.orEmpty() }
        return finalTr to finalEn
    }

    suspend fun generateOpeningTurn(
        providerMode: LlmProviderType,
        credentials: ApiCredentials,
        config: RolePlayScenarioConfig,
        memoryPromptBlock: String = ""
    ): Result<RolePlayOpeningResponse> {
        val system = LlmPrompts.buildOpeningSystemPrompt(config, memoryPromptBlock)
        val user = "Start the conversation with your first short line in character and 3 beginner reply suggestions."
        return routeJson(providerMode, credentials, system, user, maxTokens = 850).mapCatching { (raw, provider) ->
            val dto = json.decodeFromString(OpeningTurnDto.serializer(), raw)
            require(dto.aiHanzi.isNotBlank()) { "LLM returned empty opening message" }
            val cleanHanzi = dto.aiHanzi.trim()
            val (cleanTr, cleanEn) = ensureCleanTranslations(
                providerMode = providerMode,
                credentials = credentials,
                hanzi = cleanHanzi,
                rawTr = dto.translationTr,
                rawEn = dto.translationEn
            )
            RolePlayOpeningResponse(
                aiHanzi = cleanHanzi,
                aiSegments = ChineseSegmentNormalizer.normalizeSegments(
                    cleanHanzi,
                    dto.aiSegments.map { it.toInput() }
                ),
                translationTr = cleanTr,
                translationEn = cleanEn,
                suggestions = normalizeSuggestions(dto.suggestions),
                provider = provider
            )
        }
    }

    suspend fun generateRolePlayReply(
        providerMode: LlmProviderType,
        credentials: ApiCredentials,
        config: RolePlayScenarioConfig,
        tasks: List<ScenarioTask>,
        history: List<ChatHistoryTurn>,
        userLatestHanzi: String,
        memoryPromptBlock: String = ""
    ): Result<RolePlayReplyResponse> {
        val system = LlmPrompts.buildFastReplySystemPrompt(config, tasks, memoryPromptBlock)
        val historyBlock = LlmPrompts.buildHistoryText(history)
        val user = "CONVERSATION SO FAR:\n$historyBlock\nLatest User line: $userLatestHanzi\nRespond concisely as ${config.aiRole}."
        return routeJson(providerMode, credentials, system, user, maxTokens = 450).mapCatching { (raw, provider) ->
            val dto = json.decodeFromString(FastReplyDto.serializer(), raw)
            require(dto.aiHanzi.isNotBlank()) { "LLM returned empty reply" }
            val cleanHanzi = dto.aiHanzi.trim()
            val (cleanTr, cleanEn) = ensureCleanTranslations(
                providerMode = providerMode,
                credentials = credentials,
                hanzi = cleanHanzi,
                rawTr = dto.translationTr,
                rawEn = dto.translationEn
            )
            RolePlayReplyResponse(
                aiHanzi = cleanHanzi,
                aiSegments = ChineseSegmentNormalizer.normalizeSegments(
                    cleanHanzi,
                    dto.aiSegments.map { it.toInput() }
                ),
                translationTr = cleanTr,
                translationEn = cleanEn,
                completedTaskIds = dto.completedTaskIds.filter { id -> tasks.any { it.id == id } },
                provider = provider
            )
        }
    }

    suspend fun generateTurnCoaching(
        providerMode: LlmProviderType,
        credentials: ApiCredentials,
        config: RolePlayScenarioConfig,
        previousAiLine: String,
        userUtterance: String,
        latestAiLine: String,
        memoryPromptBlock: String = ""
    ): Result<TurnCoachingResponse> {
        val system = LlmPrompts.buildCoachingSystemPrompt(config, memoryPromptBlock)
        val user = """
Previous AI line: $previousAiLine
User's utterance to evaluate: $userUtterance
AI's newest line (generate 3 quick replies to this): $latestAiLine
""".trimIndent()
        return routeJson(providerMode, credentials, system, user, maxTokens = 1000).mapCatching { (raw, provider) ->
            val dto = json.decodeFromString(TurnCoachingDto.serializer(), raw)
            val severity = runCatching {
                CorrectionSeverity.valueOf(dto.correction.severity.trim().uppercase())
            }.getOrDefault(CorrectionSeverity.NONE)

            val improvedText = dto.correction.improvedHanzi.trim()
            val (cleanUserTr, cleanUserEn) = ensureCleanTranslations(
                providerMode = providerMode,
                credentials = credentials,
                hanzi = userUtterance.trim(),
                rawTr = dto.userTranslationTr,
                rawEn = dto.userTranslationEn
            )
            val (cleanImprovedTr, cleanImprovedEn) = if (improvedText.isNotEmpty()) {
                ensureCleanTranslations(
                    providerMode = providerMode,
                    credentials = credentials,
                    hanzi = improvedText,
                    rawTr = dto.correction.improvedTranslationTr,
                    rawEn = dto.correction.improvedTranslationEn
                )
            } else {
                "" to ""
            }
            val correction = GrammarCorrection(
                severity = if (severity != CorrectionSeverity.NONE && improvedText.isBlank()) {
                    CorrectionSeverity.NONE
                } else {
                    severity
                },
                improvedHanzi = improvedText,
                improvedSegments = if (improvedText.isNotEmpty()) {
                    ChineseSegmentNormalizer.normalizeSegments(
                        improvedText,
                        dto.correction.improvedSegments.map { it.toInput() }
                    )
                } else {
                    emptyList()
                },
                improvedTranslationTr = cleanImprovedTr,
                improvedTranslationEn = cleanImprovedEn,
                explanationTr = dto.correction.explanationTr.trim(),
                explanationEn = dto.correction.explanationEn.trim(),
                grammarFormula = dto.correction.grammarFormula.trim(),
                spokenVsBookishTr = dto.correction.spokenVsBookishTr.trim(),
                spokenVsBookishEn = dto.correction.spokenVsBookishEn.trim(),
                examples = dto.correction.examples.filter { it.isNotBlank() }.take(2)
            )

            TurnCoachingResponse(
                userSegments = ChineseSegmentNormalizer.normalizeSegments(
                    userUtterance,
                    dto.userSegments.map { it.toInput() }
                ),
                userTranslationTr = cleanUserTr,
                userTranslationEn = cleanUserEn,
                correction = correction,
                suggestions = normalizeSuggestions(dto.suggestions),
                provider = provider
            )
        }
    }

    suspend fun generateNativeHelperPrompt(
        providerMode: LlmProviderType,
        credentials: ApiCredentials,
        config: RolePlayScenarioConfig,
        language: AppLanguage,
        nativeText: String,
        latestAiLine: String
    ): Result<NativeHelperResponse> {
        val system = LlmPrompts.buildNativeHelperSystemPrompt(config, language)
        val user = "AI just asked: \"$latestAiLine\"\nUser wants to say: \"$nativeText\""
        return routeJson(providerMode, credentials, system, user, maxTokens = 550).mapCatching { (raw, provider) ->
            val dto = json.decodeFromString(NativeHelperDto.serializer(), raw)
            require(dto.mandarinHanzi.isNotBlank()) { "LLM returned empty translation" }
            val cleanHanzi = dto.mandarinHanzi.trim()
            val (cleanTr, cleanEn) = ensureCleanTranslations(
                providerMode = providerMode,
                credentials = credentials,
                hanzi = cleanHanzi,
                rawTr = dto.translationTr,
                rawEn = dto.translationEn
            )
            NativeHelperResponse(
                mandarinHanzi = cleanHanzi,
                segments = ChineseSegmentNormalizer.normalizeSegments(
                    cleanHanzi,
                    dto.segments.map { it.toInput() }
                ),
                translationTr = cleanTr,
                translationEn = cleanEn,
                noteTr = dto.noteTr.trim(),
                noteEn = dto.noteEn.trim(),
                provider = provider
            )
        }
    }

    suspend fun generateWordAnalysis(
        providerMode: LlmProviderType,
        credentials: ApiCredentials,
        simplified: String,
        pinyinHint: String,
        sentenceContext: String,
        localGloss: String
    ): Result<com.chao.mandarin.domain.model.WordAiAnalysis> {
        val system = LlmPrompts.buildWordAnalysisSystemPrompt()
        val user = buildString {
            append("Word (Simplified): $simplified\n")
            if (pinyinHint.isNotBlank()) append("Pinyin hint: $pinyinHint\n")
            if (localGloss.isNotBlank()) append("Dictionary gloss: $localGloss\n")
            if (sentenceContext.isNotBlank()) append("Sentence context: $sentenceContext\n")
        }.trim()

        return routeJson(providerMode, credentials, system, user, maxTokens = 750).mapCatching { (raw, _) ->
            val dto = json.decodeFromString(WordAnalysisDto.serializer(), raw)
            val normPinyin = ChineseSegmentNormalizer.normalizePinyinString(dto.pinyin.ifBlank { pinyinHint })
            com.chao.mandarin.domain.model.WordAiAnalysis(
                simplified = simplified.trim(),
                pinyin = normPinyin,
                partOfSpeechTr = dto.partOfSpeechTr.trim(),
                partOfSpeechEn = dto.partOfSpeechEn.trim(),
                coreMeaningTr = dto.coreMeaningTr.trim(),
                coreMeaningEn = dto.coreMeaningEn.trim(),
                roleInSentenceTr = dto.roleInSentenceTr.trim(),
                roleInSentenceEn = dto.roleInSentenceEn.trim(),
                components = dto.components.map { c ->
                    com.chao.mandarin.domain.model.CharacterComponent(
                        char = c.char.trim(),
                        pinyin = ChineseSegmentNormalizer.normalizePinyinString(c.pinyin),
                        radical = c.radical.trim(),
                        meaningTr = c.meaningTr.trim(),
                        meaningEn = c.meaningEn.trim()
                    )
                },
                synonymNoteTr = dto.synonymNoteTr.trim(),
                synonymNoteEn = dto.synonymNoteEn.trim(),
                examples = dto.examples.take(2).map { ex ->
                    com.chao.mandarin.domain.model.WordExample(
                        hanzi = ex.hanzi.trim(),
                        pinyin = ChineseSegmentNormalizer.normalizePinyinString(ex.pinyin),
                        translationTr = TranslationSanitizer.sanitizeSentenceTranslation(ex.translationTr, ex.hanzi),
                        translationEn = TranslationSanitizer.sanitizeSentenceTranslation(ex.translationEn, ex.hanzi)
                    )
                },
                cachedFromDb = false
            )
        }
    }

    suspend fun generateLearnerCoachSummary(
        providerMode: LlmProviderType,
        credentials: ApiCredentials,
        aggregatedReport: String
    ): Result<LearnerCoachSummary> {
        val system = LlmPrompts.buildLearnerCoachSummaryPrompt()
        val user = "Aggregated learner error patterns (synthesize tendencies, DO NOT list raw errors one-by-one):\n$aggregatedReport"
        return routeJson(providerMode, credentials, system, user, maxTokens = 650).mapCatching { (raw, _) ->
            val dto = json.decodeFromString(LearnerCoachSummaryDto.serializer(), raw)
            LearnerCoachSummary(
                headlineTr = dto.headlineTr.trim(),
                headlineEn = dto.headlineEn.trim(),
                toneAnalysisTr = dto.toneAnalysisTr.trim(),
                toneAnalysisEn = dto.toneAnalysisEn.trim(),
                grammarAnalysisTr = dto.grammarAnalysisTr.trim(),
                grammarAnalysisEn = dto.grammarAnalysisEn.trim(),
                nextFocusTr = dto.nextFocusTr.trim(),
                nextFocusEn = dto.nextFocusEn.trim(),
                isAiGenerated = true,
                generatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    private fun normalizeSuggestions(dtos: List<SuggestionDto>): List<ReplySuggestion> =
        dtos.filter { it.hanzi.isNotBlank() }
            .take(3)
            .mapIndexed { idx, dto ->
                val cleanHanzi = dto.hanzi.trim()
                ReplySuggestion(
                    id = "sug_${idx}_${cleanHanzi.hashCode()}",
                    hanzi = cleanHanzi,
                    segments = ChineseSegmentNormalizer.normalizeSegments(
                        cleanHanzi,
                        dto.segments.map { it.toInput() }
                    ),
                    translationTr = TranslationSanitizer.sanitizeSentenceTranslation(dto.translationTr, cleanHanzi),
                    translationEn = TranslationSanitizer.sanitizeSentenceTranslation(dto.translationEn, cleanHanzi)
                )
            }

    private fun shouldFailoverOnExplicitMode(error: Throwable?): Boolean {
        val msg = error?.message.orEmpty()
        return msg.contains("HTTP 429") ||
            msg.contains("HTTP 500") ||
            msg.contains("HTTP 502") ||
            msg.contains("HTTP 503") ||
            msg.contains("HTTP 504") ||
            msg.contains("timeout", ignoreCase = true) ||
            msg.contains("Unable to resolve host", ignoreCase = true)
    }
}
