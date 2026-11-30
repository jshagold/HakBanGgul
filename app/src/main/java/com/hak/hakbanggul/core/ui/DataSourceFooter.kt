package com.hak.hakbanggul.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.hak.hakbanggul.R
import com.hak.hakbanggul.core.ui.theme.HakBanGgulTheme

// FRED API 약관이 앱에 두라고 요구하는 약관 링크
private const val FRED_TERMS_URL = "https://fred.stlouisfed.org/docs/api/terms_of_use.html"

// 맨 아래 안내: 참고 안내, 데이터 출처, FRED 고지, FRED 약관 링크
@Composable
fun DataSourceFooter() {
    val colors = HakBanGgulTheme.colors
    val dimens = HakBanGgulTheme.dimens
    val typography = HakBanGgulTheme.typography
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier.padding(
            start = dimens.footerPaddingHorizontal,
            end = dimens.footerPaddingHorizontal,
            top = dimens.footerPaddingTop,
        ),
        verticalArrangement = Arrangement.spacedBy(dimens.footerGap),
    ) {
        Text(stringResource(R.string.mood_disclaimer), style = typography.footer, color = colors.textMuted)
        Text(stringResource(R.string.mood_data_sources), style = typography.footer, color = colors.textMuted)
        Text(stringResource(R.string.fred_notice), style = typography.footer, color = colors.textMuted)
        Text(
            text = stringResource(R.string.fred_terms_link),
            style = typography.footerLink,
            color = colors.accent,
            modifier = Modifier
                .clickable(role = Role.Button) { uriHandler.openUri(FRED_TERMS_URL) }
                .padding(vertical = dimens.footerLinkPaddingVertical),
        )
    }
}
