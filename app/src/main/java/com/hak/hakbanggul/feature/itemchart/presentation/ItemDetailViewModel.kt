package com.hak.hakbanggul.feature.itemchart.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.feature.itemchart.domain.ItemTrailLookup
import com.hak.hakbanggul.feature.itemchart.domain.ObserveItemTrailUseCase
import com.hak.hakbanggul.feature.marketmood.domain.MoodStatus
import com.hak.hakbanggul.feature.marketmood.domain.ObserveMoodStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// 항목 상세의 상태. 첫 화면의 본문, 값의 흐름, 고른 범위를 합쳐 위부터:
// 돌아갈 본문이면 BackToMain, 규칙에 없는 항목이면 BackToMain, 계산 중이면 위쪽 줄만으로 Calculating,
// 판정이면 값의 흐름이 있을 때 Shown(지금 값을 낼 수 없으면 BackToMain). 둘 다 받기 전에는 Undecided다.
// 고른 범위는 메모리에만 든다(SavedStateHandle에 넣지 않아, 앱이 다시 만들어지면 처음 범위로).
@HiltViewModel
class ItemDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeItemTrail: ObserveItemTrailUseCase,
    observeMoodStatus: ObserveMoodStatusUseCase,
    mapper: ItemChartMapper,
) : ViewModel() {

    private val seriesId: String = savedStateHandle.get<String>(ITEM_SERIES_ID_ARG).orEmpty()

    // 처음 범위: 인자를 ChartRange의 이름으로 읽은 것. 읽지 못하면 2년
    private val range = MutableStateFlow(
        savedStateHandle.get<String>(ITEM_RANGE_ARG)
            ?.let { name -> ChartRange.entries.firstOrNull { it.name == name } }
            ?: ChartRange.TWO_YEARS,
    )

    val uiState: StateFlow<ItemDetailUiState> =
        combine(observeMoodStatus(), observeItemTrail(seriesId), range) { status, lookup, selected ->
            when {
                status.returnsToMain -> ItemDetailUiState.BackToMain
                lookup is ItemTrailLookup.Unknown -> ItemDetailUiState.BackToMain
                status == MoodStatus.CALCULATING -> when (lookup) {
                    is ItemTrailLookup.NoValue -> mapper.calculating(lookup.kind, lookup.rules)
                    is ItemTrailLookup.Ready -> mapper.calculating(lookup.trail.kind, lookup.rules)
                    ItemTrailLookup.Unknown -> null
                } ?: ItemDetailUiState.BackToMain
                lookup is ItemTrailLookup.Ready ->
                    mapper.content(lookup.trail, lookup.rules, selected)?.let { ItemDetailUiState.Shown(it) } ?: ItemDetailUiState.BackToMain
                else -> ItemDetailUiState.BackToMain
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, ItemDetailUiState.Undecided)

    fun onRangeSelected(range: ChartRange) {
        this.range.value = range
    }
}
