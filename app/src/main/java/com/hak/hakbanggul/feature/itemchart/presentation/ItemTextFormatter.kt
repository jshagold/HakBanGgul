package com.hak.hakbanggul.feature.itemchart.presentation

import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.feature.itemchart.domain.ItemKind
import com.hak.hakbanggul.feature.marketmood.domain.ScoringRule
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

// 항목 상세의 숫자와 날짜를 화면의 글로 바꾼다. Android에 기대지 않는다.
// 반올림은 시장 분위기의 MoodTextFormatter와 같다: 십진 표기 기준 사사오입, 음수 부호는 하이픈, 0에는 부호 없음.
// 시장 분위기의 코드는 쓰지 않고 이 기능 안에 둔다.
class ItemTextFormatter {

    // 지금 값과 말풍선의 값. Etf는 "718.78", 장단기 금리차(HighIsGood)는 "+0.28%p", 그 밖의 금리는 "3.63%", 물가는 "3.7%"
    fun value(kind: ItemKind, value: Double): String = when (kind) {
        is ItemKind.Etf -> round(value, 2).toPlainString()
        is ItemKind.BondSignal -> if (kind.scoring is ScoringRule.HighIsGood) signedPercentPoint(value) else percent(value)
        is ItemKind.RealYield, is ItemKind.Treasury10y, is ItemKind.PolicyRate -> percent(value)
        is ItemKind.Inflation -> ratioToPercent(value).toPlainString() + "%"
    }

    // 지금 값 카드의 날짜 줄. Etf "11월 24일 종가 (미국)", 물가 "9월 값", 그 밖 "11월 23일 값"
    fun dateLine(kind: ItemKind, date: LocalDate): UiText = when (kind) {
        is ItemKind.Etf -> UiText(R.string.item_date_close, listOf(date.monthValue, date.dayOfMonth))
        is ItemKind.Inflation -> UiText(R.string.item_date_month, listOf(date.monthValue))
        else -> UiText(R.string.item_date_value, listOf(date.monthValue, date.dayOfMonth))
    }

    // 말풍선의 날짜. 물가 "2026년 9월", 그 밖 "2026년 10월 5일"
    fun tooltipDate(kind: ItemKind, date: LocalDate): UiText = when (kind) {
        is ItemKind.Inflation -> UiText(R.string.item_tooltip_month, listOf(date.year, date.monthValue))
        else -> UiText(R.string.chart_date, listOf(date.year, date.monthValue, date.dayOfMonth))
    }

    // 부호와 소수 두 자리. +0.99%p
    fun signedPercentPoint(value: Double): String = signed(round(value, 2)) + "%p"

    // 소수 두 자리로 반올림하면 0인지(실질금리의 "1년 전과 같음")
    fun roundsToZeroPercentPoint(value: Double): Boolean = round(value, 2).signum() == 0

    // 상승률을 소수 한 자리 퍼센트로 반올림한 값에서 목표(퍼센트)를 뺀 차이. (0.037, 0.02)는 +1.7%p
    fun inflationGap(rate: Double, target: Double): String {
        val gap = ratioToPercent(rate).subtract(BigDecimal.valueOf(target).movePointRight(2)).setScale(1, RoundingMode.HALF_UP)
        return signed(gap) + "%p"
    }

    // 목표에 100을 곱해 끝의 0 없이. 0.02는 "2", 0.025는 "2.5"
    fun targetPercent(target: Double): String = plain(BigDecimal.valueOf(target).movePointRight(2))

    // 규칙의 기준 숫자. 끝의 0을 떼고, signed면 양수에 "+"를 붙인다. (0.5, 참) "+0.5", (0.0, 참) "0", (4.0, 거짓) "4"
    fun ruleNumber(value: Double, signed: Boolean): String {
        val stripped = stripped(BigDecimal.valueOf(value))
        return if (signed) signed(stripped) else stripped.toPlainString()
    }

    // 세로 숫자. 끝의 0을 떼고, Etf는 숫자만, 장단기 금리차는 부호를 붙여 단위 없이, 그 밖은 "%"를 붙인다.
    fun axisLabel(kind: ItemKind, tick: BigDecimal): String {
        val stripped = stripped(tick)
        return when {
            kind is ItemKind.Etf -> stripped.toPlainString()
            kind is ItemKind.BondSignal && kind.scoring is ScoringRule.HighIsGood -> signed(stripped)
            else -> stripped.toPlainString() + "%"
        }
    }

    private fun percent(value: Double): String = round(value, 2).toPlainString() + "%"

    private fun ratioToPercent(ratio: Double): BigDecimal =
        BigDecimal.valueOf(ratio).movePointRight(2).setScale(1, RoundingMode.HALF_UP)

    private fun round(value: Double, decimals: Int): BigDecimal =
        BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP)

    // 끝의 0을 뗀다. 0은 "0"(음의 0도), 정수는 소수점 없이
    private fun stripped(value: BigDecimal): BigDecimal {
        if (value.signum() == 0) return BigDecimal.ZERO
        val result = value.stripTrailingZeros()
        return if (result.scale() < 0) result.setScale(0) else result
    }

    private fun plain(value: BigDecimal): String = stripped(value).toPlainString()

    private fun signed(rounded: BigDecimal): String = when (rounded.signum()) {
        1 -> "+" + rounded.toPlainString()
        else -> rounded.toPlainString()
    }
}
