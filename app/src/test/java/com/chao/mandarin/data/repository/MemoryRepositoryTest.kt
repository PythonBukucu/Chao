package com.chao.mandarin.data.repository

import com.chao.mandarin.data.ai.LlmPrompts
import com.chao.mandarin.data.local.db.MistakeLogEntity
import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.domain.model.RolePlayScenarioConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryRepositoryTest {

    private val now = 1_767_225_600_000L

    @Test
    fun memoryContextBuilder_emptyStateProducesBlankPromptBlock() {
        val hsk = Hsk1CurriculumRepository().words
        val snap = MemoryContextBuilder.build(
            starredCards = emptyList(),
            mistakes = emptyList(),
            hsk1Words = hsk,
            nowEpochMs = now
        )
        assertEquals("", snap.promptBlock)
        assertEquals(0, snap.dueVocabCount)
        assertEquals(5, snap.targetVocab.size)
    }

    @Test
    fun memoryContextBuilder_prioritizesDueWordsAggregatesTonePairsAndCapsPromptLength() {
        val hsk = Hsk1CurriculumRepository().words
        val starred = listOf(
            VocabCardEntity(
                simplified = "买",
                pinyin = "mǎi",
                meaningTr = "satın almak",
                meaningEn = "to buy",
                fsrsStability = 8.0,
                nextReviewEpochMs = now + 5_000_000L,
                createdAtEpochMs = now - 50_000L
            ),
            VocabCardEntity(
                simplified = "火车票",
                pinyin = "huǒchēpiào",
                meaningTr = "tren bileti",
                meaningEn = "train ticket",
                fsrsStability = 1.0,
                nextReviewEpochMs = now - 1_000L,
                createdAtEpochMs = now - 10_000L
            )
        )
        val mistakes = listOf(
            MistakeLogEntity(1, "s1", "tone", "买", "T3->T2", "mǎi", "mǎi", occurrences = 2, lastSeenEpochMs = now),
            MistakeLogEntity(2, "s2", "tone", "好", "T3->T2", "hǎo", "hǎo", occurrences = 1, lastSeenEpochMs = now),
            MistakeLogEntity(3, "s2", "grammar", "我喜欢吃很", null, "Çok sevdim sırası", "Word order for 很 + verb", occurrences = 2, lastSeenEpochMs = now)
        )

        val snap = MemoryContextBuilder.build(starred, mistakes, hsk, now)

        assertEquals("火车票", snap.targetVocab.first())
        assertEquals(1, snap.dueVocabCount)
        assertEquals(1, snap.hsk1MasteredCount) // 买 has stability >= 7 and is HSK 1
        assertEquals("T3->T2", snap.topTonePairs.first().pair)
        assertEquals(3, snap.topTonePairs.first().occurrences)
        assertTrue(snap.promptBlock.contains("火车票"))
        assertTrue(snap.promptBlock.contains("T3->T2×3"))
        assertTrue(snap.promptBlock.length <= 350)

        val prompt = LlmPrompts.buildFastReplySystemPrompt(
            config = RolePlayScenarioConfig(scene = "买火车票", userRole = "游客", aiRole = "售票员"),
            tasks = emptyList(),
            memoryPromptBlock = snap.promptBlock
        )
        assertTrue(prompt.contains("LEARNER MEMORY (i+1):"))
        assertTrue(prompt.contains("火车票"))
    }
}
