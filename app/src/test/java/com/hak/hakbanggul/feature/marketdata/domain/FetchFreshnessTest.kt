package com.hak.hakbanggul.feature.marketdata.domain

import com.hak.hakbanggul.feature.marketdata.domain.MarketDataTestData.dataA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

// 지금 2026-11-24T01:00:00Z, 시험용 규칙(여유 30분), 받아 둔 값 데이터 A
class FetchFreshnessTest {

    private val freshness = FetchFreshness()
    private val now = Instant.parse("2026-11-24T01:00:00Z")
    private val rules = MarketDataTestData.RULES
    private val etfs = listOf("SPY", "QQQ", "SMH", "XLK")
    private val fresh = Instant.parse("2026-11-23T22:00:00Z")

    private fun t(text: String) = Instant.parse(text)

    private fun stale(
        fetchedAt: Map<String, Instant>,
        values: MarketDataTestData.Builder = dataA(),
        now: Instant = this.now,
        rules: MarketDataRules = this.rules,
        fetchedYears: Map<String, Int> = etfs.associateWith { 14 },
    ): List<String> = freshness.staleTargets(rules, values.build(), fetchedAt, fetchedYears, now).map { it.closeSeries.seriesId }

    private fun allAt(at: Instant) = etfs.associateWith { at }

    // R-13 staleTargets

    @Test
    fun `R-13 넷 모두 장 마감 뒤에 받았으면 빈 목록`() {
        assertEquals(emptyList<String>(), stale(allAt(fresh)))
    }

    @Test
    fun `R-13 SPY만 장 마감 1초 전이면 SPY, 꼭 장 마감이면 빈 목록`() {
        assertEquals(listOf("SPY"), stale(allAt(fresh) + ("SPY" to t("2026-11-23T21:29:59Z"))))
        assertEquals(emptyList<String>(), stale(allAt(fresh) + ("SPY" to t("2026-11-23T21:30:00Z"))))
    }

    @Test
    fun `R-13 XLK의 받은 때가 없거나 받아 둔 XLK 값이 없으면 XLK`() {
        assertEquals(listOf("XLK"), stale(allAt(fresh) - "XLK"))
        assertEquals(listOf("XLK"), stale(allAt(fresh), dataA().removeSeries("XLK")))
    }

    @Test
    fun `R-13 받은 때가 지금보다 뒤면 최신이 아니다`() {
        assertEquals(listOf("QQQ"), stale(allAt(fresh) + ("QQQ" to t("2026-11-24T01:00:01Z"))))
    }

    @Test
    fun `R-13 받은 때가 하나도 없으면 넷 모두 규칙의 순서로`() {
        assertEquals(listOf("SPY", "QQQ", "SMH", "XLK"), stale(emptyMap()))
    }

    @Test
    fun `R-13 일요일에는 금요일 장 마감으로 가른다`() {
        val sunday = t("2026-11-29T15:00:00Z")
        assertEquals(emptyList<String>(), stale(allAt(t("2026-11-27T21:31:00Z")), now = sunday))
        assertEquals(etfs, stale(allAt(t("2026-11-27T21:00:00Z")), now = sunday))
    }

    @Test
    fun `R-13 여유는 규칙의 것을 쓴다`() {
        val at = allAt(t("2026-11-23T21:10:00Z"))
        assertEquals(emptyList<String>(), stale(at, rules = rules.copy(closeGraceMinutes = 0)))
        assertEquals(etfs, stale(at))
    }

    @Test
    fun `R-13 받은 종가의 마지막 날짜로 가르지 않는다`() {
        val values = dataA().truncateAfter("SPY", MarketDataTestData.date("2026-11-20"))
        assertEquals(emptyList<String>(), stale(allAt(fresh), values))
    }

    // R-14, P-26 fredFetchedAt

    private val fredIds = listOf(MarketDataTestData.YIELD_CURVE, MarketDataTestData.HIGH_YIELD) + MarketDataTestData.VALUATION_SERIES

    @Test
    fun `R-14 FRED 시리즈의 받은 때 가운데 가장 이른 때이고 ETF는 보지 않는다`() {
        val t1 = t("2026-11-23T23:00:00Z")
        val t0 = t("2026-11-23T20:00:00Z")
        val fetchedAt = fredIds.associateWith { t1 } + (MarketDataTestData.POLICY_RATE to t0) + ("SPY" to t("2026-11-23T19:00:00Z"))
        assertEquals(t0, freshness.fredFetchedAt(rules, fetchedAt))
    }

    @Test
    fun `R-14 FRED 시리즈 하나라도 받은 때가 없으면 null`() {
        val fetchedAt = fredIds.associateWith { t("2026-11-23T23:00:00Z") } - MarketDataTestData.CONSUMER_PRICE
        assertNull(freshness.fredFetchedAt(rules, fetchedAt))
    }

    // 시장 분위기 버전업-006: 받은 기간 (R-13, R-15, P-30)

    private fun years(vararg pairs: Pair<String, Int>) = etfs.associateWith { 14 } + pairs

    @Test
    fun `R-15 받은 기간이 넷 모두 14면 빈 목록`() {
        assertEquals(emptyList<String>(), stale(allAt(fresh), fetchedYears = years()))
    }

    @Test
    fun `R-15 SPY의 받은 기간이 없거나 13이면 SPY, 15면 빈 목록`() {
        assertEquals(listOf("SPY"), stale(allAt(fresh), fetchedYears = years() - "SPY"))
        assertEquals(listOf("SPY"), stale(allAt(fresh), fetchedYears = years("SPY" to 13)))
        assertEquals(emptyList<String>(), stale(allAt(fresh), fetchedYears = years("SPY" to 15)))
    }

    @Test
    fun `R-15 받은 기간이 하나도 없거나 맵이 비면 넷 모두`() {
        assertEquals(etfs, stale(allAt(fresh), fetchedYears = mapOf("DFII10" to 11)))
        assertEquals(etfs, stale(allAt(fresh), fetchedYears = emptyMap()))
    }

    @Test
    fun `P-30 규칙의 받는 기간을 줄이면 이미 받은 값은 짧지 않다`() {
        val shorter = rules.copy(closeFetchYears = 10)
        assertEquals(emptyList<String>(), stale(allAt(fresh), rules = shorter, fetchedYears = etfs.associateWith { 14 }))
        assertEquals(emptyList<String>(), stale(allAt(fresh), rules = shorter, fetchedYears = etfs.associateWith { 10 }))
        assertEquals(etfs, stale(allAt(fresh), rules = shorter, fetchedYears = etfs.associateWith { 9 }))
    }

    // R-02, R-15 hasShortFredSeries

    private val fullFred = mapOf(
        MarketDataTestData.YIELD_CURVE to 6,
        MarketDataTestData.HIGH_YIELD to 6,
        MarketDataTestData.REAL_YIELD to 11,
        MarketDataTestData.TREASURY_10Y to 6,
        MarketDataTestData.POLICY_RATE to 6,
        MarketDataTestData.CONSUMER_PRICE to 6,
    )

    @Test
    fun `R-15 FRED 여섯이 다 받은 기간이면 거짓`() {
        assertEquals(false, freshness.hasShortFredSeries(rules, fullFred))
    }

    @Test
    fun `R-15 DFII10만 10이면 참, 11이나 12면 거짓`() {
        assertEquals(true, freshness.hasShortFredSeries(rules, fullFred + (MarketDataTestData.REAL_YIELD to 10)))
        assertEquals(false, freshness.hasShortFredSeries(rules, fullFred + (MarketDataTestData.REAL_YIELD to 11)))
        assertEquals(false, freshness.hasShortFredSeries(rules, fullFred + (MarketDataTestData.REAL_YIELD to 12)))
    }

    @Test
    fun `R-15 CPIAUCSL만 5이거나 T10Y2Y가 없거나 맵이 비면 참`() {
        assertEquals(true, freshness.hasShortFredSeries(rules, fullFred + (MarketDataTestData.CONSUMER_PRICE to 5)))
        assertEquals(true, freshness.hasShortFredSeries(rules, fullFred - MarketDataTestData.YIELD_CURVE))
        assertEquals(true, freshness.hasShortFredSeries(rules, emptyMap()))
    }

    @Test
    fun `R-02 ETF의 받은 기간은 보지 않는다`() {
        assertEquals(false, freshness.hasShortFredSeries(rules, fullFred))
        assertEquals(false, freshness.hasShortFredSeries(rules, fullFred + ("SPY" to 9)))
    }
}
