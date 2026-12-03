package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.feature.marketdata.domain.ObserveRefreshStateUseCase
import com.hak.hakbanggul.feature.marketdata.domain.ObserveSourceKeysUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

// 첫 화면의 본문 종류를 내준다. 한 벌, 키, 받기 상태를 합쳐 MoodStatus.of로 내고, 같은 값이 이어지면 내지 않는다.
// 다른 기능에 내놓는 것은 ObserveMoodUseCase, ObserveMoodStatusUseCase, ObserveMarketDataSnapshotUseCase와
// 그 모델(MoodStatus, MarketDataSnapshot, MoodRules와 그 안의 모델 포함)뿐이다.
// 받기를 청하는 것과 받기 상태는 시장 데이터의 RequestRefreshUseCase, ObserveRefreshStateUseCase를 쓴다.
class ObserveMoodStatusUseCase @Inject constructor(
    private val observeOverview: ObserveMarketOverviewUseCase,
    private val observeSourceKeys: ObserveSourceKeysUseCase,
    private val observeRefreshState: ObserveRefreshStateUseCase,
) {
    operator fun invoke(): Flow<MoodStatus> =
        combine(observeSourceKeys(), observeOverview(), observeRefreshState()) { keys, overview, refresh ->
            MoodStatus.of(keys, overview, refresh)
        }.distinctUntilChanged()
}
