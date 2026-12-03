package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DataSource.FRED
import com.hak.hakbanggul.core.model.PeriodLength
import com.hak.hakbanggul.core.model.PeriodUnit.MONTHS
import com.hak.hakbanggul.core.model.PeriodUnit.YEARS
import com.hak.hakbanggul.feature.indicatorcalc.domain.DefaultIndicatorCalcRules
import com.hak.hakbanggul.feature.marketdata.domain.IndicatorSeries
import com.hak.hakbanggul.feature.marketdata.domain.SeriesKind
import com.hak.hakbanggul.feature.regime.domain.DefaultRegimeRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

// 대상과 받는 기간, 여유 시간의 테스트는 시장 데이터의 MarketDataRulesTest로 옮겼다.
// 장세의 묶음·항목·기간 테스트는 장세의 DefaultRegimeRulesTest로 옮겼다.
class MoodRulesTest {

    private val rules = DefaultMoodRules.rules

    // R-102

    @Test
    fun `R-102 매매 판단의 기간과 메인`() {
        assertEquals(
            listOf(
                ValuationPeriod("1y", PeriodLength(1, YEARS), 252),
                ValuationPeriod("2y", PeriodLength(2, YEARS), 504),
                ValuationPeriod("3y", PeriodLength(3, YEARS), 756),
                ValuationPeriod("5y", PeriodLength(5, YEARS), 1260),
            ),
            rules.valuation.periods,
        )
        assertEquals("2y", rules.valuation.mainPeriod().id)
    }

    // R-71

    @Test
    fun `R-71 기본 규칙의 매매 판단 값`() {
        val v = rules.valuation
        assertEquals(200, v.shortAverageDays)
        assertEquals(756, v.longAverageDays)
        assertEquals(PeriodLength(3, YEARS), v.longAverageLength)
        assertEquals(2.0, v.shortWeight, 0.0)
        assertEquals(1.0, v.longWeight, 0.0)
        assertEquals(20, v.smoothingDays)
        assertEquals(30, v.lowBoundary)
        assertEquals(70, v.highBoundary)
        assertEquals(5, v.buffer)
        assertEquals(63, v.threeMonthDays)
        assertEquals(PeriodLength(3, MONTHS), v.threeMonthLength)
        assertEquals(IndicatorSeries(FRED, "DFII10", SeriesKind.DAILY_VALUE), v.realYieldSeries)
        assertEquals(IndicatorSeries(FRED, "DGS10", SeriesKind.DAILY_VALUE), v.treasury10ySeries)
        assertEquals(IndicatorSeries(FRED, "DFF", SeriesKind.DAILY_VALUE), v.policyRateSeries)
        assertEquals(IndicatorSeries(FRED, "CPIAUCSL", SeriesKind.MONTHLY_VALUE), v.consumerPriceSeries)
        assertEquals(365, v.yearAgoDays)
        assertEquals(0.02, v.inflationTarget, 0.0)
    }

    // R-09 1년 전으로 보는 날 수는 지표 계산의 기본 규칙에서 온다

    @Test
    fun `R-09 매매 판단의 1년 전으로 보는 날 수는 지표 계산의 기본 규칙의 것과 같다`() {
        assertEquals(DefaultIndicatorCalcRules.rules.yearAgoDays, rules.valuation.yearAgoDays)
    }

    // 장세 R-15 시장 분위기의 기본 규칙은 장세의 기본 규칙을 그대로 쓴다

    @Test
    fun `장세 R-15 시장 분위기의 기본 규칙의 장세는 장세의 기본 규칙과 같은 객체다`() {
        assertSame(DefaultRegimeRules.rules, rules.regime)
    }
}
