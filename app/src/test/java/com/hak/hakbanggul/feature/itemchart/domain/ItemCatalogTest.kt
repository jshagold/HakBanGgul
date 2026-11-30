package com.hak.hakbanggul.feature.itemchart.domain

import com.hak.hakbanggul.feature.marketmood.domain.DefaultMoodRules
import com.hak.hakbanggul.feature.marketmood.domain.ScoringRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// R-01 ItemCatalog (기본 규칙)
class ItemCatalogTest {

    private val rules = DefaultMoodRules.rules

    @Test
    fun `R-01 대상 열넷의 종가는 Etf이고 평균 일수가 규칙에서 온다`() {
        val expected = mapOf(
            "SPY" to "broad_market", "QQQ" to "nasdaq_100", "SMH" to "semiconductors", "XLK" to "technology",
            "XLF" to "financials", "XLE" to "energy", "XLV" to "health_care", "XLY" to "consumer_discretionary",
            "XLP" to "consumer_staples", "XLI" to "industrials", "XLB" to "materials", "XLU" to "utilities",
            "XLRE" to "real_estate", "XLC" to "communication_services",
        )
        expected.forEach { (seriesId, targetId) ->
            val kind = ItemCatalog.find(rules, seriesId)
            assertTrue(seriesId, kind is ItemKind.Etf)
            kind as ItemKind.Etf
            assertEquals(targetId, kind.target.id)
            assertEquals(50, kind.shortAverageDays)
            assertEquals(200, kind.longAverageDays)
            assertEquals(seriesId, kind.seriesId)
        }
    }

    @Test
    fun `R-01 채권 신호 둘`() {
        val curve = ItemCatalog.find(rules, "T10Y2Y") as ItemKind.BondSignal
        assertEquals(ScoringRule.HighIsGood(0.0, 0.5), curve.scoring)
        val spread = ItemCatalog.find(rules, "BAMLH0A0HYM2") as ItemKind.BondSignal
        assertEquals(ScoringRule.LowIsGood(4.0, 6.0), spread.scoring)
    }

    @Test
    fun `R-01 매매 판단의 시리즈 넷`() {
        assertEquals(365, (ItemCatalog.find(rules, "DFII10") as ItemKind.RealYield).yearAgoDays)
        assertTrue(ItemCatalog.find(rules, "DGS10") is ItemKind.Treasury10y)
        assertTrue(ItemCatalog.find(rules, "DFF") is ItemKind.PolicyRate)
        assertEquals(0.02, (ItemCatalog.find(rules, "CPIAUCSL") as ItemKind.Inflation).target, 0.0)
    }

    @Test
    fun `R-01 규칙에 없는 시리즈는 null`() {
        assertNull(ItemCatalog.find(rules, "XXX"))
        assertNull(ItemCatalog.find(rules, "BAA10Y"))
    }

    @Test
    fun `R-01 작은 평균 규칙의 SPY는 평균 일수 3과 5`() {
        val kind = ItemCatalog.find(ItemTestData.SMALL_RULES, "SPY") as ItemKind.Etf
        assertEquals(3, kind.shortAverageDays)
        assertEquals(5, kind.longAverageDays)
    }
}
