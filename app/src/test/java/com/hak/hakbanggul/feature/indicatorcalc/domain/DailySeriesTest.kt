package com.hak.hakbanggul.feature.indicatorcalc.domain

import com.hak.hakbanggul.core.model.DailyValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.abs

// 시장 분위기 버전업-006 단위 2, P-04: 누적합으로 낸 평균이 차례대로 더한 평균(참조)과 같다.
class DailySeriesTest {

    private fun daily(values: List<Double>): List<DailyValue> =
        values.mapIndexed { i, v -> DailyValue(LocalDate.of(2026, 1, 1).plusDays(i.toLong()), v) }

    @Test
    fun `R-03 P-04 데이터 S의 평균은 참조와의 차이가 참조 값의 1e-15배 이하`() {
        val values = daily(IndicatorCalcTestData.S_CLOSES)
        val series = DailySeries.of(values)
        val reference = ReferenceDailySeries.of(values)
        for (count in 1..6) {
            for (index in count - 1 until values.size) {
                val expected = reference.averageAt(index, count)
                val actual = series.averageAt(index, count)
                assertTrue("$count $index $expected $actual", abs(expected - actual) <= abs(expected) * 1e-15)
            }
        }
    }

    @Test
    fun `R-03 P-04 음수와 0이 섞인 값의 평균은 차이가 1e-15 이하`() {
        val values = daily(listOf(-0.35, 0.12, -0.01, -0.35, 0.12, -0.01, 0.0))
        val series = DailySeries.of(values)
        val reference = ReferenceDailySeries.of(values)
        for (count in 1..3) {
            for (index in count - 1 until values.size) {
                assertTrue("$count $index", abs(reference.averageAt(index, count) - series.averageAt(index, count)) <= 1e-15)
            }
        }
    }

    @Test
    fun `R-03 P-04 절댓값이 백만 이상인 값이 있으면 차례대로 더한 평균과 정확히 같다`() {
        val series = DailySeries.of(daily(listOf(1500000.123, 1500000.456, 999999.999)))
        var sum = 0.0
        for (v in listOf(1500000.123, 1500000.456, 999999.999)) sum += v
        assertEquals(sum / 3, series.averageAt(2, 3), 0.0)
    }

    // R-01 셀 수 없는 평균

    @Test
    fun `R-01 값이 모자라거나 count가 1보다 작으면 NaN이고 그 밖은 평균이다`() {
        val series = DailySeries.of(daily(listOf(1.0, 2.0, 3.0, 4.0)))
        assertTrue(series.averageAt(1, 3).isNaN())
        assertEquals(2.0, series.averageAt(2, 3), 0.0)
        assertTrue(series.averageAt(3, 0).isNaN())
        assertEquals(4.0, series.averageAt(3, 1), 0.0)
    }

    // R-02 모든 위치의 평균

    @Test
    fun `R-02 데이터 S의 모든 위치에서 count 1~6의 평균은 모자란 위치에서 NaN이고 그 밖은 차례대로 더한 값과 같다`() {
        val closes = IndicatorCalcTestData.S_CLOSES
        val series = DailySeries.of(daily(closes))
        for (count in 1..6) {
            for (index in closes.indices) {
                val actual = series.averageAt(index, count)
                if (index < count - 1) {
                    assertTrue("$count $index", actual.isNaN())
                } else {
                    var sum = 0.0
                    for (i in index - count + 1..index) sum += closes[i]
                    val expected = sum / count
                    assertTrue("$count $index $expected $actual", !actual.isNaN() && abs(expected - actual) <= abs(expected) * 1e-15)
                }
            }
        }
    }

    // R-04 날짜 정리와 가장 가까운 날

    private fun day(text: String) = LocalDate.parse(text)

    @Test
    fun `R-04 같은 날은 앞의 값 하나만 두고 floorIndex는 그날이나 그 전의 가장 가까운 날의 위치다`() {
        val series = DailySeries.of(
            listOf(
                DailyValue(day("2026-11-18"), 1.0),
                DailyValue(day("2026-11-20"), 2.0),
                DailyValue(day("2026-11-20"), 9.0),
                DailyValue(day("2026-11-23"), 3.0),
            ),
        )
        assertEquals(listOf(day("2026-11-18"), day("2026-11-20"), day("2026-11-23")), series.dates)
        assertEquals(2.0, series.values[1], 0.0)
        assertEquals(0, series.floorIndex(day("2026-11-19")))
        assertEquals(1, series.floorIndex(day("2026-11-20")))
        assertEquals(1, series.floorIndex(day("2026-11-22")))
        assertEquals(-1, series.floorIndex(day("2026-11-17")))
        assertEquals(2, series.floorIndex(day("2026-11-30")))
    }

    // R-05 1년 전과의 차이

    private fun yearSeries() = DailySeries.of(
        listOf(
            DailyValue(day("2025-11-20"), 1.80),
            DailyValue(day("2025-11-21"), 1.85),
            DailyValue(day("2026-11-20"), 2.00),
        ),
    )

    @Test
    fun `R-05 기준 날짜와 1년 전 날에 값이 있으면 그 둘의 차이`() {
        assertEquals(2.00 - 1.80, yearSeries().yearChangeAt(day("2026-11-20"), 365)!!, 1e-12)
    }

    @Test
    fun `R-05 기준 날짜와 1년 전 날에 값이 없으면 그 전의 가장 가까운 날의 값으로 낸다`() {
        assertEquals(2.00 - 1.85, yearSeries().yearChangeAt(day("2026-11-22"), 365)!!, 1e-12)
    }

    @Test
    fun `R-05 기준 날짜나 그 전의 값이 없으면 null`() {
        assertNull(yearSeries().yearChangeAt(day("2025-11-19"), 365))
    }

    @Test
    fun `R-05 1년 전 날이나 그 전의 값이 없으면 null`() {
        assertNull(yearSeries().yearChangeAt(day("2026-11-20"), 400))
    }
}
