package com.chao.mandarin.data.repository

import com.chao.mandarin.data.local.db.MistakeDao
import com.chao.mandarin.data.local.db.MistakeLogEntity
import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.data.local.db.VocabDao
import com.chao.mandarin.domain.usecase.FsrsRating
import com.chao.mandarin.domain.usecase.FsrsScheduler
import javax.inject.Inject
import javax.inject.Singleton

data class TonePairStat(
    val pair: String,
    val occurrences: Int
)

data class LearnerMemorySnapshot(
    val targetVocab: List<String>,
    val dueVocabCount: Int,
    val starredCount: Int,
    val hsk1MasteredCount: Int,
    val totalHsk1Count: Int,
    val topTonePairs: List<TonePairStat>,
    val weakChars: List<String>,
    val recurringGrammarNotes: List<String>,
    val promptBlock: String
)

/**
 * Pure-Kotlin builder turning local Room FSRS vocabulary & mistake logs into a compact,
 * token-efficient learner memory block injected into Role Play prompts (i+1 personalization).
 */
object MemoryContextBuilder {
    private const val MAX_TARGET_VOCAB = 5
    private const val MAX_PROMPT_CHARS = 350

    fun build(
        starredCards: List<VocabCardEntity>,
        mistakes: List<MistakeLogEntity>,
        hsk1Words: List<HskVocabItem>,
        nowEpochMs: Long
    ): LearnerMemorySnapshot {
        val hsk1Set = hsk1Words.map { it.simplified }.toSet()
        val dueCards = starredCards
            .filter { it.nextReviewEpochMs <= nowEpochMs }
            .sortedBy { it.nextReviewEpochMs }
        val recentStarred = starredCards.sortedByDescending { it.createdAtEpochMs }
        val knownSet = starredCards.map { it.simplified }.toSet()

        val targets = LinkedHashSet<String>(MAX_TARGET_VOCAB)
        dueCards.forEach { if (targets.size < MAX_TARGET_VOCAB) targets.add(it.simplified) }
        recentStarred.forEach { if (targets.size < MAX_TARGET_VOCAB) targets.add(it.simplified) }
        if (targets.size < MAX_TARGET_VOCAB) {
            hsk1Words.forEach { item ->
                if (targets.size < MAX_TARGET_VOCAB && item.simplified !in knownSet) {
                    targets.add(item.simplified)
                }
            }
        }

        val masteredHsk1 = starredCards.count { it.simplified in hsk1Set && it.fsrsStability >= 7.0 }

        val topTonePairs = mistakes
            .mapNotNull { m -> m.toneErrorPair?.takeIf { it.isNotBlank() }?.let { it to m.occurrences } }
            .groupBy { it.first }
            .map { (pair, items) -> TonePairStat(pair, items.sumOf { it.second }) }
            .sortedByDescending { it.occurrences }
            .take(4)

        val weakChars = mistakes
            .filter { it.category == "tone" && it.targetText.isNotBlank() }
            .groupBy { it.targetText }
            .mapValues { (_, items) -> items.sumOf { it.occurrences } }
            .entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key }

        val recurringGrammar = mistakes
            .filter { it.category == "grammar" || it.category == "naturalness" }
            .sortedByDescending { it.occurrences * 10L + (it.lastSeenEpochMs / 10_000_000L) }
            .map { it.noteEn.ifBlank { it.targetText }.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)

        val hasPersonalData = starredCards.isNotEmpty() || mistakes.isNotEmpty()
        val promptBlock = if (!hasPersonalData) {
            ""
        } else {
            buildString {
                if (targets.isNotEmpty()) append("Target words: ${targets.joinToString(", ")}\n")
                if (topTonePairs.isNotEmpty()) {
                    append("Tone pitfalls: ${topTonePairs.joinToString(", ") { "${it.pair}×${it.occurrences}" }}\n")
                }
                if (weakChars.isNotEmpty()) append("Weak chars: ${weakChars.joinToString(" ")}\n")
                if (recurringGrammar.isNotEmpty()) {
                    append("Grammar watch: ${recurringGrammar.joinToString("; ")}")
                }
            }.trim().take(MAX_PROMPT_CHARS)
        }

        return LearnerMemorySnapshot(
            targetVocab = targets.toList(),
            dueVocabCount = dueCards.size,
            starredCount = starredCards.size,
            hsk1MasteredCount = masteredHsk1,
            totalHsk1Count = hsk1Words.size,
            topTonePairs = topTonePairs,
            weakChars = weakChars,
            recurringGrammarNotes = recurringGrammar,
            promptBlock = promptBlock
        )
    }
}

@Singleton
class MemoryRepository @Inject constructor(
    private val vocabDao: VocabDao,
    private val mistakeDao: MistakeDao,
    private val hsk1CurriculumRepository: Hsk1CurriculumRepository
) {
    suspend fun getMemorySnapshot(nowEpochMs: Long = System.currentTimeMillis()): LearnerMemorySnapshot {
        val allCards = vocabDao.getAllCards()
        val starred = allCards.filter { it.starred }
        val mistakes = mistakeDao.getRecentMistakes(limit = 60)
        return MemoryContextBuilder.build(
            starredCards = starred,
            mistakes = mistakes,
            hsk1Words = hsk1CurriculumRepository.words,
            nowEpochMs = nowEpochMs
        )
    }

    suspend fun buildPromptMemoryBlock(): String = getMemorySnapshot().promptBlock

    suspend fun recordMistake(
        sessionId: String,
        category: String,
        targetText: String,
        toneErrorPair: String? = null,
        noteTr: String = "",
        noteEn: String = ""
    ) {
        val cleanTarget = targetText.trim()
        if (cleanTarget.isEmpty()) return
        val now = System.currentTimeMillis()
        val existing = mistakeDao.findMistakesByCategoryAndTarget(category, cleanTarget)
            .firstOrNull { it.toneErrorPair == toneErrorPair }

        if (existing != null) {
            mistakeDao.insertMistake(
                existing.copy(
                    sessionId = sessionId,
                    occurrences = existing.occurrences + 1,
                    noteTr = noteTr.ifBlank { existing.noteTr },
                    noteEn = noteEn.ifBlank { existing.noteEn },
                    lastSeenEpochMs = now
                )
            )
        } else {
            mistakeDao.insertMistake(
                MistakeLogEntity(
                    sessionId = sessionId,
                    category = category,
                    targetText = cleanTarget,
                    toneErrorPair = toneErrorPair,
                    noteTr = noteTr,
                    noteEn = noteEn,
                    occurrences = 1,
                    lastSeenEpochMs = now
                )
            )
        }
    }

    suspend fun reviewVocabCard(
        simplified: String,
        rating: FsrsRating,
        nowEpochMs: Long = System.currentTimeMillis()
    ): VocabCardEntity? {
        val existing = vocabDao.getCard(simplified) ?: return null
        val result = FsrsScheduler.review(
            currentStability = existing.fsrsStability,
            currentDifficulty = existing.fsrsDifficulty,
            nextReviewEpochMs = existing.nextReviewEpochMs,
            rating = rating,
            nowEpochMs = nowEpochMs
        )
        val updated = existing.copy(
            fsrsStability = result.stabilityDays,
            fsrsDifficulty = result.difficulty,
            nextReviewEpochMs = result.nextReviewEpochMs
        )
        vocabDao.upsertCard(updated)
        return updated
    }

    suspend fun dismissMistakeTarget(targetText: String) {
        mistakeDao.deleteMistakesForTarget(targetText)
    }
}
