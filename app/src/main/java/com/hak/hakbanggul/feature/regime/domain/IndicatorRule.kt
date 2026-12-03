package com.hak.hakbanggul.feature.regime.domain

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
