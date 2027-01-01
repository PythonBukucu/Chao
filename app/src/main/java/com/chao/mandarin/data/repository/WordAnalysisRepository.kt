package com.chao.mandarin.data.repository

import com.chao.mandarin.data.ai.SmartFreeLlmRouter
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.SecretStoreRepository
import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.data.local.db.VocabDao
import com.chao.mandarin.domain.model.WordAiAnalysis
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room-cached deep word analysis repository.
 * Stores serialized [WordAiAnalysis] JSON inside existing [VocabCardEntity.aiAnalysisJson]
 * (with starred=false for cache-only entries so the user's starred Review deck stays clean).
 */
@Singleton
class WordAnalysisRepository @Inject constructor(
    private val vocabDao: VocabDao,
    private val dictionaryRepository: DictionaryRepository,
    private val llmRouter: SmartFreeLlmRouter,
    private val preferencesRepository: AppPreferencesRepository,
    private val secretStoreRepository: SecretStoreRepository,
    private val json: Json
) {
    suspend fun getCached(simplified: String): WordAiAnalysis? {
        val raw = vocabDao.getCard(simplified.trim())?.aiAnalysisJson ?: return null
        return runCatching {
            json.decodeFromString(WordAiAnalysis.serializer(), raw).copy(cachedFromDb = true)
        }.getOrNull()
    }

    suspend fun analyzeWord(
        simplified: String,
        pinyinHint: String = "",
        sentenceContext: String = "",
        forceRefresh: Boolean = false
    ): Result<WordAiAnalysis> {
        val clean = simplified.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Empty word"))

        if (!forceRefresh) {
            getCached(clean)?.let { return Result.success(it) }
        }

        val dict = dictionaryRepository.lookup(clean)
        val prefs = preferencesRepository.preferences.first()
        val creds = secretStoreRepository.credentials.first()

        val result = llmRouter.generateWordAnalysis(
            providerMode = prefs.llmProvider,
            credentials = creds,
            simplified = clean,
            pinyinHint = pinyinHint.ifBlank { dict?.pinyin.orEmpty() },
            sentenceContext = sentenceContext,
            localGloss = dict?.let {
                listOf(it.turkishGloss, it.englishGloss).filter { g -> g.isNotBlank() }.joinToString(" / ")
            }.orEmpty()
        )

        result.onSuccess { analysis ->
            val existing = vocabDao.getCard(clean)
            val encoded = json.encodeToString(WordAiAnalysis.serializer(), analysis.copy(cachedFromDb = false))
            val updated = existing?.copy(
                aiAnalysisJson = encoded,
                pinyin = existing.pinyin.ifBlank { analysis.pinyin },
                meaningTr = existing.meaningTr.ifBlank { dict?.turkishGloss.orEmpty().ifBlank { analysis.coreMeaningTr } },
                meaningEn = existing.meaningEn.ifBlank { dict?.englishGloss.orEmpty().ifBlank { analysis.coreMeaningEn } }
            ) ?: VocabCardEntity(
                simplified = clean,
                pinyin = analysis.pinyin.ifBlank { dict?.pinyin.orEmpty() },
                meaningTr = dict?.turkishGloss.orEmpty().ifBlank { analysis.coreMeaningTr },
                meaningEn = dict?.englishGloss.orEmpty().ifBlank { analysis.coreMeaningEn },
                hskLevel = dict?.hskLevel ?: 1,
                exampleHanzi = sentenceContext,
                aiAnalysisJson = encoded,
                starred = false,
                createdAtEpochMs = System.currentTimeMillis()
            )
            vocabDao.upsertCard(updated)
        }

        return result
    }
}
