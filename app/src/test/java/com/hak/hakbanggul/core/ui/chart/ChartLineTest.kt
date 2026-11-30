package com.hak.hakbanggul.core.ui.chart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// 항목 차트 단위 1: ChartLine의 기본값은 지금 그리는 모양이다(시장 분위기의 선이 바뀌지 않는다).
class ChartLineTest {

    @Test
    fun `R-37 P-08 점과 색만 넘긴 선은 지금 모양이다`() {
        val line = ChartLine(listOf(ChartPosition(0f, 0.5f), ChartPosition(1f, 0.2f)), ChartColor.LINE)
        assertEquals(ChartLineWidth.NORMAL, line.width)
        assertFalse(line.dashed)
        assertTrue(line.lastPoint)
        assertFalse(line.valueDots)
    }
}
