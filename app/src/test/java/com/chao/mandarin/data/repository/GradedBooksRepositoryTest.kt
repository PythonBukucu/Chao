package com.chao.mandarin.data.repository

import com.chao.mandarin.core.chinese.TranslationSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GradedBooksRepositoryTest {

    @Test
    fun library_has10Hsk1And10Hsk2BooksWith10PagesEach() {
        val repo = GradedBooksRepository()
        val all = repo.getBooks()
        val hsk1 = repo.getBooks(1)
        val hsk2 = repo.getBooks(2)

        assertEquals(20, all.size)
        assertEquals(10, hsk1.size)
        assertEquals(10, hsk2.size)
        assertEquals(20, all.map { it.id }.distinct().size)

        all.forEach { book ->
            assertTrue("Blank titleHanzi on ${book.id}", book.titleHanzi.isNotBlank())
            assertTrue("Blank titlePinyin on ${book.id}", book.titlePinyin.isNotBlank())
            assertTrue("Blank titleTr on ${book.id}", book.titleTr.isNotBlank())
            assertTrue("Blank titleEn on ${book.id}", book.titleEn.isNotBlank())
            assertFalse("CJK leak in titleTr on ${book.id}", TranslationSanitizer.containsCjk(book.titleTr))
            assertFalse("CJK leak in titleEn on ${book.id}", TranslationSanitizer.containsCjk(book.titleEn))
            assertFalse("CJK leak in summaryTr on ${book.id}", TranslationSanitizer.containsCjk(book.summaryTr))
            assertFalse("CJK leak in summaryEn on ${book.id}", TranslationSanitizer.containsCjk(book.summaryEn))
            assertEquals("Book ${book.id} should have 10 pages", 10, book.pages.size)

            book.pages.forEachIndexed { idx, page ->
                assertEquals("Page numbering mismatch on ${book.id}", idx + 1, page.pageNumber)
                assertTrue("Blank hanzi on ${book.id} p${page.pageNumber}", page.hanzi.isNotBlank())
                assertTrue("Blank translationTr on ${book.id} p${page.pageNumber}", page.translationTr.isNotBlank())
                assertTrue("Blank translationEn on ${book.id} p${page.pageNumber}", page.translationEn.isNotBlank())
                assertFalse(
                    "CJK leak in translationTr on ${book.id} p${page.pageNumber}: ${page.translationTr}",
                    TranslationSanitizer.containsCjk(page.translationTr)
                )
                assertFalse(
                    "CJK leak in translationEn on ${book.id} p${page.pageNumber}: ${page.translationEn}",
                    TranslationSanitizer.containsCjk(page.translationEn)
                )
            }
        }
    }

    @Test
    fun segmentPageText_roundTripsAndHasPinyinForAllWords() {
        val repo = GradedBooksRepository()
        val missingPinyin = mutableListOf<String>()

        repo.getBooks().forEach { book ->
            book.pages.forEach { page ->
                val segs = repo.segmentPageText(page.hanzi, dictionaryRepository = null)
                assertTrue("Empty segments on ${book.id} p${page.pageNumber}", segs.isNotEmpty())
                val rebuilt = segs.joinToString("") { it.hanzi }
                val expected = page.hanzi.filterNot { it.isWhitespace() }
                assertEquals("Round-trip mismatch on ${book.id} p${page.pageNumber}", expected, rebuilt)
                segs.filterNot { it.isPunctuation }.forEach { seg ->
                    if (seg.pinyin.isBlank()) {
                        missingPinyin.add("${book.id} p${page.pageNumber}: '${seg.hanzi}'")
                    }
                }
            }
        }

        assertTrue(
            "Missing offline pinyin on ${missingPinyin.size} segments: ${missingPinyin.take(20)}",
            missingPinyin.isEmpty()
        )
    }
}
