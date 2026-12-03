package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.di.DefaultDispatcher
import com.hak.hakbanggul.core.model.DataSource
import com.hak.hakbanggul.feature.indicatorcalc.domain.DailySeries
import com.hak.hakbanggul.feature.indicatorcalc.domain.InflationRates
import com.hak.hakbanggul.feature.marketdata.domain.IndicatorSeries
import com.hak.hakbanggul.feature.marketdata.domain.ObserveStoredMarketSnapshotUseCase
import com.hak.hakbanggul.feature.marketdata.domain.SeriesKind
import com.hak.hakbanggul.feature.marketdata.domain.StoredMarketSnapshot
import com.hak.hakbanggul.feature.regime.domain.IndicatorInput
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

// 규칙과 받아 둔 값으로 받아 둔 값과 날짜들을 내준다. 한 벌을 기다리지 않고, 화면이나 받기 관리자 없이도 받아 둔 값으로 낸다.
// 받아 둔 값과 대상마다·전체 시장의 기준 날짜는 시장 데이터에서 받고, FRED 시리즈마다의 날과 물가의 달은 여기서 낸다.
// 받아 둔 값이 바뀔 때마다(받기가 끝날 때, 묶음이 저장될 때) 새로 내고, 같은 값이면 내지 않는다.
// 다른 기능에 내놓는 것은 ObserveMoodUseCase, ObserveMoodStatusUseCase, ObserveMarketDataSnapshotUseCase와
// 그 모델(MoodStatus, MarketDataSnapshot, MoodRules와 그 안의 모델 포함)뿐이다.
// 받기를 청하는 것과 받기 상태는 시장 데이터의 RequestRefreshUseCase, ObserveRefreshStateUseCase를 쓴다.
class ObserveMarketDataSnapshotUseCase @Inject constructor(
    private val rulesRepository: MoodRulesRepository,
    private val observeStoredSnapshot: ObserveStoredMarketSnapshotUseCase,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<MarketDataSnapshot> =
        combine(rulesRepository.observe(), observeStoredSnapshot()) { rules, stored -> snapshotOf(rules, stored) }
            .distinctUntilChanged()
            .flowOn(dispatcher)

    private fun snapshotOf(rules: MoodRules, stored: StoredMarketSnapshot): MarketDataSnapshot {
        val values = stored.values
        val targetAsOfDates = stored.targetAsOfDates
        val broadMarketAsOfDate = stored.broadMarketAsOfDate
        val seriesDates = LinkedHashMap<String, LocalDate>()
        if (broadMarketAsOfDate != null) {
            judgedSeries(rules)
                .filter { it.source == DataSource.FRED && it.kind == SeriesKind.DAILY_VALUE }
                .forEach { series ->
                    // 전체 시장의 기준 날짜나 그 전의 날 가운데 값이 있는 가장 가까운 날. 값이 없거나 그런 날이 없으면 넣지 않는다.
                    val list = values[series.seriesId]
                    if (!list.isNullOrEmpty()) {
                        val daily = DailySeries.of(list)
                        val index = daily.floorIndex(broadMarketAsOfDate)
                        if (index >= 0) seriesDates[series.seriesId] = daily.dates[index]
                    }
                }
        }
        val inflationMonth = broadMarketAsOfDate?.let {
            InflationRates.latest(values[rules.valuation.consumerPriceSeries.seriesId], it)?.month
        }
        return MarketDataSnapshot(rules, values, targetAsOfDates, broadMarketAsOfDate, seriesDates, inflationMonth)
    }

    // 판정이 쓰는 시리즈. 시리즈 ID가 같은 것은 처음 나온 것 하나만 둔다.
    // 순서는 장세의 시리즈 항목 → 실질금리 → 10년물 → 기준금리 → 소비자물가다(전에 MoodRules.fetchYearsBySeries가 낸 순서와 같다).
    private fun judgedSeries(rules: MoodRules): List<IndicatorSeries> =
        buildList {
            rules.regime.groups.forEach { group ->
                group.indicators.forEach { indicator ->
                    val input = indicator.input
                    if (input is IndicatorInput.Series) add(input.series)
                }
            }
            add(rules.valuation.realYieldSeries)
            add(rules.valuation.treasury10ySeries)
            add(rules.valuation.policyRateSeries)
            add(rules.valuation.consumerPriceSeries)
        }.distinctBy { it.seriesId }
}
