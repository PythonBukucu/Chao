package com.chao.mandarin.core.chinese

import com.chao.mandarin.domain.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationSanitizerTest {

    @Test
    fun containsCjk_detectsSimplifiedAndExtensionChars() {
        assertTrue(TranslationSanitizer.containsCjk("你好！"))
        assertTrue(TranslationSanitizer.containsCjk("Merhaba 你好"))
        assertFalse(TranslationSanitizer.containsCjk("Merhaba! Nasılsın?"))
        assertFalse(TranslationSanitizer.containsCjk("Hello, how are you?"))
    }

    @Test
    fun sanitizeSentenceTranslation_rejectsPureCjkAndEchoedSource() {
        assertEquals("", TranslationSanitizer.sanitizeSentenceTranslation("火车票买了吗？", "火车票买了吗？"))
        assertEquals("", TranslationSanitizer.sanitizeSentenceTranslation("你想喝点什么？", "你好"))
        assertEquals("", TranslationSanitizer.sanitizeSentenceTranslation("   ", "你好"))
        assertEquals("", TranslationSanitizer.sanitizeSentenceTranslation("!", "你好"))
    }

    @Test
    fun sanitizeSentenceTranslation_stripsParentheticalAndLeadingCjk() {
        assertEquals(
            "Merhaba! (tren bileti)",
            TranslationSanitizer.sanitizeSentenceTranslation("Merhaba! (tren bileti)", "你好")
        )
        assertEquals(
            "Merhaba, nereye gidiyorsunuz?",
            TranslationSanitizer.sanitizeSentenceTranslation("你好！ — Merhaba, nereye gidiyorsunuz?", "你好！")
        )
        assertEquals(
            "Tren biletini aldın mı?",
            TranslationSanitizer.sanitizeSentenceTranslation("Tren biletini aldın mı?（火车票）", "火车票买了吗？")
        )
        // Mixed CJK inside sentence should be rejected to trigger repair
        assertEquals(
            "",
            TranslationSanitizer.sanitizeSentenceTranslation("Ben 火车票 aldım.", "火车票买了吗？")
        )
    }

    @Test
    fun selectCleanTranslation_fallsBackToCleanOtherLanguage() {
        assertEquals(
            "Have you bought the train ticket?",
            TranslationSanitizer.selectCleanTranslation(
                tr = "火车票买了吗？",
                en = "Have you bought the train ticket?",
                language = AppLanguage.TURKISH,
                sourceHanzi = "火车票买了吗？"
            )
        )
        assertEquals(
            "Tren biletini aldın mı?",
            TranslationSanitizer.selectCleanTranslation(
                tr = "Tren biletini aldın mı?",
                en = "火车票买了吗？",
                language = AppLanguage.ENGLISH,
                sourceHanzi = "火车票买了吗？"
            )
        )
        assertEquals(
            "",
            TranslationSanitizer.selectCleanTranslation(
                tr = "你好！",
                en = "你好！",
                language = AppLanguage.TURKISH,
                sourceHanzi = "你好！"
            )
        )
    }
}
