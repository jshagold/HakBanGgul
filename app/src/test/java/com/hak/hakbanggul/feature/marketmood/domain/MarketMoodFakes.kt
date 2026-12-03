package com.hak.hakbanggul.feature.marketmood.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

// 판정 규칙을 테스트가 정하는 가짜. 처음에는 시험용 규칙이다.
class FakeMoodRulesRepository(rules: MoodRules = MoodTestData.RULES) : MoodRulesRepository {
    val rules = MutableStateFlow(rules)
    override fun observe(): Flow<MoodRules> = rules
}
