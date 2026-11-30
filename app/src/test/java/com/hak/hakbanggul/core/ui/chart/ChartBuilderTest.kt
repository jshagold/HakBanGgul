package com.hak.hakbanggul.core.ui.chart

import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.core.ui.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ChartBuilderTest {

    private fun d(text: String): LocalDate = LocalDate.parse(text)

    private val eps = 1e-6f

    // R-133 ChartRange.startOf

    @Test
    fun `R-133 2026-11-23에서 범위마다의 시작`() {
        val end = d("2026-11-23")
        assertEquals(d("2026-08-23"), ChartRange.THREE_MONTHS.startOf(end))
        assertEquals(d("2025-11-23"), ChartRange.ONE_YEAR.startOf(end))
        assertEquals(d("2024-11-23"), ChartRange.TWO_YEARS.startOf(end))
        assertEquals(d("2021-11-23"), ChartRange.FIVE_YEARS.startOf(end))
    }

    @Test
    fun `R-133 말일은 java_time 규칙대로`() {
        assertEquals(d("2026-02-28"), ChartRange.THREE_MONTHS.startOf(d("2026-05-31")))
        assertEquals(d("2027-02-28"), ChartRange.ONE_YEAR.startOf(d("2028-02-29")))
    }

    // R-120, R-133 xOf, yOf

    @Test
    fun `R-120 xOf는 날짜에 비례한다`() {
        val start = d("2025-11-24")
        val end = d("2026-11-24")
        assertEquals(0.369863f, ChartBuilder.xOf(d("2026-04-08"), start, end), eps)
        assertEquals(0f, ChartBuilder.xOf(start, start, end), eps)
        assertEquals(1f, ChartBuilder.xOf(end, start, end), eps)
        assertEquals(1f, ChartBuilder.xOf(start, start, start), eps)
    }

    @Test
    fun `R-120 yOf는 위가 0이고 범위 밖은 자른다`() {
        assertEquals(0f, ChartBuilder.yOf(1.0, -1.0, 1.0), eps)
        assertEquals(0.25f, ChartBuilder.yOf(0.5, -1.0, 1.0), eps)
        assertEquals(0.5f, ChartBuilder.yOf(0.0, -1.0, 1.0), eps)
        assertEquals(0.66f, ChartBuilder.yOf(-0.32, -1.0, 1.0), eps)
        assertEquals(1f, ChartBuilder.yOf(-1.0, -1.0, 1.0), eps)
        assertEquals(0f, ChartBuilder.yOf(1.2, -1.0, 1.0), eps)
        assertEquals(0.3f, ChartBuilder.yOf(70.0, 0.0, 100.0), eps)
        assertEquals(0.7f, ChartBuilder.yOf(30.0, 0.0, 100.0), eps)
        assertEquals(0.86f, ChartBuilder.yOf(14.0, 0.0, 100.0), eps)
    }

    // R-133 clip

    @Test
    fun `R-133 clip은 start 이상 end 이하만 순서 그대로`() {
        val dates = listOf("2026-08-21", "2026-08-24", "2026-08-26", "2026-11-23", "2026-11-24").map(::d)
        assertEquals(
            listOf("2026-08-24", "2026-08-26", "2026-11-23").map(::d),
            ChartBuilder.clip(dates, d("2026-08-23"), d("2026-11-23")) { it },
        )
    }

    // R-120 bands

    private val bandStart = d("2026-11-01")
    private val bandEnd = d("2026-11-11")
    private val bandDates = listOf("2026-11-02", "2026-11-04", "2026-11-06", "2026-11-11").map(::d)
    private val bandColors = listOf(ChartColor.REGIME_BULL, ChartColor.REGIME_BULL, ChartColor.REGIME_WEAK, ChartColor.REGIME_WEAK)

    private fun assertBands(expected: List<Triple<ChartColor, Float, Float>>, actual: List<ChartBand>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (e, a) ->
            assertEquals(e.first, a.color)
            assertEquals(e.second, a.start, eps)
            assertEquals(e.third, a.end, eps)
        }
    }

    @Test
    fun `R-120 범위 앞에 값이 없으면 첫 날에는 띠가 없고 같은 색은 합친다`() {
        assertBands(
            listOf(Triple(ChartColor.REGIME_BULL, 0.1f, 0.3f), Triple(ChartColor.REGIME_WEAK, 0.3f, 1.0f)),
            ChartBuilder.bands(bandDates, bandColors, bandStart, bandEnd, hasEarlier = false),
        )
    }

    @Test
    fun `R-120 범위 앞에 값이 있으면 첫 날의 띠는 0부터`() {
        assertBands(
            listOf(Triple(ChartColor.REGIME_BULL, 0.0f, 0.3f), Triple(ChartColor.REGIME_WEAK, 0.3f, 1.0f)),
            ChartBuilder.bands(bandDates, bandColors, bandStart, bandEnd, hasEarlier = true),
        )
    }

    @Test
    fun `R-120 색이 바뀌면 그날로 끝나는 구간마다 띠`() {
        val dates = listOf("2026-11-02", "2026-11-03", "2026-11-04").map(::d)
        val colors = listOf(ChartColor.VALUATION_MIDDLE, ChartColor.VALUATION_HIGH, ChartColor.VALUATION_MIDDLE)
        assertBands(
            listOf(
                Triple(ChartColor.VALUATION_MIDDLE, 0.0f, 0.1f),
                Triple(ChartColor.VALUATION_HIGH, 0.1f, 0.2f),
                Triple(ChartColor.VALUATION_MIDDLE, 0.2f, 0.3f),
            ),
            ChartBuilder.bands(dates, colors, bandStart, bandEnd, hasEarlier = true),
        )
    }

    @Test
    fun `R-120 날이 없으면 빈 목록`() {
        assertTrue(ChartBuilder.bands(emptyList(), emptyList(), bandStart, bandEnd, hasEarlier = true).isEmpty())
    }

    // R-134 xLabels

    private fun month(m: Int) = UiText(R.string.chart_axis_month, listOf(m))
    private fun yearMonth(y: Int, m: Int) = UiText(R.string.chart_axis_year_month, listOf(y, m))

    private fun assertLabels(expected: List<Pair<UiText, Float>>, actual: List<ChartAxisLabel>) {
        assertEquals(expected.map { it.first }, actual.map { it.text })
        expected.zip(actual).forEach { (e, a) -> assertEquals(e.second, a.position, eps) }
    }

    @Test
    fun `R-134 3개월은 달만, 한 달마다`() {
        assertLabels(
            listOf(month(9) to 0.086957f, month(10) to 0.413043f, month(11) to 0.75f),
            ChartBuilder.xLabels(ChartRange.THREE_MONTHS.months, d("2026-08-24"), d("2026-11-24")),
        )
    }

    @Test
    fun `R-134 1년은 넉 달마다`() {
        assertLabels(
            listOf(yearMonth(25, 12) to 0.019178f, yearMonth(26, 4) to 0.350685f, yearMonth(26, 8) to 0.684932f),
            ChartBuilder.xLabels(ChartRange.ONE_YEAR.months, d("2025-11-24"), d("2026-11-24")),
        )
    }

    @Test
    fun `R-134 2년은 여덟 달마다`() {
        assertLabels(
            listOf(yearMonth(24, 12) to 0.009589f, yearMonth(25, 8) to 0.342466f, yearMonth(26, 4) to 0.675342f),
            ChartBuilder.xLabels(ChartRange.TWO_YEARS.months, d("2024-11-24"), d("2026-11-24")),
        )
    }

    @Test
    fun `R-134 5년은 스무 달마다`() {
        assertLabels(
            listOf(yearMonth(21, 12) to 0.003834f, yearMonth(23, 8) to 0.336802f, yearMonth(25, 4) to 0.670318f),
            ChartBuilder.xLabels(ChartRange.FIVE_YEARS.months, d("2021-11-24"), d("2026-11-24")),
        )
    }

    @Test
    fun `R-134 시작이 달의 첫날이면 넷이고 끝도 들어간다`() {
        assertLabels(
            listOf(month(8) to 0f, month(9) to 0.336957f, month(10) to 0.663043f, month(11) to 1f),
            ChartBuilder.xLabels(ChartRange.THREE_MONTHS.months, d("2026-08-01"), d("2026-11-01")),
        )
    }

    @Test
    fun `R-134 6개월은 해와 달, 두 달마다`() {
        assertLabels(
            listOf(yearMonth(26, 6) to 0.043478f, yearMonth(26, 8) to 0.375f, yearMonth(26, 10) to 0.706522f),
            ChartBuilder.xLabels(6, d("2026-05-24"), d("2026-11-24")),
        )
    }

    @Test
    fun `R-134 3년은 열두 달마다`() {
        assertLabels(
            listOf(yearMonth(23, 12) to 0.006387f, yearMonth(24, 12) to 0.340328f, yearMonth(25, 12) to 0.673358f),
            ChartBuilder.xLabels(36, d("2023-11-24"), d("2026-11-24")),
        )
    }

    @Test
    fun `R-134 6개월의 시작이 달의 첫날이면 넷이고 끝도 들어간다`() {
        assertLabels(
            listOf(yearMonth(26, 6) to 0f, yearMonth(26, 8) to 0.333333f, yearMonth(26, 10) to 0.666667f, yearMonth(26, 12) to 1f),
            ChartBuilder.xLabels(6, d("2026-06-01"), d("2026-12-01")),
        )
    }

    // R-133 ChartBuilder.startOf

    @Test
    fun `R-133 달 수로 낸 시작`() {
        val end = d("2026-11-23")
        assertEquals(d("2026-05-23"), ChartBuilder.startOf(6, end))
        assertEquals(d("2023-11-23"), ChartBuilder.startOf(36, end))
        assertEquals(d("2025-11-23"), ChartBuilder.startOf(12, end))
        assertEquals(ChartRange.ONE_YEAR.startOf(end), ChartBuilder.startOf(12, end))
    }

    // R-135 noData

    @Test
    fun `R-135 첫 날이 시작보다 늦으면 값 없음 구간`() {
        val five = ChartBuilder.noData(d("2025-02-28"), d("2021-11-23"), d("2026-11-23"))!!
        assertEquals(0f, five.start, eps)
        assertEquals(0.653341f, five.end, eps)
        val two = ChartBuilder.noData(d("2024-12-24"), d("2024-11-23"), d("2026-11-23"))!!
        assertEquals(0.042466f, two.end, eps)
    }

    @Test
    fun `R-135 첫 날이 시작과 같거나 이르면 null`() {
        assertNull(ChartBuilder.noData(d("2024-11-23"), d("2024-11-23"), d("2026-11-23")))
        assertNull(ChartBuilder.noData(d("2024-11-01"), d("2024-11-23"), d("2026-11-23")))
    }
}
