기능: 시장 분위기
변경: 버전업-005 (CS-006)

## DECISION

### D-01 (전달 1) 매매 판단의 흐름을 점수를 낸 날의 자리로 짝지음
단위 1. ValuationCalculator의 표시 단계 따지기(`stagesOf`)가 날마다의 표시 단계 목록과 점수를 낼 수 있는 첫날의 자리를 함께 내게 하고, 흐름은 그 첫날부터 날짜(종가의 날 또는 실질금리의 날)·점수·표시 단계를 차례로 짝지어 만든다. 점수를 낼 수 있는 날이 이어져 있다는 지금 코드의 전제(창이 한 번 차면 뒤의 날도 늘 찬다)를 그대로 쓴다. 장세도 날마다의 현재 상태를 한 번만 내어 계산 단계·표시 단계·흐름에 함께 쓴다.
이유: 개요의 "이미 날마다 내는 점수와 단계를 모아 싣는 것이라 계산이 늘지 않는다"를 지키기 위해서다.

### D-02 (전달 1) core/ui로 옮긴 작은 부품의 이름과 자리
단위 2. 옮기는 부품이 쓰는 작은 부품 가운데 MoodDivider는 기능 이름이 붙지 않게 `AppDivider`로 이름을 바꿔 `core/ui/AppCard.kt`에 AppCard·`Modifier.appCardBackground()`·IconButtonBox와 함께 두었다. CalculatingCard와 Spinner는 `core/ui/CalculatingCard.kt`, DataSourceFooter(FRED 약관 주소 상수 포함)는 `core/ui/DataSourceFooter.kt`, DetailTopBar는 `core/ui/DetailTopBar.kt`다. 모두 public이다. 설정 화면은 자기 private IconButtonBox를 그대로 쓴다(설정 코드는 고치지 않는다).
이유: 개요의 (5) 다음 변경의 항목 차트가 공용 화면 부품을 쓸 수 있게 하되, 같은 것을 두 곳에 두지 않기 위해서다.

### D-03 (전달 1) 차트 카드와 작은 차트에서 지시에 없던 모양 값
단위 2. 지시와 시안에 값이 없던 것을 이렇게 정했다. 숫자 설명 칸의 점은 "•" 글자를 글 왼쪽 12 자리에 그린다(시안은 목록의 기본 점). 범례의 점선 표시는 차트의 점선과 같은 점 3·틈 3에 점선 색이다. 작은 차트와 그 아래 값 없음 줄 사이는 시안의 다른 기간 카드 덩어리 사이 10을 테마에 `miniChartNoteGap`으로 더해 쓴다. 차트의 값 없음 까닭 줄은 숫자 설명과 같은 글자(12, 줄 높이 1.5)를 쓴다. 말풍선이 오른쪽에 모자라는지는 차트 칸의 오른쪽 끝으로 견준다. 그리기 함수(DrawScope)에는 Composable에서 읽은 테마 값을 넘긴다.
이유: 개요의 "차트는 라이브러리 없이 Compose Canvas로 core/ui/chart에 그린다"를 시안의 모양에 맞추되 값은 테마 한 곳에서 가져오기 위해서다.

### D-04 (전달 1) TrailChartMapper의 나눔과 문구 조립
단위 3. TrailChartMapper는 `regimeCard`, `regimeMini`, `valuationCard`, `valuationMini` 넷을 내놓고 규칙, 흐름, 고른 범위(장세 카드는 장세의 이름, 매매 판단 작은 차트는 그 카드의 기간)를 받는다. 매매 판단의 두 콘텐츠는 `TrailChartMapper.Valuation`(PRICE_POSITION, RATE_BURDEN)으로 가린다. 세로 숫자 글은 번역하지 않는 `chart_axis_value`("%1$s")에 숫자 글을 끼운 UiText로, 매매 판단 말풍선의 "50 · 보통"은 있던 `valuation_score`를 끼워 카드의 글과 같게 만든다. "다른 기간으로 보면" 아래 설명은 있던 `other_periods_description` 뒤에 화면마다의 작은 차트 뜻을 `other_periods_description_with_chart`("%1$s %2$s")로 붙인다. 금리 부담 근거의 덩이와 이동은 규칙의 ValuationRules 시리즈(실질금리, 10년물, 기준금리, 소비자물가)와 줄을 짝지어 만든다.
이유: 개요의 "문구의 숫자는 규칙에서 끼운다"를 지키고, 카드와 말풍선·설명의 같은 글을 한 문구에서 내기 위해서다.

### D-05 (전달 1) 단위 3에서 미리보기와 카드 그리기를 컴파일되게 맞춤
단위 3. 상태 모양이 바뀌어(근거 덩이, 작은 차트, 차트 카드) 단위 4의 파일인 MoodPreviewData, 세 상세 화면의 미리보기, MoodCards가 컴파일되지 않아, 단위 3에서 이만큼 맞췄다: MoodPreviewData에 물결 모양의 가짜 흐름을 TrailChartMapper에 넣어 만드는 차트 카드·작은 차트, 근거 덩이와 이동을 더했고, 세 화면의 미리보기에 차트 카드와 다른 기간 설명을 넣었으며, 매매 판단 카드는 덩이의 줄을 이어 지금 모양대로 그린다. 화면에 그리는 일은 단위 4에서 한다.
이유: 단위마다 "컴파일 오류 없음"을 채운 뒤 다음 단위로 넘어가기 위해서다.

### D-06 (전달 1) 짚은 차트를 미리보기에서 보이는 법과 근거 줄의 모양
단위 4. 짚은 모습의 미리보기는 `core/ui/chart`에 미리보기에서만 쓰는 `internal fun TouchedChartCard(state, touchedAt, modifier)`를 두어, 그 가로 자리(0~1)를 짚은 채로 그린다. 밖에 내놓는 `ChartCard(state, onRangeSelected, modifier)`는 지시대로 그대로다. 장세 화면의 항목 줄은 콜백과 이동이 있을 때만 누르는 높이를 44 이상으로 하고 점수 오른쪽에 ›를 둔다(줄 높이는 지금 모양에서도 44를 넘는다). 매매 판단 카드의 근거 덩이는 콜백이 있을 때 덩이마다 한 줄로 그리고, 덩이에 이동이 없으면 그 줄만 ›와 누르기를 뺀다. 미리보기의 차트는 MoodPreviewData의 물결 모양 가짜 흐름으로 만들고, 금리 부담 5년 미리보기는 흐름의 첫 날을 늦춰 큰 차트와 3년·5년 작은 차트의 앞이 값 없음이 되게 했다.
이유: 개요의 "코드는 다 만든 모습(줄마다 ItemLink, 콜백이 있으면 ›와 누르기)으로 만든다"와 미리보기 지시를 지키면서 공용 차트 카드의 밖에 내놓는 모양을 바꾸지 않기 위해서다.

### D-09 (전달 2) 작은 차트를 카드의 기간으로 만들 때의 코드 나눔
단위 2와 단위 3에서 정했다. `ChartRange.startOf(end)`는 `ChartBuilder.startOf(months, end)`를 부르게 했다. 두 곳에 같은 날짜 규칙이 따로 있으면 차트 카드와 작은 차트의 구간 시작이 어긋날 수 있다. TrailChartMapper 안의 장세·매매 판단 차트를 만드는 함수와 값 없음 날짜를 따지는 함수도 범위 대신 달 수를 받게 했다. 차트 카드는 `range.months`, 작은 차트는 `length.months`를 넘기므로, 두 차트가 다른 길은 넘기는 달 수뿐이다. MoodUiMapper의 다른 기간 카드를 만드는 함수(otherRegimeCards, otherValuationCard)는 고른 범위를 받지 않게 했다. 작은 차트가 범위와 상관없다는 것이 함수의 모양에 드러나고, 범위를 잘못 넘길 길이 없다.
단위 4에서 정했다. 미리보기의 다른 기간 카드 도우미(MoodPreviewData의 `otherRegime`, `otherValuation`)는 기간을 문구(UiText)가 아니라 `PeriodLength`로 받게 했다. 기간 문구와 작은 차트를 그 기간 하나에서 함께 만들므로, 카드의 기간과 작은 차트의 구간이 미리보기에서도 어긋나지 않는다(R-123, P-74). 작은 차트를 만드는 `MoodPreviewData.regimeMini`, `valuationMini`도 범위 대신 그 카드의 기간을 받는다.

## BACKLOG
없음

## SPEC-ISSUE
없음

## BUG

### D-07 (전달 1) 첫 화면과 섹터 화면의 주가 위치 카드 링크가 열리지 않음
증상: 수동 확인 R-89 실패. 첫 화면과 섹터 화면의 주가 위치 카드에서 "근거와 다른 기간 ›"을 눌러도 주가 위치 화면이 열리지 않는다.
재현 조건: 판정이 보이는 첫 화면(또는 섹터 화면)에서 주가 위치 카드의 "근거와 다른 기간 ›"을 누른다.
원인: 단위 4에서 `ValuationCard(card, onLinkClick, onOpenItem)`로 마지막 인자 onOpenItem을 더해, MarketMoodScreen.kt의 `ValuationCard(mood.pricePosition) { onOpenPricePosition(...) }`와 SectorScreen.kt의 `ValuationCard(sector.pricePosition) { onOpenPricePosition(...) }`에서 뒤에 붙인 람다가 onLinkClick이 아니라 onOpenItem으로 들어갔다. 이 두 카드는 근거가 없어 onOpenItem이 불리지 않고, 링크 줄은 기본값(아무것도 하지 않음)을 불렀다.
시도한 것(고침): 두 곳을 `onLinkClick = { ... }`로 이름 붙여 넘기게 고쳤다. 첫 화면의 금리 부담 카드(`ValuationCard(mood.rateBurden, onOpenRateBurden)`)는 둘째 인자로 넘겨 제대로 들어가고 있었지만 같은 일이 없게 `onLinkClick = onOpenRateBurden`으로 이름을 붙였다. 이 변경에서 마지막 인자가 바뀐 다른 함수(GroupCard, LineRow, 상세 화면 셋, detailState, otherValuationCard)를 부르는 곳도 찾아보았고, 뒤에 붙인 람다가 다른 인자로 들어가는 곳은 없었다. 단위 테스트 통과, 빌드 오류 없음을 확인했다.

### D-08 (전달 1) 다른 기간 카드의 작은 차트가 카드의 기간이 아니라 고른 범위로 그려짐
증상: 수동 확인 R-123 실패. 다른 기간 카드(주가 위치·금리 부담의 1년·3년·5년, 장세의 6개월·1년)의 작은 차트가 그 카드의 기간이 아니라 지나온 흐름 카드에서 고른 범위로 그려진다. 카드의 기간과 차트의 구간이 달라 틀렸다.
재현 조건: 장세·주가 위치·금리 부담 화면을 열어 다른 기간 카드의 작은 차트의 아래 날짜를 본다(장세 화면은 처음 3개월이라 6개월·1년 카드도 3개월 구간이다). 지나온 흐름 카드의 범위 단추를 바꾸면 작은 차트도 함께 그 범위로 바뀐다.
시도한 것: 고치지 않았다(명세를 고친 뒤 tasks.md로 다시 받는다). 지금 코드는 tasks.md 단위 3의 지시 "한 화면의 차트 카드와 작은 차트는 같은 고른 범위다"와 R-126(범위 단추를 누르면 다른 기간 카드의 작은 차트도 함께 그 범위로 바뀐다)대로 만든 것이다. 범위는 MoodUiMapper가 `regimeMini`, `valuationMini`에 고른 범위를 넘겨 정하고, DetailViewModelsTest의 R-126 테스트가 이 동작을 확인한다.

## TECH-LIMIT
없음
