package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.core.model.DataSource
import com.hak.hakbanggul.core.network.ApiKeyAvailability
import com.hak.hakbanggul.feature.marketdata.domain.RefreshState

// 용어: 첫 화면의 본문
// 첫 화면의 본문 종류. 첫 화면, 상세 화면, 다른 기능(항목 차트)이 같은 값을 본다.
enum class MoodStatus {
    KEY_GUIDE,
    CALCULATING,
    ASSESSMENT,
    LOADING,
    FAILED,
    ;

    // 상세 화면이 첫 화면으로 돌아가는 본문인지
    val returnsToMain: Boolean
        get() = this == KEY_GUIDE || this == LOADING || this == FAILED

    companion object {
        // 위부터: 키 가운데 하나라도 AVAILABLE이 아니면 키 안내, 한 벌이 계산 중이면 계산 중, 한 벌이 있으면 판정,
        // 받는 중이면 받는 중, 가장 최근 실패가 있거나 앱이 켜진 뒤 끝난 받기가 있으면 받지 못함, 그 밖은 받는 중.
        // 받기는 성공했는데 판정을 낼 수 없는 때가 받지 못함이고, 앱을 켠 뒤 받기 전은 받는 중이다.
        // 계산 중은 앱 전체에 하나인 ObserveMarketOverviewUseCase의 Calculating으로만 가린다.
        fun of(keys: Map<DataSource, ApiKeyAvailability>, overview: MarketOverviewState, refresh: RefreshState): MoodStatus = when {
            keys.values.any { it != ApiKeyAvailability.AVAILABLE } -> KEY_GUIDE
            overview is MarketOverviewState.Calculating -> CALCULATING
            overview is MarketOverviewState.Ready && overview.overview != null -> ASSESSMENT
            refresh.isRefreshing -> LOADING
            refresh.lastFailure != null || refresh.hasFinishedRefresh -> FAILED
            else -> LOADING
        }
    }
}
