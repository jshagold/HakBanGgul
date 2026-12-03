package com.hak.hakbanggul.feature.marketdata.domain

import com.hak.hakbanggul.core.model.DataFetchError
import com.hak.hakbanggul.core.model.DataSource
import com.hak.hakbanggul.core.model.DataSource.FRED
import com.hak.hakbanggul.core.model.DataSource.TWELVE_DATA
import com.hak.hakbanggul.core.network.ApiKeyAvailability
import com.hak.hakbanggul.core.network.ApiKeyAvailability.AVAILABLE
import com.hak.hakbanggul.core.network.ApiKeyAvailability.INVALID
import com.hak.hakbanggul.core.network.ApiKeyAvailability.MISSING
import com.hak.hakbanggul.core.network.FakeApiKeyProvider
import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData.dataA
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MarketDataRefresherTest {

    private val now = Instant.parse("2026-11-24T01:00:00Z")
    private val repository = FakeMarketDataRepository()
    private val rulesRepository = FakeMarketDataRulesRepository()
    private val clock = FakeClock(now)
    private val keys = FakeApiKeyProvider()

    private fun TestScope.newRefresher(): MarketDataRefresher {
        val observeKeys = ObserveSourceKeysUseCase(rulesRepository, keys)
        val refresh = RefreshMarketDataUseCase(repository, rulesRepository, FetchFreshness(), DEFAULT_PACING, clock)
        // 앱 범위를 흉내 낸다. backgroundScope의 일은 advanceUntilIdle이 돌리지 않아 따로 둔다.
        val appScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        return MarketDataRefresher(refresh, observeKeys, repository, rulesRepository, FetchFreshness(), clock, appScope)
    }

    private fun setKeys(twelveData: ApiKeyAvailability, fred: ApiKeyAvailability) {
        keys.availability.value = mapOf(TWELVE_DATA to twelveData, FRED to fred)
    }

    private val started get() = repository.fetchCalls.isNotEmpty()

    private val fredIds = listOf(MarketDataTestData.YIELD_CURVE, MarketDataTestData.HIGH_YIELD) + MarketDataTestData.VALUATION_SERIES
    private val etfFresh = Instant.parse("2026-11-23T22:00:00Z")
    private val etfStale = Instant.parse("2026-11-23T20:00:00Z")

    // 받아 둔 값을 그 데이터로 두고, ETF 넷은 최신(받은 때 2026-11-23T22:00:00Z), FRED 여섯은 받은 때 fredAt으로 둔다.
    private fun storeEtfFresh(fredAt: Instant?, builder: MarketDataTestData.Builder = dataA()) {
        repository.setStored(builder, null)
        repository.setFetchedAt(MarketDataTestData.STOCKS, etfFresh)
        repository.setFetchedAt(fredIds, fredAt)
    }

    private fun TestScope.shownWithFetchedAt(): Boolean {
        val refresher = newRefresher()
        runCurrent()
        refresher.start(RefreshCondition.WHEN_STALE)
        advanceUntilIdle()
        return started
    }

    private fun TestScope.shownWith(stored: MarketDataTestData.Builder?, lastSuccessAt: Instant?): Boolean {
        repository.setStored(stored, lastSuccessAt)
        val refresher = newRefresher()
        runCurrent()
        refresher.start(RefreshCondition.WHEN_STALE)
        advanceUntilIdle()
        return started
    }

    // R-02 받을지 판정

    @Test
    fun `R-02 받아 둔 값이 없으면 받는다`() = runTest {
        assertTrue(shownWith(null, null))
    }

    @Test
    fun `R-02 SPY의 받아 둔 종가가 없으면 1시간 전에 받았어도 받는다`() = runTest {
        assertTrue(shownWith(dataA().removeSeries("SPY"), now.minus(Duration.ofHours(1))))
    }

    @Test
    fun `R-02 성공한 적이 없으면 받는다`() = runTest {
        assertTrue(shownWith(dataA(), null))
    }

    @Test
    fun `R-02 6시간 1분 전이면 받는다`() = runTest {
        assertTrue(shownWith(dataA(), now.minus(Duration.ofHours(6).plusMinutes(1))))
    }

    @Test
    fun `R-02 1시간 전에 받았으면 받지 않는다`() = runTest {
        assertFalse(shownWith(dataA(), now.minus(Duration.ofHours(1))))
    }

    // R-02, P-23, P-26 ETF는 장 마감, FRED는 6시간

    @Test
    fun `R-02 P-26 ETF 넷 최신, FRED 1시간 전이면 받지 않는다`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(1)))
        assertFalse(shownWithFetchedAt())
    }

    @Test
    fun `R-02 P-26 ETF 넷 최신, FRED 6시간 1분 전이면 받는다`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(6).plusMinutes(1)))
        assertTrue(shownWithFetchedAt())
    }

    @Test
    fun `R-02 P-26 ETF 넷 최신, FRED 꼭 6시간 전이면 받지 않는다`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(6)))
        assertFalse(shownWithFetchedAt())
    }

    @Test
    fun `R-02 P-26 ETF 넷 최신, FRED 5시간 59분 전이면 받지 않는다`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(5).plusMinutes(59)))
        assertFalse(shownWithFetchedAt())
    }

    @Test
    fun `R-02 P-26 ETF 넷 최신, FRED 받은 때가 지금보다 1분 뒤면 받는다`() = runTest {
        storeEtfFresh(now.plus(Duration.ofMinutes(1)))
        assertTrue(shownWithFetchedAt())
    }

    @Test
    fun `R-02 P-26 ETF 넷 최신, FRED 가운데 DFF만 받은 때가 없으면 받는다`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(1)))
        repository.setFetchedAt(listOf(MarketDataTestData.POLICY_RATE), null)
        assertTrue(shownWithFetchedAt())
    }

    @Test
    fun `R-02 P-26 SPY만 최신이 아니면 받는다`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(1)))
        repository.setFetchedAt(listOf("SPY"), etfStale)
        assertTrue(shownWithFetchedAt())
    }

    @Test
    fun `R-02 P-26 받은 때를 읽지 못하면 받는다`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(1)))
        repository.failOnReadFetchedAt = true
        assertTrue(shownWithFetchedAt())
    }

    @Test
    fun `R-02 P-23 SPY의 받아 둔 종가가 없으면 나머지가 최신이어도 받는다`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(1)), dataA().removeSeries("SPY"))
        assertTrue(shownWithFetchedAt())
    }

    @Test
    fun `R-02 ETF 넷 최신이어도 키 하나가 MISSING이면 받지 않는다`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(7)))
        setKeys(AVAILABLE, MISSING)
        assertFalse(shownWithFetchedAt())
    }

    @Test
    fun `R-31 P-26 WHEN_STALE ETF 넷 최신, FRED 1시간 전이면 SKIPPED`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(1)))
        assertEquals(RefreshRequestResult.SKIPPED, requestWith(RefreshCondition.WHEN_STALE))
    }

    @Test
    fun `R-31 P-26 WHEN_STALE ETF 넷 최신, FRED 6시간 1분 전이면 REFRESHED`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(6).plusMinutes(1)))
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_STALE))
    }

    @Test
    fun `R-02 성공한 때가 지금보다 뒤면 받는다`() = runTest {
        assertTrue(shownWith(dataA(), now.plus(Duration.ofMinutes(1))))
    }

    @Test
    fun `R-02 FRED의 키가 없으면 받지 않는다`() = runTest {
        setKeys(AVAILABLE, MISSING)
        assertFalse(shownWith(null, null))
    }

    @Test
    fun `R-02 Twelve Data의 키가 틀림이면 받지 않는다`() = runTest {
        setKeys(INVALID, AVAILABLE)
        assertFalse(shownWith(null, null))
    }

    // R-31

    @Test
    fun `R-31 받는 중이 아니면 refresh로 받기가 시작되고 받는 중이 된다`() = runTest {
        repository.setStored(dataA(), now.minus(Duration.ofMinutes(1)))
        val wait = CompletableDeferred<Unit>()
        val remote = repository.remote
        repository.fetchAnswer = { _, series ->
            wait.await()
            FetchResult.Success(remote.build(series.map { it.series.seriesId }))
        }
        val refresher = newRefresher()
        runCurrent()

        refresher.refresh()
        runCurrent()

        assertTrue(started)
        assertTrue(refresher.state.value.isRefreshing)
        wait.complete(Unit)
    }

    // R-31

    @Test
    fun `R-31 연결 안 됨으로 끝난 뒤 refresh로 다시 받는다`() = runTest {
        repository.fetchAnswer = { _, _ -> FetchResult.Failure(DataFetchError.NO_CONNECTION) }
        val refresher = newRefresher()
        refresher.refresh()
        advanceUntilIdle()
        assertEquals(RefreshFailure.NO_CONNECTION, refresher.state.value.lastFailure)
        repository.fetchCalls.clear()

        refresher.refresh()
        advanceUntilIdle()

        assertTrue(started)
    }

    // R-03

    @Test
    fun `R-03 받는 중에는 refresh와 start가 받기를 겹쳐 시작하지 않는다`() = runTest {
        val wait = CompletableDeferred<Unit>()
        val remote = repository.remote
        repository.fetchAnswer = { _, series ->
            wait.await()
            FetchResult.Success(remote.build(series.map { it.series.seriesId }))
        }
        val refresher = newRefresher()
        refresher.refresh()
        runCurrent()

        refresher.refresh()
        refresher.start(RefreshCondition.WHEN_STALE)
        runCurrent()

        assertEquals(listOf(TWELVE_DATA, FRED), repository.fetchCalls.map { it.source }.sortedBy { it.ordinal })
        wait.complete(Unit)
        advanceUntilIdle()
    }

    // R-06

    @Test
    fun `R-06 refresh를 부른 쪽이 취소되어도 받기는 끝까지 이어져 저장된다`() = runTest {
        val remote = repository.remote
        repository.fetchAnswer = { _, series ->
            delay(1_000)
            FetchResult.Success(remote.build(series.map { it.series.seriesId }))
        }
        val refresher = newRefresher()
        val caller = CoroutineScope(Job() + StandardTestDispatcher(testScheduler))
        caller.launch { refresher.refresh() }
        runCurrent()

        caller.cancel()
        advanceTimeBy(1_000)
        runCurrent()

        // FRED와 묶음 하나를 따로 저장한다.
        assertEquals(2, repository.saveCalls.size)
        assertFalse(refresher.state.value.isRefreshing)
    }

    // R-36

    @Test
    fun `R-36 실패 뒤 성공하면 lastFailure가 null이 된다`() = runTest {
        repository.fetchAnswer = { _, _ -> FetchResult.Failure(DataFetchError.NO_CONNECTION) }
        val refresher = newRefresher()
        refresher.refresh()
        advanceUntilIdle()
        assertEquals(RefreshFailure.NO_CONNECTION, refresher.state.value.lastFailure)

        val remote = repository.remote
        repository.fetchAnswer = { _, series -> FetchResult.Success(remote.build(series.map { it.series.seriesId })) }
        refresher.refresh()
        advanceUntilIdle()

        assertNull(refresher.state.value.lastFailure)
    }

    // R-25

    @Test
    fun `R-25 새로 만든 받기 관리자에는 지난 실패가 남지 않는다`() = runTest {
        repository.fetchAnswer = { _, _ -> FetchResult.Failure(DataFetchError.RATE_LIMITED) }
        val first = newRefresher()
        first.refresh()
        advanceUntilIdle()
        assertEquals(RefreshFailure.RATE_LIMITED, first.state.value.lastFailure)

        val second = newRefresher()

        assertEquals(RefreshState(isRefreshing = false, lastFailure = null), second.state.value)
        assertTrue(repository.saveCalls.isEmpty())
    }

    // R-28 모두 저장됨이 되면 받기

    @Test
    fun `R-28 키가 모두 AVAILABLE로 바뀌면 받는다`() = runTest {
        setKeys(AVAILABLE, MISSING)
        newRefresher()
        runCurrent()

        keys.set(FRED, AVAILABLE)
        advanceUntilIdle()

        assertTrue(started)
    }

    @Test
    fun `R-28 처음부터 모두 AVAILABLE이면 받지 않는다`() = runTest {
        newRefresher()
        advanceUntilIdle()

        assertFalse(started)
    }

    @Test
    fun `R-28 하나만 AVAILABLE로 바뀌면 받지 않는다`() = runTest {
        setKeys(INVALID, MISSING)
        newRefresher()
        runCurrent()

        keys.set(TWELVE_DATA, AVAILABLE)
        advanceUntilIdle()

        assertFalse(started)
    }

    // 받아 달라는 청(request)

    private val fetchCount get() = repository.fetchCalls.size

    // 테스트가 풀어 줄 때까지 fetch가 돌아오지 않게 한다. answer가 null이면 데이터 A를 돌려준다.
    private fun holdFetch(answer: FetchResult? = null): CompletableDeferred<Unit> {
        val wait = CompletableDeferred<Unit>()
        val remote = repository.remote
        repository.fetchAnswer = { _, series ->
            wait.await()
            answer ?: FetchResult.Success(remote.build(series.map { it.series.seriesId }))
        }
        return wait
    }

    private suspend fun TestScope.requestOn(refresher: MarketDataRefresher, condition: RefreshCondition): RefreshRequestResult {
        val result = async { refresher.request(condition) }
        advanceUntilIdle()
        return result.await()
    }

    private suspend fun TestScope.requestWith(condition: RefreshCondition): RefreshRequestResult {
        val refresher = newRefresher()
        runCurrent()
        return requestOn(refresher, condition)
    }

    // R-30 청으로 받기가 시작되고 끝난 뒤에 돌아옴

    @Test
    fun `R-30 청하면 받기가 시작되고 끝난 뒤에 REFRESHED로 돌아온다`() = runTest {
        val wait = holdFetch()
        val refresher = newRefresher()
        runCurrent()

        val result = async {
            val r = refresher.request(RefreshCondition.WHEN_KEYS_AVAILABLE)
            Triple(r, refresher.state.value, repository.stored.value to repository.fetchedAt.toMap())
        }
        runCurrent()

        assertFalse(result.isCompleted)
        assertTrue(refresher.state.value.isRefreshing)
        assertEquals(2, fetchCount)

        wait.complete(Unit)
        advanceUntilIdle()
        val (r, stateAtReturn, storedAndFetchedAt) = result.await()
        val (storedAtReturn, fetchedAtReturn) = storedAndFetchedAt
        assertEquals(RefreshRequestResult.REFRESHED, r)
        assertFalse(stateAtReturn.isRefreshing)
        assertNull(stateAtReturn.lastFailure)
        assertEquals(10, storedAtReturn.values.size)
        assertEquals((MarketDataTestData.STOCKS + fredIds).associateWith { now }, fetchedAtReturn)
    }

    @Test
    fun `R-30 받기가 실패해도 예외 없이 REFRESHED이고 lastFailure가 반영되어 있다`() = runTest {
        repository.fetchAnswer = { _, _ -> FetchResult.Failure(DataFetchError.NO_CONNECTION) }
        val refresher = newRefresher()
        runCurrent()

        val result = async {
            refresher.request(RefreshCondition.WHEN_KEYS_AVAILABLE) to refresher.state.value
        }
        advanceUntilIdle()

        val (r, stateAtReturn) = result.await()
        assertEquals(RefreshRequestResult.REFRESHED, r)
        assertFalse(stateAtReturn.isRefreshing)
        assertEquals(RefreshFailure.NO_CONNECTION, stateAtReturn.lastFailure)
    }

    // R-30 이미 받는 중이면 겹쳐 시작하지 않고 기다림

    @Test
    fun `R-30 refresh로 받는 중에 청하면 기다렸다가 JOINED이고 겹쳐 받지 않는다`() = runTest {
        val wait = holdFetch()
        val refresher = newRefresher()
        refresher.refresh()
        runCurrent()
        assertEquals(2, fetchCount)

        val result = async { refresher.request(RefreshCondition.WHEN_KEYS_AVAILABLE) }
        runCurrent()
        assertFalse(result.isCompleted)
        assertEquals(2, fetchCount)

        wait.complete(Unit)
        advanceUntilIdle()
        assertEquals(RefreshRequestResult.JOINED, result.await())
        assertEquals(2, fetchCount)
    }

    @Test
    fun `R-30 받는 중이면 WHEN_NOT_RECENTLY_STARTED도 조건을 따지지 않고 JOINED`() = runTest {
        val wait = holdFetch()
        val refresher = newRefresher()
        refresher.refresh()
        runCurrent()
        assertEquals(now, repository.lastStartedAt)

        val result = async { refresher.request(RefreshCondition.WHEN_NOT_RECENTLY_STARTED) }
        runCurrent()
        wait.complete(Unit)
        advanceUntilIdle()

        assertEquals(RefreshRequestResult.JOINED, result.await())
        assertEquals(2, fetchCount)
    }

    @Test
    fun `R-30 청이 둘 한꺼번에 오면 받기는 하나이고 REFRESHED 하나 JOINED 하나다`() = runTest {
        val wait = holdFetch()
        val refresher = newRefresher()
        runCurrent()

        val first = async { refresher.request(RefreshCondition.WHEN_KEYS_AVAILABLE) }
        val second = async { refresher.request(RefreshCondition.WHEN_KEYS_AVAILABLE) }
        runCurrent()
        wait.complete(Unit)
        advanceUntilIdle()

        assertEquals(2, fetchCount)
        assertEquals(
            listOf(RefreshRequestResult.REFRESHED, RefreshRequestResult.JOINED).sorted(),
            listOf(first.await(), second.await()).sorted(),
        )
    }

    // R-30 새로 만든 받기 관리자

    @Test
    fun `R-30 새로 만든 받기 관리자는 아무것도 하지 않으면 받지 않는다`() = runTest {
        newRefresher()
        advanceUntilIdle()

        assertEquals(0, fetchCount)
    }

    @Test
    fun `R-30 새로 만든 받기 관리자에 청하면 받는다`() = runTest {
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_KEYS_AVAILABLE))
        assertEquals(10, repository.stored.value.values.size)
    }

    // R-30 청한 쪽이 기다리기를 그만둬도 끝까지 받아 저장

    @Test
    fun `R-30 청한 코루틴이 취소되어도 받기는 끝까지 이어져 저장된다`() = runTest {
        val wait = holdFetch()
        val refresher = newRefresher()
        runCurrent()
        val caller = CoroutineScope(Job() + StandardTestDispatcher(testScheduler))
        caller.launch { refresher.request(RefreshCondition.WHEN_KEYS_AVAILABLE) }
        runCurrent()

        caller.cancel()
        wait.complete(Unit)
        advanceUntilIdle()

        // FRED와 묶음 하나를 따로 저장한다.
        assertEquals(2, repository.saveCalls.size)
        assertEquals(10, repository.stored.value.values.size)
        assertFalse(refresher.state.value.isRefreshing)
    }

    // R-31 WHEN_STALE

    @Test
    fun `R-31 WHEN_STALE 받아 둔 값이 없으면 받는다`() = runTest {
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_STALE))
    }

    @Test
    fun `R-31 WHEN_STALE 받은 지 6시간 1분이면 받는다`() = runTest {
        repository.setStored(dataA(), now.minus(Duration.ofHours(6).plusMinutes(1)))
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_STALE))
    }

    @Test
    fun `R-31 WHEN_STALE ETF 넷 최신, FRED 받은 지 꼭 6시간이면 받지 않는다`() = runTest {
        storeEtfFresh(now.minus(Duration.ofHours(6)))
        assertEquals(RefreshRequestResult.SKIPPED, requestWith(RefreshCondition.WHEN_STALE))
        assertEquals(0, fetchCount)
    }

    @Test
    fun `R-31 WHEN_STALE 받은 때가 지금보다 뒤면 받는다`() = runTest {
        repository.setStored(dataA(), now.plus(Duration.ofMinutes(5)))
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_STALE))
    }

    @Test
    fun `R-31 WHEN_STALE SPY의 받아 둔 종가가 없으면 1시간 전에 성공했어도 받는다`() = runTest {
        repository.setStored(dataA().removeSeries("SPY"), now.minus(Duration.ofHours(1)))
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_STALE))
    }

    @Test
    fun `R-31 WHEN_STALE FRED의 키가 없으면 받지 않는다`() = runTest {
        setKeys(AVAILABLE, MISSING)
        assertEquals(RefreshRequestResult.SKIPPED, requestWith(RefreshCondition.WHEN_STALE))
        assertEquals(0, fetchCount)
    }

    // R-31 WHEN_KEYS_AVAILABLE

    @Test
    fun `R-31 WHEN_KEYS_AVAILABLE 최근에 성공하고 시작했어도 받는다`() = runTest {
        repository.setStored(dataA(), now.minus(Duration.ofMinutes(1)))
        repository.lastStartedAt = now.minusSeconds(10)
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_KEYS_AVAILABLE))
    }

    @Test
    fun `R-31 WHEN_KEYS_AVAILABLE FRED의 키가 없으면 받지 않는다`() = runTest {
        setKeys(AVAILABLE, MISSING)
        assertEquals(RefreshRequestResult.SKIPPED, requestWith(RefreshCondition.WHEN_KEYS_AVAILABLE))
        assertEquals(0, fetchCount)
    }

    @Test
    fun `R-31 WHEN_KEYS_AVAILABLE Twelve Data의 키가 틀림이면 받지 않는다`() = runTest {
        setKeys(INVALID, AVAILABLE)
        assertEquals(RefreshRequestResult.SKIPPED, requestWith(RefreshCondition.WHEN_KEYS_AVAILABLE))
        assertEquals(0, fetchCount)
    }

    // R-31 WHEN_NOT_RECENTLY_STARTED

    @Test
    fun `R-31 WHEN_NOT_RECENTLY_STARTED 시작한 지 1분 1초면 받는다`() = runTest {
        repository.lastStartedAt = now.minusSeconds(61)
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_NOT_RECENTLY_STARTED))
    }

    @Test
    fun `R-31 WHEN_NOT_RECENTLY_STARTED 시작한 지 꼭 1분이면 받지 않는다`() = runTest {
        repository.lastStartedAt = now.minusSeconds(60)
        assertEquals(RefreshRequestResult.SKIPPED, requestWith(RefreshCondition.WHEN_NOT_RECENTLY_STARTED))
        assertEquals(0, fetchCount)
    }

    @Test
    fun `R-31 WHEN_NOT_RECENTLY_STARTED 시작한 지 59초면 받지 않는다`() = runTest {
        repository.lastStartedAt = now.minusSeconds(59)
        assertEquals(RefreshRequestResult.SKIPPED, requestWith(RefreshCondition.WHEN_NOT_RECENTLY_STARTED))
        assertEquals(0, fetchCount)
    }

    @Test
    fun `R-31 WHEN_NOT_RECENTLY_STARTED Twelve Data의 키가 없으면 받지 않는다`() = runTest {
        repository.lastStartedAt = now.minus(Duration.ofHours(2))
        setKeys(MISSING, AVAILABLE)
        assertEquals(RefreshRequestResult.SKIPPED, requestWith(RefreshCondition.WHEN_NOT_RECENTLY_STARTED))
        assertEquals(0, fetchCount)
    }

    @Test
    fun `R-31 WHEN_NOT_RECENTLY_STARTED 청으로 시작한 받기에서 1분을 넘어야 다시 받는다`() = runTest {
        val refresher = newRefresher()
        runCurrent()

        val first = requestOn(refresher, RefreshCondition.WHEN_NOT_RECENTLY_STARTED)
        clock.now = now.plusSeconds(30)
        val second = requestOn(refresher, RefreshCondition.WHEN_NOT_RECENTLY_STARTED)
        clock.now = now.plusSeconds(61)
        // 셋째 받기도 ETF를 받게 앞 받기가 적은 ETF의 받은 때를 비운다.
        repository.setFetchedAt(MarketDataTestData.STOCKS, null)
        val third = requestOn(refresher, RefreshCondition.WHEN_NOT_RECENTLY_STARTED)

        assertEquals(
            listOf(RefreshRequestResult.REFRESHED, RefreshRequestResult.SKIPPED, RefreshRequestResult.REFRESHED),
            listOf(first, second, third),
        )
        assertEquals(4, fetchCount)
    }

    @Test
    fun `R-31 WHEN_NOT_RECENTLY_STARTED 화면에서 시작한 받기도 따진다`() = runTest {
        val refresher = newRefresher()
        refresher.refresh()
        advanceUntilIdle()

        clock.now = now.plusSeconds(30)

        assertEquals(RefreshRequestResult.SKIPPED, requestOn(refresher, RefreshCondition.WHEN_NOT_RECENTLY_STARTED))
    }

    @Test
    fun `R-31 WHEN_NOT_RECENTLY_STARTED 받기 관리자를 새로 만들어도 시작한 때를 따진다`() = runTest {
        requestWith(RefreshCondition.WHEN_NOT_RECENTLY_STARTED)
        val restarted = newRefresher()
        runCurrent()

        clock.now = now.plusSeconds(30)

        assertEquals(RefreshRequestResult.SKIPPED, requestOn(restarted, RefreshCondition.WHEN_NOT_RECENTLY_STARTED))
    }

    // R-26 시작한 때가 없거나 지금보다 뒤면 넘은 것으로 봄

    @Test
    fun `R-26 시작한 때가 없으면 WHEN_NOT_RECENTLY_STARTED로 받는다`() = runTest {
        assertNull(repository.getStamp(RefreshStamp.STARTED))
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_NOT_RECENTLY_STARTED))
    }

    @Test
    fun `R-26 시작한 때가 지금보다 뒤면 WHEN_NOT_RECENTLY_STARTED로 받는다`() = runTest {
        repository.lastStartedAt = now.plus(Duration.ofMinutes(10))
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_NOT_RECENTLY_STARTED))
    }

    // R-02 매매 판단의 시리즈의 받은 때가 없음 (앱을 바꾸기 전에 받아 둔 값)

    @Test
    fun `R-02 받아 둔 값에 매매 판단의 시리즈가 없어 그 받은 때가 없으면 1시간 전에 받았어도 받는다`() = runTest {
        val before = dataA()
        MarketDataTestData.VALUATION_SERIES.forEach { before.removeSeries(it) }
        assertTrue(shownWith(before, now.minus(Duration.ofHours(1))))
    }

    // 시장 분위기 버전업-006: 받은 기간 (R-02, R-31, R-05, R-15, P-30)
    // 키 둘 다 쓸 수 있음, 데이터 A, ETF 넷은 장 마감 뒤에 받음, FRED 여섯은 1시간 전에 받음

    private val fredHourAgo get() = now.minus(Duration.ofHours(1))

    @Test
    fun `R-15 모두 다 받은 기간이면 받지 않는다`() = runTest {
        storeEtfFresh(fredHourAgo)
        assertFalse(shownWithFetchedAt())
    }

    @Test
    fun `R-15 DFII10만 받은 기간 6이면 받는다`() = runTest {
        storeEtfFresh(fredHourAgo)
        repository.setFetchedYears(listOf(MarketDataTestData.REAL_YIELD), 6)
        assertTrue(shownWithFetchedAt())
    }

    @Test
    fun `R-15 SPY만 받은 기간 9면 받는다`() = runTest {
        storeEtfFresh(fredHourAgo)
        repository.setFetchedYears(listOf("SPY"), 9)
        assertTrue(shownWithFetchedAt())
    }

    @Test
    fun `R-15 P-30 받은 기간이 하나도 없으면 받는다`() = runTest {
        storeEtfFresh(fredHourAgo)
        repository.fetchedYears.clear()
        assertTrue(shownWithFetchedAt())
    }

    @Test
    fun `R-15 받은 기간을 읽지 못하면 받는다`() = runTest {
        storeEtfFresh(fredHourAgo)
        repository.failOnReadFetchedYears = true
        assertTrue(shownWithFetchedAt())
    }

    @Test
    fun `R-15 받은 기간이 하나도 없어도 FRED의 키가 없으면 받지 않는다`() = runTest {
        storeEtfFresh(fredHourAgo)
        repository.fetchedYears.clear()
        setKeys(AVAILABLE, MISSING)
        assertFalse(shownWithFetchedAt())
    }

    @Test
    fun `R-31 R-05 R-15 WHEN_STALE 받은 기간이 하나도 없으면 늘어난 기간으로 받고, 이어서 청하면 SKIPPED`() = runTest {
        storeEtfFresh(fredHourAgo)
        repository.fetchedYears.clear()
        val refresher = newRefresher()
        runCurrent()

        assertEquals(RefreshRequestResult.REFRESHED, requestOn(refresher, RefreshCondition.WHEN_STALE))

        val twelveData = repository.fetchCalls.single { it.source == TWELVE_DATA }
        assertEquals(listOf("SPY", "QQQ", "SMH", "XLK").map { it to MarketDataTestData.date("2012-11-23") }, twelveData.requests)
        val fred = repository.fetchCalls.single { it.source == FRED }.requests.toMap()
        assertEquals(
            mapOf(
                MarketDataTestData.YIELD_CURVE to MarketDataTestData.date("2020-11-23"),
                MarketDataTestData.HIGH_YIELD to MarketDataTestData.date("2020-11-23"),
                MarketDataTestData.REAL_YIELD to MarketDataTestData.date("2015-11-23"),
                MarketDataTestData.TREASURY_10Y to MarketDataTestData.date("2020-11-23"),
                MarketDataTestData.POLICY_RATE to MarketDataTestData.date("2020-11-23"),
                MarketDataTestData.CONSUMER_PRICE to MarketDataTestData.date("2020-11-23"),
            ),
            fred,
        )
        assertEquals(
            MarketDataTestData.STOCKS.associateWith { 14 } + mapOf(
                MarketDataTestData.YIELD_CURVE to 6,
                MarketDataTestData.HIGH_YIELD to 6,
                MarketDataTestData.REAL_YIELD to 11,
                MarketDataTestData.TREASURY_10Y to 6,
                MarketDataTestData.POLICY_RATE to 6,
                MarketDataTestData.CONSUMER_PRICE to 6,
            ),
            repository.getFetchedYears(),
        )

        val calls = fetchCount
        assertEquals(RefreshRequestResult.SKIPPED, requestOn(refresher, RefreshCondition.WHEN_STALE))
        assertEquals(calls, fetchCount)
    }

    @Test
    fun `R-31 WHEN_NOT_RECENTLY_STARTED는 받은 기간을 보지 않는다`() = runTest {
        storeEtfFresh(fredHourAgo)
        repository.fetchedYears.clear()
        repository.lastStartedAt = now.minusSeconds(30)
        assertEquals(RefreshRequestResult.SKIPPED, requestWith(RefreshCondition.WHEN_NOT_RECENTLY_STARTED))
        assertEquals(0, fetchCount)
    }

    // R-02 (Specify Q-04) 판정을 낼 수 없어도 다른 조건이 없으면 받지 않는다
    // 키 둘 다 쓸 수 있음, 대상 넷의 받아 둔 종가가 있고 모두 가장 최근 장 마감 뒤에 받았으며 받은 기간이 규칙과 같음,
    // SPY의 받아 둔 종가는 최근 69 거래일뿐(판정을 낼 수 없음), FRED 여섯은 받은 기간이 규칙과 같고 fredAt에 받음

    private fun storeSpyShort(fredAt: Instant) {
        val keep = MarketDataTestData.weekdaysEndingAt(MarketDataTestData.END, 69).toSet()
        storeEtfFresh(fredAt, dataA().keepOnly("SPY") { it in keep })
        // 받은 기간을 규칙과 같게 둔다(ETF 14, FRED는 규칙의 기간).
        repository.fetchedYears.clear()
        repository.fetchedYears.putAll(MarketDataTestData.RULES.fetchYearsBySeries().entries.associate { (series, years) -> series.seriesId to years })
    }

    @Test
    fun `R-02 SPY 종가가 69 거래일뿐이어도 대상이 모두 최신이고 FRED 1시간 전이면 WHEN_STALE은 SKIPPED이고 요청하지 않는다`() = runTest {
        storeSpyShort(now.minus(Duration.ofHours(1)))
        assertEquals(RefreshRequestResult.SKIPPED, requestWith(RefreshCondition.WHEN_STALE))
        assertEquals(0, fetchCount)
    }

    @Test
    fun `R-02 SPY 종가가 69 거래일뿐이어도 대상이 모두 최신이고 FRED 1시간 전이면 start(WHEN_STALE)로 받기가 시작되지 않는다`() = runTest {
        storeSpyShort(now.minus(Duration.ofHours(1)))
        val refresher = newRefresher()
        runCurrent()
        val states = mutableListOf<RefreshState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { refresher.state.collect { states += it } }

        refresher.start(RefreshCondition.WHEN_STALE)
        advanceUntilIdle()

        assertEquals(0, fetchCount)
        assertTrue(states.none { it.isRefreshing })
    }

    @Test
    fun `R-02 SPY 종가가 69 거래일뿐이고 FRED를 6시간 1분 전에 받았으면 WHEN_STALE은 REFRESHED`() = runTest {
        storeSpyShort(now.minus(Duration.ofHours(6).plusMinutes(1)))
        assertEquals(RefreshRequestResult.REFRESHED, requestWith(RefreshCondition.WHEN_STALE))
    }

    // R-36 (Specify Q-06) 앱이 켜진 뒤 끝난 받기가 있음

    @Test
    fun `R-36 새로 만든 받기 관리자의 첫 받기 상태는 끝난 받기가 있음이 거짓이다`() = runTest {
        val refresher = newRefresher()
        assertFalse(refresher.state.value.hasFinishedRefresh)
    }

    @Test
    fun `R-36 성공으로 끝나는 받기 뒤에는 끝난 받기가 있음이 참이다`() = runTest {
        val refresher = newRefresher()
        runCurrent()

        requestOn(refresher, RefreshCondition.WHEN_KEYS_AVAILABLE)

        assertTrue(refresher.state.value.hasFinishedRefresh)
        assertNull(refresher.state.value.lastFailure)
    }

    @Test
    fun `R-36 연결 안 됨으로 끝나는 받기 뒤에는 끝난 받기가 있음이 참이고 lastFailure는 NO_CONNECTION이다`() = runTest {
        repository.fetchAnswer = { _, _ -> FetchResult.Failure(DataFetchError.NO_CONNECTION) }
        val refresher = newRefresher()
        runCurrent()

        requestOn(refresher, RefreshCondition.WHEN_KEYS_AVAILABLE)

        assertTrue(refresher.state.value.hasFinishedRefresh)
        assertEquals(RefreshFailure.NO_CONNECTION, refresher.state.value.lastFailure)
    }

    @Test
    fun `R-36 한 번 끝난 뒤 다음 받기를 시작해 받는 중인 동안에도 끝난 받기가 있음은 참이고 진행 값은 비워진다`() = runTest {
        val refresher = newRefresher()
        runCurrent()
        requestOn(refresher, RefreshCondition.WHEN_KEYS_AVAILABLE)
        repository.setFetchedAt(MarketDataTestData.STOCKS, null)
        val wait = holdFetch()

        refresher.refresh()
        val atStart = refresher.state.value
        runCurrent()
        val whileRefreshing = refresher.state.value

        assertTrue(atStart.isRefreshing)
        assertTrue(atStart.hasFinishedRefresh)
        assertFalse(atStart.broadMarketReceived)
        assertEquals(emptySet<String>(), atStart.pendingSeriesIds)
        assertEquals(0, atStart.unsentCount)
        assertTrue(whileRefreshing.isRefreshing)
        assertTrue(whileRefreshing.hasFinishedRefresh)
        wait.complete(Unit)
        advanceUntilIdle()
        assertTrue(refresher.state.value.hasFinishedRefresh)
    }

    @Test
    fun `R-36 청이 SKIPPED로 끝나 받기를 시작하지 않으면 끝난 받기가 있음은 거짓 그대로다`() = runTest {
        setKeys(AVAILABLE, MISSING)
        val refresher = newRefresher()
        runCurrent()

        assertEquals(RefreshRequestResult.SKIPPED, requestOn(refresher, RefreshCondition.WHEN_STALE))

        assertFalse(refresher.state.value.hasFinishedRefresh)
    }
}
