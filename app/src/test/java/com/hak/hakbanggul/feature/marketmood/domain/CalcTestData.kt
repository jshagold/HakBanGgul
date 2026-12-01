package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DailyValue
import java.time.LocalDate
import java.time.YearMonth

// 버전업-006 단위 2의 견줌 데이터(데이터 S, 데이터 L, 실질금리 L)와 시간을 재는 데이터.
object CalcTestData {

    val END: LocalDate = LocalDate.of(2026, 11, 23)

    private fun daily(dates: List<LocalDate>, values: List<Double>) = dates.zip(values) { d, v -> DailyValue(d, v) }

    // 데이터 S: 2026-11-02(월)부터 이어진 평일 37개의 SPY 종가
    val S_CLOSES: List<Double> = List(6) { 33.33 } + listOf(
        99.0, 99.0, 102.0, 101.0, 101.0, 98.0, 100.0, 100.0, 100.0, 100.0, 95.0, 100.0, 100.0, 100.0, 90.0,
        10.1, 10.2, 10.3, 10.1, 10.2, 10.3, 10.1, 10.2, 10.3,
        0.07, 0.07, 0.07, 0.07,
        1234.5678, 1234.5678, 1234.5679,
    )

    val S_DATES: List<LocalDate> = MoodTestData.weekdays(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 31)).take(37)

    fun dataS(): Map<String, List<DailyValue>> = mapOf(
        "SPY" to daily(S_DATES, S_CLOSES),
        MoodTestData.YIELD_CURVE to S_DATES.map { DailyValue(it, 0.60) },
        MoodTestData.HIGH_YIELD to S_DATES.map { DailyValue(it, 3.00) },
    )

    // 데이터 L의 날: 2026-11-23로 끝나는 평일 3,521개
    val L_DATES: List<LocalDate> = MoodTestData.weekdaysEndingAt(END, 3521)

    private fun next(s: Long): Long = (s * 1103515245L + 12345L).mod(1L shl 31)

    // 센트 단위 정수 걸음. k가 1500~1529, 2000~2059인 날은 앞 날의 종가 그대로다.
    fun closesL(seed: Long = 20261201L, count: Int = 3521): List<Double> {
        var s = seed
        var cents = 10000L
        return List(count) { k ->
            s = next(s)
            if (k > 0 && k !in 1500..1529 && k !in 2000..2059) cents = maxOf(1000L, cents + s.mod(301L) - 148)
            cents / 100.0
        }
    }

    // 실질금리 L: 베이시스 포인트 걸음
    fun realYieldL(count: Int = 3521): List<Double> {
        var s = 7L
        var bp = 150L
        return List(count) { k ->
            s = next(s)
            if (k > 0) bp = minOf(400L, maxOf(-150L, bp + s.mod(11L) - 5))
            bp / 100.0
        }
    }

    fun dataL(): Map<String, List<DailyValue>> = mapOf(
        "SPY" to daily(L_DATES, closesL()),
        MoodTestData.YIELD_CURVE to L_DATES.map { DailyValue(it, 0.60) },
        MoodTestData.HIGH_YIELD to L_DATES.map { DailyValue(it, 3.00) },
    )

    fun realYieldDataL(): Map<String, List<DailyValue>> = mapOf(
        MoodTestData.REAL_YIELD to daily(L_DATES, realYieldL()),
        MoodTestData.TREASURY_10Y to L_DATES.map { DailyValue(it, 4.00) },
        MoodTestData.POLICY_RATE to L_DATES.map { DailyValue(it, 3.50) },
        MoodTestData.CONSUMER_PRICE to (0..24).map { DailyValue(YearMonth.of(2024, 11).plusMonths(it.toLong()).atDay(1), 300.0) },
    )

    // 시간을 재는 데이터. fourteenYears가 참이면 14년 크기, 거짓이면 9년 크기다.
    fun timingData(rules: MoodRules, fourteenYears: Boolean): Map<String, List<DailyValue>> {
        val closeCount = if (fourteenYears) 3521 else 2262
        val result = LinkedHashMap<String, List<DailyValue>>()
        rules.targets().forEachIndexed { i, target ->
            val closes = closesL(seed = 20261201L + i).takeLast(closeCount)
            result[target.closeSeries.seriesId] = daily(L_DATES.takeLast(closeCount), closes)
        }
        fun last(n: Int, value: Double) = L_DATES.takeLast(n).map { DailyValue(it, value) }
        result[MoodTestData.YIELD_CURVE] = last(1566, 0.60)
        result[MoodTestData.HIGH_YIELD] = last(780, 3.00)
        val realCount = if (fourteenYears) 2870 else 1566
        result[MoodTestData.REAL_YIELD] = daily(L_DATES.takeLast(realCount), realYieldL().takeLast(realCount))
        result[MoodTestData.TREASURY_10Y] = last(1566, 4.00)
        result[MoodTestData.POLICY_RATE] = last(1566, 3.50)
        result[MoodTestData.CONSUMER_PRICE] = (0..72).map { m ->
            DailyValue(YearMonth.of(2020, 11).plusMonths(m.toLong()).atDay(1), 300.0 * Math.pow(1.0025, m.toDouble()))
        }
        return result
    }
}
