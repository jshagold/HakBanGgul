package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DailyValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.abs

// 버전업-006 단위 2 P-77: 누적합으로 낸 평균이 차례대로 더한 평균(참조)과 같다.
class DailySeriesTest {

    private fun daily(values: List<Double>): List<DailyValue> =
        values.mapIndexed { i, v -> DailyValue(LocalDate.of(2026, 1, 1).plusDays(i.toLong()), v) }

    @Test
    fun `P-77 데이터 S의 평균은 참조와의 차이가 참조 값의 1e-15배 이하`() {
        val values = daily(CalcTestData.S_CLOSES)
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
    fun `P-77 음수와 0이 섞인 값의 평균은 차이가 1e-15 이하`() {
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
    fun `P-77 절댓값이 백만 이상인 값이 있으면 차례대로 더한 평균과 정확히 같다`() {
        val series = DailySeries.of(daily(listOf(1500000.123, 1500000.456, 999999.999)))
        var sum = 0.0
        for (v in listOf(1500000.123, 1500000.456, 999999.999)) sum += v
        assertEquals(sum / 3, series.averageAt(2, 3), 0.0)
    }
}
