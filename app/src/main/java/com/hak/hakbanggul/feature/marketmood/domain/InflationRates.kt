package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DailyValue
import java.time.LocalDate
import java.time.YearMonth

// 물가의 1년 상승률과 그 달
data class InflationRate(val month: YearMonth, val rate: Double)

// 물가의 1년 상승률을 내는 곳. ValuationCalculator와 ObserveMarketDataSnapshotUseCase가 함께 써 같은 달이 나온다.
object InflationRates {

    // 그 달은 12달 전 달의 값도 있는 가장 최근 달이고, 기준 날짜가 든 달까지만 본다. 같은 달이 여럿이면 날짜순 앞의 것을 쓴다.
    fun latest(values: List<DailyValue>?, asOfDate: LocalDate): InflationRate? {
        if (values.isNullOrEmpty()) return null
        val lastMonth = YearMonth.from(asOfDate)
        val byMonth = HashMap<YearMonth, Double>()
        values.sortedBy { it.date }.forEach { byMonth.putIfAbsent(YearMonth.from(it.date), it.value) }
        val month = byMonth.keys
            .filter { !it.isAfter(lastMonth) && it.minusMonths(12) in byMonth }
            .maxOrNull() ?: return null
        return InflationRate(month, byMonth.getValue(month) / byMonth.getValue(month.minusMonths(12)) - 1)
    }
}
