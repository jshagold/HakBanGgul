package com.hak.hakbanggul.feature.itemchart.domain

import com.hak.hakbanggul.feature.marketdata.domain.FakeMarketDataRepository
import com.hak.hakbanggul.feature.marketdata.domain.observeStoredSnapshot
import com.hak.hakbanggul.feature.marketmood.domain.FakeMoodRulesRepository
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataA
import com.hak.hakbanggul.feature.marketmood.domain.ObserveMarketDataSnapshotUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// R-19, R-20, R-33, R-38, P-14 ObserveItemTrailUseCase. 시장 분위기의 가짜 저장소(작은 평균 규칙)와 실제 ObserveMarketDataSnapshotUseCase
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveItemTrailUseCaseTest {

    private val repository = FakeMarketDataRepository().apply { setStored(dataA(), null) }
    private val rulesRepository = FakeMoodRulesRepository(ItemTestData.SMALL_RULES)

    private fun TestScope.useCase(): ObserveItemTrailUseCase {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        return ObserveItemTrailUseCase(ObserveMarketDataSnapshotUseCase(rulesRepository, repository.observeStoredSnapshot(), dispatcher), ItemTrailCalculator(), dispatcher)
    }

    private fun TestScope.collect(seriesId: String): List<ItemTrailLookup> {
        val emitted = mutableListOf<ItemTrailLookup>()
        backgroundScope.launch { useCase()(seriesId).collect { emitted += it } }
        runCurrent()
        return emitted
    }

    @Test
    fun `R-19 SPY는 Ready이고 규칙을 함께 낸다`() = runTest {
        val emitted = collect("SPY")
        val ready = emitted.single() as ItemTrailLookup.Ready
        assertEquals(100.0, ready.trail.current.value, 0.0)
        assertEquals(ItemTestData.SMALL_RULES, ready.rules)
    }

    @Test
    fun `R-33 규칙에 없는 시리즈는 Unknown`() = runTest {
        assertEquals(listOf(ItemTrailLookup.Unknown), collect("XXX"))
    }

    @Test
    fun `R-30 지금 값을 낼 수 없으면 NoValue`() = runTest {
        repository.setStored(dataA().removeSeries("SPY"), null)
        val noValue = collect("SPY").single() as ItemTrailLookup.NoValue
        assertTrue(noValue.kind is ItemKind.Etf)
        assertEquals(ItemTestData.SMALL_RULES, noValue.rules)
    }

    @Test
    fun `R-19 값이 바뀌면 새 값을 낸다`() = runTest {
        val emitted = collect("SPY")
        repository.setStored(dataA().set("SPY", "2026-11-23", 99.0), null)
        runCurrent()
        assertEquals(2, emitted.size)
        assertEquals(99.0, (emitted.last() as ItemTrailLookup.Ready).trail.current.value, 0.0)
    }

    @Test
    fun `R-38 그 항목의 값의 흐름이 같으면 내지 않는다`() = runTest {
        val emitted = collect("SPY")
        repository.setStored(dataA().set("DGS10", "2026-11-23", 5.0), null)
        runCurrent()
        assertEquals(1, emitted.size)
    }

    @Test
    fun `R-20 받기를 청하지 않는다`() = runTest {
        collect("SPY")
        collect("DFII10")
        assertTrue(repository.fetchCalls.isEmpty())
    }
}
