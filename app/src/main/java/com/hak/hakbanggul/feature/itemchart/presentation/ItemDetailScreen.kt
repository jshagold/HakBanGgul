package com.hak.hakbanggul.feature.itemchart.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.AppCard
import com.hak.hakbanggul.core.ui.CalculatingCard
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.core.ui.DataSourceFooter
import com.hak.hakbanggul.core.ui.DetailTopBar
import com.hak.hakbanggul.core.ui.asString
import com.hak.hakbanggul.core.ui.chart.ChartCard
import com.hak.hakbanggul.core.ui.chart.TouchedChartCard
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme

// 항목 상세 화면: 위쪽 줄(이름과 옆 글), 지금 값 카드, 차트 카드, 맨 아래 안내. 새로 고침과 메뉴 버튼은 없다.
// 상태가 BackToMain이 되면 onReturnToMain을 한 번 부른다.
@Composable
fun ItemDetailScreen(
    onBack: () -> Unit,
    onReturnToMain: () -> Unit,
    viewModel: ItemDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state is ItemDetailUiState.BackToMain) {
        LaunchedEffect(Unit) { onReturnToMain() }
    }
    ItemDetailContent(state, onBack, viewModel::onRangeSelected)
}

// touchedAt: 미리보기에서 차트를 그 가로 자리(0~1)를 짚은 채로 그릴 때만 넘긴다.
@Composable
private fun ItemDetailContent(
    state: ItemDetailUiState,
    onBack: () -> Unit,
    onRangeSelected: (ChartRange) -> Unit,
    touchedAt: Float? = null,
) {
    when (state) {
        is ItemDetailUiState.Calculating -> ItemScaffold(state.title.asString(), state.subtitle?.asString(), onBack) {
            CalculatingCard()
        }
        is ItemDetailUiState.Shown -> {
            val content = state.content
            ItemScaffold(content.title.asString(), content.subtitle?.asString(), onBack) {
                CurrentValueCard(content.current)
                if (touchedAt == null) {
                    ChartCard(content.chart, onRangeSelected)
                } else {
                    TouchedChartCard(content.chart, touchedAt)
                }
                DataSourceFooter()
            }
        }
        // 받기 전과 첫 화면으로 돌아갈 때는 위쪽 줄도 그리지 않는다.
        ItemDetailUiState.Undecided, ItemDetailUiState.BackToMain ->
            Box(Modifier.fillMaxSize().background(HakBanGgulTheme.colors.background))
    }
}

// 화면의 틀: 위쪽 줄을 제자리에 두고 그 아래 본문만 위아래로 민다(시장 분위기의 상세 화면과 같은 모양).
@Composable
private fun ItemScaffold(title: String, subtitle: String?, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = HakBanGgulTheme.colors
    val dimens = HakBanGgulTheme.dimens
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        DetailTopBar(title, subtitle, onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(dimens.screenPadding)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
            verticalArrangement = Arrangement.spacedBy(dimens.cardGap),
            content = content,
        )
    }
}

// 지금 값 카드: 첫 줄 "지금 값"과 날짜 글(바닥선 맞춤), 큰 숫자와 단위, 그 아래 한 줄
@Composable
private fun CurrentValueCard(state: CurrentValueCardUiState) {
    val colors = HakBanGgulTheme.colors
    val dimens = HakBanGgulTheme.dimens
    val typography = HakBanGgulTheme.typography
    AppCard(padding = PaddingValues(dimens.currentValueCardPadding), gap = dimens.currentValueCardGap) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.item_current_label),
                style = typography.small,
                color = colors.textMuted,
                modifier = Modifier
                    .alignByBaseline()
                    .weight(1f)
                    .padding(end = dimens.currentValueHeaderGap),
            )
            Text(
                text = state.dateText.asString(),
                style = typography.caption,
                color = colors.textMuted,
                modifier = Modifier.alignByBaseline(),
            )
        }
        val unit = state.unit?.asString()
        Text(
            text = buildAnnotatedString {
                append(state.value)
                if (unit != null) {
                    withStyle(typography.bodyMedium.toSpanStyle().copy(color = colors.textMuted)) { append(" $unit") }
                }
            },
            style = typography.currentValue,
            color = colors.text,
        )
        state.description?.let { Text(it.asString(), style = typography.caption, color = colors.textMuted) }
    }
}

// 미리보기

@Composable
private fun Preview(state: ItemDetailUiState, touchedAt: Float? = null) {
    HakBanGgulTheme { ItemDetailContent(state, onBack = {}, onRangeSelected = {}, touchedAt = touchedAt) }
}

@Preview(name = "항목 상세 · SPY 종가와 평균 선 (장세 화면에서 들어옴, 3개월)", widthDp = 390, heightDp = 1100)
@Composable
private fun SpyPreview() = Preview(ItemPreviewData.spy(ChartRange.THREE_MONTHS))

@Preview(name = "항목 상세 · 실질금리, 손가락으로 짚었을 때 (2년)", widthDp = 390, heightDp = 1110)
@Composable
private fun RealYieldTouchedPreview() = Preview(ItemPreviewData.realYield(ChartRange.TWO_YEARS), touchedAt = 0.93f)

@Preview(name = "항목 상세 · 하이일드 스프레드, 고른 범위보다 값이 짧을 때 (5년)", widthDp = 390, heightDp = 1080)
@Composable
private fun HighYieldPreview() = Preview(ItemPreviewData.highYield(ChartRange.FIVE_YEARS))

@Preview(name = "항목 상세 · 장단기 금리차 (5년, 0 아래로 간 때)", widthDp = 390, heightDp = 1100)
@Composable
private fun YieldCurvePreview() = Preview(ItemPreviewData.yieldCurve(ChartRange.FIVE_YEARS))

@Preview(name = "항목 상세 · 물가, 달마다의 1년 상승률 (2년, 9월 값)", widthDp = 390, heightDp = 900)
@Composable
private fun InflationPreview() = Preview(ItemPreviewData.inflation(ChartRange.TWO_YEARS))

@Preview(name = "항목 상세 · 섹터 ETF(SMH)를 손가락으로 짚었을 때 (섹터의 주가 위치 화면에서 들어옴, 2년)", widthDp = 390, heightDp = 1100)
@Composable
private fun SmhTouchedPreview() = Preview(ItemPreviewData.smh(ChartRange.TWO_YEARS), touchedAt = 0.83f)

@Preview(name = "항목 상세 · 판정을 계산하는 중", widthDp = 390, heightDp = 844)
@Composable
private fun CalculatingPreview() = Preview(ItemPreviewData.calculating())
