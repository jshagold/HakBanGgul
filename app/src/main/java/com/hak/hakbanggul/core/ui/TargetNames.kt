package com.hak.hakbanggul.core.ui

import androidx.annotation.StringRes
import com.hak.hakbanggul.R

// 대상 ID마다의 화면 이름. 시장 분위기와 항목 차트가 함께 쓴다.
// 규칙에 대상을 더할 때는 DefaultMarketDataRules에 한 줄, 여기와 strings.xml에 이름을 더한다.
object TargetNames {

    private val names = mapOf(
        "broad_market" to R.string.target_broad_market,
        "nasdaq_100" to R.string.target_nasdaq_100,
        "semiconductors" to R.string.target_semiconductors,
        "technology" to R.string.target_technology,
        "financials" to R.string.target_financials,
        "energy" to R.string.target_energy,
        "health_care" to R.string.target_health_care,
        "consumer_discretionary" to R.string.target_consumer_discretionary,
        "consumer_staples" to R.string.target_consumer_staples,
        "industrials" to R.string.target_industrials,
        "materials" to R.string.target_materials,
        "utilities" to R.string.target_utilities,
        "real_estate" to R.string.target_real_estate,
        "communication_services" to R.string.target_communication_services,
    )

    // 없는 ID는 null이다.
    @StringRes
    fun nameRes(targetId: String): Int? = names[targetId]
}
