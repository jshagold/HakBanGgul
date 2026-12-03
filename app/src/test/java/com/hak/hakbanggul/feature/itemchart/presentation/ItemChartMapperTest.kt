package com.hak.hakbanggul.feature.itemchart.presentation

import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.model.DataSource
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.core.ui.chart.ChartAxisLabel
import com.hak.hakbanggul.core.ui.chart.ChartColor
import com.hak.hakbanggul.core.ui.chart.ChartLegendItem
import com.hak.hakbanggul.core.ui.chart.ChartLegendKind
import com.hak.hakbanggul.core.ui.chart.ChartLineWidth
import com.hak.hakbanggul.core.ui.chart.ChartNoData
import com.hak.hakbanggul.core.ui.chart.ChartPosition
import com.hak.hakbanggul.feature.itemchart.domain.ItemCatalog
import com.hak.hakbanggul.feature.itemchart.domain.ItemCurrentValue
import com.hak.hakbanggul.feature.itemchart.domain.ItemKind
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.cpiC
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.etfE
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.realSnapshot
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.withBondScoring
import com.hak.hakbanggul.feature.itemchart.domain.ItemTrail
import com.hak.hakbanggul.feature.itemchart.domain.ItemTrailCalculator
import com.hak.hakbanggul.feature.itemchart.domain.ItemTrailPoint
import com.hak.hakbanggul.feature.marketmood.domain.DefaultMoodRules
import com.hak.hakbanggul.feature.marketmood.domain.IndicatorInput
import com.hak.hakbanggul.feature.marketmood.domain.IndicatorRule
import com.hak.hakbanggul.feature.marketdata.domain.IndicatorSeries
import com.hak.hakbanggul.feature.marketmood.domain.MarketDataSnapshot
import com.hak.hakbanggul.feature.marketmood.domain.MoodRules
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataA
import com.hak.hakbanggul.feature.marketmood.domain.ScoringRule
import com.hak.hakbanggul.feature.marketdata.domain.SeriesKind
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

// 단위 3 화면 상태. UiText는 리소스와 끼운 값으로 견준다.
class ItemChartMapperTest {

    private val mapper = ItemChartMapper()
    private val calculator = ItemTrailCalculator()
    private val eps = 1e-6
    private val epsF = 1e-6f

    private fun trail(snapshot: MarketDataSnapshot, seriesId: String): ItemTrail =
        requireNotNull(calculator.trail(snapshot, requireNotNull(ItemCatalog.find(snapshot.rules, seriesId))))

    private fun content(snapshot: MarketDataSnapshot, seriesId: String, range: ChartRange) =
        requireNotNull(mapper.content(trail(snapshot, seriesId), snapshot.rules, range))

    private fun text(res: Int, vararg args: Any) = UiText(res, args.toList())
    private fun axis(value: String) = text(R.string.chart_axis_value, value)
    private fun line(name: UiText, value: String) = text(R.string.item_tooltip_line, name, value)

    private fun assertLabel(expectedText: UiText, expectedPosition: Float, label: ChartAxisLabel) {
        assertEquals(expectedText, label.text)
        assertEquals(expectedPosition, label.position, epsF)
    }

    private fun assertPosition(x: Float, y: Float, position: ChartPosition) {
        assertEquals(x, position.x, epsF)
        assertEquals(y, position.y, epsF)
    }

    // R-10, P-09 axisOf

    private fun assertAxis(values: List<Double>, ticks: List<Double>, min: Double, max: Double) {
        val axis = mapper.axisOf(values)
        assertEquals(ticks.size, axis.ticks.size)
        ticks.zip(axis.ticks).forEach { (expected, actual) -> assertEquals(expected, actual.toDouble(), 1e-12) }
        assertEquals(min, axis.min, eps)
        assertEquals(max, axis.max, eps)
    }

    @Test
    fun `R-10 P-09 세로 범위와 세로 숫자 셋`() {
        assertAxis(listOf(689.8, 779.05), listOf(700.0, 750.0, 800.0), 682.66, 800.0)
        assertAxis(listOf(-1.08, 0.6, 0.0, 0.5), listOf(-0.5, 0.0, 0.5), -1.2144, 0.7344)
        assertAxis(listOf(-1.2, 1.2), listOf(-1.0, 0.0, 1.0), -1.392, 1.392)
        assertAxis(listOf(3.0), listOf(2.9, 3.0, 3.1), 2.85, 3.15)
        assertAxis(listOf(10.0, 17.0), listOf(10.0, 12.5, 15.0), 9.44, 17.56)
    }

    // R-01, R-03 위쪽 줄

    private val defaultRules = DefaultMoodRules.rules

    // 위쪽 줄만 보면 되므로 하루짜리 값의 흐름을 손으로 만든다.
    private fun oneDayTrail(kind: ItemKind): ItemTrail {
        val day = LocalDate.of(2026, 11, 23)
        return ItemTrail(kind, day, listOf(ItemTrailPoint(day, 1.0)), emptyList(), ItemCurrentValue(day, 1.0, null, null, null))
    }

    private fun assertTitle(seriesId: String, title: UiText, subtitle: UiText?, rules: MoodRules = defaultRules) {
        val kind = requireNotNull(ItemCatalog.find(rules, seriesId))
        val calculating = requireNotNull(mapper.calculating(kind, rules))
        assertEquals(seriesId, title, calculating.title)
        assertEquals(seriesId, subtitle, calculating.subtitle)
        val content = requireNotNull(mapper.content(oneDayTrail(kind), rules, ChartRange.TWO_YEARS))
        assertEquals(seriesId, title, content.title)
        assertEquals(seriesId, subtitle, content.subtitle)
    }

    @Test
    fun `R-01 R-03 항목마다의 위쪽 줄`() {
        assertTitle("SPY", text(R.string.item_title_etf, "SPY"), text(R.string.target_broad_market))
        assertTitle("SMH", text(R.string.item_title_etf, "SMH"), text(R.string.target_semiconductors))
        defaultRules.targets().forEach { target ->
            val kind = requireNotNull(ItemCatalog.find(defaultRules, target.closeSeries.seriesId))
            assertNotNull(target.id, requireNotNull(mapper.calculating(kind, defaultRules)).subtitle)
        }
        assertTitle("T10Y2Y", text(R.string.item_title_yield_curve), text(R.string.item_series_id, "T10Y2Y"))
        assertTitle("BAMLH0A0HYM2", text(R.string.item_title_high_yield), null)
        assertTitle("DFII10", text(R.string.item_title_real_yield), text(R.string.item_series_id, "DFII10"))
        assertTitle("DGS10", text(R.string.item_title_treasury), text(R.string.item_series_id, "DGS10"))
        assertTitle("DFF", text(R.string.item_title_policy_rate), text(R.string.item_series_id, "DFF"))
        assertTitle("CPIAUCSL", text(R.string.item_title_inflation), text(R.string.item_series_id, "CPIAUCSL"))
    }

    @Test
    fun `R-01 문구가 없는 채권 신호는 null`() {
        val bonds = defaultRules.regime.groups.first { it.id == "bond_signals" }
        val extra = IndicatorRule(
            "baa",
            IndicatorInput.Series(IndicatorSeries(DataSource.FRED, "BAA10Y", SeriesKind.DAILY_VALUE)),
            ScoringRule.HighIsGood(0.0, 0.5),
        )
        val rules = defaultRules.copy(
            regime = defaultRules.regime.copy(
                groups = defaultRules.regime.groups.map { if (it.id == bonds.id) it.copy(indicators = it.indicators + extra) else it },
            ),
        )
        val kind = requireNotNull(ItemCatalog.find(rules, "BAA10Y"))
        assertNull(mapper.calculating(kind, rules))
        assertNull(mapper.content(oneDayTrail(kind), rules, ChartRange.TWO_YEARS))
    }

    // R-04, R-06~R-11, R-16, R-17, R-27, R-28 ETF 값 E, 작은 평균 규칙, 3개월

    @Test
    fun `R-04 ETF의 지금 값 카드`() {
        val current = content(etfE(), "SPY", ChartRange.THREE_MONTHS).current
        assertEquals(text(R.string.item_date_close, 11, 23), current.dateText)
        assertEquals("17.00", current.value)
        assertEquals(text(R.string.item_unit_dollar), current.unit)
        assertEquals(
            text(R.string.item_desc_join, text(R.string.item_desc_average, 3, "15.33"), text(R.string.item_desc_average, 5, "14.20")),
            current.description,
        )
    }

    @Test
    fun `R-06 R-07 R-09 ETF의 차트 카드와 범례`() {
        val card = content(etfE(), "SPY", ChartRange.THREE_MONTHS).chart
        assertEquals(text(R.string.item_chart_subtitle_etf), card.subtitle)
        assertEquals(
            listOf(
                text(R.string.item_explain_etf_axis, "SPY"),
                text(R.string.item_explain_etf_regime, 3, "2"),
                text(R.string.item_explain_etf_price, 5),
            ),
            card.explanations,
        )
        assertEquals(ChartRange.THREE_MONTHS, card.selectedRange)
        assertNull(card.footnote)
        assertTrue(card.chart.bands.isEmpty())
        assertTrue(card.chart.references.isEmpty())
        assertEquals(
            listOf(
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, text(R.string.item_legend_close)),
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.AVERAGE_SHORT, text(R.string.item_legend_short_average, 3)),
                ChartLegendItem(ChartLegendKind.REFERENCE, ChartColor.AVERAGE_LONG, text(R.string.item_legend_long_average, 5)),
            ),
            card.legend,
        )
    }

    @Test
    fun `R-09 R-27 ETF의 선 셋`() {
        val lines = content(etfE(), "SPY", ChartRange.THREE_MONTHS).chart.chart.lines
        assertEquals(3, lines.size)
        val close = lines[0]
        assertEquals(ChartColor.LINE, close.color)
        assertEquals(ChartLineWidth.NORMAL, close.width)
        assertTrue(close.lastPoint)
        assertFalse(close.dashed)
        assertEquals(7, close.points.size)
        assertPosition(0.891304f, 0.931034f, close.points.first())
        assertPosition(1.0f, 0.068966f, close.points.last())

        val short = lines[1]
        assertEquals(ChartColor.AVERAGE_SHORT, short.color)
        assertEquals(ChartLineWidth.THIN, short.width)
        assertFalse(short.lastPoint)
        assertFalse(short.dashed)
        assertEquals(5, short.points.size)

        val long = lines[2]
        assertEquals(ChartColor.AVERAGE_LONG, long.color)
        assertEquals(ChartLineWidth.THIN, long.width)
        assertTrue(long.dashed)
        assertFalse(long.lastPoint)
        assertEquals(3, long.points.size)
    }

    @Test
    fun `R-10 R-11 R-28 ETF의 세로 숫자, 아래 날짜, 값 없음`() {
        val card = content(etfE(), "SPY", ChartRange.THREE_MONTHS).chart
        val chart = card.chart
        assertEquals(3, chart.yLabels.size)
        assertLabel(axis("10"), 0.931034f, chart.yLabels[0])
        assertLabel(axis("12.5"), 0.623153f, chart.yLabels[1])
        assertLabel(axis("15"), 0.315271f, chart.yLabels[2])
        assertEquals(3, chart.xLabels.size)
        assertLabel(text(R.string.chart_axis_month, 9), 0.097826f, chart.xLabels[0])
        assertLabel(text(R.string.chart_axis_month, 10), 0.423913f, chart.xLabels[1])
        assertLabel(text(R.string.chart_axis_month, 11), 0.760870f, chart.xLabels[2])
        val noData = requireNotNull(chart.noData)
        assertEquals(0f, noData.start, epsF)
        assertEquals(0.891304f, noData.end, epsF)
        assertEquals(text(R.string.item_no_data_from, 2026, 11), card.noDataNote)
    }

    @Test
    fun `R-16 R-17 ETF의 짚을 수 있는 날`() {
        val touch = content(etfE(), "SPY", ChartRange.THREE_MONTHS).chart.chart.touchPoints
        assertEquals(7, touch.size)
        val close = text(R.string.item_legend_close)
        val short = text(R.string.item_line_average, 3)
        val long = text(R.string.item_line_average, 5)

        assertEquals(0.891304f, touch[0].x, epsF)
        assertEquals(1, touch[0].ys.size)
        assertEquals(listOf(text(R.string.chart_date, 2026, 11, 13), line(close, "10.00")), touch[0].lines)

        assertEquals(2, touch[2].ys.size)
        assertEquals(listOf(text(R.string.chart_date, 2026, 11, 17), line(close, "12.00"), line(short, "11.00")), touch[2].lines)

        val last = touch.last()
        assertEquals(1.0f, last.x, epsF)
        assertEquals(3, last.ys.size)
        assertEquals(
            listOf(text(R.string.chart_date, 2026, 11, 23), line(close, "17.00"), line(short, "15.33"), line(long, "14.20")),
            last.lines,
        )
    }

    @Test
    fun `R-14 범위를 바꾸면 차트만 바뀐다`() {
        val threeMonths = content(etfE(), "SPY", ChartRange.THREE_MONTHS)
        val oneYear = content(etfE(), "SPY", ChartRange.ONE_YEAR)
        assertEquals(ChartRange.ONE_YEAR, oneYear.chart.selectedRange)
        val labels = oneYear.chart.chart.xLabels
        assertLabel(text(R.string.chart_axis_year_month, 25, 12), 0.021918f, labels[0])
        assertLabel(text(R.string.chart_axis_year_month, 26, 4), 0.353425f, labels[1])
        assertLabel(text(R.string.chart_axis_year_month, 26, 8), 0.687671f, labels[2])
        assertEquals(threeMonths.current, oneYear.current)
    }

    // R-09, R-25, R-27, R-28 물가 값 C, 시험용 규칙, 2년

    @Test
    fun `R-25 물가의 지금 값 카드와 차트 카드`() {
        val content = content(cpiC(rules = MoodTestData.RULES), "CPIAUCSL", ChartRange.TWO_YEARS)
        val current = content.current
        assertEquals(text(R.string.item_date_month, 9), current.dateText)
        assertEquals("10.7%", current.value)
        assertNull(current.unit)
        assertEquals(text(R.string.item_desc_inflation, "2", "+8.7%p"), current.description)

        val card = content.chart
        assertEquals(text(R.string.item_chart_subtitle_monthly), card.subtitle)
        assertEquals(text(R.string.item_explain_inflation_target, "2"), card.explanations[1])
        assertEquals(
            listOf(
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, text(R.string.item_title_inflation)),
                ChartLegendItem(ChartLegendKind.REFERENCE, null, text(R.string.item_legend_target, "2")),
            ),
            card.legend,
        )

        val chart = card.chart
        val mainLine = chart.lines.single()
        assertTrue(mainLine.valueDots)
        assertEquals(12, mainLine.points.size)
        assertPosition(1.0f, 0.162946f, mainLine.points.last())
        assertEquals(1, chart.references.size)
        assertEquals(0.84375f, chart.references[0].y, epsF)
        assertEquals(3, chart.yLabels.size)
        assertLabel(axis("0%"), 1.0f, chart.yLabels[0])
        assertLabel(axis("5%"), 0.609375f, chart.yLabels[1])
        assertLabel(axis("10%"), 0.21875f, chart.yLabels[2])

        assertEquals(4, chart.xLabels.size)
        assertLabel(text(R.string.chart_axis_year_month, 24, 9), 0f, chart.xLabels[0])
        assertLabel(text(R.string.chart_axis_year_month, 25, 5), 0.331507f, chart.xLabels[1])
        assertLabel(text(R.string.chart_axis_year_month, 26, 1), 0.667123f, chart.xLabels[2])
        assertLabel(text(R.string.chart_axis_year_month, 26, 9), 1.0f, chart.xLabels[3])

        assertEquals(ChartNoData(0f, 0.5f), chart.noData)
        assertEquals(text(R.string.item_no_data_from, 2025, 9), card.noDataNote)

        assertEquals(12, chart.touchPoints.size)
        assertEquals(
            listOf(text(R.string.item_tooltip_month, 2026, 9), line(text(R.string.item_title_inflation), "10.7%")),
            chart.touchPoints.last().lines,
        )
        assertTrue(chart.touchPoints.none { it.lines.first() == text(R.string.item_tooltip_month, 2025, 10) })
    }

    // R-04, R-08, R-09, R-28 FRED 항목. 시험용 규칙과 데이터 A, 5년

    @Test
    fun `R-08 장단기 금리차`() = runTest {
        val content = content(realSnapshot(dataA()), "T10Y2Y", ChartRange.FIVE_YEARS)
        assertEquals("+0.60%p", content.current.value)
        assertEquals(text(R.string.item_desc_yield_curve, "+0.5", "0"), content.current.description)
        assertEquals(text(R.string.item_explain_yield_curve_lines, "+0.5", "0"), content.chart.explanations[2])
        assertEquals(
            listOf(
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, text(R.string.item_title_yield_curve)),
                ChartLegendItem(ChartLegendKind.REFERENCE, null, text(R.string.item_legend_boundaries_point, "0", "+0.5")),
            ),
            content.chart.legend,
        )
        assertEquals(2, content.chart.chart.references.size)
        assertEquals(text(R.string.item_no_data_from, 2024, 11), content.chart.noDataNote)
    }

    @Test
    fun `R-28 하이일드 스프레드는 값 없음 까닭에 FRED 덧붙임`() = runTest {
        val content = content(realSnapshot(dataA()), "BAMLH0A0HYM2", ChartRange.FIVE_YEARS)
        assertEquals("3.00%", content.current.value)
        assertEquals(text(R.string.item_desc_high_yield, "4", "6"), content.current.description)
        assertEquals(
            listOf(
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, text(R.string.item_title_high_yield)),
                ChartLegendItem(ChartLegendKind.REFERENCE, null, text(R.string.item_legend_boundaries_percent, "4", "6")),
            ),
            content.chart.legend,
        )
        assertEquals(text(R.string.item_no_data_from_fred, 2024, 11), content.chart.noDataNote)
    }

    @Test
    fun `R-04 실질금리`() = runTest {
        val content = content(realSnapshot(dataA()), "DFII10", ChartRange.FIVE_YEARS)
        assertEquals("2.00%", content.current.value)
        assertEquals(text(R.string.item_desc_real_yield_same), content.current.description)
        assertEquals(text(R.string.item_explain_real_yield_score, text(R.string.period_years, 2)), content.chart.explanations[2])
        assertEquals(listOf(ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, text(R.string.item_title_real_yield))), content.chart.legend)
        assertTrue(content.chart.chart.references.isEmpty())

        val changed = content(realSnapshot(dataA().set(MoodTestData.REAL_YIELD, "2025-11-21", 1.03)), "DFII10", ChartRange.FIVE_YEARS)
        assertEquals(text(R.string.item_desc_real_yield_change, "+0.97%p"), changed.current.description)
    }

    @Test
    fun `R-04 10년물 국채와 기준금리`() = runTest {
        val snapshot = realSnapshot(dataA())
        val treasury = content(snapshot, "DGS10", ChartRange.FIVE_YEARS).current
        assertEquals("4.00%", treasury.value)
        assertEquals(text(R.string.item_desc_treasury), treasury.description)
        val policy = content(snapshot, "DFF", ChartRange.FIVE_YEARS).current
        assertEquals("3.50%", policy.value)
        assertEquals(text(R.string.item_desc_policy_rate), policy.description)
    }

    @Test
    fun `R-28 2년은 값 없음이 조금, 1년은 없음`() = runTest {
        val snapshot = realSnapshot(dataA())
        listOf("T10Y2Y", "BAMLH0A0HYM2", "DFII10", "DGS10", "DFF").forEach { id ->
            val twoYears = content(snapshot, id, ChartRange.TWO_YEARS).chart
            val noData = requireNotNull(twoYears.chart.noData)
            assertEquals(id, 0f, noData.start, epsF)
            assertEquals(id, 0.002740f, noData.end, epsF)
            assertNotNull(id, twoYears.noDataNote)
            val oneYear = content(snapshot, id, ChartRange.ONE_YEAR).chart
            assertNull(id, oneYear.chart.noData)
            assertNull(id, oneYear.noDataNote)
        }
    }

    // R-12 문구의 숫자가 규칙에서 옴

    @Test
    fun `R-12 문구의 숫자는 규칙에서 끼운다`() = runTest {
        val small = ItemTestData.SMALL_RULES
        val rules = small.copy(
            regime = small.regime.copy(
                groups = small.regime.groups.map { group ->
                    group.copy(
                        indicators = group.indicators.map {
                            if (it.scoring is ScoringRule.AboveAverage) it.copy(scoring = ScoringRule.AboveAverage(0.03)) else it
                        },
                    )
                },
                periods = small.regime.periods.map { if (it.id == small.regime.mainPeriodId) it.copy(averageDays = 40) else it },
            ),
            valuation = small.valuation.copy(shortAverageDays = 150, mainPeriodId = "3y", inflationTarget = 0.025),
        ).withBondScoring(ScoringRule.HighIsGood(0.0, 0.75), ScoringRule.LowIsGood(3.5, 6.5))
        val snapshot = realSnapshot(dataA(), rules)

        val etf = content(snapshot, "SPY", ChartRange.THREE_MONTHS).chart
        assertEquals(text(R.string.item_explain_etf_regime, 40, "3"), etf.explanations[1])
        assertEquals(text(R.string.item_explain_etf_price, 150), etf.explanations[2])
        assertEquals(text(R.string.item_legend_short_average, 40), etf.legend[1].text)
        assertEquals(text(R.string.item_legend_long_average, 150), etf.legend[2].text)

        val curve = content(snapshot, "T10Y2Y", ChartRange.FIVE_YEARS)
        assertEquals(text(R.string.item_desc_yield_curve, "+0.75", "0"), curve.current.description)
        assertEquals(text(R.string.item_legend_boundaries_point, "0", "+0.75"), curve.chart.legend[1].text)

        val spread = content(snapshot, "BAMLH0A0HYM2", ChartRange.FIVE_YEARS)
        assertEquals(text(R.string.item_desc_high_yield, "3.5", "6.5"), spread.current.description)

        val real = content(snapshot, "DFII10", ChartRange.FIVE_YEARS)
        assertEquals(text(R.string.item_explain_real_yield_score, text(R.string.period_years, 3)), real.chart.explanations[2])

        val cpi = content(snapshot, "CPIAUCSL", ChartRange.TWO_YEARS)
        assertEquals(text(R.string.item_explain_inflation_target, "2.5"), cpi.chart.explanations[1])
        assertEquals(text(R.string.item_legend_target, "2.5"), cpi.chart.legend[1].text)

        // 범위 단추 이름은 ChartRange의 고정 문구다.
        assertEquals(R.string.chart_range_three_months, ChartRange.THREE_MONTHS.labelRes)
        assertEquals(R.string.chart_range_five_years, ChartRange.FIVE_YEARS.labelRes)
    }
}
