package com.hak.hakbanggul.feature.marketmood.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.floor

// 계산기들(장세, 매매 판단)이 쓰는 반올림. 답은 늘 BigDecimal.valueOf(value)를 소수 여섯 자리로 반올림(HALF_UP)한 것과 같다.
// 소수 여섯 자리 반올림은 값을 0.5e-6보다 더 옮기지 못하므로, 견주는 기준(또는 0.5)에서 MARGIN(1e-6)보다 멀리 떨어진 값은
// 반올림하지 않고 견줘도 답이 같다. 그래서 그 바깥에서는 BigDecimal을 만들지 않고, 가까울 때만 BigDecimal로 반올림한다.
object DecimalRounding {

    private const val DECIMALS = 6
    private const val MARGIN = 1e-6

    // 소수 여섯 자리로 반올림(HALF_UP)한 값
    fun round(value: Double): Double =
        BigDecimal.valueOf(value).setScale(DECIMALS, RoundingMode.HALF_UP).toDouble()

    // round(value) >= threshold와 같은 답
    fun roundedAtLeast(value: Double, threshold: Double): Boolean = when {
        value >= threshold + MARGIN -> true
        value < threshold - MARGIN -> false
        else -> round(value) >= threshold
    }

    // 소수 여섯 자리로 반올림한 뒤 정수로 반올림(HALF_UP)한 값. 점수(0~100)에 쓰며 음수는 다루지 않는다.
    fun roundScore(value: Double): Int {
        val whole = floor(value)
        val fraction = value - whole
        if (abs(fraction - 0.5) > MARGIN) return (whole + if (fraction > 0.5) 1.0 else 0.0).toInt()
        return BigDecimal.valueOf(value)
            .setScale(DECIMALS, RoundingMode.HALF_UP)
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()
    }
}
