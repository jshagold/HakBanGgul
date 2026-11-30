package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DailyValue
import java.time.LocalDate
import java.time.YearMonth

// 용어: 받아 둔 값과 날짜들
// 받아 둔 값과 그 값으로 낸 날짜들. 다른 기능(항목 차트)이 받는다. 대상의 화면 이름은 싣지 않는다.
data class MarketDataSnapshot(
    val rules: MoodRules,
    // 받아 둔 값 그대로(시리즈 ID → 날짜 오름차순 값)
    val values: Map<String, List<DailyValue>>,
    // 대상 ID마다 그 대상의 기준 날짜(그 종가 시리즈의 가장 늦은 날). 종가가 없는 대상은 없다.
    val targetAsOfDates: Map<String, LocalDate>,
    // 전체 시장의 기준 날짜. 전체 시장의 종가가 없으면 null
    val broadMarketAsOfDate: LocalDate?,
    // FRED의 날마다의 값 시리즈마다, 전체 시장의 기준 날짜나 그 전의 날 가운데 값이 있는 가장 가까운 날
    val seriesDates: Map<String, LocalDate>,
    // 물가의 1년 상승률을 낸 달. 낼 수 없거나 전체 시장의 기준 날짜가 없으면 null
    val inflationMonth: YearMonth?,
)
