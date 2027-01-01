package com.chao.mandarin.data.ai

import com.chao.mandarin.core.chinese.ChineseSegmentNormalizer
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
            RolePlayOpeningResponse(
                aiHanzi = dto.aiHanzi.trim(),
                aiSegments = ChineseSegmentNormalizer.normalizeSegments(
                    dto.aiHanzi,
                    dto.aiSegments.map { it.toInput() }
                ),
                translationTr = dto.translationTr.trim(),
                translationEn = dto.translationEn.trim(),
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
            RolePlayReplyResponse(
                aiHanzi = dto.aiHanzi.trim(),
                aiSegments = ChineseSegmentNormalizer.normalizeSegments(
                    dto.aiHanzi,
                    dto.aiSegments.map { it.toInput() }
                ),
                translationTr = dto.translationTr.trim(),
                translationEn = dto.translationEn.trim(),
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
                improvedTranslationTr = dto.correction.improvedTranslationTr.trim(),
                improvedTranslationEn = dto.correction.improvedTranslationEn.trim(),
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
                userTranslationTr = dto.userTranslationTr.trim(),
                userTranslationEn = dto.userTranslationEn.trim(),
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
            NativeHelperResponse(
                mandarinHanzi = dto.mandarinHanzi.trim(),
                segments = ChineseSegmentNormalizer.normalizeSegments(
                    dto.mandarinHanzi,
                    dto.segments.map { it.toInput() }
                ),
                translationTr = dto.translationTr.trim(),
                translationEn = dto.translationEn.trim(),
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
                        translationTr = ex.translationTr.trim(),
                        translationEn = ex.translationEn.trim()
                    )
                },
                cachedFromDb = false
            )
        }
    }

    private fun normalizeSuggestions(dtos: List<SuggestionDto>): List<ReplySuggestion> =
        dtos.filter { it.hanzi.isNotBlank() }
            .take(3)
            .mapIndexed { idx, dto ->
                ReplySuggestion(
                    id = "sug_${idx}_${dto.hanzi.hashCode()}",
                    hanzi = dto.hanzi.trim(),
                    segments = ChineseSegmentNormalizer.normalizeSegments(
                        dto.hanzi,
                        dto.segments.map { it.toInput() }
                    ),
                    translationTr = dto.translationTr.trim(),
                    translationEn = dto.translationEn.trim()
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
