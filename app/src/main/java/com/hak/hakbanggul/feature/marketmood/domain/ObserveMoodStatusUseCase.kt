package com.hak.hakbanggul.feature.marketmood.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

// 첫 화면의 본문 종류를 내준다. 한 벌, 키, 받기 상태를 합쳐 MoodStatus.of로 내고, 같은 값이 이어지면 내지 않는다.
// 다른 기능에 내놓는 것은 ObserveMoodUseCase, RequestRefreshUseCase, ObserveRefreshStateUseCase, ObserveMoodStatusUseCase,
// ObserveMarketDataSnapshotUseCase와 그 모델뿐이다.
class ObserveMoodStatusUseCase @Inject constructor(
    private val observeOverview: ObserveMarketOverviewUseCase,
    private val observeSourceKeys: ObserveSourceKeysUseCase,
    private val refresher: MarketDataRefresher,
) {
    operator fun invoke(): Flow<MoodStatus> =
        combine(observeSourceKeys(), observeOverview(), refresher.state) { keys, overview, refresh ->
            MoodStatus.of(keys, overview, refresh)
        }.distinctUntilChanged()
}
