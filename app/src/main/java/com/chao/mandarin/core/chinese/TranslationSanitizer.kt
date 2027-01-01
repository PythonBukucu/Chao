package com.chao.mandarin.core.chinese

import com.chao.mandarin.domain.model.AppLanguage

/**
 * Prevents Chinese Hanzi from leaking into sentence/suggestion translation slots
 * (e.g., when an LLM confuses short JSON keys or echoes the source Mandarin text).
 */
object TranslationSanitizer {
    private val parenCjkRegex = Regex("""[（(][\s\u4E00-\u9FFF\u3400-\u4DBF\uF900-\uFAFF，。！？、；：·]+[)）]""")
    private val leadingCjkPrefixRegex = Regex("""^[\s\u4E00-\u9FFF\u3400-\u4DBF\uF900-\uFAFF，。！？、；：·]+[—–\-:：]\s*""")

    fun containsCjk(text: String): Boolean = text.any { isCjkChar(it) }

    fun isCjkChar(c: Char): Boolean =
        c in '\u4E00'..'\u9FFF' ||
            c in '\u3400'..'\u4DBF' ||
            c in '\uF900'..'\uFAFF'

    /**
     * Cleans a sentence-level translation (Turkish or English).
     * Returns empty string when the value is blank, equals [sourceHanzi],
     * still contains CJK characters after stripping incidental CJK wrappers,
     * or has fewer than 2 non-CJK letters.
     */
    fun sanitizeSentenceTranslation(raw: String, sourceHanzi: String = ""): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val cleanSource = sourceHanzi.trim()
        if (cleanSource.isNotEmpty() && trimmed == cleanSource) return ""
        if (!containsCjk(trimmed)) {
            return if (hasEnoughNonCjkLetters(trimmed)) trimmed else ""
        }

        val cleaned = trimmed
            .replace(parenCjkRegex, " ")
            .replace(leadingCjkPrefixRegex, "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()

        if (cleaned.isEmpty()) return ""
        if (containsCjk(cleaned)) return ""
        if (!hasEnoughNonCjkLetters(cleaned)) return ""
        return cleaned
    }

    fun selectCleanTranslation(
        tr: String,
        en: String,
        language: AppLanguage,
        sourceHanzi: String = ""
    ): String {
        val cleanTr = sanitizeSentenceTranslation(tr, sourceHanzi)
        val cleanEn = sanitizeSentenceTranslation(en, sourceHanzi)
        return when (language) {
            AppLanguage.TURKISH -> cleanTr.ifBlank { cleanEn }
            AppLanguage.ENGLISH -> cleanEn.ifBlank { cleanTr }
        }
    }

    private fun hasEnoughNonCjkLetters(text: String): Boolean =
        text.count { it.isLetter() && !isCjkChar(it) } >= 2
}
