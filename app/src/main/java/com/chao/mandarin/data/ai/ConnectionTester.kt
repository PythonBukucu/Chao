package com.chao.mandarin.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

data class ConnectionTestResult(
    val success: Boolean,
    val latencyMs: Long,
    val detail: String
)

/**
 * Tests live connectivity for Azure Speech, Azure AI Foundry (DeepSeek-V4.1-Flash),
 * and Google AI Studio (Gemini Free Tier) directly from Settings.
 */
@Singleton
class ConnectionTester @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val emptyMediaType = "application/x-www-form-urlencoded".toMediaType()

    suspend fun testAzureSpeech(key: String, region: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val url = buildAzureSpeechTokenUrl(region)
                ?: return@withContext ConnectionTestResult(false, 0L, "Invalid region")
            if (key.isBlank()) {
                return@withContext ConnectionTestResult(false, 0L, "Missing API key")
            }

            val request = Request.Builder()
                .url(url)
                .post("".toRequestBody(emptyMediaType))
                .header("Ocp-Apim-Subscription-Key", key.trim())
                .build()

            executeTimed(request) { code, _ ->
                if (code == 200) true to region.trim().lowercase()
                else false to "HTTP $code"
            }
        }

    suspend fun testAzureFoundry(
        endpoint: String,
        key: String,
        deployment: String
    ): ConnectionTestResult = withContext(Dispatchers.IO) {
        val url = normalizeFoundryChatUrl(endpoint)
            ?: return@withContext ConnectionTestResult(false, 0L, "Invalid endpoint URL")
        if (key.isBlank()) {
            return@withContext ConnectionTestResult(false, 0L, "Missing API key")
        }
        val cleanDeployment = deployment.trim().ifBlank {
            return@withContext ConnectionTestResult(false, 0L, "Missing deployment name")
        }

        val payload: JsonObject = buildJsonObject {
            put("model", cleanDeployment)
            put("max_tokens", 5)
            put("temperature", 0)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", "你好")
                })
            })
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("api-key", key.trim())
            .header("Authorization", "Bearer ${key.trim()}")
            .build()

        executeTimed(request) { code, body ->
            if (code in 200..299) {
                true to cleanDeployment
            } else {
                false to "HTTP $code: ${extractShortError(body)}"
            }
        }
    }

    suspend fun testGemini(apiKey: String, model: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val url = buildGeminiModelCheckUrl(apiKey, model)
                ?: return@withContext ConnectionTestResult(false, 0L, "Missing API key or model")

            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            executeTimed(request) { code, body ->
                if (code == 200) true to model.trim()
                else false to "HTTP $code: ${extractShortError(body)}"
            }
        }

    private fun executeTimed(
        request: Request,
        evaluate: (code: Int, body: String) -> Pair<Boolean, String>
    ): ConnectionTestResult {
        val start = System.nanoTime()
        return try {
            client.newCall(request).execute().use { response ->
                val elapsedMs = (System.nanoTime() - start) / 1_000_000L
                val body = response.body?.string().orEmpty()
                val (ok, detail) = evaluate(response.code, body)
                ConnectionTestResult(ok, elapsedMs, detail)
            }
        } catch (e: Exception) {
            val elapsedMs = (System.nanoTime() - start) / 1_000_000L
            ConnectionTestResult(false, elapsedMs, e.message ?: "Network error")
        }
    }

    private fun extractShortError(body: String): String {
        val parsed = runCatching {
            val obj = json.parseToJsonElement(body) as? JsonObject
            val errObj = obj?.get("error") as? JsonObject
            (errObj?.get("message") as? JsonPrimitive)?.content
                ?: (obj?.get("message") as? JsonPrimitive)?.content
        }.getOrNull()
        return (parsed ?: body).replace('\n', ' ').trim().take(80)
    }

    companion object {
        val RECOMMENDED_AZURE_REGIONS = listOf(
            "swedencentral",
            "westeurope",
            "germanywestcentral",
            "italynorth",
            "francecentral"
        )

        val RECOMMENDED_FOUNDRY_MODELS = listOf(
            "gpt-4.1-mini",
            "o4-mini"
        )

        val RECOMMENDED_GEMINI_MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-helium",
            "gemini-3.8-flash"
        )

        fun buildAzureSpeechTokenUrl(region: String): String? {
            val clean = region.trim().lowercase()
            if (clean.isEmpty() || !clean.matches(Regex("^[a-z0-9-]+$"))) return null
            return "https://$clean.api.cognitive.microsoft.com/sts/v1.0/issueToken"
        }

        /**
         * Accepts either a full chat/completions URL or a base Foundry/OpenAI endpoint
         * and normalizes it to a valid HTTPS /chat/completions URL.
         */
        fun normalizeFoundryChatUrl(endpoint: String): String? {
            val clean = endpoint.trim().trimEnd('/')
            if (clean.isEmpty()) return null
            if (!clean.startsWith("https://") && !clean.startsWith("http://")) return null

            return when {
                clean.contains("/chat/completions") -> clean
                clean.endsWith("/models") -> "$clean/chat/completions"
                clean.endsWith("/v1") -> "$clean/chat/completions"
                else -> "$clean/openai/v1/chat/completions"
            }
        }

        fun buildGeminiModelCheckUrl(apiKey: String, model: String): String? {
            val cleanKey = apiKey.trim()
            val cleanModel = model.trim().removePrefix("models/")
            if (cleanKey.isEmpty() || cleanModel.isEmpty()) return null
            return "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel?key=$cleanKey"
        }
    }
}
