package com.chao.mandarin.core.chinese

import com.chao.mandarin.data.repository.HskVocabItem
import com.chao.mandarin.domain.model.AppLanguage
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

data class DictionaryEntry(
    val simplified: String,
    val pinyin: String,
    val englishGloss: String,
    val turkishGloss: String = "",
    val hskLevel: Int? = null
) {
    fun localizedMeaning(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> turkishGloss.ifBlank { englishGloss }
        AppLanguage.ENGLISH -> englishGloss.ifBlank { turkishGloss }
    }
}

/**
 * Pure-Kotlin Simplified CC-CEDICT TSV parser and fast offline searcher (< 15 ms typical).
 */
object CedictParser {

    fun parseTsvStream(input: InputStream): Map<String, DictionaryEntry> {
        val map = HashMap<String, DictionaryEntry>(128_000)
        BufferedReader(InputStreamReader(input, Charsets.UTF_8), 32 * 1024).use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                val firstTab = line.indexOf('\t')
                if (firstTab <= 0) continue
                val secondTab = line.indexOf('\t', firstTab + 1)
                if (secondTab <= firstTab) continue

                val simp = line.substring(0, firstTab)
                val pinyin = line.substring(firstTab + 1, secondTab)
                val eng = line.substring(secondTab + 1)
                map[simp] = DictionaryEntry(
                    simplified = simp,
                    pinyin = pinyin,
                    englishGloss = eng
                )
            }
        }
        return map
    }

    fun lookupMerged(
        cedict: Map<String, DictionaryEntry>,
        hskLookup: (String) -> HskVocabItem?,
        simplified: String
    ): DictionaryEntry? {
        val clean = simplified.trim()
        if (clean.isEmpty()) return null

        val hsk = hskLookup(clean)
        val mini = MandarinMiniLexicon.lookup(clean)
        val cc = cedict[clean]
        if (hsk == null && mini == null && cc == null) return null

        return DictionaryEntry(
            simplified = clean,
            pinyin = hsk?.pinyin ?: mini?.pinyin ?: cc?.pinyin.orEmpty(),
            englishGloss = cc?.englishGloss?.ifBlank { null }
                ?: hsk?.meaningEn
                ?: mini?.glossEn.orEmpty(),
            turkishGloss = hsk?.meaningTr ?: mini?.glossTr.orEmpty(),
            hskLevel = if (hsk != null) 1 else null
        )
    }

    /**
     * Multi-key offline search:
     * 1. Exact Simplified Hanzi
     * 2. Prefix Hanzi
     * 3. Tone-stripped Pinyin (no spaces)
     * 4. Turkish / English substring match
     * Prioritizes HSK 1 curated words before scanning CC-CEDICT so beginner queries stay crisp.
     */
    fun search(
        cedict: Map<String, DictionaryEntry>,
        hskWords: List<HskVocabItem>,
        query: String,
        limit: Int = 30
    ): List<DictionaryEntry> {
        val q = query.trim()
        if (q.isEmpty() || limit <= 0) return emptyList()

        val qLower = q.lowercase()
        val isAsciiQuery = qLower.all { it.code < 128 }
        val qPinyinCompact = PinyinToneUtils.stripToneMarks(qLower).replace(" ", "").replace("'", "")
        val hasCjk = q.any { it.code in 0x4E00..0x9FFF }

        val exact = mutableListOf<DictionaryEntry>()
        val prefix = mutableListOf<DictionaryEntry>()
        val pinyinMatches = mutableListOf<DictionaryEntry>()
        val exactGlossMatches = mutableListOf<DictionaryEntry>()
        val glossMatches = mutableListOf<DictionaryEntry>()
        var glossSorted = false
        val seen = HashSet<String>(limit * 2)

        fun tryAdd(bucket: MutableList<DictionaryEntry>, entry: DictionaryEntry) {
            if (seen.add(entry.simplified)) bucket.add(entry)
        }

        // Pass 1: HSK 1 curated catalog (instant TR + EN + tones)
        for (item in hskWords) {
            val ccGloss = cedict[item.simplified]?.englishGloss
            val merged = DictionaryEntry(
                simplified = item.simplified,
                pinyin = item.pinyin,
                englishGloss = ccGloss ?: item.meaningEn,
                turkishGloss = item.meaningTr,
                hskLevel = 1
            )
            if (item.simplified == q) {
                tryAdd(exact, merged)
            } else if (hasCjk && item.simplified.startsWith(q)) {
                tryAdd(prefix, merged)
            } else if (!hasCjk) {
                val pinMatch = matchCompactPinyin(item.pinyin, qPinyinCompact)
                when {
                    pinMatch == 2 -> tryAdd(exact, merged)
                    pinMatch == 1 -> tryAdd(pinyinMatches, merged)
                    hasExactGlossTerm(item.meaningTr, qLower) || hasExactGlossTerm(merged.englishGloss, qLower) -> {
                        tryAdd(exactGlossMatches, merged)
                    }
                    item.meaningTr.contains(qLower, ignoreCase = true) ||
                        containsGloss(merged.englishGloss, qLower, isAsciiQuery) -> {
                        tryAdd(glossMatches, merged)
                    }
                }
            }
        }

        // Early exact lookup in CC-CEDICT for O(1) Hanzi hit
        if (hasCjk) {
            cedict[q]?.let { tryAdd(exact, it) }
        }

        // Pass 2: CC-CEDICT scan (always finish exact gloss scan so common English nouns are never buried)
        val maxCollect = limit * 2
        if (exact.size + prefix.size + pinyinMatches.size < maxCollect) {
            for (entry in cedict.values) {
                if (seen.isNotEmpty() && entry.simplified in seen) continue
                if (hasCjk) {
                    if (entry.simplified.startsWith(q)) {
                        tryAdd(prefix, entry)
                        if (exact.size + prefix.size >= maxCollect) break
                    }
                } else {
                    val pinMatch = matchCompactPinyin(entry.pinyin, qPinyinCompact)
                    if (pinMatch == 2) {
                        tryAdd(exact, entry)
                    } else if (pinMatch == 1) {
                        if (pinyinMatches.size < limit) tryAdd(pinyinMatches, entry)
                    } else if (containsGloss(entry.englishGloss, qLower, isAsciiQuery)) {
                        if (exactGlossMatches.size < limit && hasExactGlossTerm(entry.englishGloss, qLower)) {
                            tryAdd(exactGlossMatches, entry)
                        } else if (glossMatches.size < limit) {
                            tryAdd(glossMatches, entry)
                        } else {
                            if (!glossSorted) {
                                glossMatches.sortBy { it.englishGloss.length }
                                glossSorted = true
                            }
                            if (entry.englishGloss.length < glossMatches.last().englishGloss.length &&
                                seen.add(entry.simplified)
                            ) {
                                glossMatches[glossMatches.lastIndex] = entry
                                glossMatches.sortBy { it.englishGloss.length }
                            }
                        }
                    }
                    if (exact.size + pinyinMatches.size >= maxCollect) break
                }
            }
        }

        val combined = ArrayList<DictionaryEntry>(limit)
        for (bucket in listOf(exact, prefix, pinyinMatches, exactGlossMatches, glossMatches)) {
            for (e in bucket) {
                combined.add(e)
                if (combined.size >= limit) return combined
            }
        }
        return combined
    }

    private fun hasExactGlossTerm(gloss: String, qLower: String): Boolean {
        if (gloss.isEmpty()) return false
        var start = 0
        val len = gloss.length
        while (start < len) {
            var end = gloss.indexOf(';', start)
            if (end < 0) end = len
            var s = start
            var e = end
            while (s < e && gloss[s] <= ' ') s++
            while (e > s && gloss[e - 1] <= ' ') e--
            // Skip leading "(tag) " prefix such as "(loanword) coffee"
            if (s < e && gloss[s] == '(') {
                val close = gloss.indexOf(')', s)
                if (close in s until e) {
                    s = close + 1
                    while (s < e && gloss[s] <= ' ') s++
                }
            }
            // Strip trailing " (CL:...)" or " (...)" note
            if (s < e && gloss[e - 1] == ')') {
                val open = gloss.lastIndexOf('(', e - 1)
                if (open in (s + 1) until e) {
                    e = open
                    while (e > s && gloss[e - 1] <= ' ') e--
                }
            }
            if (e - s == qLower.length && gloss.regionMatches(s, qLower, 0, qLower.length, ignoreCase = true)) {
                return true
            }
            start = end + 1
        }
        return false
    }

    private fun containsGloss(haystack: String, needleLower: String, isAsciiNeedle: Boolean): Boolean {
        if (!isAsciiNeedle) return haystack.contains(needleLower, ignoreCase = true)
        val nLen = needleLower.length
        if (nLen == 0) return true
        val maxStart = haystack.length - nLen
        if (maxStart < 0) return false
        val firstLower = needleLower[0]
        val firstUpper = if (firstLower in 'a'..'z') (firstLower.code - 32).toChar() else firstLower
        var i = 0
        while (i <= maxStart) {
            val c0 = haystack[i]
            if (c0 == firstLower || c0 == firstUpper) {
                var matched = true
                var j = 1
                while (j < nLen) {
                    val hc = haystack[i + j]
                    val hLower = if (hc in 'A'..'Z') (hc.code + 32).toChar() else hc
                    if (hLower != needleLower[j]) {
                        matched = false
                        break
                    }
                    j++
                }
                if (matched) return true
            }
            i++
        }
        return false
    }

    /**
     * Zero-allocation tone-insensitive Pinyin matcher returning:
     * 2 = exact match, 1 = prefix match, 0 = no match.
     */
    private fun matchCompactPinyin(pinyin: String, qCompact: String): Int {
        if (qCompact.isEmpty()) return 0
        val pLen = pinyin.length
        val qLen = qCompact.length
        var i = 0
        var qi = 0
        while (i < pLen) {
            val raw = pinyin[i++]
            if (raw == ' ' || raw == '\'') continue
            if (qi == qLen) return 1
            if (foldPinyinChar(raw) != qCompact[qi]) return 0
            qi++
        }
        return if (qi == qLen) 2 else 0
    }

    private fun foldPinyinChar(ch: Char): Char = when (ch) {
        in 'A'..'Z' -> (ch.code + 32).toChar()
        'ā', 'á', 'ǎ', 'à', 'Ā', 'Á', 'Ǎ', 'À' -> 'a'
        'ē', 'é', 'ě', 'è', 'Ē', 'É', 'Ě', 'È' -> 'e'
        'ī', 'í', 'ǐ', 'ì', 'Ī', 'Í', 'Ǐ', 'Ì' -> 'i'
        'ō', 'ó', 'ǒ', 'ò', 'Ō', 'Ó', 'Ǒ', 'Ò' -> 'o'
        'ū', 'ú', 'ǔ', 'ù', 'Ū', 'Ú', 'Ǔ', 'Ù' -> 'u'
        'ǖ', 'ǘ', 'ǚ', 'ǜ', 'Ǖ', 'Ǘ', 'Ǚ', 'Ǜ', 'Ü' -> 'ü'
        else -> ch
    }
}
