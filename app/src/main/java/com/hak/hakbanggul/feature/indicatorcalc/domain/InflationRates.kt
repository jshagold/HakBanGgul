package com.hak.hakbanggul.feature.indicatorcalc.domain

import com.hak.hakbanggul.core.model.DailyValue
import java.time.LocalDate
import java.time.YearMonth

// 물가의 1년 상승률과 그 달
data class InflationRate(val month: YearMonth, val rate: Double)

// 물가의 1년 상승률을 내는 곳. 시장 분위기의 ValuationCalculator와 ObserveMarketDataSnapshotUseCase가 함께 써 같은 달이 나온다.
object InflationRates {

    // 달마다의 1년 상승률. 값을 날짜순으로 놓고 달마다 처음 값 하나를 둔다. 그 달과 12달 전 달의 값이 모두 있는 달만 달 오름차순으로 낸다.
    // values가 null이거나 비면 빈 목록이다.
    fun monthly(values: List<DailyValue>?): List<InflationRate> {
        if (values.isNullOrEmpty()) return emptyList()
        val byMonth = HashMap<YearMonth, Double>()
        values.sortedBy { it.date }.forEach { byMonth.putIfAbsent(YearMonth.from(it.date), it.value) }
        return byMonth.keys
            .filter { it.minusMonths(12) in byMonth }
            .sorted()
            .map { month -> InflationRate(month, byMonth.getValue(month) / byMonth.getValue(month.minusMonths(12)) - 1) }
    }

    // 그 달은 12달 전 달의 값도 있는 가장 최근 달이고, 기준 날짜가 든 달까지만 본다. 같은 달이 여럿이면 날짜순 앞의 것을 쓴다.
    fun latest(values: List<DailyValue>?, asOfDate: LocalDate): InflationRate? {
        val lastMonth = YearMonth.from(asOfDate)
        return monthly(values).lastOrNull { !it.month.isAfter(lastMonth) }
    }
}
