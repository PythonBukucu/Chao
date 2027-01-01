package com.chao.mandarin.core.chinese

/**
 * Resolves Mandarin surface (spoken) tones after applying canonical tone sandhi rules:
 * - 不 (bù) before tone 4 -> tone 2 (bú)
 * - 一 (yī) (non-ordinal, non-final) before tone 4 -> tone 2 (yí); before tone 1/2/3 -> tone 4 (yì)
 * - Third tone chains (3+3 -> 2+3, 3+3+3 -> 2+2+3)
 * - Half-third tone detection (tone 3 immediately before tone 1, 2, or 4)
 */
object ToneSandhiEngine {

    const val RULE_BU_SANDHI = "bu_sandhi"
    const val RULE_YI_BEFORE_T4 = "yi_before_t4"
    const val RULE_YI_BEFORE_T123 = "yi_before_t123"
    const val RULE_THIRD_TONE_SANDHI = "third_tone_sandhi"

    data class SyllableInput(
        val hanzi: Char,
        val lexicalTone: Int,
        val isOrdinalOrCounting: Boolean = false
    )

    data class ResolvedTone(
        val hanzi: Char,
        val lexicalTone: Int,
        val expectedSpokenTone: Int,
        val isHalfThird: Boolean = false,
        val sandhiRuleApplied: String? = null
    )

    fun resolvePhrase(syllables: List<SyllableInput>): List<ResolvedTone> {
        if (syllables.isEmpty()) return emptyList()

        val spokenTones = IntArray(syllables.size) { syllables[it].lexicalTone }
        val rules = arrayOfNulls<String>(syllables.size)

        // Pass 1: 不 and 一 lexical sandhi (before T3 chain check so T1/T4 shifts stay accurate)
        for (i in 0 until syllables.lastIndex) {
            val current = syllables[i]
            val next = syllables[i + 1]
            when {
                current.hanzi == '不' && current.lexicalTone == 4 && next.lexicalTone == 4 -> {
                    spokenTones[i] = 2
                    rules[i] = RULE_BU_SANDHI
                }

                current.hanzi == '一' &&
                    current.lexicalTone == 1 &&
                    !current.isOrdinalOrCounting &&
                    next.lexicalTone in 1..4 -> {
                    if (next.lexicalTone == 4) {
                        spokenTones[i] = 2
                        rules[i] = RULE_YI_BEFORE_T4
                    } else {
                        spokenTones[i] = 4
                        rules[i] = RULE_YI_BEFORE_T123
                    }
                }
            }
        }

        // Pass 2: Consecutive Tone 3 chains (3+3 -> 2+3, 3+3+3 -> 2+2+3)
        var i = 0
        while (i < syllables.size) {
            if (spokenTones[i] == 3) {
                var end = i
                while (end + 1 < syllables.size && spokenTones[end + 1] == 3) {
                    end++
                }
                if (end > i) {
                    for (j in i until end) {
                        spokenTones[j] = 2
                        rules[j] = RULE_THIRD_TONE_SANDHI
                    }
                }
                i = end + 1
            } else {
                i++
            }
        }

        // Pass 3: Half-third tone flag (surface T3 followed by T1, T2, or T4)
        return syllables.mapIndexed { idx, input ->
            val expected = spokenTones[idx]
            val nextExpected = spokenTones.getOrNull(idx + 1)
            val isHalfThird = expected == 3 && (nextExpected == 1 || nextExpected == 2 || nextExpected == 4)
            ResolvedTone(
                hanzi = input.hanzi,
                lexicalTone = input.lexicalTone,
                expectedSpokenTone = expected,
                isHalfThird = isHalfThird,
                sandhiRuleApplied = rules[idx]
            )
        }
    }
}
