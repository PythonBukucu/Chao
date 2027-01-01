package com.chao.mandarin.data.repository

import android.content.Context
import com.chao.mandarin.core.chinese.CedictParser
import com.chao.mandarin.core.chinese.DictionaryEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.zip.GZIPInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline Simplified CC-CEDICT (121K+ entries) + HSK 1 TR/EN merged dictionary repository.
 * Loads lazily once on Dispatchers.IO and serves instant lookups (< 1 ms warm).
 */
@Singleton
class DictionaryRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val hsk1CurriculumRepository: Hsk1CurriculumRepository
) {
    private val loadMutex = Mutex()

    @Volatile
    private var cedictIndex: Map<String, DictionaryEntry> = emptyMap()

    @Volatile
    private var isLoaded: Boolean = false

    val hskUnits: List<HskUnitInfo> get() = hsk1CurriculumRepository.units
    val hskWords: List<HskVocabItem> get() = hsk1CurriculumRepository.words

    suspend fun ensureLoaded() {
        if (isLoaded) return
        loadMutex.withLock {
            if (isLoaded) return
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(ASSET_NAME).use { raw ->
                        GZIPInputStream(raw).use { gzip ->
                            CedictParser.parseTsvStream(gzip)
                        }
                    }
                }.getOrDefault(emptyMap())
            }
            cedictIndex = parsed
            isLoaded = true
        }
    }

    fun entryCount(): Int = cedictIndex.size

    fun lookupInstant(simplified: String): DictionaryEntry? =
        CedictParser.lookupMerged(cedictIndex, hsk1CurriculumRepository::lookup, simplified)

    suspend fun lookup(simplified: String): DictionaryEntry? {
        ensureLoaded()
        return lookupInstant(simplified)
    }

    suspend fun search(query: String, limit: Int = 30): List<DictionaryEntry> {
        ensureLoaded()
        return withContext(Dispatchers.Default) {
            CedictParser.search(
                cedict = cedictIndex,
                hskWords = hsk1CurriculumRepository.words,
                query = query,
                limit = limit
            )
        }
    }

    fun wordsForHskUnit(unitNumber: Int?): List<DictionaryEntry> {
        val items = if (unitNumber == null) hsk1CurriculumRepository.words
        else hsk1CurriculumRepository.wordsForUnit(unitNumber)
        return items.map { item ->
            val ccGloss = cedictIndex[item.simplified]?.englishGloss
            DictionaryEntry(
                simplified = item.simplified,
                pinyin = item.pinyin,
                englishGloss = ccGloss ?: item.meaningEn,
                turkishGloss = item.meaningTr,
                hskLevel = 1
            )
        }
    }

    companion object {
        private const val ASSET_NAME = "cedict_simplified.tsv.gz"
    }
}
