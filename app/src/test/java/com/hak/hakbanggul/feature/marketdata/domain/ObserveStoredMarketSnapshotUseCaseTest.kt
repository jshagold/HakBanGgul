package com.hak.hakbanggul.feature.marketdata.domain

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData.dataA
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData.dataB
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData.date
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
import java.time.Instant

// R-10, R-34, R-35 받아 둔 값과 기준 날짜. 받기 관리자나 화면 없이 가짜 저장소와 규칙 저장소만으로 낸다.
// 기대 날짜는 시장 분위기의 ObserveMarketDataSnapshotUseCaseTest의 같은 경우와 같다.
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveStoredMarketSnapshotUseCaseTest {

    private val at = Instant.parse("2026-11-24T00:00:00Z")
    private val repository = FakeMarketDataRepository()
    private val rulesRepository = FakeMarketDataRulesRepository()

    private fun TestScope.useCase() =
        ObserveStoredMarketSnapshotUseCase(rulesRepository, repository, UnconfinedTestDispatcher(testScheduler))

    private suspend fun TestScope.snapshotOf(builder: MarketDataTestData.Builder?): StoredMarketSnapshot {
        repository.setStored(builder, at)
        return useCase()().first()
    }

    // R-10, R-35

    @Test
    fun `R-10 R-35 데이터 B면 받아 둔 값 그대로, 대상마다 그 종가의 마지막 날, 전체 시장은 SPY의 마지막 날, 규칙은 규칙 저장소의 것`() = runTest {
        val snapshot = snapshotOf(dataB())
        val day = date("2026-11-23")
        assertEquals(dataB().build(), snapshot.values)
        assertEquals(MarketDataTestData.RULES, snapshot.rules)
        assertEquals(
            mapOf("broad_market" to day, "nasdaq_100" to day, "semiconductors" to day, "technology" to day),
            snapshot.targetAsOfDates,
        )
        assertEquals(listOf("broad_market", "nasdaq_100", "semiconductors", "technology"), snapshot.targetAsOfDates.keys.toList())
        assertEquals(day, snapshot.broadMarketAsOfDate)
    }

    @Test
    fun `R-10 SMH가 11월 20일까지면 반도체의 기준 날짜는 그날이다`() = runTest {
        val snapshot = snapshotOf(dataA().truncateAfter("SMH", date("2026-11-20")))
        assertEquals(date("2026-11-20"), snapshot.targetAsOfDates["semiconductors"])
    }

    @Test
    fun `R-10 SPY가 없으면 전체 시장의 기준 날짜는 null이고 SPY의 대상은 없고 나머지 대상은 있다`() = runTest {
        val snapshot = snapshotOf(dataA().removeSeries("SPY"))
        assertNull(snapshot.broadMarketAsOfDate)
        assertEquals(setOf("nasdaq_100", "semiconductors", "technology"), snapshot.targetAsOfDates.keys)
    }

    @Test
    fun `R-35 받아 둔 값이 없으면 값과 대상의 기준 날짜가 비고 전체 시장의 기준 날짜는 null`() = runTest {
        val snapshot = snapshotOf(null)
        assertTrue(snapshot.values.isEmpty())
        assertTrue(snapshot.targetAsOfDates.isEmpty())
        assertNull(snapshot.broadMarketAsOfDate)
    }

    @Test
    fun `R-35 받기 관리자나 화면 없이 가짜 저장소만으로 받아 둔 값을 낸다`() = runTest {
        repository.setStored(dataA(), at)
        val snapshot = ObserveStoredMarketSnapshotUseCase(rulesRepository, repository, UnconfinedTestDispatcher(testScheduler))().first()
        assertEquals(dataA().build(), snapshot.values)
        assertEquals(0, repository.fetchCalls.size)
    }

    // R-34

    @Test
    fun `R-34 다른 값을 저장하면 새로 한 번 내고 같은 값을 다시 저장하면 내지 않는다`() = runTest {
        repository.setStored(dataA(), at)
        val received = mutableListOf<StoredMarketSnapshot>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase()().toList(received) }
        runCurrent()
        assertEquals(1, received.size)

        val spy = repository.stored.value.values.getValue("SPY")
        repository.save(mapOf("SPY" to spy.dropLast(1) + DailyValue(date("2026-11-23"), 99.0)), at, emptyMap())
        runCurrent()
        assertEquals(2, received.size)
        assertEquals(99.0, received.last().values.getValue("SPY").last().value, 0.0)

        repository.save(mapOf("SPY" to repository.stored.value.values.getValue("SPY")), at.plusSeconds(60), emptyMap())
        runCurrent()
        assertEquals(2, received.size)
    }
}
