package com.chao.mandarin.data.ai

import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.LlmProviderType
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartFreeLlmRouterTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val bothCreds = ApiCredentials(
        azureFoundryEndpoint = "https://example.services.ai.azure.com",
        azureFoundryKey = "foundry-key",
        azureFoundryDeployment = "DeepSeek-V4.1-Flash",
        geminiApiKey = "AIza-test",
        geminiModel = "gemini-3.5-flash-lite"
    )

    private class FakeLlmGateway(
        var foundryResult: Result<String> = Result.success("""{"ok":true}"""),
        var geminiResult: Result<String> = Result.success("""{"ok":true}""")
    ) : LlmGateway {
        val calls = mutableListOf<String>()

        override suspend fun callFoundry(
            credentials: ApiCredentials,
            systemPrompt: String,
            userPrompt: String,
            maxTokens: Int
        ): Result<String> {
            calls.add("foundry")
            return foundryResult
        }

        override suspend fun callGemini(
            credentials: ApiCredentials,
            systemPrompt: String,
            userPrompt: String,
            maxTokens: Int
        ): Result<String> {
            calls.add("gemini")
            return geminiResult
        }
    }

    @Test
    fun autoHybrid_usesFoundryFirstAndSkipsGeminiOnSuccess() = runTest {
        val gateway = FakeLlmGateway(
            foundryResult = Result.success("""{"ai_hanzi":"你好"}""")
        )
        val router = SmartFreeLlmRouter(gateway, json)

        val res = router.routeJson(LlmProviderType.AUTO_HYBRID, bothCreds, "sys", "usr")
        assertTrue(res.isSuccess)
        assertEquals(LlmSourceProvider.AZURE_FOUNDRY, res.getOrThrow().second)
        assertEquals(listOf("foundry"), gateway.calls)
    }

    @Test
    fun autoHybrid_fallsBackToGeminiWhenFoundryFails() = runTest {
        val gateway = FakeLlmGateway(
            foundryResult = Result.failure(RuntimeException("Azure Foundry HTTP 429")),
            geminiResult = Result.success("""```json
{"ai_hanzi":"你好"}
```""")
        )
        val router = SmartFreeLlmRouter(gateway, json)

        val res = router.routeJson(LlmProviderType.AUTO_HYBRID, bothCreds, "sys", "usr")
        assertTrue(res.isSuccess)
        assertEquals(LlmSourceProvider.GEMINI_FREE, res.getOrThrow().second)
        assertEquals("""{"ai_hanzi":"你好"}""", res.getOrThrow().first)
        assertEquals(listOf("foundry", "gemini"), gateway.calls)
    }

    @Test
    fun geminiMode_callsGeminiFirstAndFallsBackToFoundryOn5xx() = runTest {
        val gateway = FakeLlmGateway(
            geminiResult = Result.failure(RuntimeException("Gemini HTTP 503")),
            foundryResult = Result.success("""{"ai_hanzi":"谢谢"}""")
        )
        val router = SmartFreeLlmRouter(gateway, json)

        val res = router.routeJson(LlmProviderType.GEMINI_FREE, bothCreds, "sys", "usr")
        assertTrue(res.isSuccess)
        assertEquals(LlmSourceProvider.AZURE_FOUNDRY, res.getOrThrow().second)
        assertEquals(listOf("gemini", "foundry"), gateway.calls)
    }

    @Test
    fun noKeysConfigured_returnsClearFailure() = runTest {
        val gateway = FakeLlmGateway()
        val router = SmartFreeLlmRouter(gateway, json)

        val res = router.routeJson(LlmProviderType.AUTO_HYBRID, ApiCredentials(), "sys", "usr")
        assertTrue(res.isFailure)
        assertTrue(gateway.calls.isEmpty())
    }

    @Test
    fun generateRolePlayReply_repairsChineseLeakedIntoTranslationTr() = runTest {
        val responses = ArrayDeque(
            listOf(
                """{"ai_hanzi":"请问您想喝什么？","ai_segments":[],"translation_tr":"请问您想喝什么？","translation_en":"What would you like to drink?","completed_task_ids":[]}""",
                """{"translation_tr":"Affedersiniz, ne içmek istersiniz?","translation_en":"Excuse me, what would you like to drink?"}"""
            )
        )
        val gateway = object : LlmGateway {
            var geminiCalls = 0
            override suspend fun callFoundry(
                credentials: ApiCredentials,
                systemPrompt: String,
                userPrompt: String,
                maxTokens: Int
            ): Result<String> = Result.failure(RuntimeException("unused"))

            override suspend fun callGemini(
                credentials: ApiCredentials,
                systemPrompt: String,
                userPrompt: String,
                maxTokens: Int
            ): Result<String> {
                geminiCalls++
                return Result.success(responses.removeFirst())
            }
        }
        val router = SmartFreeLlmRouter(gateway, json)
        val config = com.chao.mandarin.domain.model.RolePlayScenarioConfig(
            scene = "Kahve",
            userRole = "Müşteri",
            aiRole = "Barista"
        )
        val res = router.generateRolePlayReply(
            providerMode = LlmProviderType.GEMINI_FREE,
            credentials = bothCreds.copy(azureFoundryKey = ""),
            config = config,
            tasks = emptyList(),
            history = emptyList(),
            userLatestHanzi = "你好"
        )
        assertTrue(res.isSuccess)
        val reply = res.getOrThrow()
        assertEquals(2, gateway.geminiCalls)
        assertEquals("Affedersiniz, ne içmek istersiniz?", reply.translationTr)
        assertEquals("What would you like to drink?", reply.translationEn)
    }

    @Test
    fun generateTurnCoaching_sanitizesCjkFromSuggestionsAndRepairsUserTranslation() = runTest {
        val responses = ArrayDeque(
            listOf(
                """
                {
                  "user_segments":[],
                  "user_translation_tr":"我想喝茶。",
                  "user_translation_en":"I want to drink tea.",
                  "correction":{"severity":"NONE"},
                  "suggestions":[
                    {"hanzi":"谢谢！","segments":[],"translation_tr":"谢谢！","translation_en":"Thanks!"}
                  ]
                }
                """.trimIndent(),
                """{"translation_tr":"Çay içmek istiyorum.","translation_en":"I want to drink tea."}"""
            )
        )
        val gateway = object : LlmGateway {
            override suspend fun callFoundry(
                credentials: ApiCredentials,
                systemPrompt: String,
                userPrompt: String,
                maxTokens: Int
            ): Result<String> = Result.failure(RuntimeException("unused"))

            override suspend fun callGemini(
                credentials: ApiCredentials,
                systemPrompt: String,
                userPrompt: String,
                maxTokens: Int
            ): Result<String> = Result.success(responses.removeFirst())
        }
        val router = SmartFreeLlmRouter(gateway, json)
        val config = com.chao.mandarin.domain.model.RolePlayScenarioConfig(
            scene = "Kafe",
            userRole = "Müşteri",
            aiRole = "Barista"
        )
        val res = router.generateTurnCoaching(
            providerMode = LlmProviderType.GEMINI_FREE,
            credentials = bothCreds.copy(azureFoundryKey = ""),
            config = config,
            previousAiLine = "想喝什么？",
            userUtterance = "我想喝茶。",
            latestAiLine = "好的！"
        )
        assertTrue(res.isSuccess)
        val coaching = res.getOrThrow()
        assertEquals("Çay içmek istiyorum.", coaching.userTranslationTr)
        assertEquals("", coaching.suggestions.first().translationTr)
        assertEquals("Thanks!", coaching.suggestions.first().translationEn)
    }
}
