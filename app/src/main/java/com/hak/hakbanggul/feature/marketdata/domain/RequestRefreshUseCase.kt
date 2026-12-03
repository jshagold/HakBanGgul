package com.hak.hakbanggul.feature.marketdata.domain

import javax.inject.Inject

// 다른 기능이 받아 달라고 청하는 곳.
// 다른 기능에 내놓는 것은 RequestRefreshUseCase, ObserveRefreshStateUseCase, ObserveStoredMarketSnapshotUseCase,
// ObserveSourceKeysUseCase와 그 모델(MarketDataRules, FredSeriesRule, MarketTarget, IndicatorSeries, SeriesKind,
// StoredMarketSnapshot, RefreshCondition, RefreshRequestResult, RefreshState, RefreshFailure)뿐이다.
// MarketDataRepository, MarketDataRefresher, RefreshMarketDataUseCase, FetchFreshness, FetchPacing, MarketCloseTimes,
// CloseRefreshScheduler는 다른 기능이 쓰지 않는다.
class RequestRefreshUseCase @Inject constructor(
    private val refresher: MarketDataRefresher,
) {
    // 받기가 끝난 뒤(또는 받지 않기로 한 뒤)에 돌아온다.
    suspend operator fun invoke(condition: RefreshCondition): RefreshRequestResult = refresher.request(condition)

    // 조건을 따져 맞으면 받기를 시작하고 곧바로 돌아온다(기다리지 않는다). 받는 중이면 아무것도 하지 않는다.
    fun start(condition: RefreshCondition) = refresher.start(condition)
}
