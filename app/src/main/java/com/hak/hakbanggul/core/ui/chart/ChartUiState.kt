package com.hak.hakbanggul.core.ui.chart

import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.core.ui.UiText

// 차트의 상태. 자리는 모두 0~1로 정규화한다: 가로 0은 범위의 시작, 1은 마지막 날, 세로 0은 위 끝, 1은 아래 끝.
// 글은 UiText이고, Compose의 색은 싣지 않는다(색은 ChartColor로 고르고 테마가 정한다).

data class ChartPosition(val x: Float, val y: Float)

// 날짜순으로 이은 선. 기본값은 굵기 NORMAL의 실선에 마지막 점을 찍고 값마다의 점은 없는 모양이다(시장 분위기의 선).
// dashed: 선을 점선 모양으로 그린다(가로 점선 ChartReference와 다르다). lastPoint: 마지막 점을 찍는다.
// valueDots: 점마다 작은 점을 찍는다(물가의 달마다 점).
data class ChartLine(
    val points: List<ChartPosition>,
    val color: ChartColor,
    val width: ChartLineWidth = ChartLineWidth.NORMAL,
    val dashed: Boolean = false,
    val lastPoint: Boolean = true,
    val valueDots: Boolean = false,
)

// 선의 굵기. NORMAL은 차트마다의 기본 굵기(차트 카드 2, 작은 차트 1.5), THIN은 가는 선(1.5)이다.
enum class ChartLineWidth { NORMAL, THIN }

// 위아래 끝까지 칠하는 옅은 배경 띠(가로 구간)
data class ChartBand(val start: Float, val end: Float, val color: ChartColor)

// 가로 점선
data class ChartReference(val y: Float)

// 세로 숫자(position은 세로 자리)나 아래 날짜(position은 가로 자리)
data class ChartAxisLabel(val position: Float, val text: UiText)

// 용어: 짚기
// 짚을 수 있는 날 하나. ys는 선마다의 세로 자리(선의 순서), lines는 말풍선의 줄(첫 줄은 날짜)이다.
data class ChartTouchPoint(val x: Float, val ys: List<Float>, val lines: List<UiText>)

// 용어: 값 없음
// 값 없음 구간(가로)
data class ChartNoData(val start: Float, val end: Float)

data class ChartUiState(
    val lines: List<ChartLine>,
    val bands: List<ChartBand>,
    val references: List<ChartReference>,
    val yLabels: List<ChartAxisLabel>,
    val xLabels: List<ChartAxisLabel>,
    val touchPoints: List<ChartTouchPoint>,
    val noData: ChartNoData?,
)

// 선과 띠의 색. 항목 차트가 선의 색을 더할 때는 여기와 테마에 더한다.
enum class ChartColor {
    LINE,
    REGIME_BULL,
    REGIME_NEUTRAL,
    REGIME_WEAK,
    REGIME_BEAR,
    VALUATION_LOW,
    VALUATION_MIDDLE,
    VALUATION_HIGH,
    // 짧은 평균 선(파랑), 긴 평균 선(갈색). 선과 범례에 쓴다.
    AVERAGE_SHORT,
    AVERAGE_LONG,
}

// 범례 하나의 표시: 선 / 띠의 색 / 점선
enum class ChartLegendKind { LINE, BAND, REFERENCE }

// 범례 하나. 점선은 color가 없으면(null) 회색 점선, 있으면 그 색의 점선이다.
data class ChartLegendItem(val kind: ChartLegendKind, val color: ChartColor?, val text: UiText)

// 용어: 차트 카드
// 제목 "지나온 흐름"은 고정 문구라 싣지 않는다. 범위 단추는 ChartRange 넷을 늘 그 순서로 그린다.
// noDataNote는 값 없음 까닭 줄(있을 때만), footnote는 맨 아래 한 줄(있을 때만)이다.
data class ChartCardUiState(
    val subtitle: UiText,
    // 용어: 숫자 설명
    val explanations: List<UiText>,
    val selectedRange: ChartRange,
    val chart: ChartUiState,
    val legend: List<ChartLegendItem>,
    val noDataNote: UiText?,
    val footnote: UiText?,
)

// 용어: 작은 차트
data class MiniChartUiState(val chart: ChartUiState, val noDataNote: UiText?)
