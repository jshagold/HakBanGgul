package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DataSource.FRED
import com.hak.hakbanggul.feature.indicatorcalc.domain.DefaultIndicatorCalcRules
import com.hak.hakbanggul.feature.marketdata.domain.IndicatorSeries
import com.hak.hakbanggul.feature.marketdata.domain.SeriesKind
import com.hak.hakbanggul.feature.marketmood.domain.PeriodUnit.MONTHS
import com.hak.hakbanggul.feature.marketmood.domain.PeriodUnit.YEARS
import org.junit.Assert.assertEquals
import org.junit.Test

// 대상과 받는 기간, 여유 시간의 테스트는 시장 데이터의 MarketDataRulesTest로 옮겼다.
class MoodRulesTest {

    private val rules = DefaultMoodRules.rules

    // R-100

    @Test
    fun `R-100 장세의 묶음, 항목, 입력, 점수 기준, 비중, 경계, 유지 일수`() {
        val regime = rules.regime
        val expected = listOf(
            IndicatorGroupRule(
                "stocks",
                0.7,
                listOf(
                    IndicatorRule("above_average", IndicatorInput.TargetClose, ScoringRule.AboveAverage(0.02)),
                    IndicatorRule("from_high", IndicatorInput.TargetClose, ScoringRule.FromHigh),
                    IndicatorRule("average_slope", IndicatorInput.TargetClose, ScoringRule.AverageSlope),
                ),
            ),
            IndicatorGroupRule(
                "bond_signals",
                0.3,
                listOf(
                    IndicatorRule(
                        "yield_curve",
                        IndicatorInput.Series(IndicatorSeries(FRED, "T10Y2Y", SeriesKind.DAILY_VALUE)),
                        ScoringRule.HighIsGood(0.0, 0.5),
                    ),
                    IndicatorRule(
                        "high_yield_spread",
                        IndicatorInput.Series(IndicatorSeries(FRED, "BAMLH0A0HYM2", SeriesKind.DAILY_VALUE)),
                        ScoringRule.LowIsGood(4.0, 6.0),
                    ),
                ),
            ),
        )
        assertEquals(expected, regime.groups)
        assertEquals(1.0, regime.groups.sumOf { it.weight }, 1e-9)
        assertEquals(0.5, regime.upperBoundary, 0.0)
        assertEquals(-0.5, regime.lowerBoundary, 0.0)
        assertEquals(3, regime.holdDays)
    }

    // R-102

    @Test
    fun `R-102 장세와 매매 판단의 기간과 메인`() {
        assertEquals(
            listOf(
                RegimePeriod("3m", PeriodLength(3, MONTHS), 50, 63, 0.05, 0.10, 20),
                RegimePeriod("6m", PeriodLength(6, MONTHS), 100, 126, 0.07, 0.15, 40),
                RegimePeriod("1y", PeriodLength(1, YEARS), 200, 252, 0.10, 0.20, 80),
            ),
            rules.regime.periods,
        )
        assertEquals("3m", rules.regime.mainPeriod().id)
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
}
