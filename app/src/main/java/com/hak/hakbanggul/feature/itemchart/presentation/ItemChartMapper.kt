package com.hak.hakbanggul.feature.itemchart.presentation

import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.core.ui.chart.ChartAxisLabel
import com.hak.hakbanggul.core.ui.chart.ChartBuilder
import com.hak.hakbanggul.core.ui.chart.ChartCardUiState
import com.hak.hakbanggul.core.ui.chart.ChartColor
import com.hak.hakbanggul.core.ui.chart.ChartLine
import com.hak.hakbanggul.core.ui.chart.ChartLineWidth
import com.hak.hakbanggul.core.ui.chart.ChartPosition
import com.hak.hakbanggul.core.ui.chart.ChartReference
import com.hak.hakbanggul.core.ui.chart.ChartTouchPoint
import com.hak.hakbanggul.core.ui.chart.ChartUiState
import com.hak.hakbanggul.feature.itemchart.domain.ItemKind
import com.hak.hakbanggul.feature.itemchart.domain.ItemTrail
import com.hak.hakbanggul.feature.itemchart.domain.ItemTrailPoint
import com.hak.hakbanggul.feature.marketmood.domain.MoodRules
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import javax.inject.Inject

// 세로 범위와 세로 숫자 셋(고른 간격의 둥근 숫자)
data class ItemAxis(val min: Double, val max: Double, val ticks: List<BigDecimal>)

// 값의 흐름, 규칙, 고른 범위로 항목 상세의 화면 상태를 만든다. 문구의 숫자는 규칙에서 끼운다.
// 차트의 구간은 마지막 날(trail.endDate)에서 고른 범위만큼이고, 자리는 ChartBuilder로 낸다.
class ItemChartMapper @Inject constructor() {

    private val formatter = ItemTextFormatter()
    private val labels = ItemLabels(formatter)

    // 계산 중의 위쪽 줄. 문구가 없는 항목이면 null
    fun calculating(kind: ItemKind, rules: MoodRules): ItemDetailUiState.Calculating? =
        labels.texts(kind, rules)?.let { ItemDetailUiState.Calculating(it.title, it.subtitle) }

    // 문구가 없는 항목이면 null
    fun content(trail: ItemTrail, rules: MoodRules, range: ChartRange): ItemDetailContentUiState? {
        val kind = trail.kind
        val texts = labels.texts(kind, rules) ?: return null
        val current = trail.current
        return ItemDetailContentUiState(
            title = texts.title,
            subtitle = texts.subtitle,
            // 지금 값 카드는 범위와 상관없다.
            current = CurrentValueCardUiState(
                dateText = formatter.dateLine(kind, current.date),
                value = formatter.value(kind, current.value),
                unit = texts.unit,
                description = labels.description(kind, current),
            ),
            chart = ChartCardUiState(
                subtitle = texts.chartSubtitle,
                explanations = texts.explanations,
                selectedRange = range,
                chart = chart(trail, texts, range),
                legend = texts.legend,
                noDataNote = noDataNote(trail, texts, range),
                footnote = null,
            ),
        )
    }

    // 받은 값으로 세로 범위와 세로 숫자 셋을 낸다.
    // 여유는 (hi - lo) × 0.08(같으면 max(|lo| × 0.05, 0.05)). 간격은 10^k × {1, 2, 2.5, 5} 가운데 (max - min) ÷ 4 이상인 가장 작은 것,
    // 가운데 눈금은 (min + max) ÷ 2를 간격의 배수로 사사오입한 것이고, 눈금이 범위 밖이면 범위를 넓힌다.
    fun axisOf(values: List<Double>): ItemAxis {
        val lo = values.min()
        val hi = values.max()
        val margin = if (hi == lo) maxOf(kotlin.math.abs(lo) * 0.05, 0.05) else (hi - lo) * 0.08
        var min = lo - margin
        var max = hi + margin
        val step = stepOf((max - min) / 4)
        val center = BigDecimal.valueOf((min + max) / 2)
            .divide(step, MathContext.DECIMAL64)
            .setScale(0, RoundingMode.HALF_UP)
            .multiply(step)
        val ticks = listOf(center.subtract(step), center, center.add(step))
        min = minOf(min, ticks.first().toDouble())
        max = maxOf(max, ticks.last().toDouble())
        return ItemAxis(min, max, ticks)
    }

    // 10^k × {1, 2, 2.5, 5} 가운데 span 이상인 가장 작은 것
    private fun stepOf(span: Double): BigDecimal {
        val safeSpan = if (span > 0) span else 1e-9
        var k = kotlin.math.floor(kotlin.math.log10(safeSpan)).toInt() - 1
        while (true) {
            for (m in STEP_MANTISSAS) {
                val candidate = m.scaleByPowerOfTen(k)
                if (candidate.toDouble() >= safeSpan) return candidate
            }
            k++
        }
    }

    private fun chart(trail: ItemTrail, texts: ItemTexts, range: ChartRange): ChartUiState {
        val kind = trail.kind
        val end = trail.endDate
        val start = ChartBuilder.startOf(range.months, end)
        val clipped = ChartBuilder.clip(trail.points, start, end) { it.date }
        val isInflation = kind is ItemKind.Inflation
        // 물가는 비율을 퍼센트로 바꿔 그린다(점선도).
        val scale = if (isInflation) 100.0 else 1.0
        val references = trail.references.map { it * scale }
        val shortAverages = clipped.filter { it.shortAverage != null }
        val longAverages = clipped.filter { it.longAverage != null }

        val plotted = clipped.map { it.value * scale } +
            shortAverages.map { it.shortAverage!! * scale } +
            longAverages.map { it.longAverage!! * scale } +
            references
        val axis = axisOf(plotted)
        fun x(point: ItemTrailPoint) = ChartBuilder.xOf(point.date, start, end)
        fun y(value: Double) = ChartBuilder.yOf(value * scale, axis.min, axis.max)

        val lines = buildList {
            add(ChartLine(clipped.map { ChartPosition(x(it), y(it.value)) }, ChartColor.LINE, valueDots = isInflation))
            if (kind is ItemKind.Etf) {
                add(averageLine(shortAverages.map { ChartPosition(x(it), y(it.shortAverage!!)) }, ChartColor.AVERAGE_SHORT, dashed = false))
                add(averageLine(longAverages.map { ChartPosition(x(it), y(it.longAverage!!)) }, ChartColor.AVERAGE_LONG, dashed = true))
            }
        }
        return ChartUiState(
            lines = lines,
            bands = emptyList(),
            references = references.map { ChartReference(ChartBuilder.yOf(it, axis.min, axis.max)) },
            yLabels = axis.ticks.map {
                ChartAxisLabel(ChartBuilder.yOf(it.toDouble(), axis.min, axis.max), UiText(R.string.chart_axis_value, listOf(formatter.axisLabel(kind, it))))
            },
            xLabels = ChartBuilder.xLabels(range.months, start, end),
            touchPoints = clipped.map { point ->
                val ys = mutableListOf(y(point.value))
                val lines = mutableListOf(formatter.tooltipDate(kind, point.date), tooltipLine(texts.lineName, formatter.value(kind, point.value)))
                point.shortAverage?.let { average ->
                    texts.shortAverageName?.let { name ->
                        ys += y(average)
                        lines += tooltipLine(name, formatter.value(kind, average))
                    }
                }
                point.longAverage?.let { average ->
                    texts.longAverageName?.let { name ->
                        ys += y(average)
                        lines += tooltipLine(name, formatter.value(kind, average))
                    }
                }
                ChartTouchPoint(x(point), ys, lines)
            },
            noData = trail.points.firstOrNull()?.let { ChartBuilder.noData(it.date, start, end) },
        )
    }

    // 용어: 평균 선
    // ETF의 평균 선: 가는 선, 마지막 점 없음. 긴 평균은 점선 모양이다.
    private fun averageLine(points: List<ChartPosition>, color: ChartColor, dashed: Boolean) =
        ChartLine(points, color, width = ChartLineWidth.THIN, dashed = dashed, lastPoint = false)

    private fun tooltipLine(name: UiText, value: String) = UiText(R.string.item_tooltip_line, listOf(name, value))

    // 값의 흐름의 첫 날이 구간 시작보다 늦으면 "{해}년 {달}월부터의 값만 있습니다."(하이일드 스프레드는 FRED 덧붙임)
    private fun noDataNote(trail: ItemTrail, texts: ItemTexts, range: ChartRange): UiText? {
        val first = trail.points.firstOrNull()?.date ?: return null
        val start = ChartBuilder.startOf(range.months, trail.endDate)
        if (ChartBuilder.noData(first, start, trail.endDate) == null) return null
        return UiText(if (texts.fredLimitNote) R.string.item_no_data_from_fred else R.string.item_no_data_from, listOf(first.year, first.monthValue))
    }

    private companion object {
        val STEP_MANTISSAS = listOf(BigDecimal.ONE, BigDecimal("2"), BigDecimal("2.5"), BigDecimal("5"))
    }
}
