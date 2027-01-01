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
}
