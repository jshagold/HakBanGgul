package com.hak.hakbanggul.feature.marketmood.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hak.hakbanggul.core.model.DataSource
import com.hak.hakbanggul.core.network.ApiKeyAvailability
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.feature.marketdata.domain.ObserveRefreshStateUseCase
import com.hak.hakbanggul.feature.marketdata.domain.ObserveSourceKeysUseCase
import com.hak.hakbanggul.feature.marketdata.domain.RefreshState
import com.hak.hakbanggul.feature.marketmood.domain.MarketOverview
import com.hak.hakbanggul.feature.marketmood.domain.MarketOverviewState
import com.hak.hakbanggul.feature.marketmood.domain.MoodRules
import com.hak.hakbanggul.feature.marketmood.domain.MoodStatus
import com.hak.hakbanggul.feature.marketmood.domain.ObserveMarketOverviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// 이동 경로의 인자 이름. 상세 화면과 섹터 화면의 ViewModel이 SavedStateHandle로 대상 ID를 받는다.
const val TARGET_ID_ARG = "targetId"

// 상세 화면과 섹터 화면의 상태를 만든다. 한 벌, 키 쓸 수 있음 여부, 받기 상태를 받기 전에는 Undecided다.
// 위부터: 첫 화면의 본문(MoodStatus.of)이 돌아갈 본문(키 안내, 받는 중, 받지 못함)이면 BackToMain,
// 계산 중이면 규칙으로 만든 위쪽 줄로 Calculating(calculating이 null이면 대상을 찾지 못해 BackToMain),
// 그 밖(판정)이면 build가 null(대상을 찾지 못함, 메인 콘텐츠를 낼 수 없음)일 때 BackToMain, 아니면 Shown이다.
// 한 벌이 바뀌거나(묶음이 저장될 때마다 포함) 고른 범위가 바뀔 때마다 다시 만든다. 범위는 그대로 남는다.
internal fun <T> detailState(
    overview: Flow<MarketOverviewState>,
    keys: Flow<Map<DataSource, ApiKeyAvailability>>,
    refresh: Flow<RefreshState>,
    range: Flow<ChartRange?>,
    scope: CoroutineScope,
    calculating: (MoodRules) -> DetailUiState.Calculating?,
    build: (MarketOverview, ChartRange?) -> T?,
): StateFlow<DetailUiState<T>> =
    combine(overview, keys, refresh, range) { value, availability, refreshState, selected ->
        val status = MoodStatus.of(availability, value, refreshState)
        when {
            status.returnsToMain -> DetailUiState.BackToMain
            value is MarketOverviewState.Calculating -> calculating(value.rules) ?: DetailUiState.BackToMain
            else -> (value as? MarketOverviewState.Ready)?.overview?.let { build(it, selected) }?.let { DetailUiState.Shown(it) }
                ?: DetailUiState.BackToMain
        }
    }.stateIn(scope, SharingStarted.Eagerly, DetailUiState.Undecided)

private fun SavedStateHandle.targetId(): String = get<String>(TARGET_ID_ARG).orEmpty()

@HiltViewModel
class RegimeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeOverview: ObserveMarketOverviewUseCase,
    observeSourceKeys: ObserveSourceKeysUseCase,
    observeRefreshState: ObserveRefreshStateUseCase,
    mapper: MoodUiMapper,
) : ViewModel() {
    private val targetId = savedStateHandle.targetId()

    // 고른 범위. 메모리에만 든다(앱이 꺼졌다 다시 만들어지면 메인 범위로). null은 메인 기간의 범위다.
    private val range = MutableStateFlow<ChartRange?>(null)

    val uiState: StateFlow<DetailUiState<RegimeDetailUiState>> =
        detailState(
            observeOverview(),
            observeSourceKeys(),
            observeRefreshState(),
            range,
            viewModelScope,
            calculating = { mapper.regimeCalculating(it, targetId) },
        ) { overview, selected -> mapper.regimeDetail(overview, targetId, selected) }

    fun onRangeSelected(range: ChartRange) {
        this.range.value = range
    }
}

@HiltViewModel
class PricePositionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeOverview: ObserveMarketOverviewUseCase,
    observeSourceKeys: ObserveSourceKeysUseCase,
    observeRefreshState: ObserveRefreshStateUseCase,
    mapper: MoodUiMapper,
) : ViewModel() {
    private val targetId = savedStateHandle.targetId()

    private val range = MutableStateFlow<ChartRange?>(null)

    val uiState: StateFlow<DetailUiState<PricePositionDetailUiState>> =
        detailState(
            observeOverview(),
            observeSourceKeys(),
            observeRefreshState(),
            range,
            viewModelScope,
            calculating = { mapper.pricePositionCalculating(it, targetId) },
        ) { overview, selected -> mapper.pricePositionDetail(overview, targetId, selected) }

    fun onRangeSelected(range: ChartRange) {
        this.range.value = range
    }
}

// 대상 ID가 없다(금리 부담은 대상과 상관없다).
@HiltViewModel
class RateBurdenViewModel @Inject constructor(
    observeOverview: ObserveMarketOverviewUseCase,
    observeSourceKeys: ObserveSourceKeysUseCase,
    observeRefreshState: ObserveRefreshStateUseCase,
    mapper: MoodUiMapper,
) : ViewModel() {
    private val range = MutableStateFlow<ChartRange?>(null)

    val uiState: StateFlow<DetailUiState<RateBurdenDetailUiState>> =
        detailState(
            observeOverview(),
            observeSourceKeys(),
            observeRefreshState(),
            range,
            viewModelScope,
            calculating = { mapper.rateBurdenCalculating() },
        ) { overview, selected -> mapper.rateBurdenDetail(overview, selected) }

    fun onRangeSelected(range: ChartRange) {
        this.range.value = range
    }
}

// 섹터 화면에는 차트가 없어 범위가 없다.
@HiltViewModel
class SectorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeOverview: ObserveMarketOverviewUseCase,
    observeSourceKeys: ObserveSourceKeysUseCase,
    observeRefreshState: ObserveRefreshStateUseCase,
    mapper: MoodUiMapper,
) : ViewModel() {
    private val targetId = savedStateHandle.targetId()

    val uiState: StateFlow<DetailUiState<SectorUiState>> =
        detailState(
            observeOverview(),
            observeSourceKeys(),
            observeRefreshState(),
            flowOf(null),
            viewModelScope,
            calculating = { mapper.sectorCalculating(it, targetId) },
        ) { overview, _ -> mapper.sector(overview, targetId) }
}
