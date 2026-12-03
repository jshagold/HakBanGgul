package com.hak.hakbanggul.feature.itemchart.domain

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.feature.marketdata.domain.FakeMarketDataRepository
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData
import com.hak.hakbanggul.feature.marketdata.domain.observeStoredSnapshot
import com.hak.hakbanggul.feature.marketmood.domain.FakeMoodRulesRepository
import com.hak.hakbanggul.feature.marketmood.domain.IndicatorInput
import com.hak.hakbanggul.feature.marketmood.domain.MarketDataSnapshot
import com.hak.hakbanggul.feature.marketmood.domain.MoodRules
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData
import com.hak.hakbanggul.feature.marketmood.domain.ObserveMarketDataSnapshotUseCase
import com.hak.hakbanggul.feature.marketmood.domain.ScoringRule
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

// 항목 차트 테스트 지시의 "작은 평균 규칙", "ETF 값 E", "물가 값 C"와 받아 둔 값과 날짜들을 만든다.
object ItemTestData {

    fun date(text: String): LocalDate = LocalDate.parse(text)

    val END: LocalDate = date("2026-11-23")

    // 시험용 규칙에서 장세의 메인 기간(3m)의 평균 일수만 3으로 바꾼 것. ETF의 짧은 평균 3일, 긴 평균 5일(매매 판단의 짧은 평균 일수)
    val SMALL_RULES: MoodRules = MoodTestData.RULES.let { rules ->
        rules.copy(
            regime = rules.regime.copy(
                periods = rules.regime.periods.map { if (it.id == rules.regime.mainPeriodId) it.copy(averageDays = 3) else it },
            ),
        )
    }

    fun snapshot(
        values: Map<String, List<DailyValue>>,
        targetAsOfDates: Map<String, LocalDate> = emptyMap(),
        seriesDates: Map<String, LocalDate> = emptyMap(),
        inflationMonth: YearMonth? = null,
        rules: MoodRules = SMALL_RULES,
        broadMarketAsOfDate: LocalDate? = END,
    ) = MarketDataSnapshot(rules, values, targetAsOfDates, broadMarketAsOfDate, seriesDates, inflationMonth)

    fun values(vararg pairs: Pair<String, Double>): List<DailyValue> = pairs.map { (day, value) -> DailyValue(date(day), value) }

    val SPY_E: List<DailyValue> = values(
        "2026-11-13" to 10.0,
        "2026-11-16" to 11.0,
        "2026-11-17" to 12.0,
        "2026-11-18" to 13.0,
        "2026-11-19" to 14.0,
        "2026-11-20" to 15.0,
        "2026-11-23" to 17.0,
    )

    // ETF 값 E
    fun etfE(asOfDate: LocalDate = END): MarketDataSnapshot =
        snapshot(mapOf("SPY" to SPY_E), targetAsOfDates = mapOf("broad_market" to asOfDate))

    // 물가 값 C: 2024-09-01부터 2026-10-01까지 매달 1일 100, 101, …(2026-10이 125), 2025-10-01만 없음. inflationMonth 2026-09
    fun cpiValues(): List<DailyValue> =
        (0..25).map { DailyValue(date("2024-09-01").plusMonths(it.toLong()), 100.0 + it) }
            .filter { it.date != date("2025-10-01") }

    fun cpiC(values: List<DailyValue> = cpiValues(), rules: MoodRules = SMALL_RULES): MarketDataSnapshot =
        snapshot(mapOf(MoodTestData.CONSUMER_PRICE to values), inflationMonth = YearMonth.of(2026, 9), rules = rules)

    // 그 데이터로 실제 ObserveMarketDataSnapshotUseCase가 낸 받아 둔 값과 날짜들
    suspend fun TestScope.realSnapshot(builder: MarketDataTestData.Builder, rules: MoodRules = MoodTestData.RULES): MarketDataSnapshot {
        val repository = FakeMarketDataRepository().apply { setStored(builder, null) }
        return ObserveMarketDataSnapshotUseCase(FakeMoodRulesRepository(rules), repository.observeStoredSnapshot(), UnconfinedTestDispatcher(testScheduler))().first()
    }

    // 장단기 금리차와 하이일드 스프레드의 점수 기준만 바꾼다.
    fun MoodRules.withBondScoring(high: ScoringRule.HighIsGood, low: ScoringRule.LowIsGood): MoodRules = copy(
        regime = regime.copy(
            groups = regime.groups.map { group ->
                group.copy(
                    indicators = group.indicators.map { indicator ->
                        when ((indicator.input as? IndicatorInput.Series)?.series?.seriesId) {
                            MoodTestData.YIELD_CURVE -> indicator.copy(scoring = high)
                            MoodTestData.HIGH_YIELD -> indicator.copy(scoring = low)
                            else -> indicator
                        }
                    },
                )
            },
        ),
    )
}
