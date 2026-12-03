package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DataSource
import com.hak.hakbanggul.core.model.DataSource.FRED
import com.hak.hakbanggul.core.model.DataSource.TWELVE_DATA
import com.hak.hakbanggul.core.network.ApiKeyAvailability
import com.hak.hakbanggul.core.network.ApiKeyAvailability.AVAILABLE
import com.hak.hakbanggul.core.network.ApiKeyAvailability.INVALID
import com.hak.hakbanggul.core.network.ApiKeyAvailability.MISSING
import com.hak.hakbanggul.feature.marketdata.domain.RefreshFailure
import com.hak.hakbanggul.feature.marketdata.domain.RefreshState
import com.hak.hakbanggul.feature.marketmood.domain.MoodTestData.dataA
import com.hak.hakbanggul.feature.regime.domain.RegimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

// R-04, R-99, R-140, P-70 첫 화면의 본문
class MoodStatusTest {

    private val overview: MarketOverview = requireNotNull(
        MarketOverviewCalculator(MoodCalculator(RegimeCalculator(), ValuationCalculator()), RegimeCalculator(), ValuationCalculator())
            .assess(MoodTestData.RULES, dataA().build()),
    )
    private val calculating = MarketOverviewState.Calculating(MoodTestData.RULES)
    private val ready = MarketOverviewState.Ready(overview)
    private val readyNull = MarketOverviewState.Ready(null)

    private fun keys(twelveData: ApiKeyAvailability = AVAILABLE, fred: ApiKeyAvailability = AVAILABLE): Map<DataSource, ApiKeyAvailability> =
        mapOf(TWELVE_DATA to twelveData, FRED to fred)

    private fun refresh(isRefreshing: Boolean = false, failure: RefreshFailure? = null) = RefreshState(isRefreshing, failure)

    @Test
    fun `R-99 FRED 키가 없으면 계산 중이어도 키 안내`() {
        assertEquals(MoodStatus.KEY_GUIDE, MoodStatus.of(keys(fred = MISSING), calculating, refresh()))
    }

    @Test
    fun `R-99 Twelve Data 키가 틀림이면 한 벌이 있어도 키 안내`() {
        assertEquals(MoodStatus.KEY_GUIDE, MoodStatus.of(keys(twelveData = INVALID), ready, refresh()))
    }

    @Test
    fun `R-04 계산 중이면 받는 중이든 실패든 계산 중`() {
        assertEquals(MoodStatus.CALCULATING, MoodStatus.of(keys(), calculating, refresh(isRefreshing = true)))
        assertEquals(MoodStatus.CALCULATING, MoodStatus.of(keys(), calculating, refresh(failure = RefreshFailure.NO_CONNECTION)))
    }

    @Test
    fun `R-140 한 벌이 있으면 실패가 있어도 판정`() {
        assertEquals(MoodStatus.ASSESSMENT, MoodStatus.of(keys(), ready, refresh(failure = RefreshFailure.RATE_LIMITED)))
    }

    @Test
    fun `R-140 한 벌이 없으면 받는 중이거나 실패가 없으면 받는 중, 실패면 받지 못함`() {
        assertEquals(MoodStatus.LOADING, MoodStatus.of(keys(), readyNull, refresh(isRefreshing = true)))
        assertEquals(MoodStatus.LOADING, MoodStatus.of(keys(), readyNull, refresh()))
        assertEquals(MoodStatus.FAILED, MoodStatus.of(keys(), readyNull, refresh(failure = RefreshFailure.OTHER)))
    }

    // R-36의 쓰는 쪽 (시장 분위기 Specify Q-73): 앱이 켜진 뒤 끝난 받기가 있음

    private fun finished(isRefreshing: Boolean = false, failure: RefreshFailure? = null) =
        RefreshState(isRefreshing, failure, hasFinishedRefresh = true)

    @Test
    fun `R-36 판정이 없고 받는 중이 아니며 실패가 없어도 끝난 받기가 있으면 받지 못함`() {
        assertEquals(MoodStatus.FAILED, MoodStatus.of(keys(), readyNull, finished()))
    }

    @Test
    fun `R-36 판정이 없고 받는 중이 아니며 실패가 없고 끝난 받기가 없으면 받는 중`() {
        assertEquals(MoodStatus.LOADING, MoodStatus.of(keys(), readyNull, refresh()))
    }

    @Test
    fun `R-36 받는 중이면 끝난 받기가 있든 없든 받는 중`() {
        assertEquals(MoodStatus.LOADING, MoodStatus.of(keys(), readyNull, finished(isRefreshing = true)))
        assertEquals(MoodStatus.LOADING, MoodStatus.of(keys(), readyNull, refresh(isRefreshing = true)))
    }

    @Test
    fun `R-36 가장 최근 실패가 있고 받는 중이 아니면 받지 못함`() {
        assertEquals(MoodStatus.FAILED, MoodStatus.of(keys(), readyNull, refresh(failure = RefreshFailure.NO_CONNECTION)))
        assertEquals(MoodStatus.FAILED, MoodStatus.of(keys(), readyNull, finished(failure = RefreshFailure.NO_CONNECTION)))
    }

    @Test
    fun `R-140 키 맵이 비어 있고 한 벌이 있으면 판정`() {
        assertEquals(MoodStatus.ASSESSMENT, MoodStatus.of(emptyMap(), ready, refresh()))
    }

    @Test
    fun `R-99 returnsToMain은 키 안내, 받는 중, 받지 못함만 참`() {
        assertEquals(
            listOf(true, false, false, true, true),
            listOf(MoodStatus.KEY_GUIDE, MoodStatus.CALCULATING, MoodStatus.ASSESSMENT, MoodStatus.LOADING, MoodStatus.FAILED)
                .map { it.returnsToMain },
        )
    }
}
