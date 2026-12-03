package com.hak.hakbanggul.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.random.Random

// 시장 분위기 버전업-006 단위 2: DecimalRounding의 답이 BigDecimal(소수 여섯 자리, HALF_UP)로 한 답과 같다.
class DecimalRoundingTest {

    private fun bigRound(value: Double): Double = BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP).toDouble()

    private fun bigAtLeast(value: Double, threshold: Double): Boolean = bigRound(value) >= threshold

    private fun bigScore(value: Double): Int =
        BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP).setScale(0, RoundingMode.HALF_UP).toInt()

    private fun assertAtLeast(value: Double, threshold: Double, expected: Boolean) {
        assertEquals("$value >= $threshold (BigDecimal)", expected, bigAtLeast(value, threshold))
        assertEquals("$value >= $threshold", expected, DecimalRounding.roundedAtLeast(value, threshold))
    }

    @Test
    fun `장세 R-06 R-11, 장세 Plan P-03 roundedAtLeast`() {
        assertAtLeast(0.02, 0.02, true)
        assertAtLeast(0.0199995, 0.02, true)
        assertAtLeast(0.0199994999, 0.02, false)
        assertAtLeast(0.0199985, 0.02, false)
        assertAtLeast(0.021, 0.02, true)
        assertAtLeast(0.019, 0.02, false)

        assertAtLeast(-0.0500005, -0.05, false)
        assertAtLeast(-0.0500004999, -0.05, true)
        assertAtLeast(-0.05, -0.05, true)
        assertAtLeast(-0.0499995, -0.05, true)

        assertAtLeast(-4e-7, 0.0, true)
        assertAtLeast(-6e-7, 0.0, false)
        assertAtLeast(5e-7, 0.0, true)
        assertAtLeast(-5e-7, 0.0, false)
        assertAtLeast(0.0, 0.0, true)
        assertAtLeast(1e-16, 0.0, true)
        assertAtLeast(-1e-16, 0.0, true)
    }

    @Test
    fun `시장 분위기 R-74 R-75 R-142, 장세 Plan P-03 roundScore`() {
        val cases = listOf(
            12.5 to 13, 12.4999995 to 13, 12.4999994 to 12, 12.5000004 to 13, 12.49 to 12, 12.51 to 13,
            0.4999996 to 1, 0.4999994 to 0, 99.5 to 100, 0.0 to 0, 100.0 to 100, 29.9999995 to 30, 30.4999999 to 31, 69.5 to 70,
        )
        cases.forEach { (value, expected) ->
            assertEquals("$value (BigDecimal)", expected, bigScore(value))
            assertEquals("$value", expected, DecimalRounding.roundScore(value))
        }
    }

    @Test
    fun `장세 R-11, 시장 분위기 R-142, 장세 Plan P-03 무작위 값`() {
        val random = Random(20261201)
        val thresholds = listOf(0.02, -0.02, -0.05, -0.1, 0.0, 0.05, 0.1)
        repeat(100_000) { i ->
            val threshold = thresholds[i % thresholds.size]
            val value = random.nextDouble(-0.2, 0.2)
            assertEquals("$value $threshold", bigAtLeast(value, threshold), DecimalRounding.roundedAtLeast(value, threshold))
        }
        repeat(100_000) { i ->
            val threshold = thresholds[i % thresholds.size]
            val value = threshold + random.nextDouble(-2e-6, 2e-6)
            assertEquals("$value $threshold", bigAtLeast(value, threshold), DecimalRounding.roundedAtLeast(value, threshold))
        }
        repeat(100_000) {
            val value = random.nextDouble(0.0, 100.0)
            assertEquals("$value", bigScore(value), DecimalRounding.roundScore(value))
        }
        repeat(100_000) {
            val value = random.nextInt(0, 100) + 0.5 + random.nextDouble(-2e-6, 2e-6)
            assertEquals("$value", bigScore(value), DecimalRounding.roundScore(value))
        }
    }

    @Test
    fun `round는 BigDecimal로 한 답과 같다`() {
        assertEquals(0.123457, DecimalRounding.round(0.1234565), 0.0)
        assertEquals(-0.123457, DecimalRounding.round(-0.1234565), 0.0)
        assertEquals(0.766667, DecimalRounding.round(0.7666666666), 0.0)
        listOf(0.1234565, -0.1234565, 0.7666666666).forEach { assertEquals(bigRound(it), DecimalRounding.round(it), 0.0) }
    }
}
