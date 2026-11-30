package com.hak.hakbanggul.feature.itemchart.domain

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.cpiC
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.cpiValues
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.date
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.etfE
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.realSnapshot
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.snapshot
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.values
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData.withBondScoring
import com.hak.hakbanggul.feature.marketmood.domain.MarketDataSnapshot
import com.hak.hakbanggul.feature.marketmood.domain.MarketOverviewCalculator
import com.hak.hakbanggul.feature.marketmood.domain.MoodCalculator
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataA
import com.hak.hakbanggul.feature.marketmood.domain.RegimeCalculator
import com.hak.hakbanggul.feature.marketmood.domain.ScoringRule
import com.hak.hakbanggul.feature.marketmood.domain.ValuationCalculator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ItemTrailCalculatorTest {

    private val calculator = ItemTrailCalculator()
    private val eps = 1e-6

    private fun kind(snapshot: MarketDataSnapshot, seriesId: String): ItemKind = requireNotNull(ItemCatalog.find(snapshot.rules, seriesId))

    private fun trail(snapshot: MarketDataSnapshot, seriesId: String): ItemTrail? = calculator.trail(snapshot, kind(snapshot, seriesId))

    private fun assertPoint(date: String, value: Double, short: Double?, long: Double?, point: ItemTrailPoint) {
        assertEquals(date(date), point.date)
        assertEquals(value, point.value, eps)
        assertNullable(short, point.shortAverage)
        assertNullable(long, point.longAverage)
    }

    private fun assertNullable(expected: Double?, actual: Double?) {
        if (expected == null) assertNull(actual) else assertEquals(expected, requireNotNull(actual), eps)
    }

    private fun assertCurrent(date: String, value: Double, short: Double?, long: Double?, yearChange: Double?, current: ItemCurrentValue) {
        assertEquals(date(date), current.date)
        assertEquals(value, current.value, eps)
        assertNullable(short, current.shortAverage)
        assertNullable(long, current.longAverage)
        assertNullable(yearChange, current.yearChange)
    }

    // R-04, R-21, R-23, R-24 ETF

    @Test
    fun `R-24 ETF 값 E의 종가와 평균`() {
        val trail = requireNotNull(calculator.trail(etfE(), ItemKind.Etf(ItemTestData.SMALL_RULES.broadMarket, 3, 5)))
        val p = trail.points
        assertEquals(7, p.size)
        assertPoint("2026-11-13", 10.0, null, null, p[0])
        assertPoint("2026-11-16", 11.0, null, null, p[1])
        assertPoint("2026-11-17", 12.0, 11.0, null, p[2])
        assertPoint("2026-11-18", 13.0, 12.0, null, p[3])
        assertPoint("2026-11-19", 14.0, 13.0, 12.0, p[4])
        assertPoint("2026-11-20", 15.0, 14.0, 13.0, p[5])
        assertPoint("2026-11-23", 17.0, 15.333333, 14.2, p[6])
        assertEquals(date("2026-11-23"), trail.endDate)
        assertEquals(emptyList<Double>(), trail.references)
        assertCurrent("2026-11-23", 17.0, 15.333333, 14.2, null, trail.current)
    }

    @Test
    fun `R-23 ETF의 마지막 날은 그 대상의 기준 날짜`() {
        val trail = requireNotNull(calculator.trail(etfE(date("2026-11-20")), ItemKind.Etf(ItemTestData.SMALL_RULES.broadMarket, 3, 5)))
        assertEquals(6, trail.points.size)
        assertEquals(date("2026-11-20"), trail.points.last().date)
        assertCurrent("2026-11-20", 15.0, 14.0, 13.0, null, trail.current)
    }

    @Test
    fun `R-23 대상의 기준 날짜가 없으면 null`() {
        val snapshot = snapshot(mapOf("SPY" to ItemTestData.SPY_E))
        assertNull(calculator.trail(snapshot, ItemKind.Etf(ItemTestData.SMALL_RULES.broadMarket, 3, 5)))
    }

    // R-22, R-23 FRED의 날마다의 값

    private val dgs10 = values(
        "2026-11-16" to 4.10,
        "2026-11-17" to 4.20,
        "2026-11-19" to 4.30,
        "2026-11-20" to 4.40,
        "2026-11-23" to 4.92,
        "2026-11-24" to 5.00,
    )

    @Test
    fun `R-22 값이 없는 날은 건너뛰고 마지막 날 뒤는 버린다`() {
        val trail = requireNotNull(trail(snapshot(mapOf("DGS10" to dgs10), seriesDates = mapOf("DGS10" to date("2026-11-23"))), "DGS10"))
        assertEquals(
            listOf("2026-11-16", "2026-11-17", "2026-11-19", "2026-11-20", "2026-11-23").map(::date),
            trail.points.map { it.date },
        )
        assertCurrent("2026-11-23", 4.92, null, null, null, trail.current)
    }

    @Test
    fun `R-23 FRED의 마지막 날이 없거나 그날 값이 없으면 null`() {
        assertNull(trail(snapshot(mapOf("DGS10" to dgs10)), "DGS10"))
        assertNull(trail(snapshot(mapOf("DGS10" to dgs10), seriesDates = mapOf("DGS10" to date("2026-11-18"))), "DGS10"))
    }

    // R-26 점선

    @Test
    fun `R-26 점선의 값`() = runTest {
        val snapshot = realSnapshot(dataA())
        assertEquals(listOf(0.0, 0.5), requireNotNull(trail(snapshot, "T10Y2Y")).references)
        assertEquals(listOf(4.0, 6.0), requireNotNull(trail(snapshot, "BAMLH0A0HYM2")).references)
        assertEquals(listOf(0.02), requireNotNull(trail(snapshot, "CPIAUCSL")).references)
        listOf("DFII10", "DGS10", "DFF", "SPY").forEach {
            assertEquals(it, emptyList<Double>(), requireNotNull(trail(snapshot, it)).references)
        }

        val changed = realSnapshot(dataA(), MoodTestData.RULES.withBondScoring(ScoringRule.HighIsGood(0.1, 0.75), ScoringRule.LowIsGood(3.5, 6.5)))
        assertEquals(listOf(0.1, 0.75), requireNotNull(trail(changed, "T10Y2Y")).references)
        assertEquals(listOf(3.5, 6.5), requireNotNull(trail(changed, "BAMLH0A0HYM2")).references)
    }

    // R-04, P-02 실질금리의 1년 전과의 차이

    private val realYield = values(
        "2025-11-20" to 1.70,
        "2025-11-21" to 1.80,
        "2026-11-19" to 2.70,
        "2026-11-20" to 2.75,
        "2026-11-23" to 2.79,
        "2026-11-24" to 2.85,
    )

    private fun realYieldSnapshot(
        values: List<DailyValue> = realYield,
        seriesDate: LocalDate = date("2026-11-23"),
        broadMarketAsOfDate: LocalDate? = ItemTestData.END,
    ) = snapshot(mapOf("DFII10" to values), seriesDates = mapOf("DFII10" to seriesDate), broadMarketAsOfDate = broadMarketAsOfDate)

    private fun realYieldTrail(snapshot: MarketDataSnapshot) = calculator.trail(snapshot, ItemKind.RealYield(MoodTestData.RULES.valuation.realYieldSeries, 365))

    @Test
    fun `R-04 실질금리의 지금 값과 1년 전과의 차이`() {
        val trail = requireNotNull(realYieldTrail(realYieldSnapshot()))
        assertCurrent("2026-11-23", 2.79, null, null, 0.99, trail.current)
        assertEquals(5, trail.points.size)
        assertEquals(date("2026-11-23"), trail.points.last().date)
    }

    @Test
    fun `P-02 1년 전 값이 같으면 차이 0`() {
        val values = realYield.map { if (it.date == date("2025-11-21")) it.copy(value = 2.79) else it }
        assertEquals(0.0, requireNotNull(requireNotNull(realYieldTrail(realYieldSnapshot(values))).current.yearChange), eps)
    }

    @Test
    fun `P-02 1년 전 날은 전체 시장의 기준 날짜에서 센다`() {
        val values = realYield.filter { it.date != date("2026-11-23") }
        val trail = requireNotNull(realYieldTrail(realYieldSnapshot(values, seriesDate = date("2026-11-20"))))
        assertCurrent("2026-11-20", 2.75, null, null, 0.95, trail.current)
    }

    @Test
    fun `P-02 1년 전 값이나 전체 시장의 기준 날짜가 없으면 null`() {
        val values = realYield.filter { it.date != date("2025-11-21") && it.date != date("2025-11-20") }
        assertNull(realYieldTrail(realYieldSnapshot(values)))
        assertNull(realYieldTrail(realYieldSnapshot(broadMarketAsOfDate = null)))
    }

    // R-25, R-23 물가

    private fun cpiTrail(snapshot: MarketDataSnapshot) = calculator.trail(snapshot, ItemKind.Inflation(MoodTestData.RULES.valuation.consumerPriceSeries, 0.02))

    @Test
    fun `R-25 물가의 달마다의 1년 상승률`() {
        val trail = requireNotNull(cpiTrail(cpiC()))
        val expectedMonths = (0..12).map { date("2025-09-01").plusMonths(it.toLong()) }.filter { it != date("2025-10-01") }
        assertEquals(expectedMonths, trail.points.map { it.date })
        assertPoint("2025-09-01", 0.12, null, null, trail.points.first())
        assertEquals(0.117647, trail.points.first { it.date == date("2025-11-01") }.value, eps)
        assertPoint("2026-09-01", 0.107143, null, null, trail.points.last())
        assertEquals(date("2026-09-01"), trail.endDate)
        assertCurrent("2026-09-01", 0.107143, null, null, null, trail.current)
        assertEquals(listOf(0.02), trail.references)
    }

    @Test
    fun `R-23 물가의 달이 없으면 null`() {
        assertNull(cpiTrail(cpiC().copy(inflationMonth = null)))
    }

    @Test
    fun `R-25 같은 달 값이 둘이면 날짜순 앞의 것`() {
        val values = cpiValues() + DailyValue(date("2026-09-15"), 200.0)
        val trail = requireNotNull(cpiTrail(cpiC(values)))
        assertEquals(0.107143, trail.current.value, eps)
    }

    // R-35 시장 분위기와 같은 숫자

    private val overviewCalculator = MarketOverviewCalculator(
        MoodCalculator(RegimeCalculator(), ValuationCalculator()),
        RegimeCalculator(),
        ValuationCalculator(),
    )

    @Test
    fun `R-35 지금 값이 시장 분위기의 근거 숫자와 같다`() = runTest {
        val builder = dataA().set(MoodTestData.REAL_YIELD, "2025-11-21", 1.50)
        val snapshot = realSnapshot(builder)
        val overview = requireNotNull(overviewCalculator.assess(MoodTestData.RULES, builder.build()))
        val rate = requireNotNull(overview.rateBurdens.first { it.isMain }.value)

        val real = requireNotNull(trail(snapshot, "DFII10")).current
        assertCurrent("2026-11-23", 2.00, null, null, 0.50, real)
        assertEquals(rate.realYieldDate, real.date)
        assertEquals(rate.realYield, real.value, eps)
        assertEquals(rate.yearChange, requireNotNull(real.yearChange), eps)

        val cpi = requireNotNull(trail(snapshot, "CPIAUCSL")).current
        assertCurrent("2026-10-01", 0.03, null, null, null, cpi)
        assertEquals(YearMonth.of(2026, 10), rate.inflationMonth)
        assertEquals(rate.inflationMonth.atDay(1), cpi.date)
        assertEquals(rate.inflationRate, cpi.value, eps)

        assertEquals(overview.broadMarket.asOfDate, requireNotNull(trail(snapshot, "SPY")).current.date)
        assertCurrent("2026-11-23", 0.60, null, null, null, requireNotNull(trail(snapshot, "T10Y2Y")).current)
    }

    @Test
    fun `R-35 FRED의 마지막 날 값이 없으면 그 전 날로 시장 분위기와 같다`() = runTest {
        val builder = dataA().set(MoodTestData.REAL_YIELD, "2025-11-21", 1.50)
            .remove(MoodTestData.REAL_YIELD, "2026-11-23")
            .remove(MoodTestData.TREASURY_10Y, "2026-11-23")
            .remove(MoodTestData.POLICY_RATE, "2026-11-23")
        val snapshot = realSnapshot(builder)
        val overview = requireNotNull(overviewCalculator.assess(MoodTestData.RULES, builder.build()))
        val rate = requireNotNull(overview.rateBurdens.first { it.isMain }.value)

        listOf("DFII10", "DGS10", "DFF").forEach {
            assertEquals(it, date("2026-11-20"), requireNotNull(trail(snapshot, it)).current.date)
        }
        val real = requireNotNull(trail(snapshot, "DFII10")).current
        assertEquals(rate.realYieldDate, real.date)
        assertEquals(rate.yearChange, requireNotNull(real.yearChange), eps)
    }
}
