package com.hak.hakbanggul.feature.itemchart.presentation

import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.core.ui.chart.ChartCardUiState

// 이동 경로의 인자 이름. range의 값은 ChartRange의 이름(THREE_MONTHS 등)이다.
const val ITEM_SERIES_ID_ARG = "seriesId"
const val ITEM_RANGE_ARG = "range"

// 용어: 항목 상세
// 항목 상세 화면의 상태. Undecided는 첫 화면의 본문이나 값의 흐름을 받기 전, BackToMain은 첫 화면으로 돌아갈 때다.
sealed interface ItemDetailUiState {
    data object Undecided : ItemDetailUiState

    data class Calculating(val title: UiText, val subtitle: UiText?) : ItemDetailUiState

    data class Shown(val content: ItemDetailContentUiState) : ItemDetailUiState

    data object BackToMain : ItemDetailUiState
}

data class ItemDetailContentUiState(
    val title: UiText,
    val subtitle: UiText?,
    val current: CurrentValueCardUiState,
    val chart: ChartCardUiState,
)

// 지금 값 카드. unit은 ETF만 "달러", description은 지금 값 아래 한 줄이다.
data class CurrentValueCardUiState(
    val dateText: UiText,
    val value: String,
    val unit: UiText?,
    val description: UiText?,
)
