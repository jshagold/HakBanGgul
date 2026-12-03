package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.feature.indicatorcalc.domain.DailySeries
import com.hak.hakbanggul.feature.indicatorcalc.domain.InflationRates
import com.hak.hakbanggul.feature.marketdata.domain.FakeMarketDataRepository
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData
import com.hak.hakbanggul.feature.marketdata.domain.observeStoredSnapshot
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataA
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataB
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.date
import com.hak.hakbanggul.feature.regime.domain.RegimeCalculator
import java.time.Instant
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// R-139, R-140 받아 둔 값과 날짜들. 가짜 저장소만으로, 화면과 받기 관리자 없이 낸다.
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveMarketDataSnapshotUseCaseTest {

    private val at = Instant.parse("2026-11-24T00:00:00Z")
    private val repository = FakeMarketDataRepository()
    private val rulesRepository = FakeMoodRulesRepository()

    private fun TestScope.useCase() = ObserveMarketDataSnapshotUseCase(rulesRepository, repository.observeStoredSnapshot(), UnconfinedTestDispatcher(testScheduler))

    private suspend fun TestScope.snapshotOf(builder: MarketDataTestData.Builder?): MarketDataSnapshot {
        repository.setStored(builder, at)
        return useCase()().first()
    }

    @Test
    fun `R-139 데이터 B의 날짜들`() = runTest {
        val snapshot = snapshotOf(dataB())
        val day = date("2026-11-23")
        assertEquals(dataB().build(), snapshot.values)
        assertEquals(MoodTestData.RULES, snapshot.rules)
        assertEquals(
            mapOf("broad_market" to day, "nasdaq_100" to day, "semiconductors" to day, "technology" to day),
            snapshot.targetAsOfDates,
        )
        assertEquals(day, snapshot.broadMarketAsOfDate)
        assertEquals(
            mapOf(
                "T10Y2Y" to day,
                "BAMLH0A0HYM2" to date("2026-11-20"),
                "DFII10" to day,
                "DGS10" to day,
                "DFF" to day,
            ),
            snapshot.seriesDates,
        )
        assertEquals(YearMonth.of(2026, 10), snapshot.inflationMonth)
    }

    @Test
    fun `R-139 SMH와 DFII10이 11월 20일까지면 그 날짜이고 금리 부담의 실질금리의 날과 같다`() = runTest {
        val builder = dataA().truncateAfter("SMH", date("2026-11-20")).remove("DFII10", "2026-11-23")
        val snapshot = snapshotOf(builder)
        assertEquals(date("2026-11-20"), snapshot.targetAsOfDates["semiconductors"])
        assertEquals(date("2026-11-20"), snapshot.seriesDates["DFII10"])

        val overview = MarketOverviewCalculator(
            MoodCalculator(RegimeCalculator(), ValuationCalculator()),
            RegimeCalculator(),
            ValuationCalculator(),
        ).assess(MoodTestData.RULES, builder.build())!!
        assertEquals(date("2026-11-20"), overview.rateBurdens.single { it.isMain }.value?.realYieldDate)
    }

    @Test
    fun `R-139 SPY가 없으면 전체 시장의 날짜들은 비고 나머지 대상은 있다`() = runTest {
        val snapshot = snapshotOf(dataA().removeSeries("SPY"))
        assertNull(snapshot.broadMarketAsOfDate)
        assertTrue(snapshot.seriesDates.isEmpty())
        assertNull(snapshot.inflationMonth)
        assertEquals(setOf("nasdaq_100", "semiconductors", "technology"), snapshot.targetAsOfDates.keys)
    }

    @Test
    fun `R-139 받아 둔 값이 없으면 모두 비어 있다`() = runTest {
        val snapshot = snapshotOf(null)
        assertTrue(snapshot.values.isEmpty())
        assertTrue(snapshot.targetAsOfDates.isEmpty())
        assertNull(snapshot.broadMarketAsOfDate)
        assertTrue(snapshot.seriesDates.isEmpty())
        assertNull(snapshot.inflationMonth)
    }

    @Test
    fun `R-140 다른 값을 저장하면 새로 내고 같은 값을 다시 저장하면 내지 않는다`() = runTest {
        repository.setStored(dataA(), at)
        val received = mutableListOf<MarketDataSnapshot>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase()().toList(received) }
        runCurrent()
        assertEquals(1, received.size)

        val spy = repository.stored.value.values.getValue("SPY")
        repository.save(mapOf("SPY" to spy.dropLast(1) + DailyValue(date("2026-11-23"), 99.0)), at, emptyMap())
        runCurrent()
        assertEquals(2, received.size)

        repository.save(mapOf("SPY" to repository.stored.value.values.getValue("SPY")), at.plusSeconds(60), emptyMap())
        runCurrent()
        assertEquals(2, received.size)
    }

    // R-09 물가의 달과 FRED 시리즈마다의 날은 지표 계산으로 낸 것과 같다

    @Test
    fun `R-09 데이터 B의 물가의 달과 FRED 시리즈마다의 날은 InflationRates와 DailySeries로 낸 것과 같다`() = runTest {
        val snapshot = snapshotOf(dataB())
        val asOf = requireNotNull(snapshot.broadMarketAsOfDate)
        val values = dataB().build()
        assertEquals(InflationRates.latest(values.getValue("CPIAUCSL"), asOf)?.month, snapshot.inflationMonth)
        assertTrue(snapshot.seriesDates.isNotEmpty())
        snapshot.seriesDates.forEach { (id, day) ->
            val series = DailySeries.of(values.getValue(id))
            assertEquals(id, series.dates[series.floorIndex(asOf)], day)
        }
    }
}
