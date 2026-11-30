package com.hak.hakbanggul.feature.itemchart.presentation

import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.feature.itemchart.domain.ItemCatalog
import com.hak.hakbanggul.feature.itemchart.domain.ItemKind
import com.hak.hakbanggul.feature.marketmood.domain.DefaultMoodRules
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class ItemTextFormatterTest {

    private val formatter = ItemTextFormatter()

    private fun kind(seriesId: String): ItemKind = requireNotNull(ItemCatalog.find(DefaultMoodRules.rules, seriesId))

    private val etf = kind("SPY")
    private val yieldCurve = kind("T10Y2Y")
    private val highYield = kind("BAMLH0A0HYM2")
    private val realYield = kind("DFII10")
    private val treasury = kind("DGS10")
    private val policyRate = kind("DFF")
    private val inflation = kind("CPIAUCSL")

    @Test
    fun `R-05 지금 값의 글`() {
        assertEquals("718.78", formatter.value(etf, 718.78))
        assertEquals("17.00", formatter.value(etf, 17.0))
        assertEquals("15.33", formatter.value(etf, 15.333333))

        assertEquals("+0.28%p", formatter.value(yieldCurve, 0.28))
        assertEquals("-0.50%p", formatter.value(yieldCurve, -0.5))
        assertEquals("0.00%p", formatter.value(yieldCurve, 0.0))
        assertEquals("0.00%p", formatter.value(yieldCurve, -0.004))

        assertEquals("3.63%", formatter.value(highYield, 3.63))
        assertEquals("2.80%", formatter.value(realYield, 2.795))
        assertEquals("4.90%", formatter.value(treasury, 4.9))
        assertEquals("3.88%", formatter.value(policyRate, 3.875))

        assertEquals("3.7%", formatter.value(inflation, 0.037))
        assertEquals("10.7%", formatter.value(inflation, 0.107143))
        assertEquals("3.0%", formatter.value(inflation, 0.03))
    }

    @Test
    fun `R-04 R-12 규칙 숫자와 차이`() {
        assertEquals("+0.5", formatter.ruleNumber(0.5, true))
        assertEquals("0", formatter.ruleNumber(0.0, true))
        assertEquals("+0.75", formatter.ruleNumber(0.75, true))
        assertEquals("4", formatter.ruleNumber(4.0, false))
        assertEquals("3.5", formatter.ruleNumber(3.5, false))
        assertEquals("+0.97%p", formatter.signedPercentPoint(0.97))
        assertEquals("+1.7%p", formatter.inflationGap(0.037, 0.02))
        assertEquals("+8.7%p", formatter.inflationGap(0.107143, 0.02))
        assertEquals("-0.5%p", formatter.inflationGap(0.015, 0.02))
        assertEquals("2", formatter.targetPercent(0.02))
        assertEquals("2.5", formatter.targetPercent(0.025))
    }

    @Test
    fun `R-23 R-17 날짜 글`() {
        assertEquals(UiText(R.string.item_date_close, listOf(11, 24)), formatter.dateLine(etf, LocalDate.of(2026, 11, 24)))
        assertEquals(UiText(R.string.item_date_value, listOf(11, 23)), formatter.dateLine(realYield, LocalDate.of(2026, 11, 23)))
        assertEquals(UiText(R.string.item_date_month, listOf(9)), formatter.dateLine(inflation, LocalDate.of(2026, 9, 1)))
        assertEquals(UiText(R.string.chart_date, listOf(2026, 10, 5)), formatter.tooltipDate(realYield, LocalDate.of(2026, 10, 5)))
        assertEquals(UiText(R.string.item_tooltip_month, listOf(2026, 9)), formatter.tooltipDate(inflation, LocalDate.of(2026, 9, 1)))
    }

    @Test
    fun `R-10 세로 숫자의 글`() {
        assertEquals("700", formatter.axisLabel(etf, BigDecimal("700")))
        assertEquals("700", formatter.axisLabel(etf, BigDecimal("7E+2")))
        assertEquals("12.5", formatter.axisLabel(etf, BigDecimal("12.50")))
        assertEquals("-0.5", formatter.axisLabel(yieldCurve, BigDecimal("-0.5")))
        assertEquals("0", formatter.axisLabel(yieldCurve, BigDecimal("0.0")))
        assertEquals("0", formatter.axisLabel(yieldCurve, BigDecimal.valueOf(-0.0)))
        assertEquals("+1", formatter.axisLabel(yieldCurve, BigDecimal("1")))
        assertEquals("4%", formatter.axisLabel(highYield, BigDecimal("4")))
        assertEquals("2.5%", formatter.axisLabel(realYield, BigDecimal("2.5")))
        assertEquals("3%", formatter.axisLabel(inflation, BigDecimal("3.0")))
    }
}
