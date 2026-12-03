package com.hak.hakbanggul.feature.indicatorcalc.domain

// 용어: 지표 계산의 기본 규칙
// 1년 전으로 보는 날 수를 적는 곳은 여기 하나다. 다른 기능의 규칙은 이것에서 가져간다.
object DefaultIndicatorCalcRules {
    val rules = IndicatorCalcRules(yearAgoDays = 365)
}
