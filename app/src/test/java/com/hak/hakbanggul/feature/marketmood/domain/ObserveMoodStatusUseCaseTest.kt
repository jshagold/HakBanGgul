package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DataFetchError
import com.hak.hakbanggul.core.model.DataSource.TWELVE_DATA
import com.hak.hakbanggul.core.network.ApiKeyAvailability.AVAILABLE
import com.hak.hakbanggul.core.network.ApiKeyAvailability.INVALID
import com.hak.hakbanggul.core.network.FakeApiKeyProvider
import com.hak.hakbanggul.feature.marketdata.domain.DEFAULT_PACING
import com.hak.hakbanggul.feature.marketdata.domain.FakeClock
import com.hak.hakbanggul.feature.marketdata.domain.FakeMarketDataRepository
import com.hak.hakbanggul.feature.marketdata.domain.FakeMarketDataRulesRepository
import com.hak.hakbanggul.feature.marketdata.domain.FetchFreshness
import com.hak.hakbanggul.feature.marketdata.domain.FetchResult
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataRefresher
import com.hak.hakbanggul.feature.marketdata.domain.ObserveRefreshStateUseCase
import com.hak.hakbanggul.feature.marketdata.domain.ObserveSourceKeysUseCase
import com.hak.hakbanggul.feature.marketdata.domain.RefreshMarketDataUseCase
import com.hak.hakbanggul.feature.marketdata.domain.observeStoredSnapshot
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataA
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataB
import com.hak.hakbanggul.feature.regime.domain.RegimeCalculator
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

// R-140 첫 화면의 본문을 내주는 UseCase. 한 벌의 계산은 테스트가 돌릴 때까지 붙잡아 둔다(StandardTestDispatcher).
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveMoodStatusUseCaseTest {

    private val now = Instant.parse("2026-11-24T01:00:00Z")
    private val repository = FakeMarketDataRepository().apply { setStored(dataA(), now.minusSeconds(3600)) }
    private val rulesRepository = FakeMoodRulesRepository()
    private val marketDataRules = FakeMarketDataRulesRepository()
    private val clock = FakeClock(now)
    private val keys = FakeApiKeyProvider()
    private lateinit var refresher: MarketDataRefresher

    private fun TestScope.useCase(): ObserveMoodStatusUseCase {
        val moodCalculator = MoodCalculator(RegimeCalculator(), ValuationCalculator())
        val observeKeys = ObserveSourceKeysUseCase(marketDataRules, keys)
        val refresh = RefreshMarketDataUseCase(repository, marketDataRules, FetchFreshness(), DEFAULT_PACING, clock)
        val appScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        refresher = MarketDataRefresher(refresh, observeKeys, repository, marketDataRules, FetchFreshness(), clock, appScope)
        val overview = ObserveMarketOverviewUseCase(
            rulesRepository,
            repository.observeStoredSnapshot(marketDataRules),
            MarketOverviewCalculator(moodCalculator, RegimeCalculator(), ValuationCalculator()),
            StandardTestDispatcher(testScheduler),
            CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)),
        )
        return ObserveMoodStatusUseCase(overview, observeKeys, ObserveRefreshStateUseCase(refresher))
    }

    private fun TestScope.collect(useCase: ObserveMoodStatusUseCase): List<MoodStatus> {
        val received = mutableListOf<MoodStatus>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase().toList(received) }
        return received
    }

    @Test
    fun `R-140 돌리기 전에는 계산 중 하나이고 돌리면 판정이 이어 나온다`() = runTest {
        val received = collect(useCase())
        assertEquals(listOf(MoodStatus.CALCULATING), received)

        runCurrent()
        assertEquals(listOf(MoodStatus.CALCULATING, MoodStatus.ASSESSMENT), received)
    }

    @Test
    fun `R-140 판정을 받은 뒤 받아 둔 값이 바뀌어도 같은 값이면 내지 않는다`() = runTest {
        val received = collect(useCase())
        runCurrent()

        repository.setStored(dataB(), now.minusSeconds(3600))
        runCurrent()

        assertEquals(listOf(MoodStatus.CALCULATING, MoodStatus.ASSESSMENT), received)
    }

    @Test
    fun `R-140 Twelve Data 키가 틀림이면 키 안내, 돌아오면 판정`() = runTest {
        val received = collect(useCase())
        runCurrent()

        keys.set(TWELVE_DATA, INVALID)
        runCurrent()
        assertEquals(MoodStatus.KEY_GUIDE, received.last())

        keys.set(TWELVE_DATA, AVAILABLE)
        runCurrent()
        assertEquals(MoodStatus.ASSESSMENT, received.last())
    }

    @Test
    fun `R-140 받아 둔 값이 없고 받는 중이면 계산 중 다음 받는 중, 실패로 끝나면 받지 못함`() = runTest {
        repository.setStored(null, null)
        val wait = CompletableDeferred<Unit>()
        repository.fetchAnswer = { _, _ ->
            wait.await()
            FetchResult.Failure(DataFetchError.NO_CONNECTION)
        }
        val useCase = useCase()
        refresher.refresh()
        val received = collect(useCase)
        assertEquals(listOf(MoodStatus.CALCULATING), received)

        runCurrent()
        assertEquals(listOf(MoodStatus.CALCULATING, MoodStatus.LOADING), received)

        wait.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(MoodStatus.CALCULATING, MoodStatus.LOADING, MoodStatus.FAILED), received)
    }
}
