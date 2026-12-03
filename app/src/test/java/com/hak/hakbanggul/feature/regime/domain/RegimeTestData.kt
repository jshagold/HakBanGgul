package com.hak.hakbanggul.feature.regime.domain

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.feature.indicatorcalc.domain.IndicatorCalcTestData
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData
import java.time.LocalDate

// 장세의 견줌 데이터(시장 분위기 버전업-006 단위 2의 데이터 S, 데이터 L).
object RegimeTestData {

    private fun daily(dates: List<LocalDate>, values: List<Double>) = dates.zip(values) { d, v -> DailyValue(d, v) }

    // 데이터 S: 2026-11-02(월)부터 이어진 평일 37개의 SPY 종가(종가는 지표 계산의 IndicatorCalcTestData에 있다)
    val S_DATES: List<LocalDate> = MarketDataTestData.weekdays(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 31)).take(37)

    fun dataS(): Map<String, List<DailyValue>> = mapOf(
        "SPY" to daily(S_DATES, IndicatorCalcTestData.S_CLOSES),
        MarketDataTestData.YIELD_CURVE to S_DATES.map { DailyValue(it, 0.60) },
        MarketDataTestData.HIGH_YIELD to S_DATES.map { DailyValue(it, 3.00) },
    )

    fun dataL(): Map<String, List<DailyValue>> = mapOf(
        "SPY" to daily(IndicatorCalcTestData.L_DATES, IndicatorCalcTestData.closesL()),
        MarketDataTestData.YIELD_CURVE to IndicatorCalcTestData.L_DATES.map { DailyValue(it, 0.60) },
        MarketDataTestData.HIGH_YIELD to IndicatorCalcTestData.L_DATES.map { DailyValue(it, 3.00) },
    )
}
