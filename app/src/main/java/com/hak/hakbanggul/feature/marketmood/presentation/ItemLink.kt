package com.hak.hakbanggul.feature.marketmood.presentation

import com.hak.hakbanggul.core.ui.ChartRange

// 용어: 근거 줄의 이동
// 근거 줄을 눌렀을 때 여는 항목(항목 상세): 시리즈 ID(대상의 ETF 기호 또는 FRED 시리즈 ID)와 처음 범위
data class ItemLink(val seriesId: String, val initialRange: ChartRange)
