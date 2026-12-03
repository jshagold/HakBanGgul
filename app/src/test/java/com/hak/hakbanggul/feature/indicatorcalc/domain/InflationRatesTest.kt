package com.hak.hakbanggul.feature.indicatorcalc.domain

import com.hak.hakbanggul.core.model.DailyValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class InflationRatesTest {

    private fun day(text: String) = LocalDate.parse(text)

    // from부터 to까지 달마다 1일의 값. 값은 start부터 달마다 1.0씩 오른다. skip의 달은 넣지 않는다.
    private fun monthlyValues(from: String, to: String, start: Double, vararg skip: String): List<DailyValue> {
        val skipped = skip.map { YearMonth.parse(it) }.toSet()
        return generateSequence(day(from)) { it.plusMonths(1) }
            .takeWhile { !it.isAfter(day(to)) }
            .mapIndexed { i, d -> DailyValue(d, start + i) }
            .filter { YearMonth.from(it.date) !in skipped }
            .toList()
    }

    private fun List<DailyValue>.valueOn(text: String) = first { it.date == day(text) }.value

    // R-06 달마다의 1년 상승률

    @Test
    fun `R-06 12달 전 달의 값이 있는 달만 달 오름차순으로 내고 같은 달은 날짜순 앞의 값을 쓴다`() {
        val values = monthlyValues("2024-01-01", "2025-03-01", 100.0, "2024-02") + DailyValue(day("2025-01-15"), 999.0)

        // 날짜순이 아니게 넘겨도 같은 답이다.
        val result = InflationRates.monthly(values.reversed())

        assertEquals(listOf(YearMonth.of(2025, 1), YearMonth.of(2025, 3)), result.map { it.month })
        assertEquals(values.valueOn("2025-01-01") / values.valueOn("2024-01-01") - 1, result[0].rate, 1e-12)
        assertEquals(values.valueOn("2025-03-01") / values.valueOn("2024-03-01") - 1, result[1].rate, 1e-12)
    }

    @Test
    fun `R-06 값이 null이거나 비면 빈 목록`() {
        assertEquals(emptyList<InflationRate>(), InflationRates.monthly(null))
        assertEquals(emptyList<InflationRate>(), InflationRates.monthly(emptyList()))
    }

    // R-07 기준 날짜까지의 가장 최근 달

    // 2024-09-01 ~ 2026-10-01의 달마다 값, 2025-10만 없음
    private fun cpi() = monthlyValues("2024-09-01", "2026-10-01", 100.0, "2025-10")

    @Test
    fun `R-07 12달 전 달의 값이 없는 달은 건너뛰고 그 앞의 가장 최근 달을 쓴다`() {
        val values = cpi()
        val result = InflationRates.latest(values, day("2026-11-20"))!!
        assertEquals(YearMonth.of(2026, 9), result.month)
        assertEquals(values.valueOn("2026-09-01") / values.valueOn("2025-09-01") - 1, result.rate, 1e-12)
    }

    @Test
    fun `R-07 기준 날짜가 든 달 뒤의 달은 보지 않는다`() {
        val values = cpi() + DailyValue(day("2026-12-01"), 200.0)
        assertEquals(1, values.count { it.date == day("2025-12-01") })
        assertEquals(InflationRates.latest(cpi(), day("2026-11-20")), InflationRates.latest(values, day("2026-11-20")))
    }

    @Test
    fun `R-07 12달 전 달의 값이 있는 달이 없거나 값이 null이면 null`() {
        assertNull(InflationRates.latest(monthlyValues("2026-01-01", "2026-10-01", 100.0), day("2026-11-20")))
        assertNull(InflationRates.latest(null, day("2026-11-20")))
    }

    @Test
    fun `R-07 latest의 답은 monthly 가운데 기준 날짜가 든 달 이하인 마지막과 같다`() {
        val values = cpi() + DailyValue(day("2026-12-01"), 200.0)
        val expected = InflationRates.monthly(values).last { !it.month.isAfter(YearMonth.of(2026, 11)) }
        assertEquals(expected, InflationRates.latest(values, day("2026-11-20")))
    }
}
