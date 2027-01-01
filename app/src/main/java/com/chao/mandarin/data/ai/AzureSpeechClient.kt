package com.chao.mandarin.data.ai

import com.chao.mandarin.core.audio.TtsAudioCache
import com.chao.mandarin.domain.model.AzureSpeechTier
import com.chao.mandarin.domain.model.VoiceGender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

data class AzurePhonemeTiming(
    val phoneme: String,
    val startMs: Long,
    val durationMs: Long,
    val accuracyScore: Int
)

data class AzureWordScore(
    val word: String,
    val startMs: Long,
    val durationMs: Long,
    val accuracyScore: Int,
    val errorType: String,
    val phonemes: List<AzurePhonemeTiming> = emptyList()
)

data class AzureAssessmentResult(
    val recognitionStatus: String,
    val recognizedText: String,
    val accuracyScore: Int,
    val fluencyScore: Int?,
    val completenessScore: Int?,
    val pronScore: Int,
    val words: List<AzureWordScore>
)

data class AlignedCharTiming(
    val char: Char,
    val startMs: Long,
    val endMs: Long,
    val accuracyScore: Int,
    val errorType: String
)

/**
 * Pure REST client for Azure AI Speech (zh-CN):
 * - Scripted Pronunciation Assessment (short audio <= 30s) with word/phoneme timings
 * - Neural / DragonHD Flash TTS with 25 MB local LRU caching and safe fallback to standard Neural voices
 */
@Singleton
class AzureSpeechClient @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json,
    private val ttsAudioCache: TtsAudioCache
) {
    private val ssmlMediaType = "application/ssml+xml".toMediaType()

    suspend fun assessPronunciation(
        key: String,
        region: String,
        wavBytes: ByteArray,
        referenceText: String
    ): Result<AzureAssessmentResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRegion = region.trim().lowercase()
            val cleanKey = key.trim()
            require(cleanKey.isNotEmpty()) { "Azure Speech key is missing" }
            require(cleanRegion.isNotEmpty()) { "Azure Speech region is missing" }

            val paramsJson = buildJsonObject {
                put("ReferenceText", referenceText)
                put("GradingSystem", "HundredMark")
                put("Granularity", "Phoneme")
                put("Dimension", "Comprehensive")
                put("EnableMiscue", "True")
            }.toString()
            val headerB64 = Base64.getEncoder().encodeToString(paramsJson.toByteArray(Charsets.UTF_8))

            val url = "https://$cleanRegion.stt.speech.microsoft.com/speech/recognition/conversation/cognitiveservices/v1?language=zh-CN&format=detailed"
            val request = Request.Builder()
                .url(url)
                .post(wavBytes.toRequestBody(null))
                .header("Content-Type", WAV_CONTENT_TYPE)
                .header("Ocp-Apim-Subscription-Key", cleanKey)
                .header("Accept", "application/json")
                .header("Pronunciation-Assessment", headerB64)
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("Azure STT HTTP ${response.code}: ${body.take(120)}")
                }
                parseAssessmentJson(body, json)
            }
        }
    }

    /**
     * Free-form short-audio speech-to-text (<= 30s) without scripted reference text.
     * Used with language="zh-CN" for Role Play and "tr-TR"/"en-US" for the native helper mic.
     */
    suspend fun recognizeSpeech(
        key: String,
        region: String,
        wavBytes: ByteArray,
        language: String = "zh-CN"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRegion = region.trim().lowercase()
            val cleanKey = key.trim()
            val cleanLang = language.trim().ifBlank { "zh-CN" }
            require(cleanKey.isNotEmpty()) { "Azure Speech key is missing" }
            require(cleanRegion.isNotEmpty()) { "Azure Speech region is missing" }

            val url = "https://$cleanRegion.stt.speech.microsoft.com/speech/recognition/conversation/cognitiveservices/v1?language=$cleanLang&format=detailed"
            val request = Request.Builder()
                .url(url)
                .post(wavBytes.toRequestBody(null))
                .header("Content-Type", WAV_CONTENT_TYPE)
                .header("Ocp-Apim-Subscription-Key", cleanKey)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("Azure STT HTTP ${response.code}: ${body.take(120)}")
                }
                parseSimpleSttJson(body, json)
            }
        }
    }

    /**
     * Synthesizes Mandarin speech to an MP3 file cached in [TtsAudioCache].
     * Automatically falls back from DragonHDFlashLatestNeural to standard Xiaoxiao/Yunxi Neural
     * when the region/tier rejects HD synthesis (HTTP 400/404).
     */
    suspend fun synthesizeToCachedFile(
        key: String,
        region: String,
        text: String,
        gender: VoiceGender,
        slow: Boolean,
        tier: AzureSpeechTier
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanText = text.trim()
            require(cleanText.isNotEmpty()) { "TTS text is empty" }
            require(key.isNotBlank() && region.isNotBlank()) { "Azure Speech key/region missing" }

            val (primaryVoice, primarySsml) = buildTtsSsml(
                text = cleanText,
                gender = gender,
                slow = slow,
                tier = tier,
                forceStandardVoice = false
            )
            val primaryCacheKey = ttsAudioCache.cacheKey(cleanText, primaryVoice, slow)
            ttsAudioCache.get(primaryCacheKey)?.let { return@runCatching it }

            val primaryResult = fetchTtsAudio(key.trim(), region.trim().lowercase(), primarySsml)
            if (primaryResult.isSuccess) {
                return@runCatching ttsAudioCache.put(primaryCacheKey, primaryResult.getOrThrow())
            }

            // Fallback to standard Neural voice if DragonHD failed (400/404/unsupported region)
            val err = primaryResult.exceptionOrNull()?.message.orEmpty()
            val shouldFallback = tier == AzureSpeechTier.STANDARD_S0 && !slow &&
                (err.contains("HTTP 400") || err.contains("HTTP 404") || err.contains("HTTP 403"))
            if (!shouldFallback) throw primaryResult.exceptionOrNull()!!

            val (fallbackVoice, fallbackSsml) = buildTtsSsml(
                text = cleanText,
                gender = gender,
                slow = slow,
                tier = tier,
                forceStandardVoice = true
            )
            val fallbackCacheKey = ttsAudioCache.cacheKey(cleanText, fallbackVoice, slow)
            ttsAudioCache.get(fallbackCacheKey)?.let { return@runCatching it }

            val bytes = fetchTtsAudio(key.trim(), region.trim().lowercase(), fallbackSsml).getOrThrow()
            ttsAudioCache.put(fallbackCacheKey, bytes)
        }
    }

    private fun fetchTtsAudio(key: String, region: String, ssml: String): Result<ByteArray> = runCatching {
        val url = "https://$region.tts.speech.microsoft.com/cognitiveservices/v1"
        val request = Request.Builder()
            .url(url)
            .post(ssml.toRequestBody(ssmlMediaType))
            .header("Ocp-Apim-Subscription-Key", key)
            .header("X-Microsoft-OutputFormat", "audio-24khz-48kbitrate-mono-mp3")
            .header("User-Agent", "ChaoMandarinAndroid")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                error("Azure TTS HTTP ${response.code}: ${errBody.take(120)}")
            }
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (bytes.isEmpty()) error("Azure TTS returned empty audio")
            bytes
        }
    }

    companion object {
        const val WAV_CONTENT_TYPE = "audio/wav; codecs=audio/pcm; samplerate=16000"
        private val defaultJson = Json { ignoreUnknownKeys = true; isLenient = true }

        /**
         * Builds the voice name and SSML body.
         * IMPORTANT: DragonHD voices do NOT support <prosody>; only standard Neural voices use <prosody rate="-30%">.
         */
        fun buildTtsSsml(
            text: String,
            gender: VoiceGender,
            slow: Boolean,
            tier: AzureSpeechTier,
            forceStandardVoice: Boolean = false
        ): Pair<String, String> {
            val useHd = tier == AzureSpeechTier.STANDARD_S0 && !slow && !forceStandardVoice
            val voiceName = when {
                useHd && gender == VoiceGender.FEMALE -> "zh-CN-Xiaoxiao:DragonHDFlashLatestNeural"
                useHd && gender == VoiceGender.MALE -> "zh-CN-Yunxi:DragonHDFlashLatestNeural"
                gender == VoiceGender.FEMALE -> "zh-CN-XiaoxiaoNeural"
                else -> "zh-CN-YunxiNeural"
            }

            val escaped = escapeXml(text)
            val content = if (slow) {
                "<prosody rate=\"-30%\">$escaped</prosody>"
            } else {
                escaped
            }
            val ssml = """<speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis" xml:lang="zh-CN"><voice name="$voiceName">$content</voice></speak>"""
            return voiceName to ssml
        }

        fun escapeXml(input: String): String = input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

        fun parseSimpleSttJson(
            jsonBody: String,
            parser: Json = defaultJson
        ): String {
            val root = parser.parseToJsonElement(jsonBody).jsonObject
            val nBest = root["NBest"] as? JsonArray
            val first = nBest?.firstOrNull() as? JsonObject
            val fromNBest = first?.get("Display")?.jsonPrimitive?.content
                ?: first?.get("Lexical")?.jsonPrimitive?.content
            val fallback = root["DisplayText"]?.jsonPrimitive?.content
            return (fromNBest ?: fallback).orEmpty().trim()
        }

        /**
         * Parses Azure Speech REST detailed Pronunciation Assessment JSON.
         * Handles BOTH flat short-audio REST fields and nested PronunciationAssessment objects.
         */
        fun parseAssessmentJson(
            jsonBody: String,
            parser: Json = defaultJson
        ): AzureAssessmentResult {
            val root = parser.parseToJsonElement(jsonBody).jsonObject
            val status = root["RecognitionStatus"]?.jsonPrimitive?.content.orEmpty()
            val displayText = root["DisplayText"]?.jsonPrimitive?.content.orEmpty()

            val nBest = root["NBest"] as? JsonArray
            val first = nBest?.firstOrNull() as? JsonObject
                ?: return AzureAssessmentResult(
                    recognitionStatus = status,
                    recognizedText = displayText,
                    accuracyScore = 0,
                    fluencyScore = null,
                    completenessScore = null,
                    pronScore = 0,
                    words = emptyList()
                )

            val paObj = first["PronunciationAssessment"] as? JsonObject
            val accuracy = readIntScore(paObj, first, "AccuracyScore") ?: 0
            val fluency = readIntScore(paObj, first, "FluencyScore")
            val completeness = readIntScore(paObj, first, "CompletenessScore")
            val pronScore = readIntScore(paObj, first, "PronScore") ?: accuracy

            val recognized = first["Display"]?.jsonPrimitive?.content
                ?: displayText.ifBlank { first["Lexical"]?.jsonPrimitive?.content.orEmpty() }

            val wordsArray = first["Words"] as? JsonArray
            val words = wordsArray?.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val wordText = obj["Word"]?.jsonPrimitive?.content.orEmpty()
                if (wordText.isEmpty()) return@mapNotNull null
                val offsetTicks = obj["Offset"]?.jsonPrimitive?.longOrNull ?: 0L
                val durationTicks = obj["Duration"]?.jsonPrimitive?.longOrNull ?: 0L
                val wordPa = obj["PronunciationAssessment"] as? JsonObject
                val wordAcc = readIntScore(wordPa, obj, "AccuracyScore") ?: accuracy
                val errType = (wordPa?.get("ErrorType") ?: obj["ErrorType"])
                    ?.let { (it as? JsonPrimitive)?.content }
                    ?: "None"

                val phonemes = (obj["Phonemes"] as? JsonArray)?.mapNotNull { pElem ->
                    val pObj = pElem as? JsonObject ?: return@mapNotNull null
                    val pName = pObj["Phoneme"]?.jsonPrimitive?.content.orEmpty()
                    val pOffset = pObj["Offset"]?.jsonPrimitive?.longOrNull ?: offsetTicks
                    val pDuration = pObj["Duration"]?.jsonPrimitive?.longOrNull ?: 0L
                    val pPa = pObj["PronunciationAssessment"] as? JsonObject
                    val pAcc = readIntScore(pPa, pObj, "AccuracyScore") ?: wordAcc
                    AzurePhonemeTiming(
                        phoneme = pName,
                        startMs = pOffset / 10_000L,
                        durationMs = pDuration / 10_000L,
                        accuracyScore = pAcc
                    )
                }.orEmpty()

                AzureWordScore(
                    word = wordText,
                    startMs = offsetTicks / 10_000L,
                    durationMs = durationTicks / 10_000L,
                    accuracyScore = wordAcc,
                    errorType = errType,
                    phonemes = phonemes
                )
            }.orEmpty()

            return AzureAssessmentResult(
                recognitionStatus = status,
                recognizedText = recognized,
                accuracyScore = accuracy,
                fluencyScore = fluency,
                completenessScore = completeness,
                pronScore = pronScore,
                words = words
            )
        }

        /**
         * Expands Azure word entries (which may contain multi-character words like "爸爸" or "中国")
         * into per-character timing and accuracy entries aligned to [targetChars].
         */
        fun alignWordsToTargetChars(
            words: List<AzureWordScore>,
            targetChars: List<Char>
        ): List<AlignedCharTiming> {
            val flattened = mutableListOf<AlignedCharTiming>()
            for (word in words) {
                if (word.errorType.equals("Insertion", ignoreCase = true)) continue
                val chars = word.word.filter { !it.isWhitespace() && !isPunctuationChar(it) }
                if (chars.isEmpty()) continue
                val totalDur = maxOf(word.durationMs, chars.length * 60L)
                val step = totalDur / chars.length
                chars.forEachIndexed { idx, ch ->
                    val cStart = word.startMs + idx * step
                    val cEnd = if (idx == chars.lastIndex) word.startMs + totalDur else cStart + step
                    flattened.add(
                        AlignedCharTiming(
                            char = ch,
                            startMs = cStart,
                            endMs = cEnd,
                            accuracyScore = word.accuracyScore,
                            errorType = word.errorType
                        )
                    )
                }
            }

            if (targetChars.isEmpty()) return flattened

            // Positional + char-match safe alignment
            val used = BooleanArray(flattened.size)
            var searchStart = 0
            return targetChars.mapIndexed { idx, target ->
                var matchedIdx = -1
                // Look ahead slightly for exact Hanzi match
                for (j in searchStart until minOf(flattened.size, searchStart + 4)) {
                    if (!used[j] && flattened[j].char == target) {
                        matchedIdx = j
                        break
                    }
                }
                if (matchedIdx < 0 && idx < flattened.size && !used[idx]) {
                    matchedIdx = idx
                }
                if (matchedIdx >= 0) {
                    used[matchedIdx] = true
                    searchStart = matchedIdx + 1
                    flattened[matchedIdx].copy(char = target)
                } else {
                    val fallbackStart = flattened.lastOrNull()?.endMs ?: (idx * 250L)
                    AlignedCharTiming(
                        char = target,
                        startMs = fallbackStart,
                        endMs = fallbackStart + 220L,
                        accuracyScore = 0,
                        errorType = "Omission"
                    )
                }
            }
        }

        private fun readIntScore(nested: JsonObject?, flat: JsonObject, key: String): Int? {
            val raw = (nested?.get(key) as? JsonPrimitive)?.doubleOrNull
                ?: (flat[key] as? JsonPrimitive)?.doubleOrNull
            return raw?.roundToInt()?.coerceIn(0, 100)
        }

        private fun isPunctuationChar(c: Char): Boolean =
            c in "，。？！、；：\"'（）《》,.?!;:()[] "
    }
}
