package com.chao.mandarin.core.chinese

import org.junit.Assert.assertEquals
import org.junit.Test

class PinyinToneUtilsTest {

    @Test
    fun `numberedToDiacritic converts standard tones and preserves case`() {
        assertEquals("nǐ", PinyinToneUtils.numberedToDiacritic("ni3"))
        assertEquals("hǎo", PinyinToneUtils.numberedToDiacritic("hao3"))
        assertEquals("guó", PinyinToneUtils.numberedToDiacritic("guo2"))
        assertEquals("liú", PinyinToneUtils.numberedToDiacritic("liu2"))
        assertEquals("guì", PinyinToneUtils.numberedToDiacritic("gui4"))
        assertEquals("Tā", PinyinToneUtils.numberedToDiacritic("Ta1"))
        assertEquals("Zhōng", PinyinToneUtils.numberedToDiacritic("Zhong1"))
        assertEquals("ma", PinyinToneUtils.numberedToDiacritic("ma5"))
        assertEquals("baba", PinyinToneUtils.numberedToDiacritic("baba"))
    }

    @Test
    fun `numberedToDiacritic handles u-umlaut variants`() {
        assertEquals("lǚ", PinyinToneUtils.numberedToDiacritic("lv3"))
        assertEquals("lǜ", PinyinToneUtils.numberedToDiacritic("lu:4"))
        assertEquals("nǚ", PinyinToneUtils.numberedToDiacritic("nü3"))
    }

    @Test
    fun `extractToneNumber works for diacritic numbered and neutral`() {
        assertEquals(1, PinyinToneUtils.extractToneNumber("mā"))
        assertEquals(2, PinyinToneUtils.extractToneNumber("má"))
        assertEquals(3, PinyinToneUtils.extractToneNumber("nǐ"))
        assertEquals(4, PinyinToneUtils.extractToneNumber("shì"))
        assertEquals(5, PinyinToneUtils.extractToneNumber("ma"))
        assertEquals(3, PinyinToneUtils.extractToneNumber("hao3"))
        assertEquals(5, PinyinToneUtils.extractToneNumber("de5"))
    }

    @Test
    fun `stripToneMarks removes tone marks and digits while keeping umlaut`() {
        assertEquals("ni", PinyinToneUtils.stripToneMarks("nǐ"))
        assertEquals("lü", PinyinToneUtils.stripToneMarks("lǚ"))
        assertEquals("zhong", PinyinToneUtils.stripToneMarks("zhong1"))
        assertEquals("guó".replace("ó", "o"), PinyinToneUtils.stripToneMarks("guó"))
    }
}
