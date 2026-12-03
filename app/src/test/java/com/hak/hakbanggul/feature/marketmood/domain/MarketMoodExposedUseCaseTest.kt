package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.feature.marketdata.domain.FakeMarketDataRepository
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData
import com.hak.hakbanggul.feature.marketdata.domain.observeStoredSnapshot
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataA
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.date
import com.hak.hakbanggul.feature.regime.domain.MarketStage
import com.hak.hakbanggul.feature.regime.domain.RegimeCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 다른 기능에 내놓는 ObserveMoodUseCase. 받기를 청하는 것과 받기 상태는 시장 데이터의 테스트(MarketDataExposedUseCaseTest)에 있다.
@OptIn(ExperimentalCoroutinesApi::class)
class MarketMoodExposedUseCaseTest {

    private val repository = FakeMarketDataRepository()
    private val rulesRepository = FakeMoodRulesRepository()

    // R-58 ObserveMoodUseCase. 받기 관리자와 ViewModel 없이 가짜 저장소와 규칙, 계산기만으로 만든다.

    // 계산용 디스패처로 이 테스트의 스케줄러를 쓰는 시험용 디스패처를 넘긴다.
    private fun TestScope.observeMood(): Flow<MoodAssessment?> =
        ObserveMoodUseCase(rulesRepository, repository.observeStoredSnapshot(), MoodCalculator(RegimeCalculator(), ValuationCalculator()), UnconfinedTestDispatcher(testScheduler))()

    private suspend fun TestScope.firstMoodWith(stored: MarketDataTestData.Builder?): MoodAssessment? {
        repository.setStored(stored, null)
        return observeMood().first()
    }

    @Test
    fun `R-58 받아 둔 값이 없으면 null`() = runTest {
        assertNull(firstMoodWith(null))
    }

    @Test
    fun `R-58 데이터 A면 표시 단계 BULL, 기준 날짜 2026-11-23`() = runTest {
        val mood = firstMoodWith(dataA())
        assertNotNull(mood)
        assertEquals(MarketStage.BULL, mood!!.displayedStage)
        assertEquals(date("2026-11-23"), mood.asOfDate)
    }

    @Test
    fun `R-58 하루만 나쁜 날이면 계산 단계는 NEUTRAL이어도 표시 단계는 BULL`() = runTest {
        val mood = firstMoodWith(dataA().badDay("2026-11-23"))!!
        assertEquals(MarketStage.BULL, mood.displayedStage)
        assertEquals(MarketStage.NEUTRAL, mood.computedStage)
        assertEquals(date("2026-11-23"), mood.asOfDate)
    }

    @Test
    fun `R-58 나쁜 날이 사흘이면 표시 단계 NEUTRAL`() = runTest {
        val mood = firstMoodWith(dataA().badDay("2026-11-19", "2026-11-20", "2026-11-23"))!!
        assertEquals(MarketStage.NEUTRAL, mood.displayedStage)
        assertEquals(date("2026-11-23"), mood.asOfDate)
    }

    @Test
    fun `R-58 SPY가 통째로 빠지면 null`() = runTest {
        assertNull(firstMoodWith(dataA().removeSeries("SPY")))
    }

    @Test
    fun `R-58 받아 둔 값이 생기면 판정이 이어서 나온다`() = runTest {
        repository.setStored(null, null)
        val received = mutableListOf<MoodAssessment?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { observeMood().toList(received) }
        assertEquals(listOf<MoodAssessment?>(null), received)

        repository.setStored(dataA(), null)

        assertEquals(2, received.size)
        assertEquals(MarketStage.BULL, received[1]!!.displayedStage)
    }

    // R-23 받아 둔 값이 바뀌면 다시 계산 (시장 데이터의 RefreshMarketDataUseCaseTest에서 옮김)

    @Test
    fun `R-23 받아 둔 값이 바뀌면 판정을 다시 계산해 내보낸다`() = runTest {
        repository.setStored(dataA(), null)
        val received = mutableListOf<MoodAssessment?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { observeMood().toList(received) }

        repository.setStored(MoodTestData.dataB(), null)

        assertEquals(listOf(0.766667, 0.15), received.map { it!!.compositeScore })
    }

    // R-23 계산용 디스패처에서

    @Test
    fun `R-23 계산은 넘긴 디스패처에서 돈다`() = runTest {
        repository.setStored(dataA(), null)
        val computeDispatcher = StandardTestDispatcher(testScheduler)
        val useCase = ObserveMoodUseCase(rulesRepository, repository.observeStoredSnapshot(), MoodCalculator(RegimeCalculator(), ValuationCalculator()), computeDispatcher)
        val received = mutableListOf<MoodAssessment?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase().toList(received) }

        // 넘긴 디스패처는 아직 돌리지 않았다.
        assertTrue(received.isEmpty())

        runCurrent()

        assertEquals(1, received.size)
        assertNotNull(received.single())
    }

    // R-58, R-81 매매 판단

    @Test
    fun `R-58 R-81 데이터 A면 첫 값에 매매 판단이 있다`() = runTest {
        val mood = firstMoodWith(dataA())!!
        assertEquals(50, mood.valuation.pricePosition.score)
        assertEquals(ValuationStage.MIDDLE, mood.valuation.pricePosition.displayedStage)
        assertEquals(50, mood.valuation.rateBurden.score)
        assertEquals(ValuationStage.MIDDLE, mood.valuation.rateBurden.displayedStage)
    }

    @Test
    fun `R-58 R-81 DFF가 없으면 null`() = runTest {
        assertNull(firstMoodWith(dataA().removeSeries(MoodTestData.POLICY_RATE)))
    }

    @Test
    fun `R-58 R-81 데이터 A면 첫 값의 표시 단계 BULL, 기준 날짜 2026-11-23, 두 매매 판단 50 MIDDLE`() = runTest {
        val mood = firstMoodWith(dataA())!!
        assertEquals(MarketStage.BULL, mood.displayedStage)
        assertEquals(MoodTestData.date("2026-11-23"), mood.asOfDate)
        assertEquals(50 to ValuationStage.MIDDLE, mood.valuation.pricePosition.score to mood.valuation.pricePosition.displayedStage)
        assertEquals(50 to ValuationStage.MIDDLE, mood.valuation.rateBurden.score to mood.valuation.rateBurden.displayedStage)
    }

    @Test
    fun `R-58 R-81 섹터 XLK, QQQ, SMH를 모두 빼도 판정이 그대로 있다`() = runTest {
        val all = firstMoodWith(dataA())
        val withoutSectors = firstMoodWith(dataA().removeSeries("XLK").removeSeries("QQQ").removeSeries("SMH"))
        assertNotNull(withoutSectors)
        assertEquals(all, withoutSectors)
    }
}
