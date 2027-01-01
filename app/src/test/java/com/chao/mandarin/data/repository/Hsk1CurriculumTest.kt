package com.chao.mandarin.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Hsk1CurriculumTest {

    @Test
    fun guidedLessons_has12LessonsAnd48ValidSteps() {
        val repo = GuidedLessonRepository()
        val lessons = repo.getLessons()

        assertEquals(12, lessons.size)
        assertEquals(48, lessons.sumOf { it.steps.size })
        assertEquals(12, lessons.map { it.id }.distinct().size)

        lessons.forEach { lesson ->
            assertTrue("Empty title TR on ${lesson.id}", lesson.titleTr.isNotBlank())
            assertTrue("Empty title EN on ${lesson.id}", lesson.titleEn.isNotBlank())
            lesson.steps.forEach { step ->
                assertTrue("Empty targetSegments on ${step.id}", step.targetSegments.isNotEmpty())
                assertTrue("Empty promptTr on ${step.id}", step.promptTr.isNotBlank())
                assertTrue("Empty promptEn on ${step.id}", step.promptEn.isNotBlank())
                assertTrue(
                    "promptPlainText too short on ${step.id}: '${step.promptPlainText}'",
                    step.promptPlainText.trim().length >= 4
                )
                step.promptHanziSegments.filterNot { it.isPunctuation }.forEach { seg ->
                    assertTrue(
                        "Blank prompt pinyin for '${seg.hanzi}' on ${step.id}",
                        seg.pinyin.isNotBlank()
                    )
                }
                if (step.type == GuidedStepType.FILL_IN_AND_SPEAK) {
                    val blankIdx = step.blankSegmentIndex
                    assertNotNull("Missing blankSegmentIndex on ${step.id}", blankIdx)
                    assertTrue(
                        "Invalid blankSegmentIndex=$blankIdx on ${step.id}",
                        blankIdx!! in step.targetSegments.indices
                    )
                    assertEquals(
                        "Expected exactly 1 correct choice on ${step.id}",
                        1,
                        step.choices.count { it.isCorrect }
                    )
                }
            }
        }
    }

    @Test
    fun hsk1Words_hasAtLeast150UniqueWordsAcross12Units() {
        val repo = Hsk1CurriculumRepository()
        val words = repo.words

        assertEquals(12, repo.units.size)
        assertTrue("Expected >= 150 HSK 1 words, got ${words.size}", words.size >= 150)

        val duplicates = words.groupBy { it.simplified }.filter { it.value.size > 1 }.keys
        assertTrue("Duplicate HSK 1 simplified keys found: $duplicates", duplicates.isEmpty())

        for (unit in 1..12) {
            val unitWords = repo.wordsForUnit(unit)
            assertTrue("Unit $unit has no words", unitWords.isNotEmpty())
        }

        words.forEach { item ->
            assertTrue("Blank pinyin for ${item.simplified}", item.pinyin.isNotBlank())
            assertTrue("Blank TR gloss for ${item.simplified}", item.meaningTr.isNotBlank())
            assertTrue("Blank EN gloss for ${item.simplified}", item.meaningEn.isNotBlank())
            assertTrue("Empty lexicalTones for ${item.simplified}", item.lexicalTones.isNotEmpty())
            assertTrue("Out-of-range unit for ${item.simplified}", item.unitNumber in 1..12)
        }
    }
}
