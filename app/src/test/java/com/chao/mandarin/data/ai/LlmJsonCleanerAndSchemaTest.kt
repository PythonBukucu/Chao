package com.chao.mandarin.data.ai

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LlmJsonCleanerAndSchemaTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun extractJsonObject_stripsThinkBlockAndMarkdownFence() {
        val raw = """
            <think>
            Let me check HSK 1 wording with braces {like this}.
            </think>
            ```json
            {"ai_hanzi":"你好！","tr":"Merhaba!","en":"Hello!"}
            ```
        """.trimIndent()
        val cleaned = LlmJsonCleaner.extractJsonObject(raw)
        assertEquals("""{"ai_hanzi":"你好！","tr":"Merhaba!","en":"Hello!"}""", cleaned)
    }

    @Test
    fun fastReplyDto_deserializesCleanlyWithCompletedTasks() {
        val raw = """
            {"ai_hanzi":"地铁站在前面。","ai_segments":[{"h":"地铁站","p":"dìtiězhàn","tr":"metro","en":"subway"}],"tr":"Metro ileride.","en":"Subway is ahead.","completed_task_ids":["dir_1","dir_2"]}
        """.trimIndent()
        val dto = json.decodeFromString(FastReplyDto.serializer(), raw)
        assertEquals("地铁站在前面。", dto.aiHanzi)
        assertEquals(listOf("dir_1", "dir_2"), dto.completedTaskIds)
        assertEquals(1, dto.aiSegments.size)
    }

    @Test
    fun turnCoachingDto_deserializesPolishErrorSpokenVsBookishAndSuggestions() {
        val raw = """
            {
              "user_segments":[{"h":"我","p":"wo3","tr":"ben","en":"I"},{"h":"要","p":"yao4","tr":"istemek","en":"want"}],
              "user_tr":"İstiyorum",
              "user_en":"I want",
              "correction":{
                "severity":"POLISH",
                "improved_hanzi":"麻烦给我一杯咖啡。",
                "improved_segments":[{"h":"麻烦","p":"máfan","tr":"zahmet","en":"please"}],
                "improved_tr":"Lütfen bir kahve verir misiniz.",
                "improved_en":"Could I please have a coffee.",
                "explanation_tr":"Daha kibar.",
                "explanation_en":"More polite.",
                "grammar_formula":"麻烦 + 给我 + 量词 + N",
                "spoken_vs_bookish_tr":"Günlükte 给我 kullanılır.",
                "spoken_vs_bookish_en":"Spoken uses 给我.",
                "examples":["我要一杯水。"]
              },
              "suggestions":[
                {"hanzi":"谢谢！","segments":[],"tr":"Teşekkürler","en":"Thanks"},
                {"hanzi":"冰的。","segments":[],"tr":"Buzlu","en":"Iced"},
                {"hanzi":"带走。","segments":[],"tr":"Paket","en":"To go"}
              ]
            }
        """.trimIndent()
        val dto = json.decodeFromString(TurnCoachingDto.serializer(), raw)
        assertEquals("POLISH", dto.correction.severity)
        assertTrue(dto.correction.spokenVsBookishTr.contains("给我"))
        assertEquals(3, dto.suggestions.size)
    }

    @Test
    fun parseSimpleSttJson_extractsDisplayFromNBestOrFallback() {
        val nBestJson = """{"RecognitionStatus":"Success","NBest":[{"Display":"火车票买了吗？"}]}"""
        assertEquals("火车票买了吗？", AzureSpeechClient.parseSimpleSttJson(nBestJson))

        val displayOnlyJson = """{"RecognitionStatus":"Success","DisplayText":"你好。"}"""
        assertEquals("你好。", AzureSpeechClient.parseSimpleSttJson(displayOnlyJson))
    }

    @Test
    fun fastReplyAndCoachingDtos_acceptExplicitAndLegacyTranslationKeys() {
        val explicitReply = """
            {"ai_hanzi":"你好！","ai_segments":[],"translation_tr":"Merhaba!","translation_en":"Hello!","completed_task_ids":[]}
        """.trimIndent()
        val explicitDto = json.decodeFromString(FastReplyDto.serializer(), explicitReply)
        assertEquals("Merhaba!", explicitDto.translationTr)
        assertEquals("Hello!", explicitDto.translationEn)

        val explicitCoaching = """
            {
              "user_segments":[],
              "user_translation_tr":"Ben Türküm.",
              "user_translation_en":"I am Turkish.",
              "correction":{
                "severity":"POLISH",
                "improved_hanzi":"我是土耳其人。",
                "improved_translation_tr":"Ben Türkiyeliyim.",
                "improved_translation_en":"I am from Turkey."
              },
              "suggestions":[
                {"hanzi":"谢谢！","translation_tr":"Teşekkürler!","translation_en":"Thanks!"}
              ]
            }
        """.trimIndent()
        val coachDto = json.decodeFromString(TurnCoachingDto.serializer(), explicitCoaching)
        assertEquals("Ben Türküm.", coachDto.userTranslationTr)
        assertEquals("Ben Türkiyeliyim.", coachDto.correction.improvedTranslationTr)
        assertEquals("Teşekkürler!", coachDto.suggestions.first().translationTr)
    }

    @Test
    fun rolePlayPrompts_explicitlyForbidChineseInsideTranslationFields() {
        val cfg = com.chao.mandarin.domain.model.RolePlayScenarioConfig(
            scene = "Restoran",
            userRole = "Müşteri",
            aiRole = "Garson"
        )
        val openPrompt = LlmPrompts.buildOpeningSystemPrompt(cfg)
        val replyPrompt = LlmPrompts.buildFastReplySystemPrompt(cfg, emptyList())
        val coachPrompt = LlmPrompts.buildCoachingSystemPrompt(cfg)
        val repairPrompt = LlmPrompts.buildTranslationRepairSystemPrompt()

        assertTrue(openPrompt.contains("translation_tr"))
        assertTrue(openPrompt.contains("NEVER write Chinese characters"))
        assertTrue(replyPrompt.contains("Turkish"))
        assertTrue(replyPrompt.contains("translation_tr"))
        assertTrue(coachPrompt.contains("user_translation_tr"))
        assertTrue(coachPrompt.contains("improved_translation_tr"))
        assertTrue(repairPrompt.contains("ZERO Chinese characters"))
    }
}
