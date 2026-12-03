package com.hak.hakbanggul.feature.marketdata.domain

// 용어: 시장 데이터
// 학반꿀이 쓰는 시장 값(대상 ETF의 일 종가와 FRED 시리즈)을 어느 출처에서, 언제, 얼마나 받아 기기에 둘지 정하는 기능.

// 용어: 시장 데이터의 규칙
// 무엇을 얼마나 받을지의 규칙. 코드가 아니라 데이터로 둔다. 목록의 순서가 화면의 순서다.
data class MarketDataRules(
    // 전체 시장
    val broadMarket: MarketTarget,
    // 섹터. 이 순서가 화면의 순서다.
    val sectors: List<MarketTarget>,
    // 용어: 받는 기간
    // 대상의 종가의 받는 기간(해)
    val closeFetchYears: Int,
    // FRED 시리즈와 그 받는 기간. 이 순서로 받는다.
    val fredSeries: List<FredSeriesRule>,
    // 용어: 여유 시간
    // 장 마감(미국 동부 오후 4시) 뒤 출처에 그날 종가가 실리기까지 두는 여유(분). 장 마감의 때를 내는 데만 쓴다.
    val closeGraceMinutes: Int,
) {
    // 전체 시장, 그 뒤 섹터 순서
    fun targets(): List<MarketTarget> = listOf(broadMarket) + sectors

    fun target(id: String): MarketTarget? = targets().firstOrNull { it.id == id }

    // FRED 시리즈를 시리즈 ID로 찾는다.
    fun series(id: String): IndicatorSeries? = fredSeries.firstOrNull { it.series.seriesId == id }?.series

    // 받을 시리즈마다 받는 기간(해). 시리즈 ID가 같은 시리즈가 여럿이면 처음 나온 것 하나만 두고 그중 긴 기간을 쓴다.
    // 순서는 대상의 종가(targets() 순서) → fredSeries의 순서다.
    fun fetchYearsBySeries(): Map<IndicatorSeries, Int> {
        val entries = buildList {
            targets().forEach { add(it.closeSeries to closeFetchYears) }
            fredSeries.forEach { add(it.series to it.fetchYears) }
        }
        val seriesById = LinkedHashMap<String, IndicatorSeries>()
        val yearsById = HashMap<String, Int>()
        for ((series, years) in entries) {
            seriesById.putIfAbsent(series.seriesId, series)
            yearsById[series.seriesId] = maxOf(yearsById[series.seriesId] ?: years, years)
        }
        return seriesById.entries.associate { (id, series) -> series to yearsById.getValue(id) }
    }
}

// 용어: FRED 시리즈의 받는 규칙
data class FredSeriesRule(
    val series: IndicatorSeries,
    // 받는 기간(해)
    val fetchYears: Int,
)
