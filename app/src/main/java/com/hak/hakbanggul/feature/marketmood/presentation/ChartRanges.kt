package com.hak.hakbanggul.feature.marketmood.presentation

import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.feature.marketmood.domain.PeriodLength
import com.hak.hakbanggul.feature.marketmood.domain.PeriodUnit

// 기간에 맞는 차트의 범위를 고른다.
object ChartRanges {

    // 기간의 이름과 같은 범위가 있으면 그것, 없으면 그 기간보다 긴 범위 가운데 가장 짧은 것, 그것도 없으면 5년. 길이는 달로 견준다.
    fun forLength(length: PeriodLength): ChartRange {
        val months = when (length.unit) {
            PeriodUnit.MONTHS -> length.amount
            PeriodUnit.YEARS -> length.amount * 12
        }
        return ChartRange.entries.firstOrNull { it.months == months }
            ?: ChartRange.entries.filter { it.months > months }.minByOrNull { it.months }
            ?: ChartRange.FIVE_YEARS
    }
}
