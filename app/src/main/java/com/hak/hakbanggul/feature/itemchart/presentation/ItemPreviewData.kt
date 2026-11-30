package com.hak.hakbanggul.feature.itemchart.presentation

import com.hak.hakbanggul.core.model.DailyValue
import com.hak.hakbanggul.core.ui.ChartRange
import com.hak.hakbanggul.feature.itemchart.domain.ItemCatalog
import com.hak.hakbanggul.feature.itemchart.domain.ItemTrailCalculator
import com.hak.hakbanggul.feature.marketmood.domain.DefaultMoodRules
import com.hak.hakbanggul.feature.marketmood.domain.MarketDataSnapshot
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.sin

// 미리보기 상태. 기본 규칙과 손으로 만든 값(시안과 비슷한 모양의 흐름)을 실제 계산기와 ItemChartMapper에 넣어 만든다.
// 숫자는 예시다. 앱에서는 쓰지 않는다.
internal object ItemPreviewData {

    private val rules = DefaultMoodRules.rules
    private val end: LocalDate = LocalDate.of(2026, 11, 24)
    private val fredEnd: LocalDate = LocalDate.of(2026, 11, 23)
    private val mapper = ItemChartMapper()
    private val calculator = ItemTrailCalculator()

    private fun weekdays(from: LocalDate, to: LocalDate): List<LocalDate> =
        generateSequence(from) { it.plusDays(1) }
            .takeWhile { !it.isAfter(to) }
            .filter { it.dayOfWeek != DayOfWeek.SATURDAY && it.dayOfWeek != DayOfWeek.SUNDAY }
            .toList()

    // 날마다 기울기와 물결을 더한 값
    private fun wave(from: LocalDate, to: LocalDate, base: Double, slope: Double, amplitude: Double, period: Double, noise: Double) =
        weekdays(from, to).mapIndexed { i, day ->
            DailyValue(day, base + slope * i + amplitude * sin(i / period) + noise * sin(i * 1.7) + noise * 0.6 * sin(i * 0.37))
        }

    private val values: Map<String, List<DailyValue>> by lazy {
        val tenYearsAgo = end.minusYears(10)
        val sixYearsAgo = fredEnd.minusYears(6)
        mapOf(
            "SPY" to wave(tenYearsAgo, end, 250.0, 0.18, 30.0, 40.0, 6.0),
            "SMH" to wave(tenYearsAgo, end, 60.0, 0.17, 40.0, 35.0, 8.0),
            "T10Y2Y" to wave(sixYearsAgo, fredEnd, -0.3, 0.0004, 0.8, 120.0, 0.05),
            // FRED가 최근 3년치만 준다.
            "BAMLH0A0HYM2" to wave(fredEnd.minusYears(3), fredEnd, 3.6, -0.0005, 0.4, 50.0, 0.08),
            "DFII10" to wave(sixYearsAgo, fredEnd, 1.2, 0.0007, 0.35, 60.0, 0.05),
            "DGS10" to wave(sixYearsAgo, fredEnd, 3.4, 0.0006, 0.4, 70.0, 0.05),
            "DFF" to wave(sixYearsAgo, fredEnd, 3.0, 0.0008, 0.9, 200.0, 0.01),
            "CPIAUCSL" to (0..96).map { i ->
                val month = YearMonth.of(2018, 10).plusMonths(i.toLong())
                DailyValue(month.atDay(1), 250.0 * Math.pow(1.0025, i.toDouble()) * (1 + 0.01 * sin(i / 5.0)))
            },
        )
    }

    private val snapshot: MarketDataSnapshot by lazy {
        MarketDataSnapshot(
            rules = rules,
            values = values,
            targetAsOfDates = mapOf("broad_market" to end, "semiconductors" to end),
            broadMarketAsOfDate = end,
            seriesDates = listOf("T10Y2Y", "BAMLH0A0HYM2", "DFII10", "DGS10", "DFF").associateWith { fredEnd },
            inflationMonth = YearMonth.of(2026, 9),
        )
    }

    private fun shown(seriesId: String, range: ChartRange): ItemDetailUiState {
        val kind = requireNotNull(ItemCatalog.find(rules, seriesId))
        val trail = requireNotNull(calculator.trail(snapshot, kind))
        return ItemDetailUiState.Shown(requireNotNull(mapper.content(trail, rules, range)))
    }

    fun spy(range: ChartRange) = shown("SPY", range)
    fun smh(range: ChartRange) = shown("SMH", range)
    fun realYield(range: ChartRange) = shown("DFII10", range)
    fun highYield(range: ChartRange) = shown("BAMLH0A0HYM2", range)
    fun yieldCurve(range: ChartRange) = shown("T10Y2Y", range)
    fun inflation(range: ChartRange) = shown("CPIAUCSL", range)

    // 계산 중(SPY의 위쪽 줄)
    fun calculating(): ItemDetailUiState =
        requireNotNull(mapper.calculating(requireNotNull(ItemCatalog.find(rules, "SPY")), rules))
}
