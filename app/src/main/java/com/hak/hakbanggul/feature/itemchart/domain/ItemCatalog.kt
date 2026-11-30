package com.hak.hakbanggul.feature.itemchart.domain

import com.hak.hakbanggul.feature.marketmood.domain.IndicatorInput
import com.hak.hakbanggul.feature.marketmood.domain.MoodRules
import com.hak.hakbanggul.feature.marketmood.domain.ScoringRule

// 시리즈 ID로 항목의 종류를 찾는다. 시리즈 ID를 코드에 적지 않고 규칙에서의 자리로 가른다.
// 이 순서로 먼저 맞는 것: 대상의 종가 → 장세의 채권 신호 항목 → 실질금리 → 10년물 → 기준금리 → 소비자물가. 어디에도 없으면 null.
object ItemCatalog {

    fun find(rules: MoodRules, seriesId: String): ItemKind? {
        rules.targets().firstOrNull { it.closeSeries.seriesId == seriesId }?.let { target ->
            return ItemKind.Etf(target, rules.regime.mainPeriod().averageDays, rules.valuation.shortAverageDays)
        }
        rules.regime.groups.flatMap { it.indicators }.forEach { indicator ->
            val input = indicator.input
            val scoring = indicator.scoring
            if (input is IndicatorInput.Series && input.series.seriesId == seriesId &&
                (scoring is ScoringRule.HighIsGood || scoring is ScoringRule.LowIsGood)
            ) {
                return ItemKind.BondSignal(input.series, scoring)
            }
        }
        val valuation = rules.valuation
        return when (seriesId) {
            valuation.realYieldSeries.seriesId -> ItemKind.RealYield(valuation.realYieldSeries, valuation.yearAgoDays)
            valuation.treasury10ySeries.seriesId -> ItemKind.Treasury10y(valuation.treasury10ySeries)
            valuation.policyRateSeries.seriesId -> ItemKind.PolicyRate(valuation.policyRateSeries)
            valuation.consumerPriceSeries.seriesId -> ItemKind.Inflation(valuation.consumerPriceSeries, valuation.inflationTarget)
            else -> null
        }
    }
}
