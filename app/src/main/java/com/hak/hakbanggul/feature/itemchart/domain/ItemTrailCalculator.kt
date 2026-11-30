package com.hak.hakbanggul.feature.itemchart.domain

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.feature.marketmood.domain.MarketDataSnapshot
import com.hak.hakbanggul.feature.marketmood.domain.ScoringRule
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

// 받아 둔 값과 날짜들로 항목 하나의 값의 흐름을 내는 순수 계산.
// 마지막 날은 시장 분위기가 내준 날짜를 그대로 쓰고 스스로 내지 않는다(들어온 화면의 근거 숫자와 같은 날이 되게).
class ItemTrailCalculator @Inject constructor() {

    // 마지막 날이 없거나, 그날 값이 없거나, (실질금리) 1년 전과의 차이를 낼 수 없으면 null이다.
    fun trail(snapshot: MarketDataSnapshot, kind: ItemKind): ItemTrail? {
        val raw = snapshot.values[kind.seriesId].orEmpty()
        return when (kind) {
            is ItemKind.Etf -> {
                val endDate = snapshot.targetAsOfDates[kind.target.id] ?: return null
                etfTrail(kind, sortedUpTo(raw, endDate), endDate)
            }
            is ItemKind.BondSignal -> {
                val endDate = snapshot.seriesDates[kind.seriesId] ?: return null
                plainTrail(kind, sortedUpTo(raw, endDate), endDate, bondReferences(kind.scoring), yearChange = null)
            }
            is ItemKind.RealYield -> {
                val endDate = snapshot.seriesDates[kind.seriesId] ?: return null
                val values = sortedUpTo(raw, endDate)
                val current = values.lastOrNull()?.takeIf { it.date == endDate } ?: return null
                val asOfDate = snapshot.broadMarketAsOfDate ?: return null
                // 1년 전 값: 전체 시장의 기준 날짜에서 yearAgoDays일(달력) 앞의 날이나 그 전의 날 가운데 값이 있는 가장 가까운 날의 값
                val yearAgoDay = asOfDate.minusDays(kind.yearAgoDays.toLong())
                val yearAgo = values.lastOrNull { !it.date.isAfter(yearAgoDay) } ?: return null
                plainTrail(kind, values, endDate, emptyList(), yearChange = current.value - yearAgo.value)
            }
            is ItemKind.Treasury10y, is ItemKind.PolicyRate -> {
                val endDate = snapshot.seriesDates[kind.seriesId] ?: return null
                plainTrail(kind, sortedUpTo(raw, endDate), endDate, emptyList(), yearChange = null)
            }
            is ItemKind.Inflation -> {
                val month = snapshot.inflationMonth ?: return null
                inflationTrail(kind, raw, month)
            }
        }
    }

    // 날짜 오름차순, 같은 날짜가 여럿이면 앞의 것 하나, 마지막 날 뒤의 값은 버린다.
    private fun sortedUpTo(values: List<DailyValue>, endDate: LocalDate): List<DailyValue> =
        values.sortedBy { it.date }.distinctBy { it.date }.filter { !it.date.isAfter(endDate) }

    private fun plainTrail(
        kind: ItemKind,
        values: List<DailyValue>,
        endDate: LocalDate,
        references: List<Double>,
        yearChange: Double?,
    ): ItemTrail? {
        val last = values.lastOrNull()?.takeIf { it.date == endDate } ?: return null
        return ItemTrail(
            kind = kind,
            endDate = endDate,
            points = values.map { ItemTrailPoint(it.date, it.value) },
            references = references,
            current = ItemCurrentValue(last.date, last.value, null, null, yearChange),
        )
    }

    // 날마다 그날을 포함한 최근 N개 종가의 평균. 받아 둔 첫 날부터 세어 종가가 N개 이상인 날부터 낸다(합을 이어 가며).
    private fun etfTrail(kind: ItemKind.Etf, values: List<DailyValue>, endDate: LocalDate): ItemTrail? {
        val last = values.lastOrNull()?.takeIf { it.date == endDate } ?: return null
        val closes = DoubleArray(values.size) { values[it].value }
        val shortAverages = movingAverages(closes, kind.shortAverageDays)
        val longAverages = movingAverages(closes, kind.longAverageDays)
        val points = values.mapIndexed { i, value -> ItemTrailPoint(value.date, value.value, shortAverages[i], longAverages[i]) }
        val lastPoint = points.last()
        return ItemTrail(
            kind = kind,
            endDate = endDate,
            points = points,
            references = emptyList(),
            current = ItemCurrentValue(last.date, last.value, lastPoint.shortAverage, lastPoint.longAverage, null),
        )
    }

    private fun movingAverages(values: DoubleArray, days: Int): Array<Double?> {
        val result = arrayOfNulls<Double>(values.size)
        if (days < 1) return result
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= days) sum -= values[i - days]
            if (i >= days - 1) result[i] = sum / days
        }
        return result
    }

    // 달마다(같은 달이 여럿이면 날짜순 앞의 것) 그 달 값 ÷ 12달 전 달 값 - 1. 그 달이나 12달 전 달의 값이 없는 달은 넣지 않는다.
    // 마지막 달(inflationMonth) 뒤의 달은 버린다. 하루의 날짜는 그 달 1일이다.
    private fun inflationTrail(kind: ItemKind.Inflation, values: List<DailyValue>, lastMonth: YearMonth): ItemTrail? {
        val byMonth = LinkedHashMap<YearMonth, Double>()
        values.sortedBy { it.date }.forEach { byMonth.putIfAbsent(YearMonth.from(it.date), it.value) }
        val points = byMonth.keys
            .filter { !it.isAfter(lastMonth) }
            .sorted()
            .mapNotNull { month ->
                val yearAgo = byMonth[month.minusMonths(12)] ?: return@mapNotNull null
                ItemTrailPoint(month.atDay(1), byMonth.getValue(month) / yearAgo - 1)
            }
        val endDate = lastMonth.atDay(1)
        val last = points.lastOrNull()?.takeIf { it.date == endDate } ?: return null
        return ItemTrail(
            kind = kind,
            endDate = endDate,
            points = points,
            references = listOf(kind.target),
            current = ItemCurrentValue(last.date, last.value, null, null, null),
        )
    }

    // 채권 신호의 점선: HighIsGood은 [zeroFrom, plusFrom], LowIsGood은 [plusBelow, minusAbove]
    private fun bondReferences(scoring: ScoringRule): List<Double> = when (scoring) {
        is ScoringRule.HighIsGood -> listOf(scoring.zeroFrom, scoring.plusFrom)
        is ScoringRule.LowIsGood -> listOf(scoring.plusBelow, scoring.minusAbove)
        else -> emptyList()
    }
}
