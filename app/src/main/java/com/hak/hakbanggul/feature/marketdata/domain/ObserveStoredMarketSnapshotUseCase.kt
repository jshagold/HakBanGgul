package com.hak.hakbanggul.feature.marketdata.domain

import com.hak.hakbanggul.core.di.DefaultDispatcher
import com.hak.hakbanggul.core.model.DailyValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

// 규칙과 받아 둔 값으로 받아 둔 값과 기준 날짜를 내준다. 화면이나 받기 관리자 없이도 받아 둔 값으로 낸다.
// 받아 둔 값이 바뀔 때마다(받기가 끝날 때, 묶음이 저장될 때) 새로 내고, 같은 값이면 내지 않는다.
// 다른 기능에 내놓는 것은 RequestRefreshUseCase, ObserveRefreshStateUseCase, ObserveStoredMarketSnapshotUseCase,
// ObserveSourceKeysUseCase와 그 모델(MarketDataRules, FredSeriesRule, MarketTarget, IndicatorSeries, SeriesKind,
// StoredMarketSnapshot, RefreshCondition, RefreshRequestResult, RefreshState, RefreshFailure)뿐이다.
class ObserveStoredMarketSnapshotUseCase @Inject constructor(
    private val rulesRepository: MarketDataRulesRepository,
    private val marketDataRepository: MarketDataRepository,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<StoredMarketSnapshot> =
        combine(
            rulesRepository.observe(),
            marketDataRepository.observeStored().map { it.values }.distinctUntilChanged(),
        ) { rules, values -> snapshotOf(rules, values) }
            .distinctUntilChanged()
            .flowOn(dispatcher)

    private fun snapshotOf(rules: MarketDataRules, values: Map<String, List<DailyValue>>): StoredMarketSnapshot {
        val targetAsOfDates = LinkedHashMap<String, LocalDate>()
        rules.targets().forEach { target ->
            values[target.closeSeries.seriesId]?.maxOfOrNull { it.date }?.let { targetAsOfDates[target.id] = it }
        }
        val broadMarketAsOfDate = values[rules.broadMarket.closeSeries.seriesId]?.maxOfOrNull { it.date }
        return StoredMarketSnapshot(rules, values, targetAsOfDates, broadMarketAsOfDate)
    }
}
