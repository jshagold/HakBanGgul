package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.PeriodLength
import com.hak.hakbanggul.core.model.PeriodUnit
import com.hak.hakbanggul.feature.indicatorcalc.domain.DefaultIndicatorCalcRules
import com.hak.hakbanggul.feature.marketdata.domain.DefaultMarketDataRules
import com.hak.hakbanggul.feature.marketdata.domain.IndicatorSeries
import com.hak.hakbanggul.feature.regime.domain.DefaultRegimeRules

// 용어: 기본 규칙
// 장세의 항목은 장세의 기본 규칙(DefaultRegimeRules)에 더한다.
// 대상은 시장 데이터의 기본 규칙(DefaultMarketDataRules)에 더한다.
object DefaultMoodRules {

    // 대상과 FRED 시리즈는 시장 데이터의 기본 규칙에서 가져온다. 티커나 시리즈의 출처·종류를 여기에 다시 적지 않는다.
    private val data = DefaultMarketDataRules.rules

    private fun series(id: String): IndicatorSeries = requireNotNull(data.series(id)) { "시장 데이터의 기본 규칙에 없는 시리즈: $id" }

    val rules = MoodRules(
        broadMarket = data.broadMarket,
        sectors = data.sectors,
        regime = DefaultRegimeRules.rules,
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
