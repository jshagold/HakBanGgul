package com.hak.hakbanggul.feature.marketmood.presentation

import com.hak.hakbanggul.core.ui.CalculatingCard
import com.hak.hakbanggul.core.ui.DetailTopBar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.AppIcons
import com.hak.hakbanggul.core.ui.asString
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme

// 상세 화면과 섹터 화면의 틀: 위쪽 줄을 제자리에 두고 본문만 위아래로 민다. content가 null이면(Undecided) 위쪽 줄만 그린다.
@Composable
internal fun DetailScaffold(
    title: String,
    target: String?,
    onBack: () -> Unit,
    content: (@Composable ColumnScope.() -> Unit)?,
) {
    val colors = HakBanGgulTheme.colors
    val dimens = HakBanGgulTheme.dimens
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        DetailTopBar(title, target, onBack)
        if (content != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(dimens.screenPadding)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
                verticalArrangement = Arrangement.spacedBy(dimens.cardGap),
                content = content,
            )
        }
    }
}

// 계산 중인 상세 화면과 섹터 화면: 위쪽 줄에 그 이름과 대상, 본문 자리에는 계산 중 카드 하나만(맨 아래 안내 없음)
@Composable
internal fun CalculatingDetailScaffold(state: DetailUiState.Calculating, onBack: () -> Unit) {
    DetailScaffold(
        title = state.title.asString(),
        target = state.target?.asString(),
        onBack = onBack,
        content = { CalculatingCard() },
    )
}

// 상태가 BackToMain이 되면 onReturnToMain을 한 번 부른다.
@Composable
internal fun ReturnToMainEffect(state: DetailUiState<*>, onReturnToMain: () -> Unit) {
    if (state is DetailUiState.BackToMain) {
        LaunchedEffect(Unit) { onReturnToMain() }
    }
}
