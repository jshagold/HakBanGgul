package com.hak.hakbanggul.core.ui

import androidx.annotation.StringRes
import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.chart.ChartBuilder
import java.time.LocalDate

// 용어: 범위
// 차트가 보는 구간. 단추 이름은 보는 구간이라 규칙을 따르지 않는 고정 문구다.
enum class ChartRange(val months: Int, @param:StringRes val labelRes: Int) {
    THREE_MONTHS(3, R.string.chart_range_three_months),
    ONE_YEAR(12, R.string.chart_range_one_year),
    TWO_YEARS(24, R.string.chart_range_two_years),
    FIVE_YEARS(60, R.string.chart_range_five_years),
    ;

    // 마지막 날에서 달력으로 months달 앞의 날(말일은 java.time 규칙대로)
    fun startOf(end: LocalDate): LocalDate = ChartBuilder.startOf(months, end)
}
