기능: 항목 차트
변경: 신규 개발 (CS-006)

## DECISION

### D-01 (전달 1) 작은 차트의 가는 선 굵기
단위 1. 지시는 THIN을 "1.5(차트 카드의 평균 선)"로만 적었다. 차트 카드와 작은 차트가 같은 그리기 함수를 쓰므로 THIN은 둘 다 테마의 가는 선 굵기 1.5로 두었다(작은 차트의 NORMAL도 1.5라 작은 차트에서는 둘이 같다). 지금 작은 차트에는 THIN 선이 없어 보이는 것은 바뀌지 않는다. 선 모양 값(NORMAL·THIN 굵기, 점선 모양의 선과 틈, 마지막 점, 달마다의 점)은 `ChartLineStyle` 하나로 묶어 그리기 함수에 넘기고, 차트 카드와 작은 차트는 NORMAL 굵기만 다르게 넘긴다. 시장 분위기의 차트가 바뀌지 않게 하는 것이 "1. 개요"의 조건이라 기본값과 그리는 순서 밖의 것은 건드리지 않았다.

### D-02 (전달 1) 색 있는 범례 점선의 색
단위 1. 범례의 점선(REFERENCE)에 color가 있으면 선의 색(`AppColors.line`)으로 그린다. 그래서 범례의 200일 평균 점선은 선과 같은 `#9A6A00`이다(시안 `Item-SPY`의 범례와 같음).

### D-03 (전달 1) 물가의 마지막 달 뒤를 버리는 단위
단위 2. 물가는 날짜가 아니라 달로 마지막 달(inflationMonth) 뒤를 버린다. 같은 달에 값이 둘(2026-09-01, 2026-09-15)이어도 그 달 1일보다 늦은 날짜라는 이유로 버리지 않고, InflationRates와 같은 "같은 달이면 날짜순 앞의 것" 규칙을 먼저 따른다. 시장 분위기와 같은 숫자가 나와야 한다는 "1. 개요"에 맞춘 것이다.

### D-04 (전달 1) ItemLabels의 모양
단위 3. ItemLabels는 항목 하나의 문구를 `ItemTexts`(위쪽 줄의 이름과 옆 글, 단위, 차트 카드 작은 글, 숫자 설명 셋, 범례, 말풍선의 줄 이름, FRED 덧붙임 여부)로 돌려주고, 지금 값 아래 한 줄은 지금 값이 있어야 해서 `description(kind, current)`로 따로 낸다. 채권 신호의 시리즈 ID 둘(`T10Y2Y`, `BAMLH0A0HYM2`)은 지시대로 시리즈 ID로 고르며 ItemLabels 안의 상수로 두었다. 시리즈 ID는 맞지만 점수 기준의 종류가 다르면(예: T10Y2Y가 LowIsGood) 문구를 끼울 수 없어 null(찾지 못한 항목)로 본다.

### D-05 (전달 1) ETF 문구의 평균 대비 기준을 찾는 곳
단위 3. {2}(평균 대비 기준)는 장세 묶음들의 항목 가운데 점수 기준이 AboveAverage인 첫 항목의 averageBand다. 규칙에 그런 항목이 없으면 문구를 만들 수 없어 ItemLabels가 null을 돌려준다(화면은 BackToMain).

### D-06 (전달 1) 문구 리소스의 모양
단위 3. 하이일드 스프레드의 값 없음 까닭 줄은 덧붙임을 붙인 문장 전체를 따로 둔 리소스(`item_no_data_from_fred`)로 했다. strings.xml에서는 글 앞의 빈칸이 지워져 " FRED가 …"를 따로 두면 띄어쓰기가 사라지기 때문이다. 글 안의 %는 끼울 값이 없는 문구도 모두 `%%`로 적었다. 화면의 글은 UiText로 늘 끼우기(format)를 거쳐 풀리기 때문이다. 세로 숫자의 글은 시장 분위기와 같이 `chart_axis_value`에 `axisLabel`의 글을 끼운 UiText다.

### D-07 (전달 1) 세로 눈금 간격을 찾는 법
단위 3. axisOf의 간격은 10^(floor(log10((max-min)/4)) - 1)부터 10^k × {1, 2, 2.5, 5}를 차례로 보며 (max-min)/4 이상인 첫 값으로 정한다. 가운데 눈금은 (min+max)/2를 BigDecimal(DECIMAL64)로 간격으로 나눈 몫을 사사오입해 다시 곱한다. 소수 오차 없이 지시의 예(700·750·800, -0.5·0·0.5 등)가 나온다.

### D-08 (전달 1) 화면 상태를 만드는 디스패처
단위 3. ItemDetailViewModel은 시장 분위기의 상세 화면 ViewModel과 같이 세 흐름을 합쳐 바로 stateIn한다(화면 상태 만들기를 따로 계산용 디스패처로 옮기지 않음). 값의 흐름 계산은 ObserveItemTrailUseCase가 계산용 디스패처에서 하므로, ViewModel에 남는 일은 고른 범위로 자르고 자리를 내는 것뿐이다.

### D-09 (전달 1) R-34 "받기 전에는 Undecided" 테스트의 모양
단위 3. "본문이나 값의 흐름을 받기 전"은 값의 흐름을 내는 디스패처를 붙잡아(HeldDispatcher) 확인했다. 첫 화면의 본문(ObserveMoodStatusUseCase)은 키·한 벌·받기 상태가 모두 곧바로 값을 내는 흐름이라, 시장 분위기의 코드를 바꾸지 않고는 붙잡을 수 없다. 지시의 "또는"의 한쪽으로 확인한 것이며, 붙잡은 것을 놓으면 Shown이 되는 것까지 본다.

### D-10 (전달 1) 지금 값 카드의 위 줄 배치
단위 4. 시안의 위 줄은 양 끝 맞춤(space-between)에 사이 12다. "지금 값"에 남는 폭을 주고(weight) 오른쪽에 12를 비워, 날짜 글이 길어져도 두 글 사이가 12보다 좁아지지 않게 했다. 두 글은 바닥선을 맞춘다. 단위는 큰 숫자와 한 글 안에서 앞에 한 칸을 띄워 15 Medium textMuted로 그린다(시안과 같음).

### D-11 (전달 1) 화면의 Undecided와 BackToMain
단위 4. Undecided와 BackToMain은 위쪽 줄 없이 화면 바탕(`background`)만 칠한다. BackToMain에서는 onReturnToMain을 한 번 부른다.

### D-12 (전달 1) 항목 상세의 이동 경로
단위 4. `Routes.item`은 시리즈 ID와 범위 이름을 경로의 칸에 넣을 때 `Uri.encode`를 거친다(지금의 ID는 영문과 숫자뿐이라 바뀌는 글자는 없다). 근거 줄의 콜백은 AppNavHost의 `openItem`이 ItemLink에서 두 값을 꺼내 `Routes.item`으로 경로를 만들고 launchSingleTop으로 쌓는다.

### D-13 (전달 1) 미리보기 상태를 만드는 법
단위 4. ItemPreviewData는 기본 규칙과 손으로 만든 값(물결 모양의 흐름. 하이일드 스프레드는 최근 3년치만)을 실제 ItemTrailCalculator와 ItemChartMapper에 넣어 만든다. 그래서 미리보기의 선, 세로 숫자, 값 없음이 앱과 같은 규칙으로 그려진다. 숫자는 시안과 다르다(예시). 짚은 모습은 `TouchedChartCard`를 쓰도록 화면 그리기 함수에 미리보기용 `touchedAt`을 두었다.

## BACKLOG

### D-14 (전달 1) 시장 분위기 미리보기의 낡은 주석
`feature/marketmood/presentation`의 RegimeScreen, PricePositionScreen, RateBurdenScreen 미리보기 위 주석 "(이 변경의 앱은 콜백이 없어 ›가 없다)"가 이제 틀리다(AppNavHost가 콜백을 넘긴다). 이번 변경은 시장 분위기의 코드를 바꾸지 않아 두었다. 다음에 시장 분위기를 고칠 때 지우면 좋다.

### D-15 (전달 1) 숫자 글 바꾸기의 같은 코드
`feature/itemchart/presentation/ItemTextFormatter`와 `feature/marketmood/presentation/MoodTextFormatter`가 같은 반올림·부호 규칙(소수 자리 사사오입, 부호 붙이기, 목표 퍼센트, 물가와 목표의 차이)을 따로 갖고 있다(지시 P-13대로 나눔). 규칙을 바꿀 때 두 곳을 함께 고쳐야 하므로, 공용 부분을 `core/ui`의 숫자 글 도우미로 옮기면 좋다.

## SPEC-ISSUE

없음

## BUG

없음

## TECH-LIMIT

없음
