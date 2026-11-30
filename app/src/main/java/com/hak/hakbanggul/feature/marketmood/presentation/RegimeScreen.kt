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
import com.hak.hakbanggul.core.ui.chart.TouchedChartCard
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hak.hakbanggul.core.ui.asString
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme
import com.hak.hakbanggul.feature.marketmood.domain.MarketStage
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.broadRegime
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.months
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.otherRegime
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.pending
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.regimeCard
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.sectorRegime
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.withSymbol
import com.hak.hakbanggul.feature.marketmood.presentation.MoodPreviewData.years

// 장세 화면(전체 장세, 섹터의 장세): 메인 카드, 차트 카드, 근거, 다른 기간 카드, 맨 아래 안내
// onOpenItem이 있으면 근거의 항목 줄을 눌러 그 항목을 연다(이동은 AppNavHost가 잇는다).
@Composable
fun RegimeScreen(
    onBack: () -> Unit,
    onReturnToMain: () -> Unit,
    onOpenItem: ((ItemLink) -> Unit)? = null,
    viewModel: RegimeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ReturnToMainEffect(state, onReturnToMain)
    RegimeContent(state, onBack, viewModel::onRangeSelected, onOpenItem)
}

@Composable
private fun RegimeContent(
    state: DetailUiState<RegimeDetailUiState>,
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
        title = content?.title?.asString().orEmpty(),
        target = content?.symbol,
        onBack = onBack,
        content = content?.let { detail ->
            {
                RegimeCard(detail.main)
                ChartCard(detail.chart, onRangeSelected)
                SectionTitle(stringResource(R.string.evidence_title), detail.evidenceBasis.asString())
                detail.groups.forEach { GroupCard(it, onOpenItem) }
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
private fun Preview(state: RegimeDetailUiState, onOpenItem: ((ItemLink) -> Unit)? = null) {
    HakBanGgulTheme { RegimeContent(DetailUiState.Shown(state), onBack = {}, onRangeSelected = {}, onOpenItem = onOpenItem) }
}

private fun broadOthers(halfPending: Boolean, range: ChartRange = ChartRange.THREE_MONTHS) = listOf(
    otherRegime(
        period = months(6),
        stage = MarketStage.NEUTRAL,
        score = if (halfPending) "+0.55" else "+0.15",
        tone = ScoreTone.POSITIVE,
        gauge = if (halfPending) 0.775f else 0.575f,
        averageDays = 100,
        slopeDays = 40,
        average = "-5.3%",
        drop = "-7.7%",
        slope = "+0.7%",
        pending = if (halfPending) pending(MarketStage.BULL, MarketStage.NEUTRAL, 2) else null,
        miniChart = MoodPreviewData.regimeMini(range),
    ),
    otherRegime(
        period = years(1),
        stage = MarketStage.BULL,
        score = "+0.62",
        tone = ScoreTone.POSITIVE,
        gauge = 0.81f,
        averageDays = 200,
        slopeDays = 80,
        average = "-1.9%",
        drop = "-7.7%",
        slope = "+4.6%",
        miniChart = MoodPreviewData.regimeMini(range),
    ),
)

private fun broadRegimeDetail(range: ChartRange) = RegimeDetailUiState(
    title = broadRegime,
    symbol = null,
    main = regimeCard(showLink = false),
    chart = MoodPreviewData.regimeChart(range),
    evidenceBasis = UiText(R.string.evidence_basis, listOf(months(3))),
    groups = MoodPreviewData.groups(),
    otherPeriodsDescription = MoodPreviewData.otherPeriodsDescription(R.string.other_periods_chart_regime),
    otherPeriods = broadOthers(halfPending = false, range = range),
)

// 근거 줄의 ›는 콜백을 넘긴 다 만든 모습이다(이 변경의 앱은 콜백이 없어 ›가 없다).
@Preview(name = "전체 장세 화면 + 지나온 흐름 (3개월로 열림, 근거 줄을 누르면 항목 상세)", widthDp = 390, heightDp = 2400)
@Composable
private fun RegimeDetailPreview() = Preview(broadRegimeDetail(ChartRange.THREE_MONTHS), onOpenItem = {})

@Preview(name = "전체 장세 화면 · 지나온 흐름을 1년으로 보고, 다른 기간 카드의 작은 차트", widthDp = 390, heightDp = 2400)
@Composable
private fun RegimeDetailOneYearPreview() = Preview(broadRegimeDetail(ChartRange.ONE_YEAR), onOpenItem = {})

@Preview(name = "차트 카드 · 1년으로 보고 짚었을 때", widthDp = 390, heightDp = 520)
@Composable
private fun TouchedChartPreview() = HakBanGgulTheme {
    TouchedChartCard(MoodPreviewData.regimeChart(ChartRange.ONE_YEAR), touchedAt = 0.37f, modifier = Modifier.padding(16.dp))
}

@Preview(name = "전체 장세 화면 · 메인과 다른 기간 카드의 점수와 장세가 다른 날", widthDp = 390, heightDp = 2500)
@Composable
private fun RegimeDetailPendingPreview() = Preview(
    RegimeDetailUiState(
        title = broadRegime,
        symbol = null,
        main = regimeCard(
            computed = MarketStage.NEUTRAL,
            score = "+0.15",
            tone = ScoreTone.POSITIVE,
            gauge = 0.575f,
            pending = pending(MarketStage.NEUTRAL, MarketStage.WEAK, 1),
            showLink = false,
        ),
        evidenceBasis = com.hak.hakbanggul.core.ui.UiText(R.string.evidence_basis, listOf(months(3))),
        groups = MoodPreviewData.groups(
            stockScore = "0.00",
            stockTone = ScoreTone.ZERO,
            average = "+2.4%" to "+1.0",
            high = "-6.1%" to "0.0",
            slope = "-0.3%" to "-1.0",
        ),
        chart = MoodPreviewData.regimeChart(),
        otherPeriodsDescription = MoodPreviewData.otherPeriodsDescription(R.string.other_periods_chart_regime),
        otherPeriods = broadOthers(halfPending = true),
    ),
)

@Preview(name = "섹터의 장세 화면 · 반도체 SMH", widthDp = 390, heightDp = 2400)
@Composable
private fun SectorRegimePreview() = Preview(
    RegimeDetailUiState(
        title = sectorRegime(R.string.target_semiconductors),
        symbol = "SMH",
        main = regimeCard(
            name = sectorRegime(R.string.target_semiconductors),
            stage = MarketStage.BEAR,
            score = "-0.55",
            gauge = 0.225f,
            showLink = false,
        ),
        evidenceBasis = com.hak.hakbanggul.core.ui.UiText(R.string.evidence_basis, listOf(months(3))),
        groups = MoodPreviewData.groups(
            target = withSymbol(R.string.target_semiconductors, "SMH"),
            stockScore = "-1.00",
            average = "-21.5%" to "-1.0",
            high = "-32.7%" to "-1.0",
            slope = "-5.2%" to "-1.0",
        ),
        chart = MoodPreviewData.regimeChart(),
        otherPeriodsDescription = MoodPreviewData.otherPeriodsDescription(R.string.other_periods_chart_regime),
        otherPeriods = listOf(
            otherRegime(
                name = sectorRegime(R.string.target_semiconductors),
                period = months(6),
                stage = MarketStage.BEAR,
                score = "-0.55",
                tone = ScoreTone.NEGATIVE,
                gauge = 0.225f,
                averageDays = 100,
                slopeDays = 40,
                average = "-23.1%",
                drop = "-36.2%",
                slope = "-4.7%",
            ),
            otherRegime(
                name = sectorRegime(R.string.target_semiconductors),
                period = years(1),
                stage = MarketStage.WEAK,
                score = "-0.08",
                tone = ScoreTone.NEGATIVE,
                gauge = 0.46f,
                averageDays = 200,
                slopeDays = 80,
                average = "-18.8%",
                drop = "-36.2%",
                slope = "+16.4%",
            ),
        ),
    ),
)

@Preview(name = "상세 화면 · 판정을 계산하는 중 (전체 장세 화면으로 그림)", widthDp = 390, heightDp = 844)
@Composable
private fun RegimeCalculatingPreview() = HakBanGgulTheme {
    RegimeContent(DetailUiState.Calculating(UiText(R.string.regime_broad_market), null), onBack = {}, onRangeSelected = {}, onOpenItem = null)
}

@Preview(name = "섹터의 장세 화면 · 판정을 계산하는 중 (반도체 SMH)", widthDp = 390, heightDp = 844)
@Composable
private fun SectorRegimeCalculatingPreview() = HakBanGgulTheme {
    RegimeContent(
        DetailUiState.Calculating(
            UiText(R.string.regime_sector, listOf(UiText(R.string.target_semiconductors))),
            UiText(R.string.detail_target_symbol, listOf("SMH")),
        ),
        onBack = {},
        onRangeSelected = {},
        onOpenItem = null,
    )
}
