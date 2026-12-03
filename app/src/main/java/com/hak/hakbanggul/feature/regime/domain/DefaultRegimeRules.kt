package com.hak.hakbanggul.feature.regime.domain

import com.hak.hakbanggul.core.model.PeriodLength
import com.hak.hakbanggul.core.model.PeriodUnit
import com.hak.hakbanggul.feature.marketdata.domain.DefaultMarketDataRules
import com.hak.hakbanggul.feature.marketdata.domain.IndicatorSeries

// 용어: 장세의 기본 규칙
// 장세의 항목을 더할 때는 여기에 한 줄, 시장 분위기의 IndicatorLabels와 strings.xml에 이름을 더한다.
// 채권 신호의 시리즈는 시장 데이터의 기본 규칙에서 가져온다. 티커나 시리즈의 출처·종류를 여기에 다시 적지 않는다.
object DefaultRegimeRules {

    private fun series(id: String): IndicatorSeries =
        requireNotNull(DefaultMarketDataRules.rules.series(id)) { "시장 데이터의 기본 규칙에 없는 시리즈: $id" }

    val rules: RegimeRules = RegimeRules(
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
    )
}
