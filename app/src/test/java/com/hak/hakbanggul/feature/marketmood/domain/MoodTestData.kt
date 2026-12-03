package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.PeriodLength
import com.hak.hakbanggul.core.model.PeriodUnit
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData
import java.time.LocalDate

// 시험용 판정 규칙과 판정 테스트용 값을 만든다. 데이터 A, B와 날짜는 시장 데이터의 테스트 데이터(MarketDataTestData)의 것을 그대로 쓴다.
object MoodTestData {
    val STOCKS = MarketDataTestData.STOCKS
    const val YIELD_CURVE = MarketDataTestData.YIELD_CURVE
    const val HIGH_YIELD = MarketDataTestData.HIGH_YIELD
    const val REAL_YIELD = MarketDataTestData.REAL_YIELD
    const val TREASURY_10Y = MarketDataTestData.TREASURY_10Y
    const val POLICY_RATE = MarketDataTestData.POLICY_RATE
    const val CONSUMER_PRICE = MarketDataTestData.CONSUMER_PRICE

    // 매매 판단의 시리즈 넷
    val VALUATION_SERIES = MarketDataTestData.VALUATION_SERIES

    // 시험용 규칙: 기본 규칙에서 대상을 시장 데이터의 시험용 규칙의 대상(전체 시장 SPY와 섹터 QQQ, SMH, XLK)으로 줄이고,
    // 매매 판단의 짧은 평균 5, 긴 평균 10, 평균 일수 3, 3개월 5, 기간 1y 10, 2y 20, 3y 30, 5y 50(메인 2y)으로 줄인 것.
    // 이름(PeriodLength)과 장세의 기간, 나머지는 기본 규칙 그대로다. 데이터 A(약 2년)로 모든 콘텐츠를 낼 수 있다.
    val RULES: MoodRules = DefaultMoodRules.rules.let { rules ->
        rules.copy(
            broadMarket = MarketDataTestData.RULES.broadMarket,
            sectors = MarketDataTestData.RULES.sectors,
            valuation = rules.valuation.copy(
                shortAverageDays = 5,
                longAverageDays = 10,
                smoothingDays = 3,
                threeMonthDays = 5,
                periods = listOf(
                    ValuationPeriod("1y", PeriodLength(1, PeriodUnit.YEARS), 10),
                    ValuationPeriod("2y", PeriodLength(2, PeriodUnit.YEARS), 20),
                    ValuationPeriod("3y", PeriodLength(3, PeriodUnit.YEARS), 30),
                    ValuationPeriod("5y", PeriodLength(5, PeriodUnit.YEARS), 50),
                ),
                mainPeriodId = "2y",
            ),
        )
    }

    // 매매 판단의 기간 하나(id)의 위치 기간만 바꾼다.
    fun ValuationRules.withWindow(id: String, window: Int): ValuationRules =
        copy(periods = periods.map { if (it.id == id) it.copy(positionWindow = window) else it })

    // 매매 판단의 기간을 위치 기간 window인 메인 하나로 둔다.
    fun ValuationRules.withSingleWindow(window: Int): ValuationRules =
        copy(periods = listOf(ValuationPeriod("main", PeriodLength(2, PeriodUnit.YEARS), window)), mainPeriodId = "main")

    // 시험용 규칙에서 매매 판단의 메인 기간의 위치 기간만 바꾼다.
    fun MoodRules.withMainWindow(window: Int): MoodRules =
        copy(valuation = valuation.withWindow(valuation.mainPeriodId, window))

    // 장세의 묶음 비중만 바꾼다(주식, 채권 신호 순서).
    fun MoodRules.withRegimeWeights(stocks: Double, bonds: Double): MoodRules = copy(
        regime = regime.copy(
            groups = regime.groups.map { if (it.id == "stocks") it.copy(weight = stocks) else it.copy(weight = bonds) },
        ),
    )

    val START: LocalDate = MarketDataTestData.START
    val END: LocalDate = MarketDataTestData.END

    fun date(text: String): LocalDate = MarketDataTestData.date(text)

    // end로 끝나는 평일 count개, 날짜 오름차순
    fun weekdaysEndingAt(end: LocalDate, count: Int): List<LocalDate> = MarketDataTestData.weekdaysEndingAt(end, count)

    fun weekdays(from: LocalDate, to: LocalDate): List<LocalDate> = MarketDataTestData.weekdays(from, to)

    // 위치 기간 101, 평균 일수 1에서 날마다 바라는 점수가 나오는 값들.
    // 앞 100개는 서로 다른 값이고, 그 뒤 날마다 앞 100개 가운데 그날의 값보다 작은 값의 수가 점수다(같은 값 없음).
    fun valuesForScores(scores: List<Int>): List<Double> {
        val values = MutableList(100) { it.toDouble() }
        for (k in scores) {
            val others = values.takeLast(100).sorted()
            values += when (k) {
                0 -> others.first() - 1
                100 -> others.last() + 1
                else -> (others[k - 1] + others[k]) / 2
            }
        }
        return values
    }

    // 짧은 평균과 긴 평균이 2일 때 날마다의 괴리가 바라는 점수열을 만드는 종가들(위치 기간 101, 평균 일수 1).
    // 괴리 d = (c - 전날) ÷ (c + 전날)이라 c = 전날 × (1 + d) ÷ (1 - d)다.
    fun closesForScores(scores: List<Int>): List<Double> {
        val deviations = valuesForScores(scores).map { it / 1000 - 0.05 }
        val closes = mutableListOf(100.0)
        deviations.forEach { d -> closes += closes.last() * (1 + d) / (1 - d) }
        return closes
    }

    // 데이터 A, B는 MarketDataTestData의 것이다.
    fun dataA(): MarketDataTestData.Builder = MarketDataTestData.dataA()

    fun dataB(): MarketDataTestData.Builder = MarketDataTestData.dataB()
}
