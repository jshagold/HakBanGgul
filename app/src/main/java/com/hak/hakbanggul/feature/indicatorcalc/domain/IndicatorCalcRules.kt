package com.hak.hakbanggul.feature.indicatorcalc.domain

// 용어: 지표 계산
// 받아 둔 시리즈에서 여러 기능이 함께 쓰는 값(이동 평균, 그날이나 그 전의 가장 가까운 날의 값, 1년 전과의 차이,
// 물가의 1년 상승률)을 내는 기능.

// 용어: 지표 계산의 규칙
data class IndicatorCalcRules(
    // 용어: 1년 전으로 보는 날 수
    // 달력의 날 수
    val yearAgoDays: Int,
)
