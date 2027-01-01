package com.chao.mandarin.data.ai

import com.chao.mandarin.core.audio.TtsAudioCache
import com.chao.mandarin.data.backup.DefaultDriveHttpTransport
import com.chao.mandarin.domain.model.AzureSpeechTier
import com.chao.mandarin.domain.model.VoiceGender
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class AzureSpeechClientTest {

    @Test
    fun parseAssessmentJson_handlesFlatRestSchemaAndTickConversion() {
        val json = """
            {
              "RecognitionStatus": "Success",
              "DisplayText": "他爸爸是中国人吗？",
              "NBest": [
                {
                  "Display": "他爸爸是中国人吗？",
                  "AccuracyScore": 78.4,
                  "FluencyScore": 84.0,
                  "CompletenessScore": 100.0,
                  "PronScore": 76.2,
                  "Words": [
                    {
                      "Word": "他",
                      "Offset": 1500000,
                      "Duration": 2500000,
                      "AccuracyScore": 92,
                      "ErrorType": "None"
                    },
                    {
                      "Word": "爸爸",
                      "Offset": 4000000,
                      "Duration": 6000000,
                      "AccuracyScore": 86,
                      "ErrorType": "None"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = AzureSpeechClient.parseAssessmentJson(json)
        assertEquals("Success", result.recognitionStatus)
        assertEquals(78, result.accuracyScore)
        assertEquals(84, result.fluencyScore)
        assertEquals(100, result.completenessScore)
        assertEquals(76, result.pronScore)
        assertEquals(2, result.words.size)
        assertEquals(150L, result.words[0].startMs)
        assertEquals(250L, result.words[0].durationMs)
        assertEquals(400L, result.words[1].startMs)
        assertEquals(600L, result.words[1].durationMs)
    }

    @Test
    fun parseAssessmentJson_handlesNestedPronunciationAssessmentSchema() {
        val json = """
            {
              "RecognitionStatus": "Success",
              "NBest": [
                {
                  "Display": "中国",
                  "PronunciationAssessment": {
                    "AccuracyScore": 88.6,
                    "FluencyScore": 90.0,
                    "CompletenessScore": 100.0,
                    "PronScore": 89.1
                  },
                  "Words": [
                    {
                      "Word": "中国",
                      "Offset": 1000000,
                      "Duration": 5000000,
                      "PronunciationAssessment": {
                        "AccuracyScore": 88.0,
                        "ErrorType": "None"
                      },
                      "Phonemes": [
                        {
                          "Phoneme": "zh",
                          "Offset": 1000000,
                          "Duration": 1200000,
                          "PronunciationAssessment": { "AccuracyScore": 91.0 }
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = AzureSpeechClient.parseAssessmentJson(json)
        assertEquals(89, result.accuracyScore)
        assertEquals(90, result.fluencyScore)
        assertEquals(1, result.words.size)
        assertEquals(100L, result.words[0].startMs)
        assertEquals(500L, result.words[0].durationMs)
        assertEquals(1, result.words[0].phonemes.size)
        assertEquals(120L, result.words[0].phonemes[0].durationMs)
        assertEquals(91, result.words[0].phonemes[0].accuracyScore)
    }

    @Test
    fun alignWordsToTargetChars_splitsMultiCharacterWordsEvenly() {
        val words = listOf(
            AzureWordScore("爸爸", startMs = 0L, durationMs = 400L, accuracyScore = 88, errorType = "None"),
            AzureWordScore("中国", startMs = 400L, durationMs = 600L, accuracyScore = 82, errorType = "None")
        )
        val targets = listOf('爸', '爸', '中', '国')
        val aligned = AzureSpeechClient.alignWordsToTargetChars(words, targets)

        assertEquals(4, aligned.size)
        assertEquals(0L, aligned[0].startMs)
        assertEquals(200L, aligned[0].endMs)
        assertEquals(200L, aligned[1].startMs)
        assertEquals(400L, aligned[1].endMs)
        assertEquals(400L, aligned[2].startMs)
        assertEquals(700L, aligned[2].endMs)
        assertEquals(700L, aligned[3].startMs)
        assertEquals(1000L, aligned[3].endMs)
        assertEquals(88, aligned[0].accuracyScore)
        assertEquals(82, aligned[3].accuracyScore)
    }

    @Test
    fun escapeXml_escapesSpecialCharacters() {
        val escaped = AzureSpeechClient.escapeXml("""A & B < "C" > 'D'""")
        assertEquals("A &amp; B &lt; &quot;C&quot; &gt; &apos;D&apos;", escaped)
    }

    @Test
    fun buildTtsSsml_usesStandardNeuralWithLearnerPacedDefaultRate() {
        val (voice, ssml) = AzureSpeechClient.buildTtsSsml(
            text = "你好",
            gender = VoiceGender.FEMALE,
            slow = false,
            tier = AzureSpeechTier.STANDARD_S0
        )
        assertEquals("zh-CN-XiaoxiaoNeural", voice)
        assertTrue(ssml.contains("<prosody rate=\"-20%\">你好</prosody>"))

        val (slowVoice, slowSsml) = AzureSpeechClient.buildTtsSsml(
            text = "你好",
            gender = VoiceGender.MALE,
            slow = true,
            tier = AzureSpeechTier.STANDARD_S0
        )
        assertEquals("zh-CN-YunxiNeural", slowVoice)
        assertTrue(slowSsml.contains("<prosody rate=\"-42%\">你好</prosody>"))
    }

    @Test
    fun buildTtsSsml_respectsCustomNormalRateAndCacheKeyDiffersByRate() {
        val (nativeVoice, nativeSsml) = AzureSpeechClient.buildTtsSsml(
            text = "你好",
            gender = VoiceGender.FEMALE,
            slow = false,
            normalRatePercent = 0
        )
        assertEquals("zh-CN-XiaoxiaoNeural", nativeVoice)
        assertFalse(nativeSsml.contains("<prosody"))

        val (_, nativeSlowSsml) = AzureSpeechClient.buildTtsSsml(
            text = "你好",
            gender = VoiceGender.FEMALE,
            slow = true,
            normalRatePercent = 0
        )
        assertTrue(nativeSlowSsml.contains("<prosody rate=\"-30%\">你好</prosody>"))

        val (_, extraSlowNormal) = AzureSpeechClient.buildTtsSsml(
            text = "你好",
            gender = VoiceGender.MALE,
            slow = false,
            normalRatePercent = -30
        )
        assertTrue(extraSlowNormal.contains("<prosody rate=\"-30%\">你好</prosody>"))

        val (_, extraSlowTurtle) = AzureSpeechClient.buildTtsSsml(
            text = "你好",
            gender = VoiceGender.MALE,
            slow = true,
            normalRatePercent = -30
        )
        assertTrue(extraSlowTurtle.contains("<prosody rate=\"-50%\">你好</prosody>"))

        val tempDir = Files.createTempDirectory("chao_tts_key").toFile()
        try {
            val cache = TtsAudioCache(tempDir)
            val keyNeg20 = cache.cacheKey("你好", "zh-CN-XiaoxiaoNeural", -20)
            val keyNeg42 = cache.cacheKey("你好", "zh-CN-XiaoxiaoNeural", -42)
            val key0 = cache.cacheKey("你好", "zh-CN-XiaoxiaoNeural", 0)
            assertTrue(keyNeg20 != keyNeg42)
            assertTrue(keyNeg20 != key0)
            assertTrue(keyNeg42 != key0)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun networkClients_instantiateWithoutMediaTypeCrash() {
        val tempDir = Files.createTempDirectory("chao_tts_inst").toFile()
        try {
            val okHttp = OkHttpClient()
            val json = Json { ignoreUnknownKeys = true; isLenient = true }
            val cache = TtsAudioCache(tempDir)
            AzureSpeechClient(okHttp, json, cache)
            GeminiLlmClient(okHttp, json)
            AzureFoundryLlmClient(okHttp, json)
            ConnectionTester(okHttp, json)
            DefaultDriveHttpTransport(okHttp)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun assessPronunciationAndRecognizeSpeech_sendRawWavContentTypeHeader() = runBlocking {
        val tempDir = Files.createTempDirectory("chao_tts_req").toFile()
        try {
            val capturedRequests = mutableListOf<Request>()
            val mockJson = """
                {
                  "RecognitionStatus": "Success",
                  "DisplayText": "你好",
                  "NBest": [
                    {
                      "Display": "你好",
                      "AccuracyScore": 91.0,
                      "FluencyScore": 88.0,
                      "CompletenessScore": 100.0,
                      "PronScore": 90.0,
                      "Words": [
                        {
                          "Word": "你好",
                          "Offset": 0,
                          "Duration": 4000000,
                          "AccuracyScore": 91,
                          "ErrorType": "None"
                        }
                      ]
                    }
                  ]
                }
            """.trimIndent()

            val okHttp = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val req = chain.request()
                    capturedRequests += req
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(mockJson.toResponseBody("application/json".toMediaType()))
                        .build()
                }
                .build()
            val json = Json { ignoreUnknownKeys = true; isLenient = true }
            val speechClient = AzureSpeechClient(okHttp, json, TtsAudioCache(tempDir))

            val assessResult = speechClient.assessPronunciation(
                key = "test-key",
                region = "swedencentral",
                wavBytes = byteArrayOf(0x52, 0x49, 0x46, 0x46),
                referenceText = "你好"
            )
            assertTrue(assessResult.isSuccess)
            assertEquals("你好", assessResult.getOrThrow().recognizedText)
            assertEquals(90, assessResult.getOrThrow().pronScore)

            val sttResult = speechClient.recognizeSpeech(
                key = "test-key",
                region = "swedencentral",
                wavBytes = byteArrayOf(0x52, 0x49, 0x46, 0x46),
                language = "zh-CN"
            )
            assertTrue(sttResult.isSuccess)
            assertEquals("你好", sttResult.getOrThrow())

            assertEquals(2, capturedRequests.size)
            capturedRequests.forEach { req ->
                assertEquals(
                    "audio/wav; codecs=audio/pcm; samplerate=16000",
                    req.header("Content-Type")
                )
                assertNull(req.body?.contentType())
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
