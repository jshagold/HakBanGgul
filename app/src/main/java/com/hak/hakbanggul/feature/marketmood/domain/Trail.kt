package com.hak.hakbanggul.feature.marketmood.domain

import java.time.LocalDate

// 용어: 지나온 흐름의 하루
// 지나온 흐름(trail)의 하루. value는 장세면 그날의 현재 상태(소수 여섯 자리로 반올림한 값), 매매 판단이면 그날의 점수(정수를 Double로)다.
// stage는 그날의 표시 단계다(장세 MarketStage, 매매 판단 ValuationStage).
data class TrailPoint<S>(val date: LocalDate, val value: Double, val stage: S)

// 콘텐츠 하나와 그 지나온 흐름. 흐름은 날짜 오름차순이고, 첫 계산할 수 있는 날부터 그 콘텐츠의 마지막 날까지다.
data class Trailed<V, S>(val value: V, val trail: List<TrailPoint<S>>)
