package com.chao.mandarin.core.chinese

import com.chao.mandarin.data.repository.Hsk1CurriculumRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream

class CedictParserTest {

    @Test
    fun parseTsvStream_parsesValidLinesAndSkipsMalformed() {
        val tsv = """
            火车票	huǒ chē piào	train ticket
            invalid_line_without_tabs
            	missing_hanzi	gloss
            工程师	gōng chéng shī	engineer
        """.trimIndent()

        val parsed = CedictParser.parseTsvStream(ByteArrayInputStream(tsv.toByteArray(Charsets.UTF_8)))
        assertEquals(2, parsed.size)
        assertEquals("train ticket", parsed["火车票"]?.englishGloss)
        assertEquals("gōng chéng shī", parsed["工程师"]?.pinyin)
    }

    @Test
    fun lookupMerged_prefersHskGlossAndFallsBackToCedict() {
        val hsk = Hsk1CurriculumRepository()
        val cedict = mapOf(
            "你好" to DictionaryEntry("你好", "nǐ hǎo", "hello; hi"),
            "工程师" to DictionaryEntry("工程师", "gōng chéng shī", "engineer")
        )

        val nihao = CedictParser.lookupMerged(cedict, hsk::lookup, "你好")
        assertNotNull(nihao)
        assertEquals(1, nihao?.hskLevel)
        assertEquals("merhaba", nihao?.turkishGloss)
        assertEquals("hello; hi", nihao?.englishGloss)

        val engineer = CedictParser.lookupMerged(cedict, hsk::lookup, "工程师")
        assertNotNull(engineer)
        assertEquals(null, engineer?.hskLevel)
        assertEquals("engineer", engineer?.englishGloss)
    }

    @Test
    fun realAsset_loadsOver90kSimplifiedEntriesAndSearchesFast() {
        val assetFile = listOf(
            File("src/main/assets/cedict_simplified.tsv.gz"),
            File("app/src/main/assets/cedict_simplified.tsv.gz")
        ).firstOrNull { it.exists() }
        assertNotNull("cedict_simplified.tsv.gz asset must exist", assetFile)

        val entries = assetFile!!.inputStream().use { raw ->
            GZIPInputStream(raw).use { gzip ->
                CedictParser.parseTsvStream(gzip)
            }
        }
        assertTrue("Expected > 90,000 entries, got ${entries.size}", entries.size > 90_000)

        val hsk = Hsk1CurriculumRepository()
        val trainTicket = CedictParser.lookupMerged(entries, hsk::lookup, "火车票")
        assertNotNull(trainTicket)
        assertTrue(trainTicket!!.englishGloss.contains("train ticket", ignoreCase = true))

        val engineer = CedictParser.lookupMerged(entries, hsk::lookup, "工程师")
        assertNotNull(engineer)
        assertTrue(engineer!!.englishGloss.contains("engineer", ignoreCase = true))

        val coffee = CedictParser.lookupMerged(entries, hsk::lookup, "咖啡")
        assertNotNull(coffee)
        assertTrue(coffee!!.englishGloss.contains("coffee", ignoreCase = true))

        // Warm up JVM (both CJK and non-CJK paths) before timing searches
        CedictParser.search(entries, hsk.words, "你好", limit = 20)
        CedictParser.search(entries, hsk.words, "coffee", limit = 20)

        val t0 = System.nanoTime()
        val hanziHits = CedictParser.search(entries, hsk.words, "火车", limit = 20)
        val pinyinHits = CedictParser.search(entries, hsk.words, "huoche", limit = 20)
        val engHits = CedictParser.search(entries, hsk.words, "engineer", limit = 20)
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000.0

        assertTrue("Expected Hanzi hit for 火车", hanziHits.any { it.simplified.startsWith("火车") })
        assertTrue("Expected Pinyin hit for huoche", pinyinHits.any { it.simplified == "火车" })
        assertTrue("Expected English hit for engineer", engHits.any { it.simplified == "工程师" })
        assertTrue("Expected 3 searches under 250 ms total (avg < 85 ms), was ${elapsedMs}ms", elapsedMs < 250.0)
    }
}
