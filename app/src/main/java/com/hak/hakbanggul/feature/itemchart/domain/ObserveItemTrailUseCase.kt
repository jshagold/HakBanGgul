package com.hak.hakbanggul.feature.itemchart.domain

import com.hak.hakbanggul.core.di.DefaultDispatcher
import com.hak.hakbanggul.feature.marketmood.domain.ObserveMarketDataSnapshotUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject

// 용어: 항목 차트
// 항목 하나의 값의 흐름을 내준다. 받아 둔 값과 날짜들이 올 때마다 종류를 찾고(없으면 Unknown) 값의 흐름을 낸다(없으면 NoValue).
// 계산용 디스패처에서 돌고, 같은 값이면 내지 않는다. 받기를 청하지 않는다(받아 둔 값만 쓴다).
class ObserveItemTrailUseCase @Inject constructor(
    private val observeSnapshot: ObserveMarketDataSnapshotUseCase,
    private val calculator: ItemTrailCalculator,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(seriesId: String): Flow<ItemTrailLookup> =
        observeSnapshot()
            .map { snapshot ->
                val kind = ItemCatalog.find(snapshot.rules, seriesId) ?: return@map ItemTrailLookup.Unknown
                calculator.trail(snapshot, kind)?.let { ItemTrailLookup.Ready(it, snapshot.rules) }
                    ?: ItemTrailLookup.NoValue(kind, snapshot.rules)
            }
            .distinctUntilChanged()
            .flowOn(dispatcher)
}
