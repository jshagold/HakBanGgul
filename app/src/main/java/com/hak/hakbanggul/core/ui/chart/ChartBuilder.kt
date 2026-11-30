package com.hak.hakbanggul.core.ui.chart

import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.UiText
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// 차트의 자리를 내는 순수 함수. 시장 분위기와 항목 차트가 같은 규칙으로 자리를 낸다.
// 무엇을 그릴지(어느 값, 세로 범위, 점선, 띠의 색, 문구)는 기능마다의 매퍼가 정한다.
// 구간은 범위(ChartRange)가 아니라 달 수로 받는다: 차트 카드는 고른 범위의 months, 작은 차트는 그 카드의 기간의 달 수.
object ChartBuilder {

    // end에서 달력으로 months달 앞의 날(ChartRange.startOf와 같은 규칙)
    fun startOf(months: Int, end: LocalDate): LocalDate = end.minusMonths(months.toLong())

    // (start부터 date까지 날 수) ÷ (start부터 end까지 날 수). 날짜에 비례한다(값이 없는 날도 자리를 차지한다).
    // start와 end가 같으면 1이다.
    fun xOf(date: LocalDate, start: LocalDate, end: LocalDate): Float {
        val total = ChronoUnit.DAYS.between(start, end)
        if (total == 0L) return 1f
        return (ChronoUnit.DAYS.between(start, date).toDouble() / total).toFloat()
    }

    // (max - value) ÷ (max - min). 범위 밖이면 0~1로 자른다.
    fun yOf(value: Double, min: Double, max: Double): Float =
        ((max - value) / (max - min)).coerceIn(0.0, 1.0).toFloat()

    // 날짜가 start 이상 end 이하인 것만, 순서 그대로
    fun <T> clip(items: List<T>, start: LocalDate, end: LocalDate, dateOf: (T) -> LocalDate): List<T> =
        items.filter { val date = dateOf(it); !date.isBefore(start) && !date.isAfter(end) }

    // 범위로 자른 날들(날짜 오름차순)과 그날의 띠 색. 날 i의 띠는 앞 날의 가로 자리부터 그날의 가로 자리까지다.
    // 첫 날은 범위 시작 앞에도 값이 있으면(hasEarlier) 0부터 그날까지, 없으면 띠가 없다. 이웃한 띠의 색이 같으면 합친다.
    fun bands(dates: List<LocalDate>, colors: List<ChartColor>, start: LocalDate, end: LocalDate, hasEarlier: Boolean): List<ChartBand> {
        val result = ArrayList<ChartBand>()
        var previousX: Float? = if (hasEarlier) 0f else null
        dates.forEachIndexed { i, date ->
            val x = xOf(date, start, end)
            val from = previousX
            if (from != null) {
                val last = result.lastOrNull()
                if (last != null && last.color == colors[i] && last.end == from) {
                    result[result.lastIndex] = last.copy(end = x)
                } else {
                    result += ChartBand(from, x, colors[i])
                }
            }
            previousX = x
        }
        return result
    }

    // 아래 날짜: 구간 안의 달의 첫날 가운데 가장 이른 것부터 months ÷ 3개월마다(1보다 작으면 1).
    // 글은 months가 3 이하이면 "9월"(달만), 그보다 길면 "25년 8월"(해의 끝 두 자리와 달)이다.
    fun xLabels(months: Int, start: LocalDate, end: LocalDate): List<ChartAxisLabel> {
        val step = (months / 3).coerceAtLeast(1).toLong()
        var day = if (start.dayOfMonth == 1) start else start.withDayOfMonth(1).plusMonths(1)
        val result = ArrayList<ChartAxisLabel>()
        while (!day.isAfter(end)) {
            val text = if (months <= 3) {
                UiText(R.string.chart_axis_month, listOf(day.monthValue))
            } else {
                UiText(R.string.chart_axis_year_month, listOf(day.year % 100, day.monthValue))
            }
            result += ChartAxisLabel(xOf(day, start, end), text)
            day = day.plusMonths(step)
        }
        return result
    }

    // 그 콘텐츠의 첫 날이 start보다 늦으면 시작부터 그 첫 날까지가 값 없음이다.
    fun noData(firstDate: LocalDate, start: LocalDate, end: LocalDate): ChartNoData? =
        if (firstDate.isAfter(start)) ChartNoData(0f, xOf(firstDate, start, end)) else null
}
