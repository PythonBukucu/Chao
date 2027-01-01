package com.chao.mandarin.core.chinese

/**
 * Pure Kotlin utilities for converting and inspecting Mandarin Pinyin tone marks.
 */
object PinyinToneUtils {

    private val toneTable: Map<Char, String> = mapOf(
        'a' to "āáǎàa",
        'e' to "ēéěèe",
        'i' to "īíǐìi",
        'o' to "ōóǒòo",
        'u' to "ūúǔùu",
        'ü' to "ǖǘǚǜü",
        'A' to "ĀÁǍÀA",
        'E' to "ĒÉĚÈE",
        'I' to "ĪÍǏÌI",
        'O' to "ŌÓǑÒO",
        'U' to "ŪÚǓÙU",
        'Ü' to "ǕǗǙǛÜ"
    )

    private val diacriticToInfo: Map<Char, Pair<Char, Int>> = buildMap {
        for ((base, variants) in toneTable) {
            for (index in 0..3) {
                put(variants[index], base to (index + 1))
            }
        }
    }

    /**
     * Converts numbered Pinyin (e.g. "ni3", "lv3", "lu:4", "Ta1", "ma5")
     * to diacritic Pinyin (e.g. "nǐ", "lǚ", "lǜ", "Tā", "ma").
     */
    fun numberedToDiacritic(syllable: String): String {
        val trimmed = syllable.trim()
        if (trimmed.isEmpty()) return trimmed

        // Normalize v / u: to ü (preserving case)
        val normalized = trimmed
            .replace("u:", "ü")
            .replace("U:", "Ü")
            .replace("v", "ü")
            .replace("V", "Ü")

        val lastChar = normalized.last()
        val tone = if (lastChar in '1'..'5') lastChar.digitToInt() else return normalized
        val body = normalized.dropLast(1)
        if (tone == 5 || body.isEmpty()) return body

        val markIndex = findToneMarkIndex(body) ?: return body
        val vowel = body[markIndex]
        val marked = toneTable[vowel]?.getOrNull(tone - 1) ?: return body
        return buildString(body.length) {
            append(body, 0, markIndex)
            append(marked)
            append(body, markIndex + 1, body.length)
        }
    }

    /**
     * Extracts tone number 1..4 from either diacritic or numbered Pinyin.
     * Returns 5 for neutral/unmarked syllables.
     */
    fun extractToneNumber(syllable: String): Int {
        val trimmed = syllable.trim()
        if (trimmed.isEmpty()) return 5

        val last = trimmed.last()
        if (last in '1'..'5') return last.digitToInt()

        for (ch in trimmed) {
            val info = diacriticToInfo[ch]
            if (info != null) return info.second
        }
        return 5
    }

    /**
     * Removes tone marks or trailing tone digits while preserving base letters (including ü).
     */
    fun stripToneMarks(syllable: String): String {
        val trimmed = syllable.trim()
            .replace("u:", "ü")
            .replace("U:", "Ü")
            .replace("v", "ü")
            .replace("V", "Ü")
        if (trimmed.isEmpty()) return trimmed

        val withoutDigit = if (trimmed.last() in '1'..'5') trimmed.dropLast(1) else trimmed
        return buildString(withoutDigit.length) {
            for (ch in withoutDigit) {
                append(diacriticToInfo[ch]?.first ?: ch)
            }
        }
    }

    /**
     * Standard Mandarin Pinyin tone placement rules:
     * 1. 'a' or 'e' always takes the tone mark.
     * 2. In 'ou', 'o' takes the mark.
     * 3. Otherwise, the last vowel takes the mark (e.g. "liu" -> u, "gui" -> i).
     */
    private fun findToneMarkIndex(body: String): Int? {
        val lower = body.lowercase()
        val aIdx = lower.indexOf('a')
        if (aIdx >= 0) return aIdx
        val eIdx = lower.indexOf('e')
        if (eIdx >= 0) return eIdx
        val ouIdx = lower.indexOf("ou")
        if (ouIdx >= 0) return ouIdx

        val vowels = setOf('o', 'u', 'i', 'ü')
        for (i in lower.lastIndex downTo 0) {
            if (lower[i] in vowels) return i
        }
        return null
    }
}
