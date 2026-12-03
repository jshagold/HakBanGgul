package com.hak.hakbanggul.feature.marketdata.domain

import kotlinx.coroutines.flow.Flow

// 지금 쓰는 시장 데이터의 규칙을 내준다. 나중에 규칙을 고치게 되면 이 구현만 바꾼다.
interface MarketDataRulesRepository {
    fun observe(): Flow<MarketDataRules>
}
