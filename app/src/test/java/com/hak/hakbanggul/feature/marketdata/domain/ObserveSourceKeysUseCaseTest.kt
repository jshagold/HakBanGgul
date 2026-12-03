package com.hak.hakbanggul.feature.marketdata.domain

import com.hak.hakbanggul.core.model.DataSource.FRED
import com.hak.hakbanggul.core.model.DataSource.TWELVE_DATA
import com.hak.hakbanggul.core.network.ApiKeyAvailability.AVAILABLE
import com.hak.hakbanggul.core.network.FakeApiKeyProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveSourceKeysUseCaseTest {

    // R-15 규칙이 쓰는 출처

    @Test
    fun `R-15 장세 항목의 FRED 시리즈를 빼도 매매 판단의 FRED 시리즈가 있으면 두 출처가 순서대로 나온다`() = runTest {
        val base = DefaultMarketDataRules.rules
        // 장세의 채권 신호 항목이 쓰는 FRED 시리즈(T10Y2Y, BAMLH0A0HYM2)를 빼 매매 판단의 FRED 시리즈만 남긴다.
        val rules = base.copy(fredSeries = base.fredSeries.filter { it.series.seriesId !in setOf("T10Y2Y", "BAMLH0A0HYM2") })
        assertEquals(listOf("DFII10", "DGS10", "DFF", "CPIAUCSL"), rules.fredSeries.map { it.series.seriesId })
        val useCase = ObserveSourceKeysUseCase(
            FakeMarketDataRulesRepository(rules),
            FakeApiKeyProvider(mapOf(TWELVE_DATA to AVAILABLE, FRED to AVAILABLE)),
        )

        val result = useCase().first()

        assertEquals(listOf(TWELVE_DATA, FRED), result.keys.toList())
        assertEquals(listOf(AVAILABLE, AVAILABLE), result.values.toList())
    }
}
