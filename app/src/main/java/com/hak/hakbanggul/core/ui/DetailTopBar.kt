package com.hak.hakbanggul.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme

// 상세 화면의 위쪽 줄: 뒤로 가기 단추, 이름(20 Bold)과 같은 줄에 그 옆의 작은 글(15 textMuted, 있을 때만).
// 새로 고침과 메뉴는 두지 않는다. 상태 표시줄 자리도 위쪽 줄 바탕으로 칠한다.
@Composable
fun DetailTopBar(title: String, target: String?, onBack: () -> Unit) {
    val colors = HakBanGgulTheme.colors
    val dimens = HakBanGgulTheme.dimens
    val typography = HakBanGgulTheme.typography
    Column(modifier = Modifier.background(colors.card).windowInsetsPadding(WindowInsets.statusBars)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.topBarHeight)
                .padding(horizontal = dimens.detailTopBarPaddingHorizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.detailTopBarGap),
        ) {
            IconButtonBox(onClick = onBack, enabled = true) {
                Icon(
                    imageVector = AppIcons.Back,
                    contentDescription = stringResource(R.string.action_back),
                    tint = colors.text,
                    modifier = Modifier.size(dimens.icon),
                )
            }
            Text(
                text = buildAnnotatedString {
                    append(title)
                    if (target != null) {
                        append(" ")
                        withStyle(typography.body.toSpanStyle().copy(color = colors.textMuted)) { append(target) }
                    }
                },
                style = typography.title,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        AppDivider()
    }
}
