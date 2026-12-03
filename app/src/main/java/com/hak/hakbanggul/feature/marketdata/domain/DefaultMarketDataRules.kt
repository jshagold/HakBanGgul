package com.hak.hakbanggul.feature.marketdata.domain

import com.hak.hakbanggul.core.model.DataSource

// 용어: 시장 데이터의 기본 규칙
// 티커, FRED 시리즈 ID, 받는 기간, 여유 시간을 적는 곳은 여기 하나다. 다른 기능의 규칙은 이것에서 가져간다.
// 대상을 더할 때는 여기에 한 줄, `core/ui`의 TargetNames와 strings.xml에 이름을 더한다.
object DefaultMarketDataRules {

    private fun target(id: String, ticker: String) =
        MarketTarget(id, IndicatorSeries(DataSource.TWELVE_DATA, ticker, SeriesKind.DAILY_CLOSE))

    private fun fred(id: String, kind: SeriesKind, years: Int) =
        FredSeriesRule(IndicatorSeries(DataSource.FRED, id, kind), years)

    val rules = MarketDataRules(
        broadMarket = target("broad_market", "SPY"),
        sectors = listOf(
            target("nasdaq_100", "QQQ"),
            target("semiconductors", "SMH"),
            target("technology", "XLK"),
            target("financials", "XLF"),
            target("energy", "XLE"),
            target("health_care", "XLV"),
            target("consumer_discretionary", "XLY"),
            target("consumer_staples", "XLP"),
            target("industrials", "XLI"),
            target("materials", "XLB"),
            target("utilities", "XLU"),
            target("real_estate", "XLRE"),
            target("communication_services", "XLC"),
        ),
        closeFetchYears = 14,
        fredSeries = listOf(
            fred("T10Y2Y", SeriesKind.DAILY_VALUE, 6),
            fred("BAMLH0A0HYM2", SeriesKind.DAILY_VALUE, 6),
            fred("DFII10", SeriesKind.DAILY_VALUE, 11),
            fred("DGS10", SeriesKind.DAILY_VALUE, 6),
            fred("DFF", SeriesKind.DAILY_VALUE, 6),
            // 소비자물가는 그 달 1일의 날짜로 담는 달마다의 값이라, 장이 끝나지 않은 날 거르기(DAILY_CLOSE만)와 섞이지 않는다.
            fred("CPIAUCSL", SeriesKind.MONTHLY_VALUE, 6),
        ),
        closeGraceMinutes = 30,
    )
}
