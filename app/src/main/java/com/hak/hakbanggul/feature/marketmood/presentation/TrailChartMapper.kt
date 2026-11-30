package com.hak.hakbanggul.feature.marketmood.presentation

import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.core.ui.chart.ChartAxisLabel
import com.hak.hakbanggul.core.ui.chart.ChartBuilder
import com.hak.hakbanggul.core.ui.chart.ChartCardUiState
import com.hak.hakbanggul.core.ui.chart.ChartColor
import com.hak.hakbanggul.core.ui.chart.ChartLegendItem
import com.hak.hakbanggul.core.ui.chart.ChartLegendKind
import com.hak.hakbanggul.core.ui.chart.ChartLine
import com.hak.hakbanggul.core.ui.chart.ChartPosition
import com.hak.hakbanggul.core.ui.chart.ChartReference
import com.hak.hakbanggul.core.ui.chart.ChartTouchPoint
import com.hak.hakbanggul.core.ui.chart.ChartUiState
import com.hak.hakbanggul.core.ui.chart.MiniChartUiState
import com.hak.hakbanggul.feature.marketmood.domain.MarketStage
import com.hak.hakbanggul.feature.marketmood.domain.MoodRules
import com.hak.hakbanggul.feature.marketmood.domain.PeriodLength
import com.hak.hakbanggul.feature.marketmood.domain.TrailPoint
import com.hak.hakbanggul.feature.marketmood.domain.ValuationStage
import java.time.LocalDate
import javax.inject.Inject

// 콘텐츠의 지나온 흐름과 구간, 한 벌의 규칙으로 차트 카드와 작은 차트를 만든다.
// 차트 카드의 구간은 고른 범위(range.months), 작은 차트의 구간은 그 카드의 콘텐츠의 기간(length.months)이다.
// 구간의 마지막 날은 그 콘텐츠의 흐름의 마지막 날이고 시작은 ChartBuilder.startOf(구간의 달 수, 마지막 날)이다.
// 자리는 ChartBuilder로 낸다.
// 문구의 숫자(기간, 경계, 일수)는 한 벌의 규칙에서 끼운다.
class TrailChartMapper @Inject constructor() {

    private val formatter = MoodTextFormatter()

    // 매매 판단의 두 콘텐츠
    enum class Valuation { PRICE_POSITION, RATE_BURDEN }

    // 장세

    // regimeName: "전체 장세", "반도체 장세"
    fun regimeCard(rules: MoodRules, regimeName: UiText, trail: List<TrailPoint<MarketStage>>, range: ChartRange): ChartCardUiState {
        val regime = rules.regime
        val chart = regimeChart(rules, trail, range.months, detailed = true)
        return ChartCardUiState(
            subtitle = UiText(R.string.chart_subtitle_regime, listOf(regimeName, formatter.periodName(regime.mainPeriod().length))),
            explanations = listOf(
                UiText(R.string.chart_explain_regime_line),
                UiText(R.string.chart_explain_regime_ends),
                UiText(
                    R.string.chart_explain_regime_stages,
                    listOf(formatter.axisScore(regime.upperBoundary), formatter.axisScore(regime.lowerBoundary)),
                ),
            ),
            selectedRange = range,
            chart = chart,
            legend = listOf(ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, UiText(R.string.chart_legend_composite))) +
                MarketStage.entries.map { ChartLegendItem(ChartLegendKind.BAND, regimeColor(it), stageName(it)) },
            noDataNote = regimeNoDataNote(trail, range.months),
            footnote = UiText(R.string.chart_footnote_regime, listOf(regime.holdDays)),
        )
    }

    // 작은 차트는 고른 범위와 상관없이 그 카드의 기간(length)만큼 그린다.
    fun regimeMini(rules: MoodRules, trail: List<TrailPoint<MarketStage>>, length: PeriodLength): MiniChartUiState =
        MiniChartUiState(regimeChart(rules, trail, length.months, detailed = false), regimeNoDataNote(trail, length.months))

    private fun regimeChart(rules: MoodRules, trail: List<TrailPoint<MarketStage>>, months: Int, detailed: Boolean): ChartUiState {
        val regime = rules.regime
        val yLabels = if (detailed) {
            listOf(1.0, regime.upperBoundary, 0.0, regime.lowerBoundary, -1.0).map {
                ChartAxisLabel(ChartBuilder.yOf(it, REGIME_MIN, REGIME_MAX), axisText(formatter.axisScore(it)))
            }
        } else {
            emptyList()
        }
        return chart(
            trail = trail,
            months = months,
            min = REGIME_MIN,
            max = REGIME_MAX,
            references = listOf(regime.upperBoundary, 0.0, regime.lowerBoundary),
            yLabels = yLabels,
            color = ::regimeColor,
            tooltip = if (detailed) {
                { point ->
                    listOf(
                        UiText(R.string.chart_tooltip_composite, listOf(formatter.groupScore(point.value))),
                        UiText(R.string.chart_tooltip_regime, listOf(stageName(point.stage))),
                    )
                }
            } else {
                null
            },
        )
    }

    private fun regimeNoDataNote(trail: List<TrailPoint<MarketStage>>, months: Int): UiText? =
        noDataFirstDate(trail, months)?.let { UiText(R.string.chart_no_data_regime, listOf(it.year, it.monthValue)) }

    // 매매 판단

    fun valuationCard(rules: MoodRules, kind: Valuation, trail: List<TrailPoint<ValuationStage>>, range: ChartRange): ChartCardUiState {
        val valuation = rules.valuation
        val mainName = formatter.periodName(valuation.mainPeriod().length)
        val name = UiText(if (kind == Valuation.PRICE_POSITION) R.string.price_position_name else R.string.rate_burden_name)
        return ChartCardUiState(
            subtitle = UiText(R.string.chart_subtitle_valuation, listOf(name, mainName)),
            explanations = listOf(
                UiText(if (kind == Valuation.PRICE_POSITION) R.string.chart_explain_price_ends else R.string.chart_explain_rate_ends, listOf(mainName)),
                UiText(
                    if (kind == Valuation.PRICE_POSITION) R.string.chart_explain_price_stages else R.string.chart_explain_rate_stages,
                    listOf(valuation.lowBoundary, valuation.highBoundary),
                ),
                UiText(R.string.chart_explain_valuation_middle, listOf(mainName)),
            ),
            selectedRange = range,
            chart = valuationChart(rules, kind, trail, range.months, detailed = true),
            legend = listOf(ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, UiText(R.string.chart_legend_score))) +
                ValuationStage.entries.map { ChartLegendItem(ChartLegendKind.BAND, valuationColor(it), valuationStageName(kind, it)) } +
                ChartLegendItem(
                    ChartLegendKind.REFERENCE,
                    null,
                    UiText(R.string.chart_legend_boundaries, listOf(valuation.lowBoundary, valuation.highBoundary)),
                ),
            noDataNote = valuationNoDataNote(valuation.mainPeriod().length, trail, range.months),
            footnote = null,
        )
    }

    // length: 그 콘텐츠의 기간. 작은 차트의 구간이고, 값 없음 까닭 줄에도 끼운다.
    // 작은 차트는 고른 범위와 상관없이 그 카드의 기간만큼 그린다.
    fun valuationMini(rules: MoodRules, kind: Valuation, length: PeriodLength, trail: List<TrailPoint<ValuationStage>>): MiniChartUiState =
        MiniChartUiState(valuationChart(rules, kind, trail, length.months, detailed = false), valuationNoDataNote(length, trail, length.months))

    private fun valuationChart(
        rules: MoodRules,
        kind: Valuation,
        trail: List<TrailPoint<ValuationStage>>,
        months: Int,
        detailed: Boolean,
    ): ChartUiState {
        val valuation = rules.valuation
        val yLabels = if (detailed) {
            listOf(0, valuation.lowBoundary, valuation.highBoundary, 100).map {
                ChartAxisLabel(ChartBuilder.yOf(it.toDouble(), VALUATION_MIN, VALUATION_MAX), axisText(it.toString()))
            }
        } else {
            emptyList()
        }
        return chart(
            trail = trail,
            months = months,
            min = VALUATION_MIN,
            max = VALUATION_MAX,
            references = listOf(valuation.lowBoundary.toDouble(), valuation.highBoundary.toDouble()),
            yLabels = yLabels,
            color = ::valuationColor,
            tooltip = if (detailed) {
                { point ->
                    val scoreText = UiText(R.string.valuation_score, listOf(point.value.toInt(), valuationStageName(kind, point.stage)))
                    listOf(UiText(if (kind == Valuation.PRICE_POSITION) R.string.chart_tooltip_price else R.string.chart_tooltip_rate, listOf(scoreText)))
                }
            } else {
                null
            },
        )
    }

    private fun valuationNoDataNote(length: PeriodLength, trail: List<TrailPoint<ValuationStage>>, months: Int): UiText? =
        noDataFirstDate(trail, months)?.let {
            UiText(R.string.chart_no_data_valuation, listOf(formatter.periodName(length), it.year, it.monthValue))
        }

    // 공통

    // 흐름의 첫 날이 구간 시작보다 늦으면 그 첫 날, 아니면 null
    private fun <S> noDataFirstDate(trail: List<TrailPoint<S>>, months: Int): LocalDate? {
        if (trail.isEmpty()) return null
        val end = trail.last().date
        val first = trail.first().date
        return if (ChartBuilder.noData(first, ChartBuilder.startOf(months, end), end) != null) first else null
    }

    // 구간(months달)으로 자른 흐름의 선, 띠, 점선, 세로 숫자, 아래 날짜, 짚을 수 있는 날(tooltip이 있을 때만), 값 없음
    private fun <S> chart(
        trail: List<TrailPoint<S>>,
        months: Int,
        min: Double,
        max: Double,
        references: List<Double>,
        yLabels: List<ChartAxisLabel>,
        color: (S) -> ChartColor,
        tooltip: ((TrailPoint<S>) -> List<UiText>)?,
    ): ChartUiState {
        if (trail.isEmpty()) {
            return ChartUiState(emptyList(), emptyList(), emptyList(), yLabels, emptyList(), emptyList(), null)
        }
        val end = trail.last().date
        val start = ChartBuilder.startOf(months, end)
        val clipped = ChartBuilder.clip(trail, start, end) { it.date }
        val positions = clipped.map { ChartPosition(ChartBuilder.xOf(it.date, start, end), ChartBuilder.yOf(it.value, min, max)) }
        return ChartUiState(
            lines = listOf(ChartLine(positions, ChartColor.LINE)),
            bands = ChartBuilder.bands(clipped.map { it.date }, clipped.map { color(it.stage) }, start, end, trail.first().date.isBefore(start)),
            references = references.map { ChartReference(ChartBuilder.yOf(it, min, max)) },
            yLabels = yLabels,
            xLabels = ChartBuilder.xLabels(months, start, end),
            touchPoints = if (tooltip == null) {
                emptyList()
            } else {
                clipped.zip(positions) { point, position ->
                    ChartTouchPoint(position.x, listOf(position.y), listOf(formatter.chartDate(point.date)) + tooltip(point))
                }
            },
            noData = ChartBuilder.noData(trail.first().date, start, end),
        )
    }

    private fun axisText(text: String) = UiText(R.string.chart_axis_value, listOf(text))

    private fun regimeColor(stage: MarketStage): ChartColor = when (stage) {
        MarketStage.BULL -> ChartColor.REGIME_BULL
        MarketStage.NEUTRAL -> ChartColor.REGIME_NEUTRAL
        MarketStage.WEAK -> ChartColor.REGIME_WEAK
        MarketStage.BEAR -> ChartColor.REGIME_BEAR
    }

    private fun valuationColor(stage: ValuationStage): ChartColor = when (stage) {
        ValuationStage.LOW -> ChartColor.VALUATION_LOW
        ValuationStage.MIDDLE -> ChartColor.VALUATION_MIDDLE
        ValuationStage.HIGH -> ChartColor.VALUATION_HIGH
    }

    private fun stageName(stage: MarketStage): UiText = UiText(
        when (stage) {
            MarketStage.BULL -> R.string.stage_bull
            MarketStage.NEUTRAL -> R.string.stage_neutral
            MarketStage.WEAK -> R.string.stage_weak
            MarketStage.BEAR -> R.string.stage_bear
        },
    )

    private fun valuationStageName(kind: Valuation, stage: ValuationStage): UiText = UiText(
        when (stage) {
            ValuationStage.MIDDLE -> R.string.valuation_middle
            ValuationStage.LOW -> if (kind == Valuation.PRICE_POSITION) R.string.valuation_price_low else R.string.valuation_rate_low
            ValuationStage.HIGH -> if (kind == Valuation.PRICE_POSITION) R.string.valuation_price_high else R.string.valuation_rate_high
        },
    )

    private companion object {
        // 장세는 세로 -1~+1을 한 줄로 편다(카드의 눈금처럼 칸마다 나누지 않는다). 매매 판단은 0~100.
        const val REGIME_MIN = -1.0
        const val REGIME_MAX = 1.0
        const val VALUATION_MIN = 0.0
        const val VALUATION_MAX = 100.0
    }
}
