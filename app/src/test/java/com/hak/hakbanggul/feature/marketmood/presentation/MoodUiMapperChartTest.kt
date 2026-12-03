package com.hak.hakbanggul.feature.marketmood.presentation

import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.model.DataSource
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.core.ui.chart.ChartAxisLabel
import com.hak.hakbanggul.core.ui.chart.ChartColor
import com.hak.hakbanggul.core.ui.chart.ChartLegendItem
import com.hak.hakbanggul.core.ui.chart.ChartLegendKind
import com.hak.hakbanggul.core.ui.chart.ChartNoData
import com.hak.hakbanggul.feature.marketdata.domain.IndicatorSeries
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData
import com.hak.hakbanggul.feature.marketdata.domain.SeriesKind
import com.hak.hakbanggul.feature.marketmood.domain.IndicatorInput
import com.hak.hakbanggul.feature.marketmood.domain.IndicatorRule
import com.hak.hakbanggul.feature.marketmood.domain.MarketOverview
import com.hak.hakbanggul.feature.marketmood.domain.MarketOverviewCalculator
import com.hak.hakbanggul.feature.marketmood.domain.MoodCalculator
import com.hak.hakbanggul.feature.marketmood.domain.MoodRules
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataA
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataB
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.withWindow
import com.hak.hakbanggul.feature.marketmood.domain.PeriodLength
import com.hak.hakbanggul.feature.marketmood.domain.PeriodUnit
import com.hak.hakbanggul.feature.marketmood.domain.RegimeCalculator
import com.hak.hakbanggul.feature.marketmood.domain.ScoringRule
import com.hak.hakbanggul.feature.marketmood.domain.ValuationCalculator
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 지나온 흐름의 화면 상태 (버전업-005 단위 3). 한 벌은 시험용 규칙과 데이터 A(마지막 날 2026-11-23)로 낸 것이다.
class MoodUiMapperChartTest {

    private val mapper = MoodUiMapper(TrailChartMapper())
    private val formatter = MoodTextFormatter()
    private val calculator = MarketOverviewCalculator(
        MoodCalculator(RegimeCalculator(), ValuationCalculator()),
        RegimeCalculator(),
        ValuationCalculator(),
    )
    private val rules = MoodTestData.RULES
    private val eps = 1e-6f

    private fun overview(builder: MarketDataTestData.Builder = dataA(), rules: MoodRules = this.rules): MarketOverview =
        requireNotNull(calculator.assess(rules, builder.build()))

    private fun regime(builder: MarketDataTestData.Builder = dataA(), id: String = "broad_market", range: ChartRange? = null, rules: MoodRules = this.rules) =
        requireNotNull(mapper.regimeDetail(overview(builder, rules), id, range))

    private fun price(builder: MarketDataTestData.Builder = dataA(), id: String = "broad_market", range: ChartRange? = null, rules: MoodRules = this.rules) =
        requireNotNull(mapper.pricePositionDetail(overview(builder, rules), id, range))

    private fun rate(builder: MarketDataTestData.Builder = dataA(), range: ChartRange? = null) =
        requireNotNull(mapper.rateBurdenDetail(overview(builder), range))

    private fun months(n: Int) = UiText(R.string.period_months, listOf(n))
    private fun years(n: Int) = UiText(R.string.period_years, listOf(n))
    private fun axis(text: String) = UiText(R.string.chart_axis_value, listOf(text))
    private fun month(m: Int) = UiText(R.string.chart_axis_month, listOf(m))
    private fun yearMonth(y: Int, m: Int) = UiText(R.string.chart_axis_year_month, listOf(y, m))
    private fun withDate(value: String, month: Int, day: Int) = UiText(R.string.evidence_value_with_date, listOf(value, month, day))

    private fun assertLabels(expected: List<Pair<UiText, Float>>, actual: List<ChartAxisLabel>) {
        assertEquals(expected.map { it.first }, actual.map { it.text })
        expected.zip(actual).forEach { (e, a) -> assertEquals(e.second, a.position, eps) }
    }

    private fun assertNoData(start: Float, end: Float, actual: ChartNoData?) {
        requireNotNull(actual)
        assertEquals(start, actual.start, eps)
        assertEquals(end, actual.end, eps)
    }

    // R-126, R-130, P-67 ChartRanges

    @Test
    fun `R-126 기간에 맞는 범위`() {
        fun m(n: Int) = PeriodLength(n, PeriodUnit.MONTHS)
        fun y(n: Int) = PeriodLength(n, PeriodUnit.YEARS)
        assertEquals(ChartRange.THREE_MONTHS, ChartRanges.forLength(m(3)))
        assertEquals(ChartRange.ONE_YEAR, ChartRanges.forLength(y(1)))
        assertEquals(ChartRange.TWO_YEARS, ChartRanges.forLength(y(2)))
        assertEquals(ChartRange.FIVE_YEARS, ChartRanges.forLength(y(5)))
        assertEquals(ChartRange.THREE_MONTHS, ChartRanges.forLength(m(1)))
        assertEquals(ChartRange.ONE_YEAR, ChartRanges.forLength(m(6)))
        assertEquals(ChartRange.FIVE_YEARS, ChartRanges.forLength(y(3)))
        assertEquals(ChartRange.FIVE_YEARS, ChartRanges.forLength(y(10)))
    }

    // R-120, R-129 MoodTextFormatter

    @Test
    fun `R-129 말풍선 날짜와 세로 숫자의 글`() {
        assertEquals(UiText(R.string.chart_date, listOf(2026, 4, 8)), formatter.chartDate(LocalDate.of(2026, 4, 8)))
        assertEquals(listOf("+1", "+0.5", "0", "-0.5", "-1", "+0.4"), listOf(1.0, 0.5, 0.0, -0.5, -1.0, 0.4).map { formatter.axisScore(it) })
    }

    // R-116 ~ R-122, R-128, R-129, R-134 장세 화면의 차트 카드

    private val regimeExplanations = listOf(
        UiText(R.string.chart_explain_regime_line),
        UiText(R.string.chart_explain_regime_ends),
        UiText(R.string.chart_explain_regime_stages, listOf("+0.5", "-0.5")),
    )

    @Test
    fun `R-117 장세 화면의 차트 카드의 글`() {
        val card = regime().chart
        assertEquals(UiText(R.string.chart_subtitle_regime, listOf(UiText(R.string.regime_broad_market), months(3))), card.subtitle)
        assertEquals(regimeExplanations, card.explanations)
        assertEquals(ChartRange.THREE_MONTHS, card.selectedRange)
        assertEquals(UiText(R.string.chart_footnote_regime, listOf(3)), card.footnote)
        assertNull(card.noDataNote)
        assertNull(card.chart.noData)
        assertEquals(
            listOf(
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, UiText(R.string.chart_legend_composite)),
                ChartLegendItem(ChartLegendKind.BAND, ChartColor.REGIME_BULL, UiText(R.string.stage_bull)),
                ChartLegendItem(ChartLegendKind.BAND, ChartColor.REGIME_NEUTRAL, UiText(R.string.stage_neutral)),
                ChartLegendItem(ChartLegendKind.BAND, ChartColor.REGIME_WEAK, UiText(R.string.stage_weak)),
                ChartLegendItem(ChartLegendKind.BAND, ChartColor.REGIME_BEAR, UiText(R.string.stage_bear)),
            ),
            card.legend,
        )
    }

    @Test
    fun `R-120 장세 화면의 차트의 선, 띠, 점선, 숫자, 날짜`() {
        val chart = regime().chart.chart
        assertEquals(1, chart.lines.size)
        val line = chart.lines.single()
        assertEquals(ChartColor.LINE, line.color)
        assertEquals(66, line.points.size)
        assertEquals(0.010870f, line.points.first().x, eps)
        assertEquals(0.116667f, line.points.first().y, eps)
        assertEquals(1f, line.points.last().x, eps)
        assertEquals(0.116667f, line.points.last().y, eps)
        assertEquals(1, chart.bands.size)
        assertEquals(ChartColor.REGIME_BULL, chart.bands[0].color)
        assertEquals(0f, chart.bands[0].start, eps)
        assertEquals(1f, chart.bands[0].end, eps)
        assertEquals(listOf(0.25f, 0.5f, 0.75f), chart.references.map { it.y })
        assertLabels(
            listOf(axis("+1") to 0f, axis("+0.5") to 0.25f, axis("0") to 0.5f, axis("-0.5") to 0.75f, axis("-1") to 1f),
            chart.yLabels,
        )
        assertLabels(listOf(month(9) to 0.097826f, month(10) to 0.423913f, month(11) to 0.760870f), chart.xLabels)
    }

    @Test
    fun `R-128 장세 화면의 짚을 수 있는 날`() {
        val touch = regime().chart.chart.touchPoints
        assertEquals(66, touch.size)
        val last = touch.last()
        assertEquals(1f, last.x, eps)
        assertEquals(1, last.ys.size)
        assertEquals(0.116667f, last.ys[0], eps)
        assertEquals(
            listOf(
                UiText(R.string.chart_date, listOf(2026, 11, 23)),
                UiText(R.string.chart_tooltip_composite, listOf("+0.77")),
                UiText(R.string.chart_tooltip_regime, listOf(UiText(R.string.stage_bull))),
            ),
            last.lines,
        )
    }

    @Test
    fun `R-118 섹터의 장세 화면은 그 섹터의 이름과 흐름`() {
        val semis = regime(id = "semiconductors")
        assertEquals(
            UiText(
                R.string.chart_subtitle_regime,
                listOf(UiText(R.string.regime_sector, listOf(UiText(R.string.target_semiconductors))), months(3)),
            ),
            semis.chart.subtitle,
        )
        val trail = overview().target("semiconductors")!!.regimes.single { it.isMain }.trail
        assertEquals(
            TrailChartMapper().regimeCard(rules, semis.title, trail, ChartRange.THREE_MONTHS).chart.lines,
            semis.chart.chart.lines,
        )
    }

    // R-135, R-133 값 없음, 장세 화면

    @Test
    fun `R-135 장세 화면을 5년으로 보면 앞이 값 없음`() {
        val card = regime(range = ChartRange.FIVE_YEARS).chart
        assertNoData(0f, 0.653341f, card.chart.noData)
        assertEquals(UiText(R.string.chart_no_data_regime, listOf(2025, 2)), card.noDataNote)
        assertEquals(0.653341f, card.chart.lines.single().points.first().x, eps)
        assertEquals(0.653341f, card.chart.bands.first().start, eps)
        assertLabels(
            listOf(yearMonth(21, 12) to 0.004381f, yearMonth(23, 8) to 0.337349f, yearMonth(25, 4) to 0.670865f),
            card.chart.xLabels,
        )
    }

    @Test
    fun `R-135 장세 화면을 1년으로 보면 값 없음이 없다`() {
        assertNull(regime(range = ChartRange.ONE_YEAR).chart.chart.noData)
    }

    @Test
    fun `R-135 1년 카드의 작은 차트는 범위와 상관없이 1년 구간으로 앞이 값 없음`() {
        listOf(null, ChartRange.ONE_YEAR, ChartRange.FIVE_YEARS).forEach { range ->
            val oneYear = regime(range = range).otherPeriods[1] as OtherPeriodCardUiState.Regime
            assertNoData(0f, 0.071233f, oneYear.miniChart.chart.noData)
            assertEquals(UiText(R.string.chart_no_data_regime, listOf(2025, 12)), oneYear.miniChart.noDataNote)
        }
    }

    // R-116 ~ R-121, R-129, R-135 주가 위치·금리 부담 화면의 차트 카드

    @Test
    fun `R-117 주가 위치 화면의 차트 카드`() {
        val card = price().chart
        assertEquals(UiText(R.string.chart_subtitle_valuation, listOf(UiText(R.string.price_position_name), years(2))), card.subtitle)
        assertEquals(
            listOf(
                UiText(R.string.chart_explain_price_ends, listOf(years(2))),
                UiText(R.string.chart_explain_price_stages, listOf(30, 70)),
                UiText(R.string.chart_explain_valuation_middle, listOf(years(2))),
            ),
            card.explanations,
        )
        assertEquals(ChartRange.TWO_YEARS, card.selectedRange)
        assertNull(card.footnote)
        assertNoData(0f, 0.060274f, card.chart.noData)
        assertEquals(UiText(R.string.chart_no_data_valuation, listOf(years(2), 2025, 1)), card.noDataNote)
        assertEquals(1, card.chart.bands.size)
        assertEquals(ChartColor.VALUATION_MIDDLE, card.chart.bands[0].color)
        assertEquals(0.060274f, card.chart.bands[0].start, eps)
        assertEquals(1f, card.chart.bands[0].end, eps)
        assertEquals(listOf(0.7f, 0.3f), card.chart.references.map { it.y })
        assertLabels(listOf(axis("0") to 1f, axis("30") to 0.7f, axis("70") to 0.3f, axis("100") to 0f), card.chart.yLabels)
        val last = card.chart.lines.single().points.last()
        assertEquals(1f, last.x, eps)
        assertEquals(0.5f, last.y, eps)
        assertEquals(
            listOf(
                UiText(R.string.chart_date, listOf(2026, 11, 23)),
                UiText(R.string.chart_tooltip_price, listOf(UiText(R.string.valuation_score, listOf(50, UiText(R.string.valuation_middle))))),
            ),
            card.chart.touchPoints.last().lines,
        )
        assertEquals(
            listOf(
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, UiText(R.string.chart_legend_score)),
                ChartLegendItem(ChartLegendKind.BAND, ChartColor.VALUATION_LOW, UiText(R.string.valuation_price_low)),
                ChartLegendItem(ChartLegendKind.BAND, ChartColor.VALUATION_MIDDLE, UiText(R.string.valuation_middle)),
                ChartLegendItem(ChartLegendKind.BAND, ChartColor.VALUATION_HIGH, UiText(R.string.valuation_price_high)),
                ChartLegendItem(ChartLegendKind.REFERENCE, null, UiText(R.string.chart_legend_boundaries, listOf(30, 70))),
            ),
            card.legend,
        )
    }

    @Test
    fun `R-117 금리 부담 화면의 차트 카드`() {
        val card = rate().chart
        assertEquals(UiText(R.string.chart_subtitle_valuation, listOf(UiText(R.string.rate_burden_name), years(2))), card.subtitle)
        assertEquals(
            listOf(
                UiText(R.string.chart_explain_rate_ends, listOf(years(2))),
                UiText(R.string.chart_explain_rate_stages, listOf(30, 70)),
                UiText(R.string.chart_explain_valuation_middle, listOf(years(2))),
            ),
            card.explanations,
        )
        assertNoData(0f, 0.042466f, card.chart.noData)
        assertEquals(UiText(R.string.chart_no_data_valuation, listOf(years(2), 2024, 12)), card.noDataNote)
        assertEquals(
            listOf(
                UiText(R.string.chart_date, listOf(2026, 11, 23)),
                UiText(R.string.chart_tooltip_rate, listOf(UiText(R.string.valuation_score, listOf(50, UiText(R.string.valuation_middle))))),
            ),
            card.chart.touchPoints.last().lines,
        )
        assertEquals(
            listOf(UiText(R.string.valuation_rate_low), UiText(R.string.valuation_middle), UiText(R.string.valuation_rate_high)),
            card.legend.filter { it.kind == ChartLegendKind.BAND }.map { it.text },
        )
    }

    @Test
    fun `R-126 주가 위치 화면을 1년으로 보면`() {
        val card = price(range = ChartRange.ONE_YEAR).chart
        assertNull(card.chart.noData)
        assertEquals(ChartRange.ONE_YEAR, card.selectedRange)
        assertLabels(
            listOf(yearMonth(25, 12) to 0.021918f, yearMonth(26, 4) to 0.353425f, yearMonth(26, 8) to 0.687671f),
            card.chart.xLabels,
        )
    }

    // R-128, R-129 데이터 B의 짚기 글

    @Test
    fun `R-129 데이터 B의 마지막 짚기 글은 메인 카드의 종합 점수와 같다`() {
        val detail = regime(dataB())
        assertEquals(
            listOf(
                UiText(R.string.chart_date, listOf(2026, 11, 23)),
                UiText(R.string.chart_tooltip_composite, listOf(detail.main.compositeScoreText)),
                UiText(R.string.chart_tooltip_regime, listOf(UiText(R.string.stage_bull))),
            ),
            detail.chart.chart.touchPoints.last().lines,
        )
    }

    // R-123, R-88, R-91, R-92 작은 차트

    @Test
    fun `R-123 장세 화면의 작은 차트는 그 카드의 기간만큼`() {
        val cards = regime().otherPeriods.map { it as OtherPeriodCardUiState.Regime }
        assertEquals(2, cards.size)
        cards.forEach { card ->
            val mini = card.miniChart.chart
            assertTrue(mini.yLabels.isEmpty())
            assertTrue(mini.touchPoints.isEmpty())
            assertEquals(listOf(0.25f, 0.5f, 0.75f), mini.references.map { it.y })
        }
        // 6개월 카드: 구간 2026-05-23 ~ 2026-11-23
        val six = cards[0].miniChart.chart
        assertEquals(131, six.lines.single().points.size)
        assertEquals(0.010870f, six.lines.single().points.first().x, eps)
        assertNull(six.noData)
        assertLabels(listOf(yearMonth(26, 6) to 0.048913f, yearMonth(26, 8) to 0.380435f, yearMonth(26, 10) to 0.711957f), six.xLabels)
        // 1년 카드: 구간 2025-11-23 ~ 2026-11-23
        val one = cards[1].miniChart.chart
        assertNoData(0f, 0.071233f, one.noData)
        assertEquals(0.071233f, one.lines.single().points.first().x, eps)
        assertLabels(listOf(yearMonth(25, 12) to 0.021918f, yearMonth(26, 4) to 0.353425f, yearMonth(26, 8) to 0.687671f), one.xLabels)
    }

    @Test
    fun `R-123 장세 화면의 작은 차트는 고른 범위와 상관없다`() {
        val sixMonth = overview().broadMarket.regimes.single { it.periodId == "6m" }.trail
        val byNull = regime().otherPeriods.map { (it as OtherPeriodCardUiState.Regime).miniChart }
        val byYear = regime(range = ChartRange.ONE_YEAR).otherPeriods.map { (it as OtherPeriodCardUiState.Regime).miniChart }
        assertEquals(TrailChartMapper().regimeMini(rules, sixMonth, PeriodLength(6, PeriodUnit.MONTHS)), byNull[0])
        assertEquals(byNull, byYear)
    }

    @Test
    fun `R-123 주가 위치 화면의 작은 차트는 그 카드의 기간만큼`() {
        val cards = price().otherPeriods.map { it as OtherPeriodCardUiState.Valuation }
        assertEquals(3, cards.size)
        cards.forEach { assertEquals(listOf(0.7f, 0.3f), it.miniChart.chart.references.map { r -> r.y }) }
        // 1년 카드
        assertNull(cards[0].miniChart.chart.noData)
        assertNull(cards[0].miniChart.noDataNote)
        assertLabels(
            listOf(yearMonth(25, 12) to 0.021918f, yearMonth(26, 4) to 0.353425f, yearMonth(26, 8) to 0.687671f),
            cards[0].miniChart.chart.xLabels,
        )
        // 3년 카드: 구간 2023-11-23 ~ 2026-11-23
        assertNoData(0f, 0.386861f, cards[1].miniChart.chart.noData)
        assertEquals(UiText(R.string.chart_no_data_valuation, listOf(years(3), 2025, 1)), cards[1].miniChart.noDataNote)
        assertLabels(
            listOf(yearMonth(23, 12) to 0.007299f, yearMonth(24, 12) to 0.341241f, yearMonth(25, 12) to 0.674270f),
            cards[1].miniChart.chart.xLabels,
        )
        // 5년 카드: 구간 2021-11-23 ~ 2026-11-23
        assertNoData(0f, 0.647317f, cards[2].miniChart.chart.noData)
        assertEquals(UiText(R.string.chart_no_data_valuation, listOf(years(5), 2025, 2)), cards[2].miniChart.noDataNote)
        assertLabels(
            listOf(yearMonth(21, 12) to 0.004381f, yearMonth(23, 8) to 0.337349f, yearMonth(25, 4) to 0.670865f),
            cards[2].miniChart.chart.xLabels,
        )
    }

    @Test
    fun `R-123 금리 부담 화면의 작은 차트는 그 카드의 기간만큼`() {
        val cards = rate().otherPeriods.map { it as OtherPeriodCardUiState.Valuation }
        assertNull(cards[0].miniChart.chart.noData)
        assertNoData(0f, 0.375f, cards[1].miniChart.chart.noData)
        assertEquals(UiText(R.string.chart_no_data_valuation, listOf(years(3), 2025, 1)), cards[1].miniChart.noDataNote)
        assertNoData(0f, 0.640197f, cards[2].miniChart.chart.noData)
        assertEquals(UiText(R.string.chart_no_data_valuation, listOf(years(5), 2025, 2)), cards[2].miniChart.noDataNote)
    }

    @Test
    fun `R-123 주가 위치 화면의 작은 차트는 고른 범위와 상관없다`() {
        fun minis(range: ChartRange?) = price(range = range).otherPeriods.map { (it as OtherPeriodCardUiState.Valuation).miniChart }
        assertEquals(minis(null), minis(ChartRange.FIVE_YEARS))
    }

    @Test
    fun `R-92 낼 수 없는 기간은 Unavailable이고 작은 차트가 없다`() {
        val changed = rules.copy(valuation = rules.valuation.withWindow("5y", 600))
        val last = price(rules = changed).otherPeriods.last()
        assertTrue(last is OtherPeriodCardUiState.Unavailable)
    }

    // R-125, R-130, R-138, P-69 근거 줄의 이동

    private fun three(id: String) = ItemLink(id, ChartRange.THREE_MONTHS)

    // 묶음마다 (덩이마다의 줄 수, 이동)
    private fun blockShape(groups: List<GroupUiState>) =
        groups.map { group -> group.blocks.map { it.indicators.size to it.link } }

    private val broadShape = listOf(
        listOf(3 to ItemLink("SPY", ChartRange.THREE_MONTHS)),
        listOf(1 to ItemLink("T10Y2Y", ChartRange.THREE_MONTHS), 1 to ItemLink("BAMLH0A0HYM2", ChartRange.THREE_MONTHS)),
    )

    @Test
    fun `R-125 전체 시장의 장세 화면은 주식 한 덩이와 채권 신호 두 덩이`() {
        val groups = regime().groups
        assertEquals(broadShape, blockShape(groups))
        assertEquals(
            listOf(R.string.indicator_above_average, R.string.indicator_from_high, R.string.indicator_average_slope).map { UiText(it) },
            groups[0].blocks.single().indicators.map { it.name },
        )
    }

    @Test
    fun `R-125 반도체의 장세 화면은 SMH를 여는 주식 한 덩이와 채권 신호 두 덩이`() {
        assertEquals(
            listOf(
                listOf(3 to three("SMH")),
                listOf(1 to three("T10Y2Y"), 1 to three("BAMLH0A0HYM2")),
            ),
            blockShape(regime(id = "semiconductors").groups),
        )
    }

    @Test
    fun `R-125 차트 카드의 범위를 바꿔도 덩이와 이동은 같다`() {
        assertEquals(broadShape, blockShape(regime(range = ChartRange.ONE_YEAR).groups))
        assertEquals(broadShape, blockShape(regime(range = ChartRange.FIVE_YEARS).groups))
    }

    @Test
    fun `R-125 다른 기간 카드에는 이동이 없고 주가 위치와 금리 부담의 근거 덩이는 그대로다`() {
        // 다른 기간 카드(6개월, 1년)의 근거 숫자는 글(UiText)뿐이라 이동을 갖지 않는다.
        val others = regime().otherPeriods.map { it as OtherPeriodCardUiState.Regime }
        assertEquals(2, others.size)
        others.forEach { card -> assertTrue(card.evidence.isNotEmpty()) }
        assertEquals(listOf(2 to ItemLink("SPY", ChartRange.TWO_YEARS)), price().main.evidence.map { it.lines.size to it.link })
        assertEquals(
            listOf("DFII10", "DGS10", "DFF", "CPIAUCSL").map { 1 to ItemLink(it, ChartRange.TWO_YEARS) },
            rate().main.evidence.map { it.lines.size to it.link },
        )
    }

    @Test
    fun `R-125 덩이를 펼친 줄은 규칙의 순서이고 글과 점수는 고치기 전과 같다`() {
        val groups = regime().groups
        assertEquals(
            listOf(
                IndicatorUiState(UiText(R.string.indicator_above_average), null, UiText(R.string.evidence_above_average, listOf(50, "0.0%")), "0.0", ScoreTone.ZERO),
                IndicatorUiState(UiText(R.string.indicator_from_high), null, UiText(R.string.evidence_from_high, listOf(months(3), "0.0%")), "+1.0", ScoreTone.POSITIVE),
                IndicatorUiState(UiText(R.string.indicator_average_slope), null, UiText(R.string.evidence_average_slope, listOf(50, 20, "0.0%")), "+1.0", ScoreTone.POSITIVE),
            ),
            groups[0].indicators,
        )
        assertEquals(
            listOf(
                IndicatorUiState(
                    UiText(R.string.indicator_yield_curve),
                    UiText(R.string.indicator_yield_curve_suffix),
                    UiText(R.string.evidence_value, listOf("+0.60%p")),
                    "+1.0",
                    ScoreTone.POSITIVE,
                ),
                IndicatorUiState(UiText(R.string.indicator_high_yield_spread), null, UiText(R.string.evidence_value, listOf("3.00%")), "+1.0", ScoreTone.POSITIVE),
            ),
            groups[1].indicators,
        )
    }

    // 시험용 규칙: 장세의 두 묶음의 항목을 바꾼다. 항목 ID는 이름 문구가 있는 것을 쓴다.
    private val curveSeries = IndicatorInput.Series(IndicatorSeries(DataSource.FRED, "T10Y2Y", SeriesKind.DAILY_VALUE))
    private val spreadSeries = IndicatorInput.Series(IndicatorSeries(DataSource.FRED, "BAMLH0A0HYM2", SeriesKind.DAILY_VALUE))
    private val highIsGood = ScoringRule.HighIsGood(zeroFrom = 0.0, plusFrom = 0.5)
    private val lowIsGood = ScoringRule.LowIsGood(plusBelow = 4.0, minusAbove = 6.0)

    private fun withGroups(stocks: List<IndicatorRule>, bonds: List<IndicatorRule>) = rules.copy(
        regime = rules.regime.copy(
            groups = rules.regime.groups.map { if (it.id == "stocks") it.copy(indicators = stocks) else it.copy(indicators = bonds) },
        ),
    )

    @Test
    fun `R-125 같은 이동이라도 사이에 다른 줄이 끼면 다른 덩이다`() {
        val changed = withGroups(
            stocks = listOf(
                IndicatorRule("above_average", IndicatorInput.TargetClose, ScoringRule.AboveAverage(averageBand = 0.02)),
                IndicatorRule("yield_curve", curveSeries, highIsGood),
                IndicatorRule("from_high", IndicatorInput.TargetClose, ScoringRule.FromHigh),
            ),
            bonds = listOf(IndicatorRule("high_yield_spread", spreadSeries, lowIsGood)),
        )
        val stocks = regime(rules = changed).groups.first()
        assertEquals(
            listOf(
                listOf(UiText(R.string.indicator_above_average)) to three("SPY"),
                listOf(UiText(R.string.indicator_yield_curve)) to three("T10Y2Y"),
                listOf(UiText(R.string.indicator_from_high)) to three("SPY"),
            ),
            stocks.blocks.map { block -> block.indicators.map { it.name } to block.link },
        )
    }

    @Test
    fun `R-125 같은 시리즈를 받는 항목이 이어지면 한 덩이다`() {
        val changed = withGroups(
            stocks = listOf(
                IndicatorRule("above_average", IndicatorInput.TargetClose, ScoringRule.AboveAverage(averageBand = 0.02)),
                IndicatorRule("from_high", IndicatorInput.TargetClose, ScoringRule.FromHigh),
            ),
            bonds = listOf(
                IndicatorRule("yield_curve", curveSeries, highIsGood),
                IndicatorRule("average_slope", curveSeries, highIsGood),
                IndicatorRule("high_yield_spread", spreadSeries, lowIsGood),
            ),
        )
        val bonds = regime(rules = changed).groups[1]
        assertEquals(
            listOf(
                listOf(UiText(R.string.indicator_yield_curve), UiText(R.string.indicator_average_slope)) to three("T10Y2Y"),
                listOf(UiText(R.string.indicator_high_yield_spread)) to three("BAMLH0A0HYM2"),
            ),
            bonds.blocks.map { block -> block.indicators.map { it.name } to block.link },
        )
    }

    @Test
    fun `R-130 주식 덩이는 그 대상의 ETF를 3개월로 열고 범위를 바꿔도 같다`() {
        listOf("broad_market" to "SPY", "semiconductors" to "SMH").forEach { (id, symbol) ->
            assertEquals(three(symbol), regime(id = id).groups[0].blocks.single().link)
            assertEquals(three(symbol), regime(id = id, range = ChartRange.FIVE_YEARS).groups[0].blocks.single().link)
        }
    }

    @Test
    fun `R-138 덩이마다 이동이 하나이고 줄에는 이동이 없다`() {
        val groups = regime().groups
        // 줄(IndicatorUiState)에는 이동 필드가 없다(컴파일로 보장). 덩이마다 이동이 하나 있다.
        assertTrue(groups.flatMap { it.blocks }.all { it.link != null })
        assertEquals(groups.map { g -> g.blocks.flatMap { it.indicators } }, groups.map { it.indicators })
        // 고치기 전 주식 줄 셋이 저마다 넘기던 것과 같다.
        assertEquals(ItemLink("SPY", ChartRange.THREE_MONTHS), groups[0].blocks.single().link)
    }

    @Test
    fun `R-125 주가 위치 화면의 근거는 한 덩이`() {
        val evidence = price().main.evidence
        assertEquals(1, evidence.size)
        assertEquals(2, evidence[0].lines.size)
        assertEquals(ItemLink("SPY", ChartRange.TWO_YEARS), evidence[0].link)
        assertEquals(ItemLink("SMH", ChartRange.TWO_YEARS), price(id = "semiconductors").main.evidence.single().link)
    }

    @Test
    fun `R-125 금리 부담 화면의 근거는 한 줄씩 네 덩이`() {
        val evidence = rate().main.evidence
        assertEquals(listOf(1, 1, 1, 1), evidence.map { it.lines.size })
        assertEquals(
            listOf("DFII10", "DGS10", "DFF", "CPIAUCSL").map { ItemLink(it, ChartRange.TWO_YEARS) },
            evidence.map { it.link },
        )
    }

    @Test
    fun `R-125 첫 화면과 섹터 화면의 카드에는 근거가 없다`() {
        val main = mapper.mainScreen(overview(), emptySet())
        assertTrue(main.pricePosition.evidence.isEmpty())
        assertTrue(main.rateBurden.evidence.isEmpty())
        assertTrue(mapper.sector(overview(), "semiconductors")!!.pricePosition.evidence.isEmpty())
    }

    // R-64, R-69, R-70 금리 부담 근거 네 줄

    private fun lines(builder: MarketDataTestData.Builder) = rate(builder).main.evidence.flatMap { it.lines }
    private fun same(value: String) = UiText(R.string.rate_evidence_real_yield_same, listOf(value))

    @Test
    fun `R-69 데이터 A의 근거 네 줄과 이름 아래 글`() {
        val card = rate().main
        assertEquals(UiText(R.string.rate_burden_subtitle, listOf("2.00%")), card.subtitle)
        assertEquals(
            listOf(
                same("2.00%"),
                UiText(R.string.rate_evidence_treasury, listOf("4.00%")),
                UiText(R.string.rate_evidence_policy, listOf("3.50%")),
                UiText(R.string.rate_evidence_inflation, listOf("3.0%", "2", "+1.0%p", 10)),
            ),
            card.evidence.flatMap { it.lines },
        )
    }

    @Test
    fun `R-69 1년 전보다 오르는 중과 내리는 중`() {
        assertEquals(
            UiText(R.string.rate_evidence_real_yield_change, listOf("2.00%", "+0.50%p", UiText(R.string.rate_evidence_rising))),
            lines(dataA().set(MoodTestData.REAL_YIELD, "2025-11-21", 1.50))[0],
        )
        assertEquals(
            UiText(R.string.rate_evidence_real_yield_change, listOf("2.00%", "-0.50%p", UiText(R.string.rate_evidence_falling))),
            lines(dataA().set(MoodTestData.REAL_YIELD, "2025-11-21", 2.50))[0],
        )
    }

    @Test
    fun `R-70 세 금리의 날짜가 기준 날짜와 다르면 이름 아래와 10년물, 기준금리에 붙이고 첫 줄에는 붙이지 않는다`() {
        val builder = dataA()
            .remove(MoodTestData.REAL_YIELD, "2026-11-23")
            .remove(MoodTestData.TREASURY_10Y, "2026-11-23")
            .remove(MoodTestData.POLICY_RATE, "2026-11-23")
        val card = rate(builder).main
        assertEquals(UiText(R.string.rate_burden_subtitle, listOf(withDate("2.00%", 11, 20))), card.subtitle)
        val lines = card.evidence.flatMap { it.lines }
        assertEquals(same("2.00%"), lines[0])
        assertEquals(UiText(R.string.rate_evidence_treasury, listOf(withDate("4.00%", 11, 20))), lines[1])
        assertEquals(UiText(R.string.rate_evidence_policy, listOf(withDate("3.50%", 11, 20))), lines[2])
    }

    @Test
    fun `R-64 첫 화면의 금리 부담 카드는 이름 아래 글과 점수가 전과 같고 근거가 없다`() {
        val card = mapper.mainScreen(overview(), emptySet()).rateBurden
        assertEquals(UiText(R.string.rate_burden_subtitle, listOf("2.00%")), card.subtitle)
        assertEquals(UiText(R.string.valuation_score, listOf(50, UiText(R.string.valuation_middle))), card.scoreText)
        assertTrue(card.evidence.isEmpty())
    }

    // R-124 다른 기간 설명

    @Test
    fun `R-124 다른 기간 설명에 작은 차트의 뜻을 붙인다`() {
        fun description(chartRes: Int) =
            UiText(R.string.other_periods_description_with_chart, listOf(UiText(R.string.other_periods_description), UiText(chartRes)))
        assertEquals(description(R.string.other_periods_chart_regime), regime().otherPeriodsDescription)
        assertEquals(description(R.string.other_periods_chart_price), price().otherPeriodsDescription)
        assertEquals(description(R.string.other_periods_chart_rate), rate().otherPeriodsDescription)
    }

    // R-136 문구의 숫자가 규칙에서 옴

    @Test
    fun `R-136 경계와 유지 일수를 바꾸면 문구와 자리가 그 값을 따른다`() {
        val changed = rules.copy(
            regime = rules.regime.copy(upperBoundary = 0.4, holdDays = 4),
            valuation = rules.valuation.copy(lowBoundary = 25, highBoundary = 75),
        )
        val regimeCard = regime(rules = changed).chart
        assertEquals(UiText(R.string.chart_explain_regime_stages, listOf("+0.4", "-0.5")), regimeCard.explanations[2])
        assertEquals(axis("+0.4"), regimeCard.chart.yLabels[1].text)
        assertEquals(0.3f, regimeCard.chart.yLabels[1].position, eps)
        assertEquals(listOf(0.3f, 0.5f, 0.75f), regimeCard.chart.references.map { it.y })
        assertEquals(UiText(R.string.chart_footnote_regime, listOf(4)), regimeCard.footnote)

        val priceCard = price(rules = changed).chart
        assertEquals(UiText(R.string.chart_explain_price_stages, listOf(25, 75)), priceCard.explanations[1])
        assertEquals(UiText(R.string.chart_legend_boundaries, listOf(25, 75)), priceCard.legend.last().text)
        assertLabels(listOf(axis("0") to 1f, axis("25") to 0.75f, axis("75") to 0.25f, axis("100") to 0f), priceCard.chart.yLabels)

        // 범위 단추 이름은 규칙을 따르지 않는 고정 문구다.
        assertEquals(
            listOf(R.string.chart_range_three_months, R.string.chart_range_one_year, R.string.chart_range_two_years, R.string.chart_range_five_years),
            ChartRange.entries.map { it.labelRes },
        )
    }
}
