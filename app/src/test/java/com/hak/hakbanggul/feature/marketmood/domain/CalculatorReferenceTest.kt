package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.core.model.Trailed
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataA
import com.hak.hakbanggul.feature.regime.domain.RegimeTestData
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 버전업-006 단위 2 R-142: 고친 계산기가 참조 계산(고치기 전의 계산)과 같은 답을 낸다.
// 점수, 단계, 이어진 거래일 수, 기준 날짜, 흐름은 정확히 같고, 근거 비율(짧은·긴 괴리)만 1e-12 안이며
// 100을 곱해 소수 한 자리로 반올림한 값이 같다.
class CalculatorReferenceTest {

    private val valuation = ValuationCalculator()
    private val referenceValuation = ReferenceValuationCalculator()

    private val defaultRules = DefaultMoodRules.rules
    private val testRules = MoodTestData.RULES

    // 견주기

    private fun assertRatio(expected: Double, actual: Double) {
        assertTrue("$expected vs $actual", abs(expected - actual) <= 1e-12)
        assertEquals(percentText(expected), percentText(actual))
    }

    private fun percentText(ratio: Double): String =
        BigDecimal.valueOf(ratio).movePointRight(2).setScale(1, RoundingMode.HALF_UP).toPlainString()

    private fun assertSamePrices(
        expected: Map<String, Trailed<PricePositionAssessment, ValuationStage>>,
        actual: Map<String, Trailed<PricePositionAssessment, ValuationStage>>,
    ) {
        assertEquals(expected.keys.toList(), actual.keys.toList())
        expected.forEach { (id, e) ->
            val a = actual.getValue(id)
            assertEquals(id, e.trail, a.trail)
            assertEquals(id, e.value.copy(shortDeviation = 0.0, longDeviation = 0.0), a.value.copy(shortDeviation = 0.0, longDeviation = 0.0))
            assertRatio(e.value.shortDeviation, a.value.shortDeviation)
            assertRatio(e.value.longDeviation, a.value.longDeviation)
        }
    }

    @Test
    fun `R-142 R-72 R-74 R-77 데이터 L의 주가 위치가 기간마다 참조와 같다`() {
        val closes = RegimeTestData.dataL().getValue("SPY")
        for (rules in listOf(defaultRules, testRules)) {
            val v = rules.valuation
            val expected = referenceValuation.assessPricePositions(v, closes, CalcTestData.END, v.periods)
            assertSamePrices(expected, valuation.assessPricePositions(v, closes, CalcTestData.END, v.periods))
            if (rules === defaultRules) assertEquals(v.periods.map { it.id }, expected.keys.toList())
        }
    }

    @Test
    fun `R-142 R-75 R-77 실질금리 L의 금리 부담이 기간마다 참조와 같다`() {
        val values = CalcTestData.realYieldDataL()
        val v = defaultRules.valuation
        val expected = referenceValuation.assessRateBurdens(v, values, CalcTestData.END, v.periods)
        assertEquals(v.periods.map { it.id }, expected.keys.toList())
        assertEquals(expected, valuation.assessRateBurdens(v, values, CalcTestData.END, v.periods))
    }

    // 데이터 A

    @Test
    fun `R-142 R-102 데이터 A의 대상 넷의 주가 위치와 금리 부담이 참조와 같다`() {
        val values = dataA().build()
        val v = testRules.valuation
        testRules.targets().forEach { target ->
            val closes = values[target.closeSeries.seriesId]
            assertSamePrices(
                referenceValuation.assessPricePositions(v, closes, MoodTestData.END, v.periods),
                valuation.assessPricePositions(v, closes, MoodTestData.END, v.periods),
            )
        }
        assertEquals(
            referenceValuation.assessRateBurdens(v, values, MoodTestData.END, v.periods),
            valuation.assessRateBurdens(v, values, MoodTestData.END, v.periods),
        )
    }
}
