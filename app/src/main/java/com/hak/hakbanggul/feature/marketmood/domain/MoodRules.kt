package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.feature.marketdata.domain.MarketTarget

// 판정 규칙. 코드가 아니라 데이터로 둔다. 목록의 순서가 화면의 순서다.
data class MoodRules(
    // 용어: 전체 시장
    val broadMarket: MarketTarget,
    // 용어: 섹터
    // 이 순서가 화면의 순서다.
    val sectors: List<MarketTarget>,
    val regime: RegimeRules,
    // 용어: 매매 판단
    val valuation: ValuationRules,
) {
    // 전체 시장, 그 뒤 섹터 순서
    fun targets(): List<MarketTarget> = listOf(broadMarket) + sectors

    fun target(id: String): MarketTarget? = targets().firstOrNull { it.id == id }
}

// 용어: 묶음
data class IndicatorGroupRule(
    val id: String,
    val weight: Double,
    val indicators: List<IndicatorRule>,
)

// 용어: 항목
data class IndicatorRule(
    val id: String,
    val input: IndicatorInput,
    val scoring: ScoringRule,
)
