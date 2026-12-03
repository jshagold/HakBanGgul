package com.hak.hakbanggul.feature.marketdata.data

import com.hak.hakbanggul.feature.marketdata.domain.DefaultMarketDataRules
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataRules
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataRulesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

// 지금은 기본 규칙을 내준다.
class MarketDataRulesRepositoryImpl @Inject constructor() : MarketDataRulesRepository {
    override fun observe(): Flow<MarketDataRules> = flowOf(DefaultMarketDataRules.rules)
}
