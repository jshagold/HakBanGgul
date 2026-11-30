package com.hak.hakbanggul.feature.itemchart.presentation

import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.TargetNames
import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.core.ui.chart.ChartColor
import com.hak.hakbanggul.core.ui.chart.ChartLegendItem
import com.hak.hakbanggul.core.ui.chart.ChartLegendKind
import com.hak.hakbanggul.feature.itemchart.domain.ItemCurrentValue
import com.hak.hakbanggul.feature.itemchart.domain.ItemKind
import com.hak.hakbanggul.feature.marketmood.domain.MoodRules
import com.hak.hakbanggul.feature.marketmood.domain.PeriodLength
import com.hak.hakbanggul.feature.marketmood.domain.PeriodUnit
import com.hak.hakbanggul.feature.marketmood.domain.ScoringRule

// 항목 하나의 문구. 일수, 기간, 기준 숫자, 목표는 규칙의 값을 끼운 것이다.
data class ItemTexts(
    // 위쪽 줄의 이름과 그 옆 작은 글(없을 수 있음)
    val title: UiText,
    val subtitle: UiText?,
    // 지금 값의 단위(ETF만 "달러")
    val unit: UiText?,
    // 차트 카드의 작은 글, 숫자 설명 세 줄, 범례
    val chartSubtitle: UiText,
    val explanations: List<UiText>,
    val legend: List<ChartLegendItem>,
    // 말풍선의 줄 이름: 주 선, (ETF만) 짧은 평균, 긴 평균
    val lineName: UiText,
    val shortAverageName: UiText?,
    val longAverageName: UiText?,
    // 값 없음 까닭 줄 뒤에 FRED가 최근 3년치만 준다는 말을 붙이는지(하이일드 스프레드만)
    val fredLimitNote: Boolean,
)

// 항목마다의 문구를 고른다. Etf, RealYield, Treasury10y, PolicyRate, Inflation은 종류로, BondSignal은 시리즈 ID로 고른다.
// 문구가 없는 채권 신호 시리즈 ID면 null이고, 그 항목은 찾지 못한 것으로 본다.
class ItemLabels(private val formatter: ItemTextFormatter) {

    fun texts(kind: ItemKind, rules: MoodRules): ItemTexts? = when (kind) {
        is ItemKind.Etf -> etf(kind, rules)
        is ItemKind.BondSignal -> when (kind.seriesId) {
            YIELD_CURVE_ID -> (kind.scoring as? ScoringRule.HighIsGood)?.let { yieldCurve(kind, it) }
            HIGH_YIELD_ID -> (kind.scoring as? ScoringRule.LowIsGood)?.let { highYield(it) }
            else -> null
        }
        is ItemKind.RealYield -> fred(
            kind,
            R.string.item_title_real_yield,
            listOf(
                UiText(R.string.item_explain_real_yield_axis),
                UiText(R.string.item_explain_real_yield_meaning),
                UiText(R.string.item_explain_real_yield_score, listOf(periodName(rules.valuation.mainPeriod().length))),
            ),
        )
        is ItemKind.Treasury10y -> fred(
            kind,
            R.string.item_title_treasury,
            listOf(
                UiText(R.string.item_explain_treasury_axis),
                UiText(R.string.item_explain_treasury_meaning),
                UiText(R.string.item_explain_not_judged),
            ),
        )
        is ItemKind.PolicyRate -> fred(
            kind,
            R.string.item_title_policy_rate,
            listOf(
                UiText(R.string.item_explain_policy_rate_axis),
                UiText(R.string.item_explain_policy_rate_meaning),
                UiText(R.string.item_explain_not_judged),
            ),
        )
        is ItemKind.Inflation -> inflation(kind)
    }

    // 지금 값 아래 한 줄. 문구가 없는 항목이면 null, ETF의 평균이 둘 다 없으면 null이다.
    fun description(kind: ItemKind, current: ItemCurrentValue): UiText? = when (kind) {
        is ItemKind.Etf -> {
            val parts = listOfNotNull(
                current.shortAverage?.let { UiText(R.string.item_desc_average, listOf(kind.shortAverageDays, formatter.value(kind, it))) },
                current.longAverage?.let { UiText(R.string.item_desc_average, listOf(kind.longAverageDays, formatter.value(kind, it))) },
            )
            when (parts.size) {
                2 -> UiText(R.string.item_desc_join, parts)
                1 -> parts.single()
                else -> null
            }
        }
        is ItemKind.BondSignal -> when (val scoring = kind.scoring) {
            is ScoringRule.HighIsGood -> UiText(
                R.string.item_desc_yield_curve,
                listOf(formatter.ruleNumber(scoring.plusFrom, signed = true), formatter.ruleNumber(scoring.zeroFrom, signed = true)),
            )
            is ScoringRule.LowIsGood -> UiText(
                R.string.item_desc_high_yield,
                listOf(formatter.ruleNumber(scoring.plusBelow, signed = false), formatter.ruleNumber(scoring.minusAbove, signed = false)),
            )
            else -> null
        }
        is ItemKind.RealYield -> current.yearChange?.let { change ->
            if (formatter.roundsToZeroPercentPoint(change)) {
                UiText(R.string.item_desc_real_yield_same)
            } else {
                UiText(R.string.item_desc_real_yield_change, listOf(formatter.signedPercentPoint(change)))
            }
        }
        is ItemKind.Treasury10y -> UiText(R.string.item_desc_treasury)
        is ItemKind.PolicyRate -> UiText(R.string.item_desc_policy_rate)
        is ItemKind.Inflation -> UiText(
            R.string.item_desc_inflation,
            listOf(formatter.targetPercent(kind.target), formatter.inflationGap(current.value, kind.target)),
        )
    }

    private fun etf(kind: ItemKind.Etf, rules: MoodRules): ItemTexts? {
        // 장세 주식 묶음의 평균 대비 항목의 기준(비율)
        val averageBand = rules.regime.groups.flatMap { it.indicators }
            .firstNotNullOfOrNull { it.scoring as? ScoringRule.AboveAverage }?.averageBand ?: return null
        val symbol = kind.seriesId
        val band = formatter.targetPercent(averageBand)
        return ItemTexts(
            title = UiText(R.string.item_title_etf, listOf(symbol)),
            subtitle = TargetNames.nameRes(kind.target.id)?.let { UiText(it) },
            unit = UiText(R.string.item_unit_dollar),
            chartSubtitle = UiText(R.string.item_chart_subtitle_etf),
            explanations = listOf(
                UiText(R.string.item_explain_etf_axis, listOf(symbol)),
                UiText(R.string.item_explain_etf_regime, listOf(kind.shortAverageDays, band)),
                UiText(R.string.item_explain_etf_price, listOf(kind.longAverageDays)),
            ),
            legend = listOf(
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, UiText(R.string.item_legend_close)),
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.AVERAGE_SHORT, UiText(R.string.item_legend_short_average, listOf(kind.shortAverageDays))),
                ChartLegendItem(ChartLegendKind.REFERENCE, ChartColor.AVERAGE_LONG, UiText(R.string.item_legend_long_average, listOf(kind.longAverageDays))),
            ),
            lineName = UiText(R.string.item_legend_close),
            shortAverageName = UiText(R.string.item_line_average, listOf(kind.shortAverageDays)),
            longAverageName = UiText(R.string.item_line_average, listOf(kind.longAverageDays)),
            fredLimitNote = false,
        )
    }

    private fun yieldCurve(kind: ItemKind.BondSignal, scoring: ScoringRule.HighIsGood): ItemTexts {
        val plusFrom = formatter.ruleNumber(scoring.plusFrom, signed = true)
        val zeroFrom = formatter.ruleNumber(scoring.zeroFrom, signed = true)
        val name = UiText(R.string.item_title_yield_curve)
        return ItemTexts(
            title = name,
            subtitle = UiText(R.string.item_series_id, listOf(kind.seriesId)),
            unit = null,
            chartSubtitle = UiText(R.string.item_chart_subtitle_daily),
            explanations = listOf(
                UiText(R.string.item_explain_yield_curve_axis),
                UiText(R.string.item_explain_yield_curve_meaning),
                UiText(R.string.item_explain_yield_curve_lines, listOf(plusFrom, zeroFrom)),
            ),
            legend = listOf(
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, name),
                ChartLegendItem(ChartLegendKind.REFERENCE, null, UiText(R.string.item_legend_boundaries_point, listOf(zeroFrom, plusFrom))),
            ),
            lineName = name,
            shortAverageName = null,
            longAverageName = null,
            fredLimitNote = false,
        )
    }

    // 하이일드 스프레드는 위쪽 줄에 옆 글이 없다.
    private fun highYield(scoring: ScoringRule.LowIsGood): ItemTexts {
        val plusBelow = formatter.ruleNumber(scoring.plusBelow, signed = false)
        val minusAbove = formatter.ruleNumber(scoring.minusAbove, signed = false)
        val name = UiText(R.string.item_title_high_yield)
        return ItemTexts(
            title = name,
            subtitle = null,
            unit = null,
            chartSubtitle = UiText(R.string.item_chart_subtitle_daily),
            explanations = listOf(
                UiText(R.string.item_explain_high_yield_axis),
                UiText(R.string.item_explain_high_yield_meaning),
                UiText(R.string.item_explain_high_yield_lines, listOf(plusBelow, minusAbove)),
            ),
            legend = listOf(
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, name),
                ChartLegendItem(ChartLegendKind.REFERENCE, null, UiText(R.string.item_legend_boundaries_percent, listOf(plusBelow, minusAbove))),
            ),
            lineName = name,
            shortAverageName = null,
            longAverageName = null,
            fredLimitNote = true,
        )
    }

    // 실질금리, 10년물 국채, 기준금리: 선 하나, 점선 없음
    private fun fred(kind: ItemKind, titleRes: Int, explanations: List<UiText>): ItemTexts {
        val name = UiText(titleRes)
        return ItemTexts(
            title = name,
            subtitle = UiText(R.string.item_series_id, listOf(kind.seriesId)),
            unit = null,
            chartSubtitle = UiText(R.string.item_chart_subtitle_daily),
            explanations = explanations,
            legend = listOf(ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, name)),
            lineName = name,
            shortAverageName = null,
            longAverageName = null,
            fredLimitNote = false,
        )
    }

    private fun inflation(kind: ItemKind.Inflation): ItemTexts {
        val name = UiText(R.string.item_title_inflation)
        val target = formatter.targetPercent(kind.target)
        return ItemTexts(
            title = name,
            subtitle = UiText(R.string.item_series_id, listOf(kind.seriesId)),
            unit = null,
            chartSubtitle = UiText(R.string.item_chart_subtitle_monthly),
            explanations = listOf(
                UiText(R.string.item_explain_inflation_axis),
                UiText(R.string.item_explain_inflation_target, listOf(target)),
                UiText(R.string.item_explain_inflation_meaning),
            ),
            legend = listOf(
                ChartLegendItem(ChartLegendKind.LINE, ChartColor.LINE, name),
                ChartLegendItem(ChartLegendKind.REFERENCE, null, UiText(R.string.item_legend_target, listOf(target))),
            ),
            lineName = name,
            shortAverageName = null,
            longAverageName = null,
            fredLimitNote = false,
        )
    }

    // 기간의 이름. "3개월", "2년"
    private fun periodName(length: PeriodLength): UiText = UiText(
        when (length.unit) {
            PeriodUnit.MONTHS -> R.string.period_months
            PeriodUnit.YEARS -> R.string.period_years
        },
        listOf(length.amount),
    )

    private companion object {
        // 문구가 있는 채권 신호 시리즈
        const val YIELD_CURVE_ID = "T10Y2Y"
        const val HIGH_YIELD_ID = "BAMLH0A0HYM2"
    }
}
