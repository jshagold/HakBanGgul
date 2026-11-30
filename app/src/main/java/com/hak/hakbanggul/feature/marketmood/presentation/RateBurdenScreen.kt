package com.hak.hakbanggul.feature.marketmood.presentation

import com.hak.hakbanggul.core.ui.DataSourceFooter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.core.ui.chart.ChartCard
import com.hak.hakbanggul.feature.marketmood.domain.PeriodLength
import com.hak.hakbanggul.feature.marketmood.domain.PeriodUnit
import java.time.LocalDate
import com.hak.hakbanggul.core.ui.asString
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme
import com.hak.hakbanggul.feature.marketmood.domain.ValuationStage
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.noticeHigh
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.otherValuation
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.rateCard
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.rateEvidence
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.unavailableValuation
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.valuationDescription
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.valuationTitle
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.withDate
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.years

// 금리 부담 화면: 제목과 한 줄, 메인 카드(근거 네 줄), 차트 카드, 다른 기간 카드, 맨 아래 안내
// onOpenItem이 있으면 근거 줄을 눌러 그 항목을 연다(이동은 AppNavHost가 잇는다).
@Composable
fun RateBurdenScreen(
    onBack: () -> Unit,
    onReturnToMain: () -> Unit,
    onOpenItem: ((ItemLink) -> Unit)? = null,
    viewModel: RateBurdenViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ReturnToMainEffect(state, onReturnToMain)
    RateBurdenContent(state, onBack, viewModel::onRangeSelected, onOpenItem)
}

@Composable
private fun RateBurdenContent(
    state: DetailUiState<RateBurdenDetailUiState>,
    onBack: () -> Unit,
    onRangeSelected: (ChartRange) -> Unit,
    onOpenItem: ((ItemLink) -> Unit)?,
) {
    if (state is DetailUiState.Calculating) {
        CalculatingDetailScaffold(state, onBack)
        return
    }
    val content = (state as? DetailUiState.Shown)?.content
    DetailScaffold(
        title = stringResource(R.string.rate_burden_name),
        target = null,
        onBack = onBack,
        content = content?.let { detail ->
            {
                SectionTitle(detail.valuationTitle.asString(), detail.valuationDescription.asString())
                ValuationCard(detail.main, onOpenItem = onOpenItem)
                ChartCard(detail.chart, onRangeSelected)
                SectionTitle(stringResource(R.string.other_periods_title), detail.otherPeriodsDescription.asString())
                OtherPeriodCards(detail.otherPeriods)
                DataSourceFooter()
            }
        },
    )
}

// 미리보기

// onOpenItem을 넘기면 근거 줄에 ›가 있는 다 만든 모습이다.
@Composable
private fun Preview(state: RateBurdenDetailUiState, onOpenItem: ((ItemLink) -> Unit)? = null) {
    HakBanGgulTheme { RateBurdenContent(DetailUiState.Shown(state), onBack = {}, onRangeSelected = {}, onOpenItem = onOpenItem) }
}

// 근거 줄의 ›는 콜백을 넘긴 다 만든 모습이다(이 변경의 앱은 콜백이 없어 ›가 없다).
@Preview(name = "금리 부담 화면 + 지나온 흐름 (근거 줄마다 항목 상세)", widthDp = 390, heightDp = 1950)
@Composable
private fun RateDetailPreview() = Preview(
    onOpenItem = {},
    state = RateBurdenDetailUiState(
        valuationTitle = valuationTitle,
        valuationDescription = valuationDescription,
        main = rateCard(evidence = rateEvidence(), showLink = false),
        chart = MoodPreviewData.valuationChart(false),
        otherPeriodsDescription = MoodPreviewData.otherPeriodsDescription(R.string.other_periods_chart_rate),
        otherPeriods = listOf(
            otherValuation(false, MoodPreviewData.yearsLength(1), 92, ValuationStage.HIGH),
            otherValuation(false, MoodPreviewData.yearsLength(3), 97, ValuationStage.HIGH),
            otherValuation(false, MoodPreviewData.yearsLength(5), 98, ValuationStage.HIGH),
        ),
    ),
)

// 5년 범위: 큰 차트는 2022년 12월 앞이 값 없음이고, 3년·5년 카드의 작은 차트도 앞이 비고 그 아래에 한 줄이 있다.
@Preview(name = "금리 부담 화면 · 5년 범위 (앞이 값 없음), 다른 기간 카드의 작은 차트", widthDp = 390, heightDp = 1950)
@Composable
private fun RateDetailFiveYearsPreview() = Preview(
    onOpenItem = {},
    state = RateBurdenDetailUiState(
        valuationTitle = valuationTitle,
        valuationDescription = valuationDescription,
        main = rateCard(evidence = rateEvidence(), showLink = false),
        chart = MoodPreviewData.valuationChart(false, ChartRange.FIVE_YEARS, LocalDate.of(2022, 12, 1)),
        otherPeriodsDescription = MoodPreviewData.otherPeriodsDescription(R.string.other_periods_chart_rate),
        otherPeriods = listOf(
            otherValuation(false, MoodPreviewData.yearsLength(1), 92, ValuationStage.HIGH, miniChart = MoodPreviewData.valuationMini(false, PeriodLength(1, PeriodUnit.YEARS), LocalDate.of(2021, 12, 1))),
            otherValuation(false, MoodPreviewData.yearsLength(3), 97, ValuationStage.HIGH, miniChart = MoodPreviewData.valuationMini(false, PeriodLength(3, PeriodUnit.YEARS), LocalDate.of(2023, 12, 1))),
            otherValuation(false, MoodPreviewData.yearsLength(5), 98, ValuationStage.HIGH, miniChart = MoodPreviewData.valuationMini(false, PeriodLength(5, PeriodUnit.YEARS), LocalDate.of(2025, 12, 1))),
        ),
    ),
)

// 금리 부담 화면의 드문 모습(숫자와 단계가 다른 날, 낼 수 없는 기간, 날짜가 붙고 1년 전과 같은 날)은 주가 위치 화면과 첫 화면의 시안의 그 카드를 따른다.
@Preview(name = "금리 부담 화면 · 숫자와 단계가 다른 날, 아직 낼 수 없는 기간, 금리 값의 날짜가 다르고 1년 전과 같은 날", widthDp = 390, heightDp = 1950)
@Composable
private fun RateDetailRarePreview() = Preview(
    RateBurdenDetailUiState(
        valuationTitle = valuationTitle,
        valuationDescription = valuationDescription,
        main = rateCard(
            score = 67,
            notice = noticeHigh(false, 67),
            evidence = rateEvidence(
                yearLine = UiText(R.string.rate_evidence_real_yield_same, listOf("2.79%")),
                treasury = withDate("4.92%", 11, 20),
                policy = withDate("3.88%", 11, 20),
            ),
            showLink = false,
        ),
        chart = MoodPreviewData.valuationChart(false),
        otherPeriodsDescription = MoodPreviewData.otherPeriodsDescription(R.string.other_periods_chart_rate),
        otherPeriods = listOf(
            otherValuation(false, MoodPreviewData.yearsLength(1), 92, ValuationStage.HIGH),
            otherValuation(false, MoodPreviewData.yearsLength(3), 67, ValuationStage.HIGH, noticeHigh(false, 67)),
            unavailableValuation(false, years(5)),
        ),
    ),
)

@Preview(name = "금리 부담 화면 · 판정을 계산하는 중", widthDp = 390, heightDp = 844)
@Composable
private fun RateBurdenCalculatingPreview() = HakBanGgulTheme {
    RateBurdenContent(DetailUiState.Calculating(UiText(R.string.rate_burden_name), null), onBack = {}, onRangeSelected = {}, onOpenItem = null)
}
