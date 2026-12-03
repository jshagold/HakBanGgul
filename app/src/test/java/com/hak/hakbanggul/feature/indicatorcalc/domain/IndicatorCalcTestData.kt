package com.hak.hakbanggul.feature.indicatorcalc.domain

import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData
import java.time.LocalDate

// 지표 계산의 테스트가 쓰는 값. 장세와 시장 분위기의 테스트 데이터가 이 값을 가리킨다.
object IndicatorCalcTestData {

    // 데이터 S: 2026-11-02(월)부터 이어진 평일 37개의 SPY 종가(시장 분위기 버전업-006 단위 2의 견줌 데이터)
    val S_CLOSES: List<Double> = List(6) { 33.33 } + listOf(
        99.0, 99.0, 102.0, 101.0, 101.0, 98.0, 100.0, 100.0, 100.0, 100.0, 95.0, 100.0, 100.0, 100.0, 90.0,
        10.1, 10.2, 10.3, 10.1, 10.2, 10.3, 10.1, 10.2, 10.3,
        0.07, 0.07, 0.07, 0.07,
        1234.5678, 1234.5678, 1234.5679,
    )

    // 데이터 L의 날: 2026-11-23로 끝나는 평일 3,521개
    val L_DATES: List<LocalDate> = MarketDataTestData.weekdaysEndingAt(LocalDate.of(2026, 11, 23), 3521)

    // 데이터 L과 실질금리 L의 걸음을 내는 수(선형 합동). 시장 분위기의 실질금리 L도 이것을 쓴다.
    fun next(s: Long): Long = (s * 1103515245L + 12345L).mod(1L shl 31)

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
}
