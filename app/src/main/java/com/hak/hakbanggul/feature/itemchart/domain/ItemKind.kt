package com.hak.hakbanggul.feature.itemchart.domain

import com.hak.hakbanggul.feature.marketmood.domain.IndicatorSeries
import com.hak.hakbanggul.feature.marketmood.domain.MarketTarget
import com.hak.hakbanggul.feature.marketmood.domain.ScoringRule

// 용어: 항목의 종류
// 항목 하나의 종류와 그 항목을 그리는 데 드는 규칙 값. 규칙(MoodRules)에서의 자리로 가른다(ItemCatalog).
sealed interface ItemKind {
    // 그 항목의 시리즈 ID(ETF 기호 또는 FRED 시리즈 ID)
    val seriesId: String

    // 대상의 ETF 종가. 짧은 평균 일수는 장세 메인 기간의 평균 일수, 긴 평균 일수는 매매 판단의 짧은 평균 일수다.
    data class Etf(val target: MarketTarget, val shortAverageDays: Int, val longAverageDays: Int) : ItemKind {
        override val seriesId: String get() = target.closeSeries.seriesId
    }

    // 장세의 채권 신호 항목. scoring은 그 항목의 점수 기준(HighIsGood 또는 LowIsGood)이다.
    data class BondSignal(val series: IndicatorSeries, val scoring: ScoringRule) : ItemKind {
        override val seriesId: String get() = series.seriesId
    }

    // 실질금리. yearAgoDays는 1년 전으로 보는 날 수(달력)다.
    data class RealYield(val series: IndicatorSeries, val yearAgoDays: Int) : ItemKind {
        override val seriesId: String get() = series.seriesId
    }

    data class Treasury10y(val series: IndicatorSeries) : ItemKind {
        override val seriesId: String get() = series.seriesId
    }

    data class PolicyRate(val series: IndicatorSeries) : ItemKind {
        override val seriesId: String get() = series.seriesId
    }

    // 물가. target은 물가 목표(비율, 0.02)다.
    data class Inflation(val series: IndicatorSeries, val target: Double) : ItemKind {
        override val seriesId: String get() = series.seriesId
    }
}
