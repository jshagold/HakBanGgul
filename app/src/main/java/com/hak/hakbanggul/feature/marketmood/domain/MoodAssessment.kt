package com.hak.hakbanggul.feature.marketmood.domain

import com.hak.hakbanggul.feature.regime.domain.GroupAssessment
import com.hak.hakbanggul.feature.regime.domain.MarketStage
import java.time.LocalDate

// 판정 하나. 저장하지 않고 볼 때마다 처음부터 계산한다.
// holdDays, upperBoundary, lowerBoundary는 규칙의 값을 그대로 옮긴 것이다.
data class MoodAssessment(
    // 용어: 기준 날짜
    val asOfDate: LocalDate,
    // 용어: 표시 단계
    val displayedStage: MarketStage,
    // 용어: 계산 단계
    val computedStage: MarketStage,
    // 용어: 현재 상태(화면에서는 종합 점수)
    val compositeScore: Double,
    // 기준 날짜의 계산 단계가 기준 날짜까지 연속으로 이어진 거래일 수
    val computedStageStreak: Int,
    val holdDays: Int,
    val upperBoundary: Double,
    val lowerBoundary: Double,
    val groups: List<GroupAssessment>,
    // 판정이 있으면 매매 판단도 늘 있다.
    val valuation: ValuationAssessment,
)
