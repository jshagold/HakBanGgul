package com.hak.hakbanggul.core.ui.chart

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import com.hak.hakbanggul.core.ui.asString
import com.hak.hakbanggul.core.ui.theme.AppColors
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme

// 차트 카드와 작은 차트가 함께 쓰는 그리기. 받은 자리(0~1)를 그림 칸의 픽셀로 옮겨 그리기만 한다.

// 그림 칸: 차트 칸에서 네 쪽을 비운 자리
internal fun DrawScope.plotRect(start: Dp, end: Dp, top: Dp, bottom: Dp): Rect =
    Rect(start.toPx(), top.toPx(), size.width - end.toPx(), size.height - bottom.toPx())

internal fun Rect.xAt(x: Float): Float = left + x * width

internal fun Rect.yAt(y: Float): Float = top + y * height

// 띠의 색(그림 칸 바탕 위에 섞은 불투명한 색)
internal fun AppColors.band(color: ChartColor): Color = when (color) {
    ChartColor.LINE -> chartLine
    ChartColor.REGIME_BULL -> chartBandBull
    ChartColor.REGIME_NEUTRAL -> chartBandNeutral
    ChartColor.REGIME_WEAK -> chartBandWeak
    ChartColor.REGIME_BEAR -> chartBandBear
    ChartColor.VALUATION_LOW -> chartBandLow
    ChartColor.VALUATION_MIDDLE -> chartBandMiddle
    ChartColor.VALUATION_HIGH -> chartBandHigh
}

// 범례의 띠 표시의 색
internal fun AppColors.legend(color: ChartColor): Color = when (color) {
    ChartColor.LINE -> chartLine
    ChartColor.REGIME_BULL -> chartLegendBull
    ChartColor.REGIME_NEUTRAL -> chartLegendNeutral
    ChartColor.REGIME_WEAK -> chartLegendWeak
    ChartColor.REGIME_BEAR -> chartLegendBear
    ChartColor.VALUATION_LOW -> chartLegendLow
    ChartColor.VALUATION_MIDDLE -> chartLegendMiddle
    ChartColor.VALUATION_HIGH -> chartLegendHigh
}

// 선의 색. 지금은 LINE만 선에 쓴다.
internal fun AppColors.line(color: ChartColor): Color = if (color == ChartColor.LINE) chartLine else legend(color)

// 그리기에 쓰는 테마 값을 한 번에 모은다(DrawScope 안에서는 Composable을 부를 수 없다).
internal class ChartPaint(
    val colors: AppColors,
    val axisStyle: TextStyle,
    val noDataStyle: TextStyle,
    val tooltipDateStyle: TextStyle,
    val tooltipTextStyle: TextStyle,
)

@Composable
internal fun rememberChartPaint(): ChartPaint {
    val colors = HakBanGgulTheme.colors
    val typography = HakBanGgulTheme.typography
    return ChartPaint(
        colors = colors,
        axisStyle = typography.chartAxis.copy(color = colors.chartLabel),
        noDataStyle = typography.chartSmall.copy(color = colors.chartLabel),
        tooltipDateStyle = typography.chartTooltipDate.copy(color = colors.chartTooltipDate),
        tooltipTextStyle = typography.chartTooltipText.copy(color = colors.chartTooltipText),
    )
}

// 바탕과 띠를 그린다.
internal fun DrawScope.drawBackground(chart: ChartUiState, plot: Rect, paint: ChartPaint) {
    drawRect(paint.colors.chartPlot, plot.topLeft, plot.size)
    chart.bands.forEach { band ->
        val left = plot.xAt(band.start)
        drawRect(paint.colors.band(band.color), Offset(left, plot.top), Size(plot.xAt(band.end) - left, plot.height))
    }
}

internal fun DrawScope.drawReferences(chart: ChartUiState, plot: Rect, paint: ChartPaint, referenceWidth: Dp, dash: Dp, gap: Dp) {
    val effect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), gap.toPx()))
    chart.references.forEach { reference ->
        val y = plot.yAt(reference.y)
        drawLine(paint.colors.chartReference, Offset(plot.left, y), Offset(plot.right, y), referenceWidth.toPx(), pathEffect = effect)
    }
}

// 선과 마지막 점을 그린다. 점의 흰 테는 점의 가장자리에 걸친다(시안의 SVG 테와 같게).
internal fun DrawScope.drawLines(chart: ChartUiState, plot: Rect, paint: ChartPaint, lineWidth: Dp, pointRadius: Dp, pointRing: Dp) {
    chart.lines.forEach { line ->
        if (line.points.isEmpty()) return@forEach
        val color = paint.colors.line(line.color)
        val path = Path()
        line.points.forEachIndexed { i, p ->
            val x = plot.xAt(p.x)
            val y = plot.yAt(p.y)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width = lineWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val last = line.points.last()
        drawRingedPoint(Offset(plot.xAt(last.x), plot.yAt(last.y)), color, paint.colors.chartPointRing, pointRadius, pointRing)
    }
}

internal fun DrawScope.drawRingedPoint(center: Offset, fill: Color, ring: Color, radius: Dp, ringWidth: Dp) {
    val r = radius.toPx()
    val half = ringWidth.toPx() / 2
    drawCircle(ring, r + half, center)
    drawCircle(fill, r - half, center)
}

// 아래 날짜: 바닥선이 그림 칸 아래 끝에서 baseline 아래. 가운데 맞춤이고, 차트 끝 밖으로 나가면 그림 칸 끝에 맞춘다.
internal fun DrawScope.drawXLabels(
    chart: ChartUiState,
    plot: Rect,
    paint: ChartPaint,
    measurer: TextMeasurer,
    context: Context,
    baseline: Dp,
) {
    val baselineY = plot.bottom + baseline.toPx()
    chart.xLabels.forEach { label ->
        val layout = measurer.measure(label.text.asString(context), paint.axisStyle)
        val center = plot.xAt(label.position)
        val width = layout.size.width.toFloat()
        val left = when {
            center - width / 2 < 0f -> plot.left
            center + width / 2 > size.width -> plot.right - width
            else -> center - width / 2
        }
        drawText(layout, topLeft = Offset(left, baselineY - layout.firstBaseline))
    }
}
