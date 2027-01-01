package com.chao.mandarin.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

/**
 * REST client for Google AI Studio (Gemini Free Tier) supporting structured JSON replies,
 * low-latency thinkingConfig levels, and optional short-WAV multimodal tone cross-checks.
 */
@Singleton
class GeminiLlmClient @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun completeJson(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        maxOutputTokens: Int = 900,
        temperature: Double = 0.35
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            val cleanModel = model.trim().removePrefix("models/")
            require(cleanKey.isNotEmpty()) { "Gemini API key is missing" }
            require(cleanModel.isNotEmpty()) { "Gemini model name is missing" }

            executeGenerateContent(
                cleanKey = cleanKey,
                cleanModel = cleanModel,
                systemPrompt = systemPrompt,
                contentsParts = buildJsonArray {
                    add(buildJsonObject { put("text", userPrompt) })
                },
                maxOutputTokens = maxOutputTokens,
                temperature = temperature
            )
        }
    }

    /**
     * Optional multimodal cross-check for short WAV recordings (<= 450 KB) when local F0 / Azure
     * flags uncertain Mandarin tones (e.g. 买 mǎi vs 卖 mài).
     */
    suspend fun verifyAudioToneNuance(
        apiKey: String,
        model: String,
        wavBytes: ByteArray,
        prompt: String
    ): Result<AudioToneCheckDto> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            val cleanModel = model.trim().removePrefix("models/")
            require(cleanKey.isNotEmpty() && cleanModel.isNotEmpty()) { "Gemini not configured" }
            require(wavBytes.isNotEmpty() && wavBytes.size <= MAX_INLINE_WAV_BYTES) {
                "WAV size out of inline limit"
            }

            val audioB64 = Base64.getEncoder().encodeToString(wavBytes)
            val cleaned = executeGenerateContent(
                cleanKey = cleanKey,
                cleanModel = cleanModel,
                systemPrompt = null,
                contentsParts = buildJsonArray {
                    add(buildJsonObject { put("text", prompt) })
                    add(buildJsonObject {
                        put("inlineData", buildJsonObject {
                            put("mimeType", "audio/wav")
                            put("data", audioB64)
                        })
                    })
                },
                maxOutputTokens = 180,
                temperature = 0.2
            )
            json.decodeFromString(AudioToneCheckDto.serializer(), cleaned)
        }
    }

    private fun executeGenerateContent(
        cleanKey: String,
        cleanModel: String,
        systemPrompt: String?,
        contentsParts: JsonArray,
        maxOutputTokens: Int,
        temperature: Double
    ): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$cleanKey"
        val thinkingLevel = preferredThinkingLevelFor(cleanModel)

        var effectiveThinking = thinkingLevel
        var attempt = postPayload(
            url = url,
            systemPrompt = systemPrompt,
            contentsParts = contentsParts,
            maxOutputTokens = maxOutputTokens,
            temperature = temperature,
            thinkingLevel = effectiveThinking
        )

        if (!attempt.ok &&
            effectiveThinking != null &&
            attempt.code == 400 &&
            attempt.body.contains("thinking", ignoreCase = true)
        ) {
            effectiveThinking = null
            attempt = postPayload(
                url = url,
                systemPrompt = systemPrompt,
                contentsParts = contentsParts,
                maxOutputTokens = maxOutputTokens,
                temperature = temperature,
                thinkingLevel = null
            )
        }

        if (!attempt.ok && (attempt.code == 429 || attempt.code == 503)) {
            Thread.sleep(parseRetryAfterMs(attempt.retryAfterHeader))
            attempt = postPayload(
                url = url,
                systemPrompt = systemPrompt,
                contentsParts = contentsParts,
                maxOutputTokens = maxOutputTokens,
                temperature = temperature,
                thinkingLevel = effectiveThinking
            )
        }

        if (!attempt.ok) {
            if (attempt.code == 429) {
                throw IllegalStateException(
                    "Gemini Free rate limit reached (HTTP 429). Please wait ~1 minute and try again."
                )
            }
            error("Gemini HTTP ${attempt.code}: ${attempt.body.take(140)}")
        }

        return extractContentJson(attempt.body)
    }

    private data class HttpAttempt(
        val ok: Boolean,
        val code: Int,
        val body: String,
        val retryAfterHeader: String?
    )

    private fun postPayload(
        url: String,
        systemPrompt: String?,
        contentsParts: JsonArray,
        maxOutputTokens: Int,
        temperature: Double,
        thinkingLevel: String?
    ): HttpAttempt {
        val payload = buildJsonObject {
            if (!systemPrompt.isNullOrBlank()) {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", systemPrompt) })
                    })
                })
            }
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("parts", contentsParts)
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", temperature)
                put("maxOutputTokens", maxOutputTokens)
                put("responseMimeType", "application/json")
                if (thinkingLevel != null) {
                    put("thinkingConfig", buildJsonObject {
                        put("thinkingLevel", thinkingLevel)
                    })
                }
            })
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        return client.newCall(request).execute().use { response ->
            HttpAttempt(
                ok = response.isSuccessful,
                code = response.code,
                body = response.body?.string().orEmpty(),
                retryAfterHeader = response.header("Retry-After")
            )
        }
    }

    private fun extractContentJson(responseBody: String): String {
        val root = json.parseToJsonElement(responseBody) as? JsonObject
            ?: error("Gemini returned invalid JSON")
        val candidates = root["candidates"] as? JsonArray
        val first = candidates?.firstOrNull() as? JsonObject
        val content = first?.get("content") as? JsonObject
        val parts = content?.get("parts") as? JsonArray
            ?: error("Gemini returned no content parts")

        val text = buildString {
            for (elem in parts) {
                val obj = elem as? JsonObject ?: continue
                val isThought = (obj["thought"] as? JsonPrimitive)?.booleanOrNull == true
                if (isThought) continue
                val chunk = (obj["text"] as? JsonPrimitive)?.content.orEmpty()
                append(chunk)
            }
        }
        if (text.isBlank()) error("Gemini returned empty text content")
        return LlmJsonCleaner.extractJsonObject(text)
    }

    companion object {
        const val MAX_INLINE_WAV_BYTES = 450_000

        /**
         * Parses HTTP Retry-After (seconds) for transient Gemini Free 429/503 retries,
         * clamping to 1.5s–6.0s so foreground turns never hang indefinitely.
         */
        fun parseRetryAfterMs(header: String?): Long {
            val seconds = header?.trim()?.toLongOrNull() ?: return 2_000L
            return (seconds * 1_000L).coerceIn(1_500L, 6_000L)
        }

        /**
         * Returns the lowest-latency supported thinkingConfig.thinkingLevel for Gemini REST calls.
         */
        fun preferredThinkingLevelFor(model: String): String? {
            val lower = model.trim().lowercase().removePrefix("models/")
            if (lower.contains("2.5-flash-lite")) return null
            return when {
                lower.contains("helium") ||
                    lower.contains("flash-lite") ||
                    lower.contains("3.6-flash") -> "MINIMAL"
                lower.contains("3.8-flash") ||
                    lower.contains("hydrogen") -> "LOW"
                else -> null
            }
        }
    }
}
