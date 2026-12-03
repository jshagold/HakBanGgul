package com.hak.hakbanggul.feature.marketdata.domain

import com.hak.hakbanggul.core.model.DailyValue
import java.time.LocalDate

// 용어: 받아 둔 값과 기준 날짜
// 받아 둔 값과 그 값으로 낸 대상마다·전체 시장의 기준 날짜. 다른 기능이 받는다.
data class StoredMarketSnapshot(
    val rules: MarketDataRules,
    // 받아 둔 값 그대로(시리즈 ID → 날짜 오름차순 값)
    val values: Map<String, List<DailyValue>>,
    // 대상 ID마다 그 대상의 종가 시리즈의 가장 늦은 날. 종가가 없는 대상은 넣지 않는다. targets() 차례다.
    val targetAsOfDates: Map<String, LocalDate>,
    // 전체 시장의 종가의 가장 늦은 날. 없으면 null
    val broadMarketAsOfDate: LocalDate?,
)
