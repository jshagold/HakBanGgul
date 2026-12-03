package com.hak.hakbanggul.feature.marketdata.domain

import com.hak.hakbanggul.core.model.DataSource.FRED
import com.hak.hakbanggul.core.model.DataSource.TWELVE_DATA
import org.junit.Assert.assertEquals
import org.junit.Test

// 시장 데이터의 규칙과 기본 규칙. 시장 분위기의 MoodRulesTest에서 옮겼다.
class MarketDataRulesTest {

    private val rules = DefaultMarketDataRules.rules

    private fun close(ticker: String) = IndicatorSeries(TWELVE_DATA, ticker, SeriesKind.DAILY_CLOSE)

    // R-07

    @Test
    fun `R-07 전체 시장과 섹터 열셋이 그 순서로 있고 모두 TWELVE_DATA, DAILY_CLOSE`() {
        assertEquals(MarketTarget("broad_market", close("SPY")), rules.broadMarket)
        assertEquals(
            listOf(
                "nasdaq_100" to "QQQ",
                "semiconductors" to "SMH",
                "technology" to "XLK",
                "financials" to "XLF",
                "energy" to "XLE",
                "health_care" to "XLV",
                "consumer_discretionary" to "XLY",
                "consumer_staples" to "XLP",
                "industrials" to "XLI",
                "materials" to "XLB",
                "utilities" to "XLU",
                "real_estate" to "XLRE",
                "communication_services" to "XLC",
            ).map { (id, ticker) -> MarketTarget(id, close(ticker)) },
            rules.sectors,
        )
        assertEquals(listOf(rules.broadMarket) + rules.sectors, rules.targets())
        assertEquals(rules.sectors[1], rules.target("semiconductors"))
        assertEquals(null, rules.target("unknown"))
    }

    // R-13 장 마감의 여유 시간

    @Test
    fun `R-13 기본 규칙의 장 마감 여유 시간은 30분이다`() {
        assertEquals(30, rules.closeGraceMinutes)
    }

    // R-12 시리즈마다의 받는 기간

    @Test
    fun `R-12 기본 규칙의 시리즈마다 받는 기간은 스무 개이고 이 순서다`() {
        val result = rules.fetchYearsBySeries().entries.map { it.key.seriesId to it.value }
        val closes = listOf("SPY", "QQQ", "SMH", "XLK", "XLF", "XLE", "XLV", "XLY", "XLP", "XLI", "XLB", "XLU", "XLRE", "XLC")
        assertEquals(
            closes.map { it to 14 } + listOf(
                "T10Y2Y" to 6,
                "BAMLH0A0HYM2" to 6,
                "DFII10" to 11,
                "DGS10" to 6,
                "DFF" to 6,
                "CPIAUCSL" to 6,
            ),
            result,
        )
    }

    @Test
    fun `R-12 기본 규칙의 FRED 시리즈의 받는 기간은 실질금리 말고 6년이다`() {
        val years = rules.fredSeries.associate { it.series.seriesId to it.fetchYears }
        assertEquals(listOf(6, 6, 6, 6, 6), (years - "DFII10").values.toList())
    }

    @Test
    fun `R-12 대상의 받는 기간이 1이면 종가 열넷은 모두 1이다`() {
        val changed = rules.copy(closeFetchYears = 1)
        val result = changed.fetchYearsBySeries().entries.associate { it.key.seriesId to it.value }
        assertEquals(20, result.size)
        changed.targets().forEach { assertEquals(it.id, 1, result[it.closeSeries.seriesId]) }
    }

    // series(id), FRED 시리즈의 출처와 종류

    @Test
    fun `R-12 FRED 시리즈는 모두 FRED이고 소비자물가만 달마다의 값이며 series(id)로 찾는다`() {
        assertEquals(
            listOf(
                "T10Y2Y" to SeriesKind.DAILY_VALUE,
                "BAMLH0A0HYM2" to SeriesKind.DAILY_VALUE,
                "DFII10" to SeriesKind.DAILY_VALUE,
                "DGS10" to SeriesKind.DAILY_VALUE,
                "DFF" to SeriesKind.DAILY_VALUE,
                "CPIAUCSL" to SeriesKind.MONTHLY_VALUE,
            ),
            rules.fredSeries.map { it.series.seriesId to it.series.kind },
        )
        assertEquals(listOf(FRED), rules.fredSeries.map { it.series.source }.distinct())
        assertEquals(IndicatorSeries(FRED, "DFII10", SeriesKind.DAILY_VALUE), rules.series("DFII10"))
        assertEquals(null, rules.series("SPY"))
    }

    @Test
    fun `R-12 시리즈 ID가 같은 것이 여럿이면 처음 나온 것 하나만 두고 그중 긴 기간을 쓴다`() {
        val changed = rules.copy(fredSeries = rules.fredSeries + FredSeriesRule(IndicatorSeries(FRED, "T10Y2Y", SeriesKind.DAILY_VALUE), 9))
        val result = changed.fetchYearsBySeries().entries.map { it.key.seriesId to it.value }
        assertEquals(20, result.size)
        assertEquals("T10Y2Y" to 9, result[14])
    }
}
