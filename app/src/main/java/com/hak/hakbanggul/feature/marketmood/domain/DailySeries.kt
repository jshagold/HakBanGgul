package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DailyValue
import java.time.LocalDate
import kotlin.math.abs

// 날짜 오름차순으로 정리한 시리즈 하나. 같은 날짜가 여럿이면 앞의 것 하나만 둔다.
// 장세와 매매 판단이 함께 쓴다.
class DailySeries private constructor(
    val dates: List<LocalDate>,
    val values: DoubleArray,
) {
    // 값 × 10^9을 반올림한 정수를 앞에서부터 더한 누적합(길이는 값 수 + 1, 첫 칸 0). 쓸 수 없는 시리즈면 null이다.
    // 정수끼리 더해 더하는 차례에 따른 오차가 없고, 날마다 count번 더하던 평균이 뺄셈 한 번이 된다.
    // Twelve Data의 종가는 소수 다섯 자리까지 오고, 분할을 반영한 옛 값도 소수 아홉 자리 안이라 10^9배로 잃는 자리가 없다.
    // 절댓값이 1,000,000 이상인 값(또는 숫자가 아닌 값)이 있으면 10^9을 곱해 반올림할 때 오차가 생길 수 있어 쓰지 않는다.
    // 값이 아주 많아 누적합이 Long을 넘을 수 있을 때도 쓰지 않는다.
    private val prefixSums: LongArray? = prefixSumsOf(values)

    // 그날이나 그 전의 날 가운데 값이 있는 가장 가까운 날의 위치. 없으면 -1
    fun floorIndex(day: LocalDate): Int {
        val found = dates.binarySearch(day)
        return if (found >= 0) found else -(found + 1) - 1
    }

    // 그 위치를 포함한 최근 count개 값의 평균. 부르는 쪽이 count개가 있는지 먼저 본다.
    fun averageAt(index: Int, count: Int): Double {
        val sums = prefixSums
        if (sums != null) return (sums[index + 1] - sums[index + 1 - count]).toDouble() / SCALE / count
        var sum = 0.0
        for (i in index - count + 1..index) sum += values[i]
        return sum / count
    }

    // 그 위치를 포함한 최근 count개 값의 최고. 부르는 쪽이 count개가 있는지 먼저 본다.
    fun highAt(index: Int, count: Int): Double {
        var high = values[index]
        for (i in index - count + 1..index) if (values[i] > high) high = values[i]
        return high
    }

    // 그날의 종가와 최근 1년 최고 종가로 낸 낙폭(0 이하).
    // 최근 1년 최고 종가: 그날로부터 1년 전의 같은 날부터 그날까지(두 날 포함)의 종가 가운데 가장 높은 값
    fun drawdownAt(index: Int): Double {
        val value = values[index]
        val yearAgo = dates[index].minusYears(1)
        var high = value
        var i = index
        while (i >= 0 && !dates[i].isBefore(yearAgo)) {
            if (values[i] > high) high = values[i]
            i--
        }
        return (value - high) / high
    }

    companion object {
        private const val SCALE = 1e9
        private const val MAX_ABS = 1_000_000.0

        private fun prefixSumsOf(values: DoubleArray): LongArray? {
            if (values.any { !(abs(it) < MAX_ABS) }) return null
            if (values.size.toDouble() * MAX_ABS * SCALE >= Long.MAX_VALUE.toDouble()) return null
            val sums = LongArray(values.size + 1)
            for (i in values.indices) sums[i + 1] = sums[i] + Math.round(values[i] * SCALE)
            return sums
        }

        fun of(values: List<DailyValue>): DailySeries {
            val sorted = values.sortedBy { it.date }.distinctBy { it.date }
            return DailySeries(sorted.map { it.date }, DoubleArray(sorted.size) { sorted[it].value })
        }
    }
}
