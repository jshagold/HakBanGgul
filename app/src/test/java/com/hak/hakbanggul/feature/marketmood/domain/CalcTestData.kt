package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.feature.indicatorcalc.domain.IndicatorCalcTestData
import java.time.LocalDate
import java.time.YearMonth

// 버전업-006 단위 2의 견줌 데이터(실질금리 L)와 시간을 재는 데이터. 데이터 S, 데이터 L의 장세용 값은 장세의 RegimeTestData에, 데이터 L의 날과 종가는 지표 계산의 IndicatorCalcTestData에 있다.
object CalcTestData {

    val END: LocalDate = LocalDate.of(2026, 11, 23)

    private fun daily(dates: List<LocalDate>, values: List<Double>) = dates.zip(values) { d, v -> DailyValue(d, v) }

    // 실질금리 L: 베이시스 포인트 걸음
    fun realYieldL(count: Int = 3521): List<Double> {
        var s = 7L
        var bp = 150L
        return List(count) { k ->
            s = IndicatorCalcTestData.next(s)
            if (k > 0) bp = minOf(400L, maxOf(-150L, bp + s.mod(11L) - 5))
            bp / 100.0
        }
    }

    fun realYieldDataL(): Map<String, List<DailyValue>> = mapOf(
        MoodTestData.REAL_YIELD to daily(IndicatorCalcTestData.L_DATES, realYieldL()),
        MoodTestData.TREASURY_10Y to IndicatorCalcTestData.L_DATES.map { DailyValue(it, 4.00) },
        MoodTestData.POLICY_RATE to IndicatorCalcTestData.L_DATES.map { DailyValue(it, 3.50) },
        MoodTestData.CONSUMER_PRICE to (0..24).map { DailyValue(YearMonth.of(2024, 11).plusMonths(it.toLong()).atDay(1), 300.0) },
    )

    // 시간을 재는 데이터. fourteenYears가 참이면 14년 크기, 거짓이면 9년 크기다.
    fun timingData(rules: MoodRules, fourteenYears: Boolean): Map<String, List<DailyValue>> {
        val closeCount = if (fourteenYears) 3521 else 2262
        val result = LinkedHashMap<String, List<DailyValue>>()
        rules.targets().forEachIndexed { i, target ->
            val closes = IndicatorCalcTestData.closesL(seed = 20261201L + i).takeLast(closeCount)
            result[target.closeSeries.seriesId] = daily(IndicatorCalcTestData.L_DATES.takeLast(closeCount), closes)
        }
        fun last(n: Int, value: Double) = IndicatorCalcTestData.L_DATES.takeLast(n).map { DailyValue(it, value) }
        result[MoodTestData.YIELD_CURVE] = last(1566, 0.60)
        result[MoodTestData.HIGH_YIELD] = last(780, 3.00)
        val realCount = if (fourteenYears) 2870 else 1566
        result[MoodTestData.REAL_YIELD] = daily(IndicatorCalcTestData.L_DATES.takeLast(realCount), realYieldL().takeLast(realCount))
        result[MoodTestData.TREASURY_10Y] = last(1566, 4.00)
        result[MoodTestData.POLICY_RATE] = last(1566, 3.50)
        result[MoodTestData.CONSUMER_PRICE] = (0..72).map { m ->
            DailyValue(YearMonth.of(2020, 11).plusMonths(m.toLong()).atDay(1), 300.0 * Math.pow(1.0025, m.toDouble()))
        }
        return result
    }
}
