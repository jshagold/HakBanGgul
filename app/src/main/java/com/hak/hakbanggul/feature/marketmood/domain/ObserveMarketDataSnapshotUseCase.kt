package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.di.DefaultDispatcher
import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.core.model.DataSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

// 규칙과 받아 둔 값으로 받아 둔 값과 날짜들을 내준다. 한 벌을 기다리지 않고, 화면이나 받기 관리자 없이도 받아 둔 값으로 낸다.
// 받아 둔 값이 바뀔 때마다(받기가 끝날 때, 묶음이 저장될 때) 새로 내고, 같은 값이면 내지 않는다.
// 다른 기능에 내놓는 것은 ObserveMoodUseCase, RequestRefreshUseCase, ObserveRefreshStateUseCase, ObserveMoodStatusUseCase,
// ObserveMarketDataSnapshotUseCase와 그 모델(MoodRules와 그 안의 모델 포함)뿐이다.
class ObserveMarketDataSnapshotUseCase @Inject constructor(
    private val rulesRepository: MoodRulesRepository,
    private val marketDataRepository: MarketDataRepository,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<MarketDataSnapshot> =
        combine(
            rulesRepository.observe(),
            marketDataRepository.observeStored().map { it.values }.distinctUntilChanged(),
        ) { rules, values -> snapshotOf(rules, values) }
            .distinctUntilChanged()
            .flowOn(dispatcher)

    private fun snapshotOf(rules: MoodRules, values: Map<String, List<DailyValue>>): MarketDataSnapshot {
        val targetAsOfDates = LinkedHashMap<String, LocalDate>()
        rules.targets().forEach { target ->
            values[target.closeSeries.seriesId]?.maxOfOrNull { it.date }?.let { targetAsOfDates[target.id] = it }
        }
        val broadMarketAsOfDate = values[rules.broadMarket.closeSeries.seriesId]?.maxOfOrNull { it.date }
        val seriesDates = LinkedHashMap<String, LocalDate>()
        if (broadMarketAsOfDate != null) {
            rules.fetchYearsBySeries().keys
                .filter { it.source == DataSource.FRED && it.kind == SeriesKind.DAILY_VALUE }
                .forEach { series ->
                    values[series.seriesId]
                        ?.filter { !it.date.isAfter(broadMarketAsOfDate) }
                        ?.maxOfOrNull { it.date }
                        ?.let { seriesDates[series.seriesId] = it }
                }
        }
        val inflationMonth = broadMarketAsOfDate?.let {
            InflationRates.latest(values[rules.valuation.consumerPriceSeries.seriesId], it)?.month
        }
        return MarketDataSnapshot(rules, values, targetAsOfDates, broadMarketAsOfDate, seriesDates, inflationMonth)
    }
}
