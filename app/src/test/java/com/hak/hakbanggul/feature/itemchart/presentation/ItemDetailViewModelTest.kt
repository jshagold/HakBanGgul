package com.hak.hakbanggul.feature.itemchart.presentation

import androidx.lifecycle.SavedStateHandle
import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.model.DataFetchError
import com.hak.hakbanggul.core.model.DataSource.TWELVE_DATA
import com.hak.hakbanggul.core.network.ApiKeyAvailability.INVALID
import com.hak.hakbanggul.core.network.FakeApiKeyProvider
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.feature.itemchart.domain.ItemTestData
import com.hak.hakbanggul.feature.itemchart.domain.ItemTrailCalculator
import com.hak.hakbanggul.feature.itemchart.domain.ObserveItemTrailUseCase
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
import com.hak.hakbanggul.feature.marketmood.domain.FakeMoodRulesRepository
import com.hak.hakbanggul.feature.marketmood.domain.MarketOverviewCalculator
import com.hak.hakbanggul.feature.marketmood.domain.MoodCalculator
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataA
import com.hak.hakbanggul.feature.marketmood.domain.ObserveMarketDataSnapshotUseCase
import com.hak.hakbanggul.feature.marketmood.domain.ObserveMarketOverviewUseCase
import com.hak.hakbanggul.feature.marketmood.domain.ObserveMoodStatusUseCase
import com.hak.hakbanggul.feature.marketmood.domain.ObserveMoodUseCase
import com.hak.hakbanggul.feature.marketmood.domain.RegimeCalculator
import com.hak.hakbanggul.feature.marketmood.domain.ValuationCalculator
import com.hak.hakbanggul.feature.marketmood.presentation.HeldDispatcher
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// R-14, R-15, R-19, R-29~R-32, R-34, R-38 ItemDetailViewModel.
// 시장 분위기의 가짜 저장소와 실제 ObserveMarketDataSnapshotUseCase, ObserveMoodStatusUseCase, 작은 평균 규칙, 데이터 A, 키 둘 AVAILABLE
@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailViewModelTest {

    private val repository = FakeMarketDataRepository().apply { setStored(dataA(), null) }
    private val rulesRepository = FakeMoodRulesRepository(ItemTestData.SMALL_RULES)
    private val keys = FakeApiKeyProvider()

    private lateinit var refresher: MarketDataRefresher
    private lateinit var moodStatus: ObserveMoodStatusUseCase
    private lateinit var itemTrail: ObserveItemTrailUseCase

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // overviewDispatcher: 한 벌을 계산하는 디스패처(붙잡아 두면 계산 중)
    // trailDispatcher: 값의 흐름을 내는 디스패처(붙잡아 두면 값의 흐름을 받기 전)
    private fun TestScope.setUp(
        overviewDispatcher: CoroutineDispatcher = UnconfinedTestDispatcher(testScheduler),
        trailDispatcher: CoroutineDispatcher = UnconfinedTestDispatcher(testScheduler),
    ) {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val unconfined = UnconfinedTestDispatcher(testScheduler)
        val calculator = MoodCalculator(RegimeCalculator(), ValuationCalculator())
        val marketDataRules = FakeMarketDataRulesRepository()
        val overview = ObserveMarketOverviewUseCase(
            rulesRepository,
            repository.observeStoredSnapshot(marketDataRules),
            MarketOverviewCalculator(calculator, RegimeCalculator(), ValuationCalculator()),
            overviewDispatcher,
            CoroutineScope(backgroundScope.coroutineContext + unconfined),
        )
        val sourceKeys = ObserveSourceKeysUseCase(marketDataRules, keys)
        val clock = FakeClock(Instant.parse("2026-11-24T01:00:00Z"))
        refresher = MarketDataRefresher(
            RefreshMarketDataUseCase(repository, marketDataRules, FetchFreshness(), DEFAULT_PACING, clock),
            sourceKeys,
            repository,
            marketDataRules,
            FetchFreshness(),
            clock,
            CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler)),
        )
        moodStatus = ObserveMoodStatusUseCase(overview, sourceKeys, ObserveRefreshStateUseCase(refresher))
        itemTrail = ObserveItemTrailUseCase(
            ObserveMarketDataSnapshotUseCase(rulesRepository, repository.observeStoredSnapshot(marketDataRules), unconfined),
            ItemTrailCalculator(),
            trailDispatcher,
        )
    }

    private fun handle(seriesId: String, range: String? = null): SavedStateHandle =
        SavedStateHandle(buildMap { put(ITEM_SERIES_ID_ARG, seriesId); if (range != null) put(ITEM_RANGE_ARG, range) })

    private fun TestScope.vm(handle: SavedStateHandle) =
        ItemDetailViewModel(handle, itemTrail, moodStatus, ItemChartMapper()).also { runCurrent() }

    private fun TestScope.vm(seriesId: String, range: String? = "TWO_YEARS") = vm(handle(seriesId, range))

    private fun ItemDetailViewModel.shown(): ItemDetailContentUiState = (uiState.value as ItemDetailUiState.Shown).content

    @Test
    fun `R-14 SPY를 3개월로 연다`() = runTest {
        setUp()
        val content = vm("SPY", "THREE_MONTHS").shown()
        assertEquals(ChartRange.THREE_MONTHS, content.chart.selectedRange)
        assertEquals(UiText(R.string.item_title_etf, listOf("SPY")), content.title)
        assertEquals("100.00", content.current.value)
    }

    @Test
    fun `R-14 P-01 처음 범위를 읽지 못하면 2년`() = runTest {
        setUp()
        assertEquals(ChartRange.TWO_YEARS, vm("DFII10", "TWO_YEARS").shown().chart.selectedRange)
        assertEquals(ChartRange.TWO_YEARS, vm("DFII10", "WRONG").shown().chart.selectedRange)
        assertEquals(ChartRange.TWO_YEARS, vm("DFII10", null).shown().chart.selectedRange)
    }

    @Test
    fun `R-14 범위를 고르면 차트만 바뀐다`() = runTest {
        setUp()
        val vm = vm("SPY", "THREE_MONTHS")
        val before = vm.shown()
        vm.onRangeSelected(ChartRange.ONE_YEAR)
        runCurrent()
        val after = vm.shown()
        assertEquals(ChartRange.ONE_YEAR, after.chart.selectedRange)
        assertEquals(before.current, after.current)
    }

    @Test
    fun `R-19 새 값이 와도 고른 범위는 그대로`() = runTest {
        setUp()
        val vm = vm("SPY", "THREE_MONTHS")
        vm.onRangeSelected(ChartRange.ONE_YEAR)
        runCurrent()
        repository.setStored(dataA().set("SPY", "2026-11-23", 99.0), null)
        runCurrent()
        val content = vm.shown()
        assertEquals("99.00", content.current.value)
        assertEquals(ChartRange.ONE_YEAR, content.chart.selectedRange)
    }

    @Test
    fun `R-15 R-32 고른 범위는 SavedStateHandle에 넣지 않는다`() = runTest {
        setUp()
        val handle = handle("SPY", "THREE_MONTHS")
        val first = vm(handle)
        first.onRangeSelected(ChartRange.ONE_YEAR)
        runCurrent()
        val second = vm(handle)
        assertEquals(ChartRange.THREE_MONTHS, second.shown().chart.selectedRange)
        assertEquals(setOf(ITEM_SERIES_ID_ARG, ITEM_RANGE_ARG), handle.keys())
        assertEquals("THREE_MONTHS", handle.get<String>(ITEM_RANGE_ARG))
    }

    @Test
    fun `R-29 키가 틀림이 되면 BackToMain`() = runTest {
        setUp()
        val vm = vm("SPY")
        assertTrue(vm.uiState.value is ItemDetailUiState.Shown)
        keys.set(TWELVE_DATA, INVALID)
        runCurrent()
        assertEquals(ItemDetailUiState.BackToMain, vm.uiState.value)
    }

    @Test
    fun `R-29 받아 둔 값이 없고 받는 중이면(LOADING) BackToMain`() = runTest {
        repository.setStored(null, null)
        val wait = CompletableDeferred<Unit>()
        repository.fetchAnswer = { _, _ ->
            wait.await()
            FetchResult.Failure(DataFetchError.NO_CONNECTION)
        }
        setUp()
        refresher.refresh()
        runCurrent()
        assertTrue(refresher.state.value.isRefreshing)
        assertEquals(ItemDetailUiState.BackToMain, vm("SPY").uiState.value)
        wait.complete(Unit)
        runCurrent()
    }

    @Test
    fun `R-29 받기가 실패로 끝나면(FAILED) BackToMain`() = runTest {
        repository.setStored(null, null)
        repository.fetchAnswer = { _, _ -> FetchResult.Failure(DataFetchError.NO_CONNECTION) }
        setUp()
        refresher.refresh()
        runCurrent()
        assertTrue(refresher.state.value.lastFailure != null)
        assertEquals(ItemDetailUiState.BackToMain, vm("SPY").uiState.value)
    }

    @Test
    fun `R-31 계산 중이면 Calculating, 계산이 끝나면 Shown`() = runTest {
        val dispatcher = HeldDispatcher(StandardTestDispatcher(testScheduler))
        setUp(dispatcher)
        val vm = vm("SPY")
        assertEquals(
            ItemDetailUiState.Calculating(UiText(R.string.item_title_etf, listOf("SPY")), UiText(R.string.target_broad_market)),
            vm.uiState.value,
        )
        dispatcher.release()
        runCurrent()
        assertTrue(vm.uiState.value is ItemDetailUiState.Shown)
    }

    @Test
    fun `R-30 R-33 규칙에 없는 항목, 지금 값을 낼 수 없는 항목은 BackToMain`() = runTest {
        setUp()
        assertEquals(ItemDetailUiState.BackToMain, vm("XXX").uiState.value)
        repository.setStored(dataA().removeSeries("QQQ"), null)
        runCurrent()
        assertTrue(vm("SPY").uiState.value is ItemDetailUiState.Shown)
        assertEquals(ItemDetailUiState.BackToMain, vm("QQQ").uiState.value)
    }

    @Test
    fun `R-34 본문이나 값의 흐름을 받기 전에는 Undecided`() = runTest {
        val dispatcher = HeldDispatcher(StandardTestDispatcher(testScheduler))
        setUp(trailDispatcher = dispatcher)
        val vm = vm("SPY")
        assertEquals(ItemDetailUiState.Undecided, vm.uiState.value)
        dispatcher.release()
        runCurrent()
        assertTrue(vm.uiState.value is ItemDetailUiState.Shown)
    }

    @Test
    fun `R-20 화면을 연 동안 받기를 청하지 않는다`() = runTest {
        setUp()
        val vm = vm("SPY", "THREE_MONTHS")
        ChartRange.entries.forEach {
            vm.onRangeSelected(it)
            runCurrent()
        }
        assertTrue(repository.fetchCalls.isEmpty())
    }
}
