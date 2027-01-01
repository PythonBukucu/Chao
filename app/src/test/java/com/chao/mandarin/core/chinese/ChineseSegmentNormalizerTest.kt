package com.chao.mandarin.core.chinese

import com.chao.mandarin.domain.model.CharPronunciationScore
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.ScoreStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChineseSegmentNormalizerTest {

    @Test
    fun segmentOffline_groupsTrainTicketPhraseAndSplitsPunctuation() {
        val segs = MandarinMiniLexicon.segmentOffline("火车票买了吗？")
        assertEquals(listOf("火车票", "买", "了", "吗", "？"), segs.map { it.hanzi })
        assertEquals("huǒchēpiào", segs[0].pinyin)
        assertEquals(listOf(3, 1, 4), segs[0].lexicalTones)
        assertTrue(segs.last().isPunctuation)
    }

    @Test
    fun normalizeSegments_convertsNumberedAndConcatenatedPinyinAndDetachesPunctuation() {
        val raw = listOf(
            RawSegmentInput("火车票", "huo3che1piao4", "tren bileti", "train ticket"),
            RawSegmentInput("绿茶？", "lv4cha2", "yeşil çay", "green tea")
        )
        val normalized = ChineseSegmentNormalizer.normalizeSegments("火车票绿茶？", raw)
        assertEquals(listOf("火车票", "绿茶", "？"), normalized.map { it.hanzi })
        assertEquals("huǒchēpiào", normalized[0].pinyin)
        assertEquals(listOf(3, 1, 4), normalized[0].lexicalTones)
        assertEquals("lǜchá", normalized[1].pinyin)
        assertEquals(listOf(4, 2), normalized[1].lexicalTones)
        assertTrue(normalized[2].isPunctuation)
    }

    @Test
    fun normalizeSegments_fallsBackToOfflineLexiconWhenCoverageMismatches() {
        val brokenRaw = listOf(RawSegmentInput("你", "ni3"))
        val normalized = ChineseSegmentNormalizer.normalizeSegments("你好吗？", brokenRaw)
        assertEquals(listOf("你好", "吗", "？"), normalized.map { it.hanzi })
    }

    @Test
    fun mergePreservingCharScores_retainsLane1ScoresAcrossLane3WordGrouping() {
        val scored = listOf(
            ChineseSegment(
                hanzi = "他",
                pinyin = "tā",
                charScores = listOf(CharPronunciationScore('他', "tā", 1, 1, 1, 91, toneScore = 92, status = ScoreStatus.GOOD))
            ),
            ChineseSegment(
                hanzi = "爸",
                pinyin = "bà",
                charScores = listOf(CharPronunciationScore('爸', "bà", 4, 4, 4, 85, toneScore = 88, status = ScoreStatus.GOOD))
            ),
            ChineseSegment(
                hanzi = "爸",
                pinyin = "ba",
                charScores = listOf(CharPronunciationScore('爸', "ba", 5, 5, 2, 48, toneScore = 44, status = ScoreStatus.NEEDS_REVIEW))
            )
        )
        val enriched = listOf(
            ChineseSegment("他", "tā", listOf(1), "o", "he"),
            ChineseSegment("爸爸", "bàba", listOf(4, 5), "baba", "father")
        )

        val merged = ChineseSegmentNormalizer.mergePreservingCharScores(scored, enriched)
        assertEquals(2, merged.size)
        assertEquals("baba", merged[1].glossTr)
        assertEquals(2, merged[1].charScores.size)
        assertEquals(ScoreStatus.GOOD, merged[1].charScores[0].status)
        assertEquals(ScoreStatus.NEEDS_REVIEW, merged[1].charScores[1].status)
    }
}
