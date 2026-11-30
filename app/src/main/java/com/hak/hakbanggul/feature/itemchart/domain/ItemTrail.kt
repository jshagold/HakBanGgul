package com.hak.hakbanggul.feature.itemchart.domain

import com.hak.hakbanggul.feature.marketmood.domain.MoodRules
import java.time.LocalDate

// 용어: 값의 흐름의 하루
// 하루의 값(물가는 달 하나의 1년 상승률, 날짜는 그 달 1일). 평균은 Etf만이고 낼 수 없는 날은 null이다.
data class ItemTrailPoint(
    val date: LocalDate,
    val value: Double,
    val shortAverage: Double? = null,
    val longAverage: Double? = null,
)

// 용어: 지금 값
// 마지막 날의 값과 그날. 평균은 Etf만, yearChange(1년 전과의 차이)는 RealYield만이다.
// 물가의 목표와의 차이는 싣지 않는다(화면 쪽이 값과 목표로 낸다).
data class ItemCurrentValue(
    val date: LocalDate,
    val value: Double,
    val shortAverage: Double?,
    val longAverage: Double?,
    val yearChange: Double?,
)

// 용어: 값의 흐름
// points는 날짜 오름차순으로 받아 둔 첫 날부터 마지막 날까지, references는 점선의 값이다.
data class ItemTrail(
    val kind: ItemKind,
    // 용어: 마지막 날
    val endDate: LocalDate,
    val points: List<ItemTrailPoint>,
    val references: List<Double>,
    // 용어: 지금 값
    val current: ItemCurrentValue,
)

// 시리즈 ID로 찾은 값의 흐름. Unknown은 규칙에 없는 시리즈 ID, NoValue는 지금 값을 낼 수 없음이다.
sealed interface ItemTrailLookup {
    data object Unknown : ItemTrailLookup

    data class NoValue(val kind: ItemKind, val rules: MoodRules) : ItemTrailLookup

    data class Ready(val trail: ItemTrail, val rules: MoodRules) : ItemTrailLookup
}
