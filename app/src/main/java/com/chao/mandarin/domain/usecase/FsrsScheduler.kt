package com.chao.mandarin.domain.usecase

import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.domain.model.AppLanguage
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

enum class FsrsRating(val grade: Int) {
    AGAIN(1),
    HARD(2),
    GOOD(3),
    EASY(4)
}

data class FsrsReviewResult(
    val stabilityDays: Double,
    val difficulty: Double,
    val intervalDays: Double,
    val nextReviewEpochMs: Long
)

/**
 * Lightweight pure-Kotlin FSRS-inspired spaced repetition scheduler.
 * Tracks card stability (days) and difficulty (1..10) to optimize HSK review intervals.
 */
object FsrsScheduler {
    private const val DAY_MS = 86_400_000L
    private const val TEN_MIN_MS = 10L * 60_000L
    private const val MAX_INTERVAL_DAYS = 365.0

    fun review(
        currentStability: Double,
        currentDifficulty: Double,
        nextReviewEpochMs: Long,
        rating: FsrsRating,
        nowEpochMs: Long
    ): FsrsReviewResult {
        if (currentStability <= 0.0) {
            val initStability = when (rating) {
                FsrsRating.AGAIN -> 0.4
                FsrsRating.HARD -> 1.0
                FsrsRating.GOOD -> 3.0
                FsrsRating.EASY -> 7.0
            }
            val initDifficulty = (5.0 - (rating.grade - 3) * 1.1).coerceIn(1.0, 10.0)
            val nextMs = if (rating == FsrsRating.AGAIN) {
                nowEpochMs + TEN_MIN_MS
            } else {
                nowEpochMs + (initStability * DAY_MS).toLong()
            }
            return FsrsReviewResult(
                stabilityDays = initStability,
                difficulty = initDifficulty,
                intervalDays = if (rating == FsrsRating.AGAIN) TEN_MIN_MS.toDouble() / DAY_MS else initStability,
                nextReviewEpochMs = nextMs
            )
        }

        val s = currentStability.coerceIn(0.2, MAX_INTERVAL_DAYS)
        val d = currentDifficulty.coerceIn(1.0, 10.0)
        val scheduledDeltaDays = ((nowEpochMs - (nextReviewEpochMs - (s * DAY_MS))).coerceAtLeast(0.0)) / DAY_MS.toDouble()
        val elapsedDays = scheduledDeltaDays.coerceIn(0.1, MAX_INTERVAL_DAYS)
        val retrievability = exp(ln(0.9) * elapsedDays / s).coerceIn(0.1, 1.0)

        val nextDifficulty = (d - 0.65 * (rating.grade - 3) + 0.1 * (5.0 - d)).coerceIn(1.0, 10.0)

        val nextStability = when (rating) {
            FsrsRating.AGAIN -> (s * 0.35).coerceAtLeast(0.4)
            FsrsRating.HARD -> (s * (1.0 + 0.25 * (1.0 - retrievability + 0.45))).coerceAtMost(MAX_INTERVAL_DAYS)
            FsrsRating.GOOD -> {
                val growth = 1.0 + (11.0 - nextDifficulty) * 0.16 * (s.pow(-0.12)) * (1.0 + 0.45 * (1.0 - retrievability))
                (s * growth).coerceAtLeast(s + 1.0).coerceAtMost(MAX_INTERVAL_DAYS)
            }
            FsrsRating.EASY -> {
                val growth = 1.45 + (11.0 - nextDifficulty) * 0.22 * (s.pow(-0.10)) * (1.0 + 0.5 * (1.0 - retrievability))
                (s * growth).coerceAtLeast(s + 2.0).coerceAtMost(MAX_INTERVAL_DAYS)
            }
        }

        val intervalDays = if (rating == FsrsRating.AGAIN) {
            TEN_MIN_MS.toDouble() / DAY_MS
        } else {
            nextStability.coerceIn(1.0, MAX_INTERVAL_DAYS)
        }
        val nextMs = if (rating == FsrsRating.AGAIN) {
            nowEpochMs + TEN_MIN_MS
        } else {
            nowEpochMs + (intervalDays * DAY_MS).toLong()
        }

        return FsrsReviewResult(
            stabilityDays = nextStability,
            difficulty = nextDifficulty,
            intervalDays = intervalDays,
            nextReviewEpochMs = nextMs
        )
    }

    fun formatIntervalLabel(
        rating: FsrsRating,
        result: FsrsReviewResult,
        nowEpochMs: Long,
        language: AppLanguage
    ): String {
        val deltaMs = (result.nextReviewEpochMs - nowEpochMs).coerceAtLeast(TEN_MIN_MS)
        if (rating == FsrsRating.AGAIN || deltaMs < DAY_MS) {
            val mins = (deltaMs / 60_000L).coerceAtLeast(1L)
            return if (language == AppLanguage.TURKISH) "$mins dk" else "${mins}m"
        }
        val days = (deltaMs.toDouble() / DAY_MS.toDouble()).roundToInt().coerceAtLeast(1)
        return when {
            days >= 60 -> {
                val months = (days / 30.0).roundToInt().coerceAtLeast(1)
                if (language == AppLanguage.TURKISH) "$months ay" else "${months}mo"
            }
            else -> if (language == AppLanguage.TURKISH) "$days g" else "${days}d"
        }
    }

    fun previewLabels(
        card: VocabCardEntity,
        nowEpochMs: Long,
        language: AppLanguage
    ): Map<FsrsRating, String> = FsrsRating.entries.associateWith { rating ->
        val res = review(
            currentStability = card.fsrsStability,
            currentDifficulty = card.fsrsDifficulty,
            nextReviewEpochMs = card.nextReviewEpochMs,
            rating = rating,
            nowEpochMs = nowEpochMs
        )
        formatIntervalLabel(rating, res, nowEpochMs, language)
    }
}
