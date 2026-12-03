package com.hak.hakbanggul.feature.regime.domain

import com.hak.hakbanggul.core.model.DataSource.FRED
import com.hak.hakbanggul.core.model.PeriodLength
import com.hak.hakbanggul.core.model.PeriodUnit.MONTHS
import com.hak.hakbanggul.core.model.PeriodUnit.YEARS
import com.hak.hakbanggul.feature.marketdata.domain.IndicatorSeries
import com.hak.hakbanggul.feature.marketdata.domain.SeriesKind
import org.junit.Assert.assertEquals
import org.junit.Test

// 장세의 기본 규칙. 시장 분위기의 MoodRulesTest에서 옮겼다.
class DefaultRegimeRulesTest {

    private val rules = DefaultRegimeRules.rules

    // R-02, R-15

    @Test
    fun `R-02 R-15 묶음, 항목, 입력, 점수 기준, 비중, 경계, 유지 일수`() {
        val regime = rules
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

    // R-01

    @Test
    fun `R-01 장세의 기간과 메인`() {
        assertEquals(
            listOf(
                RegimePeriod("3m", PeriodLength(3, MONTHS), 50, 63, 0.05, 0.10, 20),
                RegimePeriod("6m", PeriodLength(6, MONTHS), 100, 126, 0.07, 0.15, 40),
                RegimePeriod("1y", PeriodLength(1, YEARS), 200, 252, 0.10, 0.20, 80),
            ),
            rules.periods,
        )
        assertEquals("3m", rules.mainPeriod().id)
    }
}
