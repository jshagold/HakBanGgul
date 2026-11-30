package com.hak.hakbanggul.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme

// 여러 화면과 기능이 함께 쓰는 카드와 작은 조각. 시장 분위기에서 옮겼다(모양은 그대로다).

// 카드 바탕(흰 바탕, 테두리, 둥근 모서리)과 안쪽 여백, 덩어리 사이
@Composable
fun AppCard(padding: PaddingValues, gap: Dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().appCardBackground().padding(padding),
        verticalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

@Composable
fun Modifier.appCardBackground(): Modifier {
    val colors = HakBanGgulTheme.colors
    val shape = HakBanGgulTheme.shapes.card
    return this
        .background(colors.card, shape)
        .border(HakBanGgulTheme.dimens.cardBorder, colors.border, shape)
}

// 테두리 색의 가로 구분선
@Composable
fun AppDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(HakBanGgulTheme.dimens.divider)
            .background(HakBanGgulTheme.colors.border),
    )
}

// 누르는 영역 44, 둥근 물결이 퍼지는 아이콘 버튼
@Composable
fun IconButtonBox(onClick: () -> Unit, enabled: Boolean, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(HakBanGgulTheme.dimens.iconButton)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
