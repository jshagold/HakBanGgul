package com.hak.hakbanggul.feature.indicatorcalc.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultIndicatorCalcRulesTest {

    @Test
    fun `R-09 기본 규칙의 1년 전으로 보는 날 수는 365다`() {
        assertEquals(365, DefaultIndicatorCalcRules.rules.yearAgoDays)
    }
}
