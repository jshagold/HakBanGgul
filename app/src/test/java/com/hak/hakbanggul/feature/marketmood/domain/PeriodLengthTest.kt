package com.hak.hakbanggul.feature.marketmood.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PeriodLengthTest {

    // R-123, R-133, P-74 PeriodLength.months
    @Test
    fun `R-123 기간의 달 수`() {
        val lengths = listOf(
            PeriodLength(3, PeriodUnit.MONTHS),
            PeriodLength(6, PeriodUnit.MONTHS),
            PeriodLength(1, PeriodUnit.YEARS),
            PeriodLength(2, PeriodUnit.YEARS),
            PeriodLength(3, PeriodUnit.YEARS),
            PeriodLength(5, PeriodUnit.YEARS),
        )
        assertEquals(listOf(3, 6, 12, 24, 36, 60), lengths.map { it.months })
    }
}
