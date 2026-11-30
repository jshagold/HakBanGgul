package com.hak.hakbanggul.feature.marketmood.presentation

import androidx.annotation.StringRes
import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.TargetNames
import com.hak.hakbanggul.core.ui.UiText
import com.hak.hakbanggul.feature.marketmood.domain.MarketTarget

// 대상의 화면 글. 이름은 core/ui의 TargetNames에서 대상 ID로 고른다.
// ETF 기호는 따로 두지 않고 대상의 종가 시리즈 ID를 쓴다.
object TargetLabels {

    @StringRes
    fun nameRes(targetId: String): Int = TargetNames.nameRes(targetId) ?: error("대상 $targetId 의 이름 문구가 없다")

    fun name(target: MarketTarget): UiText = UiText(nameRes(target.id))

    fun symbol(target: MarketTarget): String = target.closeSeries.seriesId

    // "전체 시장 SPY", "반도체 SMH"
    fun nameWithSymbol(target: MarketTarget): UiText = UiText(R.string.target_with_symbol, listOf(name(target), symbol(target)))

    // 장세의 이름: 전체 시장은 "전체 장세", 섹터는 "{이름} 장세"
    fun regimeName(target: MarketTarget, isBroadMarket: Boolean): UiText =
        if (isBroadMarket) UiText(R.string.regime_broad_market) else UiText(R.string.regime_sector, listOf(name(target)))
}
