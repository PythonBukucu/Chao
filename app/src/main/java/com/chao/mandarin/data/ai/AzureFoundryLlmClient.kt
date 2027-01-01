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

/**
 * OpenAI-compatible client for Azure AI Foundry (DeepSeek-V4.1-Flash non-thinking).
 * Uses low temperature and JSON object mode for fast, deterministic Mandarin coaching.
 */
@Singleton
class AzureFoundryLlmClient @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun completeJson(
        endpoint: String,
        apiKey: String,
        deployment: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int = 700,
        temperature: Double = 0.35
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = ConnectionTester.normalizeFoundryChatUrl(endpoint)
                ?: error("Invalid Azure Foundry endpoint URL")
            val cleanKey = apiKey.trim()
            val cleanModel = deployment.trim()
            require(cleanKey.isNotEmpty()) { "Azure Foundry API key is missing" }
            require(cleanModel.isNotEmpty()) { "Azure Foundry deployment name is missing" }

            val firstAttempt = executeRequest(
                url = url,
                apiKey = cleanKey,
                model = cleanModel,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                maxTokens = maxTokens,
                temperature = temperature,
                includeResponseFormat = true
            )

            val responseBody = if (!firstAttempt.first && firstAttempt.second == 400 &&
                firstAttempt.third.contains("response_format", ignoreCase = true)
            ) {
                val retry = executeRequest(
                    url = url,
                    apiKey = cleanKey,
                    model = cleanModel,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    maxTokens = maxTokens,
                    temperature = temperature,
                    includeResponseFormat = false
                )
                if (!retry.first) error("Azure Foundry HTTP ${retry.second}: ${retry.third.take(140)}")
                retry.third
            } else if (!firstAttempt.first) {
                error("Azure Foundry HTTP ${firstAttempt.second}: ${firstAttempt.third.take(140)}")
            } else {
                firstAttempt.third
            }

            extractContentJson(responseBody)
        }
    }

    private fun executeRequest(
        url: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int,
        temperature: Double,
        includeResponseFormat: Boolean
    ): Triple<Boolean, Int, String> {
        val payload = buildJsonObject {
            put("model", model)
            put("temperature", temperature)
            put("max_tokens", maxTokens)
            if (includeResponseFormat) {
                put("response_format", buildJsonObject {
                    put("type", "json_object")
                })
            }
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                })
            })
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("api-key", apiKey)
            .header("Authorization", "Bearer $apiKey")
            .build()

        return client.newCall(request).execute().use { response ->
            Triple(response.isSuccessful, response.code, response.body?.string().orEmpty())
        }
    }

    private fun extractContentJson(responseBody: String): String {
        val root = json.parseToJsonElement(responseBody) as? JsonObject
            ?: error("Azure Foundry returned invalid JSON")
        val choices = root["choices"] as? JsonArray
        val first = choices?.firstOrNull() as? JsonObject
        val message = first?.get("message") as? JsonObject
        val rawContent = (message?.get("content") as? JsonPrimitive)?.content
            ?: error("Azure Foundry returned empty message content")
        return LlmJsonCleaner.extractJsonObject(rawContent)
    }
}
