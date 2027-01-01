package com.chao.mandarin.data.ai

import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.LlmProviderType
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiThinkingAndWordAnalysisTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private class FakeLlmGateway(
        private val responseJson: String
    ) : LlmGateway {
        override suspend fun callFoundry(
            credentials: ApiCredentials,
            systemPrompt: String,
            userPrompt: String,
            maxTokens: Int
        ): Result<String> = Result.success(responseJson)

        override suspend fun callGemini(
            credentials: ApiCredentials,
            systemPrompt: String,
            userPrompt: String,
            maxTokens: Int
        ): Result<String> = Result.success(responseJson)
    }

    @Test
    fun preferredThinkingLevelFor_mapsExpectedGeminiModels() {
        assertEquals("MINIMAL", GeminiLlmClient.preferredThinkingLevelFor("gemini-helium"))
        assertEquals("MINIMAL", GeminiLlmClient.preferredThinkingLevelFor("models/gemini-helium"))
        assertEquals("MINIMAL", GeminiLlmClient.preferredThinkingLevelFor("gemini-3.5-flash-lite"))
        assertEquals("MINIMAL", GeminiLlmClient.preferredThinkingLevelFor("gemini-3.6-flash"))
        assertEquals("LOW", GeminiLlmClient.preferredThinkingLevelFor("gemini-3.8-flash"))
        assertEquals("LOW", GeminiLlmClient.preferredThinkingLevelFor("gemini-4-hydrogen"))
        assertNull(GeminiLlmClient.preferredThinkingLevelFor("gemini-2.5-flash-lite"))
        assertNull(GeminiLlmClient.preferredThinkingLevelFor("gemini-2.5-flash"))
    }

    @Test
    fun generateWordAnalysis_decodesJsonAndNormalizesPinyin() = runTest {
        val raw = """
            {
              "pinyin": "gong1cheng2shi1",
              "pos_tr": "İsim",
              "pos_en": "Noun",
              "core_tr": "mühendis",
              "core_en": "engineer",
              "role_tr": "Meslek bildirir.",
              "role_en": "States a profession.",
              "components": [
                {"char": "工", "pinyin": "gong1", "radical": "工", "meaning_tr": "iş", "meaning_en": "work"},
                {"char": "程", "pinyin": "cheng2", "radical": "禾", "meaning_tr": "süreç", "meaning_en": "rule / process"},
                {"char": "师", "pinyin": "shi1", "radical": "巾", "meaning_tr": "usta", "meaning_en": "master"}
              ],
              "synonym_tr": "技术员 teknisyen demektir.",
              "synonym_en": "技术员 means technician.",
              "examples": [
                {"hanzi": "我是工程师。", "pinyin": "wo3 shi4 gong1 cheng2 shi1", "tr": "Ben mühendisim.", "en": "I am an engineer."},
                {"hanzi": "他是工程师吗？", "pinyin": "ta1 shi4 gong1 cheng2 shi1 ma5", "tr": "O mühendis mi?", "en": "Is he an engineer?"},
                {"hanzi": "多余的例子", "pinyin": "duo1 yu2", "tr": "Fazla", "en": "Extra"}
              ]
            }
        """.trimIndent()

        val router = SmartFreeLlmRouter(FakeLlmGateway(raw), json)
        val creds = ApiCredentials(
            azureFoundryEndpoint = "https://example.services.ai.azure.com",
            azureFoundryKey = "test-key",
            azureFoundryDeployment = "gpt-4.1-mini"
        )

        val result = router.generateWordAnalysis(
            providerMode = LlmProviderType.AUTO_HYBRID,
            credentials = creds,
            simplified = "工程师",
            pinyinHint = "gong1cheng2shi1",
            sentenceContext = "我是工程师。",
            localGloss = "engineer"
        )

        assertTrue(result.isSuccess)
        val analysis = result.getOrThrow()
        assertEquals("工程师", analysis.simplified)
        assertEquals("gōngchéngshī", analysis.pinyin)
        assertEquals("İsim", analysis.partOfSpeechTr)
        assertEquals("Noun", analysis.partOfSpeechEn)
        assertEquals(3, analysis.components.size)
        assertEquals("gōng", analysis.components[0].pinyin)
        assertEquals("chéng", analysis.components[1].pinyin)
        assertEquals("shī", analysis.components[2].pinyin)
        assertEquals(2, analysis.examples.size)
        assertEquals("wǒ shì gōng chéng shī", analysis.examples[0].pinyin)
        assertEquals("tā shì gōng chéng shī ma", analysis.examples[1].pinyin)
        assertEquals(false, analysis.cachedFromDb)
    }

    @Test
    fun optionB_defaultsToGeminiFreeFlashLiteAndParsesRetryAfter() {
        val prefs = com.chao.mandarin.domain.model.AppPreferences()
        val creds = ApiCredentials()

        assertEquals(LlmProviderType.GEMINI_FREE, prefs.llmProvider)
        assertEquals("gemini-3.5-flash-lite", creds.geminiModel)
        assertEquals("MINIMAL", GeminiLlmClient.preferredThinkingLevelFor(creds.geminiModel))

        assertEquals(2_000L, GeminiLlmClient.parseRetryAfterMs(null))
        assertEquals(2_000L, GeminiLlmClient.parseRetryAfterMs("invalid"))
        assertEquals(1_500L, GeminiLlmClient.parseRetryAfterMs("1"))
        assertEquals(4_000L, GeminiLlmClient.parseRetryAfterMs("4"))
        assertEquals(6_000L, GeminiLlmClient.parseRetryAfterMs("30"))
    }
}
