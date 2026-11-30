package com.hak.hakbanggul.feature.marketmood.domain

// 기간의 단위
enum class PeriodUnit { MONTHS, YEARS }

// 용어: 기간의 이름
// "3개월", "2년"처럼 문구에 끼우고, 다른 기간 카드의 작은 차트의 구간(달 수)에 쓴다.
// 계산에는 쓰지 않는다(계산은 일수로 한다).
data class PeriodLength(val amount: Int, val unit: PeriodUnit) {
    // 달 수: MONTHS는 amount, YEARS는 amount × 12
    val months: Int
        get() = when (unit) {
            PeriodUnit.MONTHS -> amount
            PeriodUnit.YEARS -> amount * 12
        }
}
