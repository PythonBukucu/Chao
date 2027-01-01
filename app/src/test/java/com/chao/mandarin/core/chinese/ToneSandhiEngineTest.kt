package com.chao.mandarin.core.chinese

import com.chao.mandarin.core.chinese.ToneSandhiEngine.SyllableInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneSandhiEngineTest {

    @Test
    fun `third tone pair applies 3+3 to 2+3 sandhi`() {
        val result = ToneSandhiEngine.resolvePhrase(
            listOf(SyllableInput('你', 3), SyllableInput('好', 3))
        )
        assertEquals(listOf(2, 3), result.map { it.expectedSpokenTone })
        assertEquals(ToneSandhiEngine.RULE_THIRD_TONE_SANDHI, result[0].sandhiRuleApplied)
        assertNull(result[1].sandhiRuleApplied)
    }

    @Test
    fun `triple third tone chain resolves to 2+2+3`() {
        val result = ToneSandhiEngine.resolvePhrase(
            listOf(SyllableInput('我', 3), SyllableInput('很', 3), SyllableInput('好', 3))
        )
        assertEquals(listOf(2, 2, 3), result.map { it.expectedSpokenTone })
    }

    @Test
    fun `bu changes to tone 2 only before tone 4`() {
        val buShi = ToneSandhiEngine.resolvePhrase(
            listOf(SyllableInput('不', 4), SyllableInput('是', 4))
        )
        assertEquals(listOf(2, 4), buShi.map { it.expectedSpokenTone })
        assertEquals(ToneSandhiEngine.RULE_BU_SANDHI, buShi[0].sandhiRuleApplied)

        val buHao = ToneSandhiEngine.resolvePhrase(
            listOf(SyllableInput('不', 4), SyllableInput('好', 3))
        )
        assertEquals(listOf(4, 3), buHao.map { it.expectedSpokenTone })
        assertNull(buHao[0].sandhiRuleApplied)
    }

    @Test
    fun `yi changes before T4 and T1-T3 unless ordinal`() {
        val yiGe = ToneSandhiEngine.resolvePhrase(
            listOf(SyllableInput('一', 1), SyllableInput('个', 4))
        )
        assertEquals(listOf(2, 4), yiGe.map { it.expectedSpokenTone })
        assertEquals(ToneSandhiEngine.RULE_YI_BEFORE_T4, yiGe[0].sandhiRuleApplied)

        val yiTian = ToneSandhiEngine.resolvePhrase(
            listOf(SyllableInput('一', 1), SyllableInput('天', 1))
        )
        assertEquals(listOf(4, 1), yiTian.map { it.expectedSpokenTone })
        assertEquals(ToneSandhiEngine.RULE_YI_BEFORE_T123, yiTian[0].sandhiRuleApplied)

        val yiQi = ToneSandhiEngine.resolvePhrase(
            listOf(SyllableInput('一', 1), SyllableInput('起', 3))
        )
        assertEquals(listOf(4, 3), yiQi.map { it.expectedSpokenTone })
        assertEquals(ToneSandhiEngine.RULE_YI_BEFORE_T123, yiQi[0].sandhiRuleApplied)

        val diYi = ToneSandhiEngine.resolvePhrase(
            listOf(SyllableInput('第', 4), SyllableInput('一', 1, isOrdinalOrCounting = true))
        )
        assertEquals(listOf(4, 1), diYi.map { it.expectedSpokenTone })
    }

    @Test
    fun `half third tone flagged before T1 T2 T4`() {
        val maiKafei = ToneSandhiEngine.resolvePhrase(
            listOf(SyllableInput('买', 3), SyllableInput('咖', 1), SyllableInput('啡', 1))
        )
        assertEquals(3, maiKafei[0].expectedSpokenTone)
        assertTrue(maiKafei[0].isHalfThird)
        assertFalse(maiKafei[1].isHalfThird)
    }
}
