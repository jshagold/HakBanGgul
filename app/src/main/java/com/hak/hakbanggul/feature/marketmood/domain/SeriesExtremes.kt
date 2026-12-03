package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.feature.indicatorcalc.domain.DailySeries

// 매매 판단의 1년 낙폭. 시장 분위기만 쓰는 값이라 지표 계산의 DailySeries에 두지 않고 확장 함수로 둔다. 매매 판단 신규 개발에서 매매 판단으로 옮긴다.

// 그날의 종가와 최근 1년 최고 종가로 낸 낙폭(0 이하).
// 최근 1년 최고 종가: 그날로부터 1년 전의 같은 날부터 그날까지(두 날 포함)의 종가 가운데 가장 높은 값
fun DailySeries.drawdownAt(index: Int): Double {
    val value = values[index]
    val yearAgo = dates[index].minusYears(1)
    var high = value
    var i = index
    while (i >= 0 && !dates[i].isBefore(yearAgo)) {
        if (values[i] > high) high = values[i]
        i--
    }
    return (value - high) / high
}
