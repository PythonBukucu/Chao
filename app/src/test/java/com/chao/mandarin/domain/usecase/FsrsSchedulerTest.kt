package com.chao.mandarin.domain.usecase

import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.domain.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsSchedulerTest {

    private val now = 1_767_225_600_000L // 2026-01-01T00:00:00Z
    private val dayMs = 86_400_000L

    @Test
    fun initialReview_assignsExpectedIntervalsAcrossRatings() {
        val again = FsrsScheduler.review(0.0, 5.0, 0L, FsrsRating.AGAIN, now)
        val hard = FsrsScheduler.review(0.0, 5.0, 0L, FsrsRating.HARD, now)
        val good = FsrsScheduler.review(0.0, 5.0, 0L, FsrsRating.GOOD, now)
        val easy = FsrsScheduler.review(0.0, 5.0, 0L, FsrsRating.EASY, now)

        assertEquals(now + 10L * 60_000L, again.nextReviewEpochMs)
        assertTrue(hard.stabilityDays < good.stabilityDays)
        assertTrue(good.stabilityDays < easy.stabilityDays)
        assertTrue(again.difficulty > good.difficulty)
        assertTrue(good.difficulty > easy.difficulty)
        assertEquals(1.0, hard.intervalDays, 0.01)
        assertEquals(3.0, good.intervalDays, 0.01)
        assertEquals(7.0, easy.intervalDays, 0.01)
    }

    @Test
    fun subsequentReview_growsStabilityOnGoodAndDropsOnAgain() {
        val firstGood = FsrsScheduler.review(0.0, 5.0, 0L, FsrsRating.GOOD, now)
        val secondTime = now + 3L * dayMs

        val nextGood = FsrsScheduler.review(
            currentStability = firstGood.stabilityDays,
            currentDifficulty = firstGood.difficulty,
            nextReviewEpochMs = firstGood.nextReviewEpochMs,
            rating = FsrsRating.GOOD,
            nowEpochMs = secondTime
        )
        val lapsed = FsrsScheduler.review(
            currentStability = firstGood.stabilityDays,
            currentDifficulty = firstGood.difficulty,
            nextReviewEpochMs = firstGood.nextReviewEpochMs,
            rating = FsrsRating.AGAIN,
            nowEpochMs = secondTime
        )

        assertTrue("Expected GOOD stability to grow", nextGood.stabilityDays > firstGood.stabilityDays)
        assertTrue("Expected AGAIN stability to shrink", lapsed.stabilityDays < firstGood.stabilityDays)
        assertEquals(secondTime + 10L * 60_000L, lapsed.nextReviewEpochMs)
    }

    @Test
    fun previewLabels_formatsTurkishAndEnglish() {
        val card = VocabCardEntity(
            simplified = "你好",
            pinyin = "nǐhǎo",
            meaningTr = "merhaba",
            meaningEn = "hello",
            createdAtEpochMs = now
        )
        val tr = FsrsScheduler.previewLabels(card, now, AppLanguage.TURKISH)
        val en = FsrsScheduler.previewLabels(card, now, AppLanguage.ENGLISH)

        assertEquals("10 dk", tr[FsrsRating.AGAIN])
        assertEquals("3 g", tr[FsrsRating.GOOD])
        assertEquals("10m", en[FsrsRating.AGAIN])
        assertEquals("3d", en[FsrsRating.GOOD])
    }
}
