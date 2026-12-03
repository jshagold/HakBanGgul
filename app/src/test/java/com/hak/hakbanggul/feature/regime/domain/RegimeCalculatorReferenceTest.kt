package com.hak.hakbanggul.feature.regime.domain

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.core.model.PeriodLength
import com.hak.hakbanggul.core.model.PeriodUnit
import com.hak.hakbanggul.core.model.Trailed
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

// 시장 분위기 버전업-006 단위 2, R-11: 고친 계산기가 참조 계산(고치기 전의 계산)과 같은 답을 낸다.
// 점수, 단계, 이어진 거래일 수, 기준 날짜, 흐름은 정확히 같고, 근거 비율은 1e-12 안이며 100을 곱해 소수 한 자리로 반올림한 값이 같다.
class RegimeCalculatorReferenceTest {

    private val regime = RegimeCalculator()
    private val referenceRegime = ReferenceRegimeCalculator()

    private val rules = DefaultRegimeRules.rules
    private val small = RegimePeriod("t", PeriodLength(1, PeriodUnit.MONTHS), 3, 4, 0.05, 0.10, 2)

    // 견주기

    private fun assertRatio(expected: Double, actual: Double) {
        assertTrue("$expected vs $actual", abs(expected - actual) <= 1e-12)
        assertEquals(percentText(expected), percentText(actual))
    }

    private fun percentText(ratio: Double): String =
        BigDecimal.valueOf(ratio).movePointRight(2).setScale(1, RoundingMode.HALF_UP).toPlainString()

    private fun RegimeAssessment.ratios(): List<Double> =
        groups.flatMap { g -> g.indicators.mapNotNull { (it.evidence as? IndicatorEvidence.RatioEvidence)?.ratio } }

    private fun RegimeAssessment.withoutRatios(): RegimeAssessment = copy(
        groups = groups.map { g ->
            g.copy(
                indicators = g.indicators.map {
                    if (it.evidence is IndicatorEvidence.RatioEvidence) it.copy(evidence = IndicatorEvidence.RatioEvidence(0.0)) else it
                },
            )
        },
    )

    private fun assertSameRegime(expected: Trailed<RegimeAssessment, MarketStage>?, actual: Trailed<RegimeAssessment, MarketStage>?) {
        if (expected == null) {
            assertNull(actual)
            return
        }
        assertNotNull(actual)
        actual!!
        assertEquals(expected.trail, actual.trail)
        assertEquals(expected.value.withoutRatios(), actual.value.withoutRatios())
        val ratios = expected.value.ratios()
        assertEquals(ratios.size, actual.value.ratios().size)
        ratios.zip(actual.value.ratios()).forEach { (e, a) -> assertRatio(e, a) }
    }

    private fun closesUpTo(values: Map<String, List<DailyValue>>, n: Int) = values + ("SPY" to values.getValue("SPY").take(n))

    // 데이터 S, 날마다

    @Test
    fun `R-11 R-03 R-06 데이터 S의 작은 기간을 날마다 참조와 같게 낸다`() {
        val data = RegimeTestData.dataS()
        for (n in 5..37) {
            val values = closesUpTo(data, n)
            val closes = values.getValue("SPY")
            assertSameRegime(
                referenceRegime.assessWithTrail(rules, small, closes, values),
                regime.assessWithTrail(rules, small, closes, values),
            )
        }
    }

    private fun scoreOn(day: Int, indicatorId: String): Double {
        val values = closesUpTo(RegimeTestData.dataS(), day)
        val result = requireNotNull(regime.assess(rules, small, values.getValue("SPY"), values))
        return result.groups.flatMap { it.indicators }.single { it.id == indicatorId }.score
    }

    @Test
    fun `R-06 R-03 데이터 S의 경계에 꼭 걸리는 날`() {
        assertEquals(1.0, scoreOn(9, "above_average"), 0.0)
        assertEquals(0.0, scoreOn(12, "above_average"), 0.0)
        assertEquals(1.0, scoreOn(17, "from_high"), 0.0)
        assertEquals(-1.0, scoreOn(21, "from_high"), 0.0)
        listOf(19, 26, 27, 28, 29, 30).forEach { assertEquals("day $it", 1.0, scoreOn(it, "average_slope"), 0.0) }
    }

    // 데이터 L

    @Test
    fun `R-11 R-10 데이터 L의 장세와 흐름이 기간마다 참조와 같다`() {
        val values = RegimeTestData.dataL()
        val closes = values.getValue("SPY")
        val sizes = mutableListOf<Int>()
        rules.periods.forEach { period ->
            val expected = referenceRegime.assessWithTrail(rules, period, closes, values)
            assertSameRegime(expected, regime.assessWithTrail(rules, period, closes, values))
            sizes += requireNotNull(expected).trail.size
        }
        assertEquals(listOf(3452, 3382, 3242), sizes)
    }

    // 데이터 A

    @Test
    fun `R-11 R-01 데이터 A의 대상 넷의 장세가 기간마다 참조와 같다`() {
        val values = MarketDataTestData.dataA().build()
        MarketDataTestData.RULES.targets().forEach { target ->
            val closes = values[target.closeSeries.seriesId]
            rules.periods.forEach { period ->
                assertSameRegime(
                    referenceRegime.assessWithTrail(rules, period, closes, values),
                    regime.assessWithTrail(rules, period, closes, values),
                )
            }
        }
    }
}
