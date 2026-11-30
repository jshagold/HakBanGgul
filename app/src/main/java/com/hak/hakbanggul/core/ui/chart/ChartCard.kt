package com.hak.hakbanggul.core.ui.chart

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.AppCard
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.core.ui.asString
import com.hak.hakbanggul.core.ui.theme.AppDimens
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme
import kotlin.math.abs

// 차트 카드: 제목 "지나온 흐름"과 작은 글, 숫자 설명 칸, 범위 단추 넷, 차트, 범례, 값 없음 까닭 줄(있을 때), 맨 아래 한 줄(있을 때).
// 짚기는 이 카드 안의 상태로 두고, state.chart가 바뀌면(새 값, 범위를 바꿈) 지운다.
@Composable
fun ChartCard(state: ChartCardUiState, onRangeSelected: (ChartRange) -> Unit, modifier: Modifier = Modifier) {
    ChartCardLayout(state, onRangeSelected, modifier, touchedAt = null)
}

// 미리보기용: 그 가로 자리(0~1)를 짚은 채로 그린다. 앱에서는 쓰지 않는다.
@Composable
internal fun TouchedChartCard(state: ChartCardUiState, touchedAt: Float, modifier: Modifier = Modifier) {
    ChartCardLayout(state, onRangeSelected = {}, modifier = modifier, touchedAt = touchedAt)
}

@Composable
private fun ChartCardLayout(state: ChartCardUiState, onRangeSelected: (ChartRange) -> Unit, modifier: Modifier, touchedAt: Float?) {
    val colors = HakBanGgulTheme.colors
    val dimens = HakBanGgulTheme.dimens
    val typography = HakBanGgulTheme.typography
    Box(modifier = modifier) {
        AppCard(padding = PaddingValues(dimens.chartCardPadding), gap = dimens.chartCardGap) {
            Column(verticalArrangement = Arrangement.spacedBy(dimens.chartCardTitleGap)) {
                Text(stringResource(R.string.chart_title), style = typography.groupName, color = colors.text)
                Text(state.subtitle.asString(), style = typography.sectionDescription, color = colors.textMuted)
            }
            if (state.explanations.isNotEmpty()) Explanations(state.explanations.map { it.asString() })
            RangeButtons(state.selectedRange, onRangeSelected)
            Chart(state.chart, touchedAt)
            Legend(state.legend)
            state.noDataNote?.let { Text(it.asString(), style = typography.chartExplanation, color = colors.textMuted) }
            state.footnote?.let { Text(it.asString(), style = typography.chartFootnote, color = colors.textMuted) }
        }
    }
}

// 숫자 설명 칸: 회색 바탕에 점 목록
@Composable
private fun Explanations(lines: List<String>) {
    val colors = HakBanGgulTheme.colors
    val dimens = HakBanGgulTheme.dimens
    val typography = HakBanGgulTheme.typography
    val style = typography.chartExplanation
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.chartExplanationBackground, HakBanGgulTheme.shapes.chartExplanation)
            .padding(
                start = dimens.chartExplanationPaddingStart,
                end = dimens.chartExplanationPaddingEnd,
                top = dimens.chartExplanationPaddingVertical,
                bottom = dimens.chartExplanationPaddingVertical,
            ),
        verticalArrangement = Arrangement.spacedBy(dimens.chartExplanationGap),
    ) {
        lines.forEach { line ->
            Box {
                // 점은 글의 왼쪽 여백 안에 둔다(목록의 점 자리).
                Text(BULLET, style = style, color = colors.chartExplanationText, modifier = Modifier.offset(x = -BULLET_OFFSET))
                Text(line, style = style, color = colors.chartExplanationText)
            }
        }
    }
}

// 범위 단추 넷. 고른 것은 검은 바탕 흰 글 Bold, 나머지는 흰 바탕 회색 테두리.
@Composable
private fun RangeButtons(selected: ChartRange, onRangeSelected: (ChartRange) -> Unit) {
    val colors = HakBanGgulTheme.colors
    val dimens = HakBanGgulTheme.dimens
    val typography = HakBanGgulTheme.typography
    val shape = HakBanGgulTheme.shapes.rangeButton
    Row(horizontalArrangement = Arrangement.spacedBy(dimens.rangeButtonGap)) {
        ChartRange.entries.forEach { range ->
            val isSelected = range == selected
            Box(
                modifier = Modifier
                    .widthIn(min = dimens.rangeButtonMinWidth)
                    .height(dimens.rangeButtonHeight)
                    .clip(shape)
                    .background(if (isSelected) colors.rangeSelectedBackground else colors.rangeBackground, shape)
                    .border(dimens.rangeButtonBorder, if (isSelected) colors.rangeSelectedBackground else colors.rangeBorder, shape)
                    .semantics { this.selected = isSelected }
                    .clickable(role = Role.Button) { onRangeSelected(range) }
                    .padding(horizontal = dimens.rangeButtonPaddingHorizontal),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(range.labelRes),
                    style = if (isSelected) typography.rangeSelected else typography.range,
                    color = if (isSelected) colors.rangeSelectedText else colors.rangeText,
                )
            }
        }
    }
}

// 큰 차트. 손가락이 닿은 가로 자리(픽셀)를 기억해 가장 가까운 짚을 수 있는 날을 그린다.
// touchedAt(0~1)은 미리보기에서 짚은 채로 그릴 때만 넘긴다.
@Composable
private fun Chart(chart: ChartUiState, touchedAt: Float?) {
    val dimens = HakBanGgulTheme.dimens
    val paint = rememberChartPaint()
    val measurer = rememberTextMeasurer()
    val context = LocalContext.current
    val tooltipRadius = HakBanGgulTheme.shapes.chartTooltipRadius
    var touchX by remember(chart) { mutableStateOf<Float?>(null) }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(dimens.chartHeight)
            .pointerInput(chart) {
                // 차트 위에서 끄는 몸짓은 차트가 가져(소비해) 화면이 위아래로 밀리지 않는다. 떼거나 취소되면 없앤다.
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    touchX = down.position.x
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            touchX = change.position.x
                            change.consume()
                        }
                    } finally {
                        touchX = null
                    }
                }
            },
    ) {
        val plot = plotRect(dimens.chartPlotStart, dimens.chartPlotEnd, dimens.chartPlotTop, dimens.chartPlotBottom)
        drawBackground(chart, plot, paint)
        chart.noData?.let { drawNoData(it, plot, paint, measurer, context) }
        drawReferences(chart, plot, paint, dimens.chartReferenceWidth, dimens.chartReferenceDash, dimens.chartReferenceGap)
        drawLines(chart, plot, paint, chartLineStyle(dimens, dimens.chartLineWidth))
        drawYLabels(chart, plot, paint, measurer, context, dimens)
        drawXLabels(chart, plot, paint, measurer, context, dimens.chartXLabelBaseline)
        (touchX ?: touchedAt?.let { plot.xAt(it) })?.let { x -> touchedPoint(chart, plot, x)?.let { drawTouch(it, plot, paint, measurer, context, dimens, tooltipRadius) } }
    }
}

// 짚은 가로 자리에서 가장 가까운 짚을 수 있는 날. 값 없음 구간 안이면 null이다.
private fun touchedPoint(chart: ChartUiState, plot: Rect, pixelX: Float): ChartTouchPoint? {
    if (chart.touchPoints.isEmpty() || plot.width <= 0f) return null
    val x = (pixelX - plot.left) / plot.width
    val noData = chart.noData
    if (noData != null && x >= noData.start && x <= noData.end) return null
    return chart.touchPoints.minByOrNull { abs(it.x - x) }
}

// 값 없음 구간: 회색으로 칠하고 가운데에 "값 없음"
private fun DrawScope.drawNoData(noData: ChartNoData, plot: Rect, paint: ChartPaint, measurer: TextMeasurer, context: Context) {
    val left = plot.xAt(noData.start)
    val right = plot.xAt(noData.end)
    drawRect(paint.colors.chartNoData, Offset(left, plot.top), Size(right - left, plot.height))
    val layout = measurer.measure(context.getString(R.string.chart_no_data), paint.noDataStyle)
    drawText(
        layout,
        topLeft = Offset((left + right) / 2 - layout.size.width / 2f, plot.center.y - layout.size.height / 2f),
    )
}

// 세로 숫자: 그림 칸 왼쪽 끝에서 5 왼쪽에 오른쪽 맞춤, 글의 세로 가운데가 그 자리
private fun DrawScope.drawYLabels(
    chart: ChartUiState,
    plot: Rect,
    paint: ChartPaint,
    measurer: TextMeasurer,
    context: Context,
    dimens: AppDimens,
) {
    val right = plot.left - dimens.chartYLabelGap.toPx()
    chart.yLabels.forEach { label ->
        val layout = measurer.measure(label.text.asString(context), paint.axisStyle)
        drawText(layout, topLeft = Offset(right - layout.size.width, plot.yAt(label.position) - layout.size.height / 2f))
    }
}

// 짚은 날: 세로 선, 선마다의 점, 말풍선. 말풍선은 세로 선 오른쪽에, 자리가 모자라면 왼쪽에 둔다.
private fun DrawScope.drawTouch(
    point: ChartTouchPoint,
    plot: Rect,
    paint: ChartPaint,
    measurer: TextMeasurer,
    context: Context,
    dimens: AppDimens,
    tooltipRadius: Dp,
) {
    val x = plot.xAt(point.x)
    drawLine(paint.colors.chartLine, Offset(x, plot.top), Offset(x, plot.bottom), dimens.chartTouchLineWidth.toPx())
    // 그날의 점이 둘 이상(평균 선이 있는 항목)이면 작은 점으로 그린다.
    val pointRadius = if (point.ys.size >= 2) dimens.chartTouchPointRadiusMultiple else dimens.chartTouchPointRadius
    point.ys.forEach { y ->
        drawRingedPoint(
            Offset(x, plot.yAt(y)),
            paint.colors.chartLine,
            paint.colors.chartPointRing,
            pointRadius,
            dimens.chartTouchPointRing,
        )
    }
    if (point.lines.isEmpty()) return
    val layouts = point.lines.mapIndexed { i, line ->
        measurer.measure(line.asString(context), if (i == 0) paint.tooltipDateStyle else paint.tooltipTextStyle)
    }
    val padding = dimens.chartTooltipPaddingHorizontal.toPx()
    val lineGap = dimens.chartTooltipLineGap.toPx()
    val width = layouts.maxOf { it.size.width } + padding * 2
    val height = lineGap * layouts.size + dimens.chartTooltipPaddingBottom.toPx()
    val offset = dimens.chartTooltipOffset.toPx()
    val left = if (x + offset + width <= size.width) x + offset else x - offset - width
    val top = plot.top + dimens.chartTooltipTop.toPx()
    val radius = tooltipRadius.toPx()
    drawRoundRect(paint.colors.chartLine, Offset(left, top), Size(width, height), CornerRadius(radius, radius))
    layouts.forEachIndexed { i, layout ->
        val baseline = top + dimens.chartTooltipFirstBaseline.toPx() + lineGap * i
        drawText(layout, topLeft = Offset(left + padding, baseline - layout.firstBaseline))
    }
}

// 범례: 한 줄에 넘치면 다음 줄로
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(items: List<ChartLegendItem>) {
    if (items.isEmpty()) return
    val colors = HakBanGgulTheme.colors
    val dimens = HakBanGgulTheme.dimens
    val shapes = HakBanGgulTheme.shapes
    val typography = HakBanGgulTheme.typography
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(dimens.legendGapHorizontal),
        verticalArrangement = Arrangement.spacedBy(dimens.legendGapVertical),
    ) {
        items.forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.legendMarkerGap)) {
                when (item.kind) {
                    ChartLegendKind.LINE -> Box(
                        Modifier
                            .size(dimens.legendLineWidth, dimens.legendLineHeight)
                            .background(colors.line(item.color ?: ChartColor.LINE), RoundedCornerShape(shapes.legendLineRadius)),
                    )
                    ChartLegendKind.BAND -> Box(
                        Modifier
                            .size(dimens.legendBand)
                            .background(colors.legend(item.color ?: ChartColor.LINE), RoundedCornerShape(shapes.legendBandRadius)),
                    )
                    ChartLegendKind.REFERENCE -> Canvas(Modifier.size(dimens.legendReferenceWidth, dimens.legendBand)) {
                        val y = size.height / 2
                        drawLine(
                            item.color?.let { colors.line(it) } ?: colors.chartReference,
                            Offset(0f, y),
                            Offset(size.width, y),
                            dimens.legendReferenceStroke.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dimens.chartReferenceDash.toPx(), dimens.chartReferenceGap.toPx())),
                        )
                    }
                }
                Text(item.text.asString(), style = typography.chartSmall, color = colors.chartLabel)
            }
        }
    }
}

private const val BULLET = "•"
private val BULLET_OFFSET = 12.dp
