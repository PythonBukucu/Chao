package com.chao.mandarin.core.chinese

import com.chao.mandarin.domain.model.CharPronunciationScore
import com.chao.mandarin.domain.model.ChineseSegment

data class RawSegmentInput(
    val hanzi: String,
    val pinyin: String = "",
    val glossTr: String = "",
    val glossEn: String = ""
)

/**
 * Normalizes LLM-produced Chinese segments:
 * - Converts numbered Pinyin (including concatenated forms like "huo3che1piao4" or "lv4cha2") to diacritics.
 * - Splits attached punctuation into standalone punctuation segments.
 * - Populates lexicalTones and fills missing TR/EN glosses from [MandarinMiniLexicon].
 * - Preserves Lane 1 acoustic/F0 [CharPronunciationScore]s when Lane 3 enriches word segments.
 */
object ChineseSegmentNormalizer {

    private val numberedSyllableRegex = Regex("([a-zA-ZüÜ:]+[1-5])")
    private val whitespaceRegex = Regex("\\s+")

    fun normalizeSegments(
        fullHanzi: String,
        rawSegments: List<RawSegmentInput>
    ): List<ChineseSegment> {
        val cleanedText = fullHanzi.trim()
        if (rawSegments.isEmpty()) {
            return MandarinMiniLexicon.segmentOffline(cleanedText)
        }

        val normalized = mutableListOf<ChineseSegment>()
        for (raw in rawSegments) {
            val segText = raw.hanzi.trim()
            if (segText.isEmpty()) continue

            // Split leading/trailing/embedded punctuation while keeping Hanzi chunks together
            val chunks = splitPunctuationChunks(segText)
            val hanziChunkCount = chunks.count { !it.second }
            for ((chunk, isPunct) in chunks) {
                if (isPunct) {
                    normalized.add(ChineseSegment(hanzi = chunk, pinyin = "", isPunctuation = true))
                } else {
                    val lex = MandarinMiniLexicon.lookup(chunk)
                    val formattedPinyin = if (hanziChunkCount == 1 && raw.pinyin.isNotBlank()) {
                        normalizePinyinString(raw.pinyin)
                    } else {
                        lex?.pinyin ?: normalizePinyinString(raw.pinyin)
                    }
                    val tones = resolveLexicalTones(chunk, raw.pinyin, formattedPinyin, lex)
                    normalized.add(
                        ChineseSegment(
                            hanzi = chunk,
                            pinyin = formattedPinyin.ifBlank { lex?.pinyin.orEmpty() },
                            lexicalTones = tones,
                            glossTr = raw.glossTr.ifBlank { lex?.glossTr.orEmpty() },
                            glossEn = raw.glossEn.ifBlank { lex?.glossEn.orEmpty() }
                        )
                    )
                }
            }
        }

        val expectedHanzi = stripNonContentChars(cleanedText)
        val coveredHanzi = stripNonContentChars(normalized.joinToString("") { it.hanzi })
        return if (normalized.isEmpty() || (expectedHanzi.isNotEmpty() && coveredHanzi != expectedHanzi)) {
            MandarinMiniLexicon.segmentOffline(cleanedText)
        } else {
            normalized
        }
    }

    fun normalizePinyinString(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val tokens = trimmed.split(whitespaceRegex).filter { it.isNotBlank() }
        return tokens.joinToString(" ") { token ->
            if (numberedSyllableRegex.containsMatchIn(token)) {
                numberedSyllableRegex.replace(token) { match ->
                    PinyinToneUtils.numberedToDiacritic(match.value)
                }
            } else {
                token
            }
        }
    }

    /**
     * Copies per-character acoustic/F0 [CharPronunciationScore]s from [scoredSegments] onto
     * [enrichedSegments] sequentially so Lane 3 gloss enrichment never erases Lane 1 scoring.
     */
    fun mergePreservingCharScores(
        scoredSegments: List<ChineseSegment>,
        enrichedSegments: List<ChineseSegment>
    ): List<ChineseSegment> {
        val scoreQueue = scoredSegments
            .filter { !it.isPunctuation }
            .flatMap { it.charScores }
        if (scoreQueue.isEmpty()) return enrichedSegments

        var cursor = 0
        return enrichedSegments.map { seg ->
            if (seg.isPunctuation || seg.hanzi.isBlank()) {
                seg
            } else {
                val attached = ArrayList<CharPronunciationScore>(seg.hanzi.length)
                for (ch in seg.hanzi) {
                    val candidate = scoreQueue.getOrNull(cursor)
                    if (candidate != null && candidate.char == ch) {
                        attached.add(candidate)
                        cursor++
                    } else {
                        val lookAhead = (cursor until minOf(scoreQueue.size, cursor + 3))
                            .firstOrNull { scoreQueue[it].char == ch }
                        if (lookAhead != null) {
                            attached.add(scoreQueue[lookAhead])
                            cursor = lookAhead + 1
                        } else if (candidate != null) {
                            attached.add(candidate)
                            cursor++
                        }
                    }
                }
                seg.copy(charScores = attached)
            }
        }
    }

    private fun resolveLexicalTones(
        hanzi: String,
        rawPinyin: String,
        formattedPinyin: String,
        lexEntry: LexiconEntry?
    ): List<Int> {
        if (lexEntry != null && lexEntry.lexicalTones.size == hanzi.length) {
            return lexEntry.lexicalTones
        }

        // Try numbered syllable extraction (e.g., "huo3che1piao4")
        val numberedMatches = numberedSyllableRegex.findAll(rawPinyin).map {
            PinyinToneUtils.extractToneNumber(it.value)
        }.toList()
        if (numberedMatches.size == hanzi.length) {
            return numberedMatches
        }

        // Try whitespace-separated diacritic syllables
        val diacriticTokens = formattedPinyin.split(whitespaceRegex).filter { it.isNotBlank() }
        if (diacriticTokens.size == hanzi.length) {
            return diacriticTokens.map(PinyinToneUtils::extractToneNumber)
        }

        // Fallback: per-char mini-lexicon lookup
        return hanzi.map { ch ->
            MandarinMiniLexicon.lookup(ch.toString())?.lexicalTones?.firstOrNull()
                ?: if (hanzi.length == 1 && formattedPinyin.isNotBlank()) {
                    PinyinToneUtils.extractToneNumber(formattedPinyin)
                } else {
                    5
                }
        }
    }

    private fun splitPunctuationChunks(text: String): List<Pair<String, Boolean>> {
        val out = mutableListOf<Pair<String, Boolean>>()
        val buffer = StringBuilder()
        for (ch in text) {
            if (ch.isWhitespace()) {
                if (buffer.isNotEmpty()) {
                    out.add(buffer.toString() to false)
                    buffer.clear()
                }
            } else if (MandarinMiniLexicon.isPunctuation(ch)) {
                if (buffer.isNotEmpty()) {
                    out.add(buffer.toString() to false)
                    buffer.clear()
                }
                out.add(ch.toString() to true)
            } else {
                buffer.append(ch)
            }
        }
        if (buffer.isNotEmpty()) {
            out.add(buffer.toString() to false)
        }
        return out
    }

    private fun stripNonContentChars(text: String): String =
        text.filter { !it.isWhitespace() && !MandarinMiniLexicon.isPunctuation(it) }
}
