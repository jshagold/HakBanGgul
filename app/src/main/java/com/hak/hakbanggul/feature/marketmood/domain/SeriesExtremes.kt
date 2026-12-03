package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.feature.indicatorcalc.domain.DailySeries

// 장세의 고점과 매매 판단의 1년 낙폭. 시장 분위기만 쓰는 값이라 지표 계산의 DailySeries에 두지 않고 확장 함수로 둔다.

// 그 위치를 포함한 최근 count개 값의 최고. 부르는 쪽이 count개가 있는지 먼저 본다.
fun DailySeries.highAt(index: Int, count: Int): Double {
    var high = values[index]
    for (i in index - count + 1..index) if (values[i] > high) high = values[i]
    return high
}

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
