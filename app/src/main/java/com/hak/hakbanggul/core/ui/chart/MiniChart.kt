package com.hak.hakbanggul.core.ui.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.rememberTextMeasurer
import com.hak.hakbanggul.core.ui.asString
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme

// 작은 차트: 바탕, 띠, 점선, 선, 마지막 점, 아래 날짜. 세로 숫자와 범례는 두지 않고, 값 없음 구간은 비워 둔다.
// 짚어도 반응하지 않는다. noDataNote가 있으면 차트 아래에 그 줄을 둔다.
@Composable
fun MiniChart(state: MiniChartUiState, modifier: Modifier = Modifier) {
    val dimens = HakBanGgulTheme.dimens
    val colors = HakBanGgulTheme.colors
    val typography = HakBanGgulTheme.typography
    val paint = rememberChartPaint()
    val measurer = rememberTextMeasurer()
    val context = LocalContext.current
    val chart = state.chart
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.miniChartNoteGap)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(dimens.miniChartHeight)) {
            val plot = plotRect(dimens.miniChartPlotStart, dimens.miniChartPlotEnd, dimens.miniChartPlotTop, dimens.miniChartPlotBottom)
            drawBackground(chart, plot, paint)
            drawReferences(chart, plot, paint, dimens.chartReferenceWidth, dimens.chartReferenceDash, dimens.chartReferenceGap)
            drawLines(chart, plot, paint, dimens.miniChartLineWidth, dimens.chartLastPointRadius, dimens.chartLastPointRing)
            drawXLabels(chart, plot, paint, measurer, context, dimens.chartXLabelBaseline)
        }
        state.noDataNote?.let { Text(it.asString(), style = typography.chartSmall, color = colors.textMuted) }
    }
}
