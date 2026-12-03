package com.hak.hakbanggul.feature.marketdata.domain

import com.hak.hakbanggul.core.model.DataFetchError
import com.hak.hakbanggul.core.model.DataSource.FRED
import com.hak.hakbanggul.core.network.ApiKeyAvailability.MISSING
import com.hak.hakbanggul.core.network.FakeApiKeyProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

// 다른 기능에 내놓는 받기 UseCase(RequestRefreshUseCase, ObserveRefreshStateUseCase). 시장 분위기의 MarketMoodExposedUseCaseTest에서 옮겼다.
@OptIn(ExperimentalCoroutinesApi::class)
class MarketDataExposedUseCaseTest {

    private val now = Instant.parse("2026-11-24T01:00:00Z")
    private val repository = FakeMarketDataRepository()
    private val rulesRepository = FakeMarketDataRulesRepository()
    private val clock = FakeClock(now)
    private val keys = FakeApiKeyProvider()

    private fun TestScope.newRefresher(): MarketDataRefresher {
        val observeKeys = ObserveSourceKeysUseCase(rulesRepository, keys)
        val refresh = RefreshMarketDataUseCase(repository, rulesRepository, FetchFreshness(), DEFAULT_PACING, clock)
        val appScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        return MarketDataRefresher(refresh, observeKeys, repository, rulesRepository, FetchFreshness(), clock, appScope)
    }

    private fun holdFetch(answer: FetchResult? = null): CompletableDeferred<Unit> {
        val wait = CompletableDeferred<Unit>()
        val remote = repository.remote
        repository.fetchAnswer = { _, series ->
            wait.await()
            answer ?: FetchResult.Success(remote.build(series.map { it.series.seriesId }))
        }
        return wait
    }

    // 받기가 끝난 뒤의 상태를 끝난 받기가 있음(hasFinishedRefresh)을 빼고 견준다. 그 값은 R-36의 테스트가 본다.
    private fun RefreshState.beforeFinished(): RefreshState = copy(hasFinishedRefresh = false)

    // R-30 RequestRefreshUseCase

    @Test
    fun `R-30 RequestRefreshUseCase는 받기가 끝난 뒤에 REFRESHED로 돌아온다`() = runTest {
        val wait = holdFetch()
        val useCase = RequestRefreshUseCase(newRefresher())
        runCurrent()

        val result = async { useCase(RefreshCondition.WHEN_KEYS_AVAILABLE) }
        runCurrent()
        assertFalse(result.isCompleted)

        wait.complete(Unit)
        advanceUntilIdle()
        assertEquals(RefreshRequestResult.REFRESHED, result.await())
    }

    // R-31 받지 않았음을 돌려줌

    @Test
    fun `R-31 조건에 맞지 않으면 기다리지 않고 SKIPPED이고 받는 중이 된 적이 없다`() = runTest {
        keys.set(FRED, MISSING)
        val refresher = newRefresher()
        val useCase = RequestRefreshUseCase(refresher)
        val states = mutableListOf<RefreshState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { refresher.state.toList(states) }
        runCurrent()

        val result = async { useCase(RefreshCondition.WHEN_KEYS_AVAILABLE) }
        runCurrent()

        assertTrue(result.isCompleted)
        assertEquals(RefreshRequestResult.SKIPPED, result.await())
        advanceUntilIdle()
        assertTrue(states.none { it.isRefreshing })
        assertEquals(0, repository.fetchCalls.size)
    }

    // R-32 ObserveRefreshStateUseCase

    private fun TestScope.collectState(refresher: MarketDataRefresher): List<RefreshState> {
        val states = mutableListOf<RefreshState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { ObserveRefreshStateUseCase(refresher)().toList(states) }
        return states
    }

    @Test
    fun `R-32 받기가 없으면 첫 값은 받는 중 아님, 실패 없음`() = runTest {
        val states = collectState(newRefresher())
        assertEquals(RefreshState(isRefreshing = false, lastFailure = null), states.first())
    }

    @Test
    fun `R-32 화면에서 시작한 받기가 끝나면 받는 중이 풀린다`() = runTest {
        val wait = holdFetch()
        val refresher = newRefresher()
        val states = collectState(refresher)
        refresher.refresh()
        runCurrent()
        assertTrue(states.last().isRefreshing)

        wait.complete(Unit)
        advanceUntilIdle()

        assertEquals(RefreshState(isRefreshing = false, lastFailure = null), states.last().beforeFinished())
    }

    @Test
    fun `R-32 청으로 시작한 받기가 실패로 끝나면 받는 중이 풀리고 실패가 남는다`() = runTest {
        val wait = holdFetch(FetchResult.Failure(DataFetchError.NO_CONNECTION))
        val refresher = newRefresher()
        val states = collectState(refresher)
        runCurrent()
        val result = async { refresher.request(RefreshCondition.WHEN_KEYS_AVAILABLE) }
        runCurrent()
        assertTrue(states.last().isRefreshing)

        wait.complete(Unit)
        advanceUntilIdle()

        assertEquals(RefreshState(isRefreshing = false, lastFailure = RefreshFailure.NO_CONNECTION), states.last().beforeFinished())
        result.await()
    }

    @Test
    fun `R-32 청으로 시작한 받기가 성공으로 끝나면 받는 중이 풀리고 실패가 없다`() = runTest {
        val wait = holdFetch()
        val refresher = newRefresher()
        val states = collectState(refresher)
        runCurrent()
        val result = async { refresher.request(RefreshCondition.WHEN_KEYS_AVAILABLE) }
        runCurrent()

        wait.complete(Unit)
        advanceUntilIdle()

        assertEquals(RefreshState(isRefreshing = false, lastFailure = null), states.last().beforeFinished())
        result.await()
    }
}
