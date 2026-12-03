package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.feature.indicatorcalc.domain.DefaultIndicatorCalcRules
import com.hak.hakbanggul.feature.marketdata.domain.DefaultMarketDataRules
import com.hak.hakbanggul.feature.marketdata.domain.IndicatorSeries

// 용어: 기본 규칙
// 항목을 더할 때는 여기에 한 줄, 화면의 IndicatorLabels와 strings.xml에 이름을 더한다.
// 대상은 시장 데이터의 기본 규칙(DefaultMarketDataRules)에 더한다.
object DefaultMoodRules {

    // 대상과 FRED 시리즈는 시장 데이터의 기본 규칙에서 가져온다. 티커나 시리즈의 출처·종류를 여기에 다시 적지 않는다.
    private val data = DefaultMarketDataRules.rules

    private fun series(id: String): IndicatorSeries = requireNotNull(data.series(id)) { "시장 데이터의 기본 규칙에 없는 시리즈: $id" }

    val rules = MoodRules(
        broadMarket = data.broadMarket,
        sectors = data.sectors,
        regime = RegimeRules(
            groups = listOf(
                IndicatorGroupRule(
                    id = "stocks",
                    weight = 0.7,
                    indicators = listOf(
                        IndicatorRule("above_average", IndicatorInput.TargetClose, ScoringRule.AboveAverage(averageBand = 0.02)),
                        IndicatorRule("from_high", IndicatorInput.TargetClose, ScoringRule.FromHigh),
                        IndicatorRule("average_slope", IndicatorInput.TargetClose, ScoringRule.AverageSlope),
                    ),
                ),
                IndicatorGroupRule(
                    id = "bond_signals",
                    weight = 0.3,
                    indicators = listOf(
                        IndicatorRule(
                            id = "yield_curve",
                            input = IndicatorInput.Series(series("T10Y2Y")),
                            scoring = ScoringRule.HighIsGood(zeroFrom = 0.0, plusFrom = 0.5),
                        ),
                        IndicatorRule(
                            id = "high_yield_spread",
                            input = IndicatorInput.Series(series("BAMLH0A0HYM2")),
                            scoring = ScoringRule.LowIsGood(plusBelow = 4.0, minusAbove = 6.0),
                        ),
                    ),
                ),
            ),
            upperBoundary = 0.5,
            lowerBoundary = -0.5,
            holdDays = 3,
            periods = listOf(
                RegimePeriod("3m", PeriodLength(3, PeriodUnit.MONTHS), 50, 63, 0.05, 0.10, 20),
                RegimePeriod("6m", PeriodLength(6, PeriodUnit.MONTHS), 100, 126, 0.07, 0.15, 40),
                RegimePeriod("1y", PeriodLength(1, PeriodUnit.YEARS), 200, 252, 0.10, 0.20, 80),
            ),
            mainPeriodId = "3m",
        ),
        valuation = ValuationRules(
            shortAverageDays = 200,
            longAverageDays = 756,
            longAverageLength = PeriodLength(3, PeriodUnit.YEARS),
            shortWeight = 2.0,
            longWeight = 1.0,
            smoothingDays = 20,
            lowBoundary = 30,
            highBoundary = 70,
            buffer = 5,
            threeMonthDays = 63,
            threeMonthLength = PeriodLength(3, PeriodUnit.MONTHS),
            periods = listOf(
                ValuationPeriod("1y", PeriodLength(1, PeriodUnit.YEARS), 252),
                ValuationPeriod("2y", PeriodLength(2, PeriodUnit.YEARS), 504),
                ValuationPeriod("3y", PeriodLength(3, PeriodUnit.YEARS), 756),
                ValuationPeriod("5y", PeriodLength(5, PeriodUnit.YEARS), 1260),
            ),
            mainPeriodId = "2y",
            realYieldSeries = series("DFII10"),
            treasury10ySeries = series("DGS10"),
            policyRateSeries = series("DFF"),
            consumerPriceSeries = series("CPIAUCSL"),
            yearAgoDays = DefaultIndicatorCalcRules.rules.yearAgoDays,
            inflationTarget = 0.02,
        ),
    )
}
