package com.hak.hakbanggul.feature.marketdata.domain

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.core.model.DataSource
import java.time.Instant
import javax.inject.Inject

// 받을지 가르는 곳. 받기(RefreshMarketDataUseCase)와 받기 관리자(MarketDataRefresher)가 같은 것을 쓴다.
class FetchFreshness @Inject constructor() {

    // 규칙의 대상(targets() 순서) 가운데 최신이 아닌 대상. 대상의 종가 시리즈 ID로 본다.
    // 최신: 받아 둔 종가가 한 날이라도 있고, 받은 때가 있고, 받은 때가 now보다 뒤가 아니고, 받은 때가 가장 최근 장 마감 이후이고,
    // 받은 기간이 있고 규칙의 그 시리즈의 받는 기간 이상이다. 받은 종가의 마지막 날짜는 보지 않는다.
    fun staleTargets(
        rules: MarketDataRules,
        values: Map<String, List<DailyValue>>,
        // 용어: 마지막으로 받은 때
        fetchedAt: Map<String, Instant>,
        fetchedYears: Map<String, Int>,
        now: Instant,
    ): List<MarketTarget> {
        val latestClose = MarketCloseTimes.latestClose(now, rules.closeGraceMinutes)
        val yearsById = rules.fetchYearsById()
        return rules.targets().filterNot { target ->
            val id = target.closeSeries.seriesId
            val at = fetchedAt[id]
            // 용어: 최신
            val fresh = !values[id].isNullOrEmpty() && at != null && !at.isAfter(now) && !at.isBefore(latestClose) &&
                !isShort(fetchedYears[id], yearsById[id])
            fresh
        }
    }

    // 규칙의 FRED 시리즈 가운데 하나라도 받은 기간이 없거나 규칙의 받는 기간보다 짧으면 참. ETF는 보지 않는다.
    fun hasShortFredSeries(rules: MarketDataRules, fetchedYears: Map<String, Int>): Boolean =
        rules.fetchYearsBySeries()
            .filterKeys { it.source == DataSource.FRED }
            .any { (series, years) -> isShort(fetchedYears[series.seriesId], years) }

    // 짧게 받음: 받은 기간이 없거나 규칙의 받는 기간보다 작다. 규칙의 받는 기간을 줄이면 이미 받은 값은 짧지 않다.
    private fun isShort(fetchedYears: Int?, ruleYears: Int?): Boolean =
        fetchedYears == null || (ruleYears != null && fetchedYears < ruleYears)

    private fun MarketDataRules.fetchYearsById(): Map<String, Int> =
        fetchYearsBySeries().entries.associate { (series, years) -> series.seriesId to years }

    // 규칙의 FRED 시리즈마다의 받은 때 가운데 가장 이른 때. 하나라도 없으면 null이다.
    fun fredFetchedAt(rules: MarketDataRules, fetchedAt: Map<String, Instant>): Instant? {
        val ids = rules.fetchYearsBySeries().keys.filter { it.source == DataSource.FRED }.map { it.seriesId }
        val times = ids.map { fetchedAt[it] ?: return null }
        return times.minOrNull()
    }
}
