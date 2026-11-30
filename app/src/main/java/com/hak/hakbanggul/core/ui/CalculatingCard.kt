package com.hak.hakbanggul.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme

// 계산 중 카드: 받는 중 카드와 같은 모양(바탕, 테두리, 모서리, 안쪽 여백, 진행 표시)에 글 두 줄.
// 첫 화면과 상세 화면이 함께 그린다.
@Composable
fun CalculatingCard() {
    val colors = HakBanGgulTheme.colors
    val dimens = HakBanGgulTheme.dimens
    val typography = HakBanGgulTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth().appCardBackground().padding(dimens.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.progressTextGap),
    ) {
        Box(modifier = Modifier.size(dimens.progressCardSlot), contentAlignment = Alignment.Center) {
            Spinner(dimens.progressCard, dimens.progressCardStroke)
        }
        Column(verticalArrangement = Arrangement.spacedBy(dimens.nameGap)) {
            Text(stringResource(R.string.mood_calculating_title), style = typography.title, color = colors.text)
            Text(stringResource(R.string.mood_calculating_message), style = typography.captionBanner, color = colors.textMuted)
        }
    }
}

// 돌아가는 진행 표시. 바탕 고리는 테두리 색, 도는 부분은 강조 색이다.
// size는 선 굵기까지 넣은 고리의 바깥 지름이다(CircularProgressIndicator는 크기 안에 선을 그린다).
@Composable
fun Spinner(size: Dp, strokeWidth: Dp) {
    val colors = HakBanGgulTheme.colors
    CircularProgressIndicator(
        modifier = Modifier.size(size),
        color = colors.accent,
        trackColor = colors.border,
        strokeWidth = strokeWidth,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
    )
}
