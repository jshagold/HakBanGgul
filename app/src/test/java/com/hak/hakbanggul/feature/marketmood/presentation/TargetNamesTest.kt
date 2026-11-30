package com.hak.hakbanggul.feature.marketmood.presentation

import com.hak.hakbanggul.core.ui.TargetNames
import com.hak.hakbanggul.feature.marketmood.domain.DefaultMoodRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

// R-139 대상의 화면 이름. core는 feature를 가져오지 않으므로 기본 규칙과 견주는 테스트를 시장 분위기의 테스트 패키지에 둔다.
class TargetNamesTest {

    @Test
    fun `R-139 기본 규칙의 대상 열넷은 모두 이름이 있다`() {
        val targets = DefaultMoodRules.rules.targets()
        assertEquals(14, targets.size)
        targets.forEach { assertNotNull(it.id, TargetNames.nameRes(it.id)) }
    }

    @Test
    fun `R-139 없는 ID는 null`() {
        assertNull(TargetNames.nameRes("unknown"))
    }
}
