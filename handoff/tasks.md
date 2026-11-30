# Tasks: 항목 차트 신규 개발

기능: 항목 차트
변경: 신규 개발 (CS-006)
기준 Plan: 1.0.0
상태: 구현 중

| 전달 | 날짜 | 이유 |
|---|---|---|
| 1 | 2026-12-01 | 최초 전달 |

## 1. 개요
항목 차트는 앱이 받는 항목 하나(ETF 14개의 종가, FRED 시리즈 여섯)의 지금 값과 그 값이 지나온 흐름을 항목 상세 화면에 차트로 보여 주는 기능이다. 쓰는 사람은 매일·매달 앱을 여는 장기 투자자이고, 판정(장세, 주가 위치, 금리 부담)의 근거가 된 값이 어떻게 와 있는지를 본다. 신호가 아니라 상태를 읽는 것이라 차트에 사고팔 때를 표시하지 않고, 차트의 숫자에는 그 뜻을 함께 적는다.
이번에 할 일은 항목 상세 화면 하나를 새 기능 `feature/itemchart`로 만들고, 시장 분위기의 장세·주가 위치·금리 부담 화면(섹터의 화면 포함)의 근거 줄을 누르면 그 화면이 열리게 잇는 것이다. 값은 따로 받거나 저장하지 않고, 시장 분위기가 내주는 받아 둔 값과 날짜들(ObserveMarketDataSnapshotUseCase)과 첫 화면의 본문(ObserveMoodStatusUseCase)만 쓴다. 지금 값은 들어온 화면의 근거 숫자와 같아야 한다(같은 날, 같은 규칙).
차트는 시장 분위기 버전업-005가 `core/ui/chart`에 만든 차트 카드(ChartCard, ChartBuilder)를 그대로 쓴다. 항목 차트에만 있는 선 모양(가는 선, 점선 모양의 선, 마지막 점이 없는 선, 달마다의 점, 평균 선의 색, 색이 있는 점선 범례)은 `core/ui/chart`에 기본값이 있는 칸으로 더한다. 기본값은 지금 그리는 모양 그대로라 시장 분위기의 차트는 바뀌지 않는다.
바꾸지 않는 것: 시장 분위기의 코드(`feature/marketmood`, 그 테스트와 미리보기 포함), 설정과 홈 화면 위젯의 코드, 받기와 저장. 시장 분위기의 상세 화면 셋은 이미 `onOpenItem: ((ItemLink) -> Unit)?`를 받고, 콜백이 있으면 근거 줄에 ›를 그리고 누를 수 있게 되어 있다. 이번에는 AppNavHost가 그 콜백을 넘기기만 한다.

아래 "시안"은 `https://claude.ai/artifact/LuRSF8bSPDqruAbnUSfye9`다. 단위 1과 단위 4에서 쓴다.

아래 테스트 지시에서 쓰는 것:
- "시험용 규칙"은 `MoodTestData.RULES`(시장 분위기의 테스트 데이터), "데이터 A"는 `MoodTestData.dataA()`다. 데이터 A에서는 모든 항목의 지금 값을 낼 수 있다(SPY 등 종가 100, T10Y2Y 0.60, BAMLH0A0HYM2 3.00, DFII10 2.00, DGS10 4.00, DFF 3.50, CPIAUCSL 2025-10까지 300, 그 뒤 309. 마지막 날 2026-11-23(월)).
- "작은 평균 규칙"은 시험용 규칙에서 장세의 메인 기간(3m)의 평균 일수만 3으로 바꾼 것이다. 매매 판단의 짧은 평균 일수는 시험용 규칙대로 5다. 그래서 ETF의 짧은 평균은 3일, 긴 평균은 5일이다.
- "받아 둔 값과 날짜들"(MarketDataSnapshot)은 테스트에서 직접 만들어도 된다. 따로 적지 않으면 rules는 작은 평균 규칙, broadMarketAsOfDate는 2026-11-23, 나머지 맵은 Given에 적은 것만 든다.
- "ETF 값 E"는 SPY의 종가가 2026-11-13, 11-16, 11-17, 11-18, 11-19, 11-20, 11-23에 차례로 10, 11, 12, 13, 14, 15, 17이고 targetAsOfDates가 `broad_market` → 2026-11-23인 받아 둔 값과 날짜들이다.
- "물가 값 C"는 CPIAUCSL이 2024-09-01부터 2026-10-01까지 매달 1일에 100, 101, 102, …(2024-09가 100이고 달마다 1씩 더함, 2026-10이 125)이되 2025-10-01 값(113)만 없고, inflationMonth가 2026-09인 받아 둔 값과 날짜들이다(2026-10은 12달 전 값이 없어 낼 수 없다).
- 가로·세로 자리는 소수 여섯 자리까지 맞으면 된다(오차 1e-6).

## 2. 구현 단위

### 단위 1: 공용 차트의 선 모양과 테마

**만들거나 고칠 것**
- 수정 ChartLine, ChartColor, ChartLegendItem (core/ui/chart, `ChartUiState.kt`)
- 수정 그리기 함수 (core/ui/chart, `ChartDrawing.kt`)
- 수정 ChartCard (core/ui/chart) — 짚은 날의 점 크기와 범례의 색 있는 점선만
- 수정 AppColors, AppDimens, AppTypography (core/ui/theme)

**지시**
- 새 용어의 영어 이름: 항목 차트 `ItemChart`(기능 패키지 `itemchart`), 항목 상세 `ItemDetail`, 항목의 종류 `ItemKind`, 값의 흐름 `ItemTrail`, 값의 흐름의 하루 `ItemTrailPoint`, 지금 값 `currentValue`, 평균 선 `averageLine`, 마지막 날 `endDate`. 처음 선언하는 곳 위에 `// 용어: (한국어 이름)` 주석을 단다. 뒤 단위에서 처음 쓰는 이름도 같다. 있는 이름(항목 `Indicator`, 대상 `MarketTarget`, 범위 `ChartRange`, 차트 카드 `ChartCard`, 짚기 `touch`, 값 없음 `noData`, 숫자 설명 `explanation`, 받아 둔 값과 날짜들 `MarketDataSnapshot`, 첫 화면의 본문 `MoodStatus`, 기준 날짜 `asOfDate`, 1년 전과의 차이 `yearChange`, 물가 목표 `inflationTarget`)은 그대로 쓴다.
- ChartLine에 기본값이 있는 칸을 더한다. 기본값은 지금 그리는 모양이라 시장 분위기의 선은 바뀌지 않는다. (R-06, R-09, R-37, P-08)
  - `data class ChartLine(val points: List<ChartPosition>, val color: ChartColor, val width: ChartLineWidth = ChartLineWidth.NORMAL, val dashed: Boolean = false, val lastPoint: Boolean = true, val valueDots: Boolean = false)`
  - `enum class ChartLineWidth { NORMAL, THIN }`: NORMAL은 지금 굵기(차트 카드 2, 작은 차트 1.5 그대로), THIN은 1.5(차트 카드의 평균 선).
  - dashed가 참이면 선을 점선 모양(선 5, 틈 3)으로 그린다. 이것은 선의 그리는 모양이고 가로 점선(ChartReference)과 다르다.
  - lastPoint가 거짓이면 마지막 점을 찍지 않는다.
  - valueDots가 참이면 점마다 반지름 2의 점(선의 색, 흰 테 없음)을 찍는다(물가의 달마다 점).
- ChartColor에 `AVERAGE_SHORT`(짧은 평균 선, 파랑), `AVERAGE_LONG`(긴 평균 선, 갈색)을 더한다. 선의 색과 범례의 색은 아래 테마 값이다. 띠에는 쓰지 않지만 `band()`가 모든 값을 받게(when이 빠짐없게) 같은 색을 돌려준다. (R-09, P-08)
- 범례의 점선(REFERENCE)은 ChartLegendItem의 color가 있으면 그 색의 점선으로, 없으면 지금처럼 회색 점선(`chartReference`)으로 그린다. 점선의 모양(굵기 2, 점 3, 틈 3, 폭 16)은 지금 그대로다. 시장 분위기의 범례 점선은 color가 null이라 바뀌지 않는다. (R-09, P-08)
- 그리기: 선을 모두 그린 뒤 마지막 점과 값마다의 점을 그린다(선이 여럿일 때 주 선의 마지막 점이 평균 선에 가리지 않게). 선마다 굵기, 점선 모양, 마지막 점, 값마다의 점을 따른다. 차트 카드와 작은 차트가 같은 그리기 함수를 쓴다. 띠, 가로 점선, 세로 숫자, 아래 날짜, 값 없음, 짚기와 말풍선은 그대로다. (P-08)
- 짚은 날의 점(R-16): 그날의 점이 둘 이상이면(ys가 둘 이상) 반지름 4(흰 테 2), 하나면 지금처럼 5다(시안 `Item-SMHTouch`의 점 셋, `Item-RealYield`의 점 하나). 점의 색은 지금처럼 모두 선의 검정이다. 말풍선의 모양과 크기는 지금 ChartCard 그대로다(시안의 말풍선 높이와 몇 px 다른 것은 ChartCard가 맞다).
- 공용 테마에 항목 상세 시안(아래 단위 4의 표)에만 있는 값을 더한다. 1px = 1dp(글자는 1sp). 있는 값은 바꾸지 않고, 쓰는 곳이 다르면 값이 같아도 따로 둔다. (R-13, P-08)
  - AppColors: 짧은 평균 선 `#2457C5`, 긴 평균 선 `#9A6A00`.
  - AppDimens: 가는 선 굵기 1.5, 점선 모양의 선 선 5·틈 3, 달마다의 점 반지름 2, 짚은 점이 여럿일 때 반지름 4. 지금 값 카드: 안쪽 여백 16, 덩어리 사이 12, 위 줄의 두 글 사이 12.
  - AppTypography: 지금 값의 큰 숫자 34 Bold(줄 높이 1.2). 그 밖의 지금 값 카드 글은 있는 것을 쓴다: "지금 값" 14 Normal(`small`), 날짜 13 Normal(`caption`), 단위 15 Medium(`bodyMedium`), 그 아래 한 줄 13 Normal(`caption`). 색은 큰 숫자만 `text`, 나머지는 `textMuted`.

**테스트 지시**
- R-37, P-08 (ChartLine의 기본값): Given 점과 색만 넘겨 만든 ChartLine / Then width NORMAL, dashed 거짓, lastPoint 참, valueDots 거짓이다
- 있던 테스트(시장 분위기의 ChartBuilderTest, MoodUiMapperChartTest 등, LayerBoundaryTest)가 모두 그대로 통과한다

**확인 기준**
- 테스트 통과, 컴파일 오류 없음

### 단위 2: 항목의 종류와 값의 흐름 (Domain)

**만들거나 고칠 것**
- 신규 ItemKind (feature/itemchart/domain)
- 신규 ItemCatalog (feature/itemchart/domain)
- 신규 ItemTrail, ItemTrailPoint, ItemCurrentValue (feature/itemchart/domain)
- 신규 ItemTrailCalculator (feature/itemchart/domain)
- 신규 ItemTrailLookup (feature/itemchart/domain)
- 신규 ObserveItemTrailUseCase (feature/itemchart/domain)

**지시**
- ItemKind: `sealed interface ItemKind { val seriesId: String }`. 항목의 종류와 그 항목을 그리는 데 드는 규칙 값이다. (R-01, P-03)
  - `Etf(val target: MarketTarget, val shortAverageDays: Int, val longAverageDays: Int)`: seriesId는 `target.closeSeries.seriesId`. 짧은 평균 일수는 장세 메인 기간의 평균 일수(`regime.mainPeriod().averageDays`, 기본 50), 긴 평균 일수는 매매 판단의 짧은 평균 일수(`valuation.shortAverageDays`, 기본 200). (R-24)
  - `BondSignal(val series: IndicatorSeries, val scoring: ScoringRule)`: 장세의 채권 신호 항목. scoring은 그 항목의 점수 기준(HighIsGood 또는 LowIsGood).
  - `RealYield(val series: IndicatorSeries, val yearAgoDays: Int)`
  - `Treasury10y(val series: IndicatorSeries)`, `PolicyRate(val series: IndicatorSeries)`
  - `Inflation(val series: IndicatorSeries, val target: Double)`: target은 물가 목표(비율, 0.02).
  - 앞 다섯의 seriesId는 `series.seriesId`다.
- ItemCatalog: `object ItemCatalog { fun find(rules: MoodRules, seriesId: String): ItemKind? }`. 시리즈 ID를 코드에 적지 않고 규칙에서의 자리로 가른다. 이 순서로 먼저 맞는 것: 대상(`rules.targets()`)의 종가 시리즈 → Etf, 장세 묶음의 항목 가운데 받는 값이 `IndicatorInput.Series`이고 점수 기준이 HighIsGood 또는 LowIsGood인 것 → BondSignal, 매매 판단의 `realYieldSeries` → RealYield, `treasury10ySeries` → Treasury10y, `policyRateSeries` → PolicyRate, `consumerPriceSeries` → Inflation. 어디에도 없으면 null. (R-01, R-26, P-03)
- ItemTrail (R-04, R-23~R-27)
  - `data class ItemTrailPoint(val date: LocalDate, val value: Double, val shortAverage: Double? = null, val longAverage: Double? = null)`: 하루(물가는 달 하나, 날짜는 그 달 1일). 평균은 Etf만이고 낼 수 없는 날은 null.
  - `data class ItemCurrentValue(val date: LocalDate, val value: Double, val shortAverage: Double?, val longAverage: Double?, val yearChange: Double?)`: 마지막 날의 값과 그날. 평균은 Etf만, yearChange는 RealYield만이다. 물가의 목표와의 차이는 싣지 않는다(화면 쪽이 값과 목표로 시장 분위기 R-69와 같은 반올림으로 낸다, 단위 3).
  - `data class ItemTrail(val kind: ItemKind, val endDate: LocalDate, val points: List<ItemTrailPoint>, val references: List<Double>, val current: ItemCurrentValue)`: points는 날짜 오름차순으로 받아 둔 첫 날부터 마지막 날까지. references는 점선의 값(R-26).
- ItemTrailCalculator: `class ItemTrailCalculator @Inject constructor()`, `fun trail(snapshot: MarketDataSnapshot, kind: ItemKind): ItemTrail?`. 순수 계산이다. (R-21~R-27, R-30, R-35, P-02, P-04, P-05)
  - 마지막 날(R-23, P-04): Etf는 `snapshot.targetAsOfDates[target.id]`, BondSignal·RealYield·Treasury10y·PolicyRate는 `snapshot.seriesDates[seriesId]`, Inflation은 `snapshot.inflationMonth`의 1일. 시장 분위기가 내준 날짜를 그대로 쓰고 스스로 내지 않는다. 마지막 날이 없으면 null.
  - 값: `snapshot.values[seriesId]`를 날짜 오름차순으로(같은 날짜가 여럿이면 앞의 것 하나), 마지막 날 뒤의 값은 버린다. 값이 없는 날은 목록에 없으니 건너뛴다(R-22). 거르기를 따로 하지 않는다(장이 끝나지 않은 날과 숫자가 아닌 값은 시장 분위기가 이미 걸렀다, R-21).
  - 평균 선(R-24, P-05): Etf는 날마다 그날을 포함한 최근 N개 종가의 평균(짧은 평균 N = shortAverageDays, 긴 평균 N = longAverageDays). 받아 둔 첫 날부터 세어 종가가 N개 이상인 날부터 낸다. 받아 둔 값 전체로 한 번 내고(범위로 자르는 것은 화면 쪽), 합을 이어 가며 낸다.
  - 물가(R-25): 받아 둔 소비자물가 값을 달마다(같은 달이 여럿이면 날짜순 앞의 것, InflationRates와 같은 규칙) 모아, 달마다 `그 달 값 ÷ 12달 전 달 값 - 1`. 그 달이나 12달 전 달의 값이 없는 달은 넣지 않는다. 하루의 날짜는 그 달 1일이다.
  - 점선(R-26): BondSignal은 HighIsGood이면 [zeroFrom, plusFrom], LowIsGood이면 [plusBelow, minusAbove]. Inflation은 [target]. 그 밖은 빈 목록.
  - 지금 값: 마지막 날의 하루. 그날 값이 없으면 null(R-30).
  - 1년 전과의 차이(RealYield, R-35, P-02): `snapshot.broadMarketAsOfDate`에서 yearAgoDays일(달력) 앞의 날이나 그 전의 날 가운데 값이 있는 가장 가까운 날의 값을 지금 값에서 뺀다. 시장 분위기 ValuationCalculator(시장 분위기 R-79)와 같은 규칙이다. broadMarketAsOfDate가 없거나 그런 날이 없으면 null(지금 값 카드에 드는 값을 낼 수 없다, Plan Q-02).
- ItemTrailLookup: `sealed interface ItemTrailLookup { data object Unknown; data class NoValue(val kind: ItemKind, val rules: MoodRules); data class Ready(val trail: ItemTrail, val rules: MoodRules) }`. Unknown은 규칙에 없는 시리즈 ID, NoValue는 지금 값을 낼 수 없음. (P-06)
- ObserveItemTrailUseCase: `class ObserveItemTrailUseCase @Inject constructor(observeSnapshot: ObserveMarketDataSnapshotUseCase, calculator: ItemTrailCalculator, @DefaultDispatcher dispatcher: CoroutineDispatcher)`, `operator fun invoke(seriesId: String): Flow<ItemTrailLookup>`. 받아 둔 값과 날짜들이 올 때마다 ItemCatalog로 종류를 찾고(없으면 Unknown) 계산기로 값의 흐름을 낸다(없으면 NoValue). 계산용 디스패처에서 돌고, 같은 값이면 내지 않는다. 받기를 청하지 않는다(R-20). Hilt 모듈은 두지 않는다(생성자 주입만). (R-19, R-20, R-33, R-38, P-05, P-14)

**테스트 지시**
- R-01 (ItemCatalog, 기본 규칙 `DefaultMoodRules.rules`)
  - Given 대상 열넷의 종가 시리즈 ID(SPY, QQQ, SMH, XLK, XLF, XLE, XLV, XLY, XLP, XLI, XLB, XLU, XLRE, XLC) / Then 모두 Etf이고 target.id는 그 대상(SPY는 `broad_market`, SMH는 `semiconductors`), 짧은 평균 일수 50, 긴 평균 일수 200
  - Given T10Y2Y / Then BondSignal, scoring HighIsGood(0.0, 0.5). Given BAMLH0A0HYM2 / Then BondSignal, scoring LowIsGood(4.0, 6.0)
  - Given DFII10 / Then RealYield, yearAgoDays 365. DGS10 / Treasury10y. DFF / PolicyRate. CPIAUCSL / Inflation, target 0.02
  - Given `XXX`, `BAA10Y` / Then null
  - Given 작은 평균 규칙, SPY / Then Etf의 짧은 평균 일수 3, 긴 평균 일수 5 (평균 일수가 규칙에서 옴)
- R-04, R-21, R-23, R-24 (ETF. ETF 값 E, Etf(SPY, 3, 5))
  - Then points는 일곱: (11-13, 10, null, null), (11-16, 11, null, null), (11-17, 12, 11.0, null), (11-18, 13, 12.0, null), (11-19, 14, 13.0, 12.0), (11-20, 15, 14.0, 13.0), (11-23, 17, 15.333333, 14.2). endDate 2026-11-23, references 빈 목록
  - Then current는 날 2026-11-23, 값 17, shortAverage 15.333333, longAverage 14.2, yearChange null
  - Given 같은 값에 targetAsOfDates를 2026-11-20으로 / Then points는 11-20까지 여섯이고 current는 (11-20, 15, 14.0, 13.0)
  - Given targetAsOfDates에 `broad_market`이 없음 / Then null
- R-22, R-23 (FRED의 날마다의 값. DGS10이 2026-11-16 4.10, 11-17 4.20, 11-19 4.30, 11-20 4.40, 11-23 4.92, 11-24 5.00, seriesDates DGS10 → 2026-11-23)
  - Then points는 11-16, 11-17, 11-19, 11-20, 11-23의 다섯(11-18은 없음, 11-24는 마지막 날 뒤라 버림), current (11-23, 4.92)
  - Given seriesDates에 DGS10이 없음 / Then null. Given seriesDates DGS10 → 2026-11-18(그날 값 없음) / Then null
- R-26 (점선): Given 시험용 규칙의 T10Y2Y, BAMLH0A0HYM2, CPIAUCSL의 종류와 값이 있는 데이터 A의 받아 둔 값과 날짜들 / Then references는 각각 [0.0, 0.5], [4.0, 6.0], [0.02]. DFII10, DGS10, DFF, SPY는 빈 목록. Given HighIsGood(0.1, 0.75), LowIsGood(3.5, 6.5)로 바꾼 규칙 / Then [0.1, 0.75], [3.5, 6.5]
- R-04, P-02 (실질금리의 1년 전과의 차이. DFII10이 2025-11-20 1.70, 2025-11-21 1.80, 2026-11-19 2.70, 2026-11-20 2.75, 2026-11-23 2.79, 2026-11-24 2.85, seriesDates DFII10 → 2026-11-23, Inflation 등 다른 값 없음, RealYield(DFII10, 365))
  - Then current는 (2026-11-23, 2.79), yearChange 0.99(2026-11-23의 365일 앞 2025-11-23은 일요일이라 그 전의 가장 가까운 날 2025-11-21의 1.80과 뺌). points는 2026-11-24를 뺀 다섯
  - Given 2025-11-21 값을 2.79로 / Then yearChange 0.0
  - Given 2026-11-23 값이 없고 seriesDates DFII10 → 2026-11-20 / Then current (2026-11-20, 2.75), yearChange 0.95(1년 전 날은 여전히 broadMarketAsOfDate 2026-11-23에서 셈)
  - Given 2025-11-21과 2025-11-20 값이 없음(그 전 값 없음) / Then null. Given broadMarketAsOfDate null / Then null
- R-25, R-23 (물가. 물가 값 C, Inflation(CPIAUCSL, 0.02))
  - Then points는 2025-09-01부터 2026-09-01까지의 달 가운데 2025-10을 뺀 열둘이다. 첫 점 (2025-09-01, 0.12), 2025-11-01은 114 ÷ 102 - 1 = 0.117647, 마지막 점 (2026-09-01, 0.107143). 2026-10은 마지막 달 뒤라 없다
  - Then endDate 2026-09-01, current (2026-09-01, 0.107143), references [0.02]
  - Given inflationMonth null / Then null
  - Given 2026-09-01에 같은 달 값이 둘(2026-09-01 124, 2026-09-15 200) / Then 2026-09의 값은 앞의 것(124)으로 낸 0.107143
- R-35 (시장 분위기와 같은 숫자. 시험용 규칙과 데이터 A에서 DFII10 2025-11-21을 1.50으로, 받아 둔 값과 날짜들은 같은 데이터로 ObserveMarketDataSnapshotUseCase가 낸 것)
  - Then DFII10의 current의 날·값·yearChange(2026-11-23, 2.00, +0.50)가 같은 데이터로 낸 시장 분위기 금리 부담 메인 콘텐츠(MarketOverviewCalculator)의 realYieldDate, realYield, yearChange와 같다
  - Given 같은 데이터에서 DFII10, DGS10, DFF의 2026-11-23을 뺌 / Then DFII10·DGS10·DFF의 current의 날은 모두 2026-11-20이고, DFII10의 날과 yearChange가 시장 분위기 금리 부담 메인의 realYieldDate, yearChange와 같다
  - Then CPIAUCSL의 current는 (2026-10-01, 0.03)이고 시장 분위기 금리 부담 메인의 inflationMonth 2026-10, inflationRate 0.03과 같다
  - Then SPY의 current의 날이 시장 분위기 전체 시장의 기준 날짜와 같다. T10Y2Y의 current가 (2026-11-23, 0.60)이다
- R-19, R-20, R-33, R-38, P-14 (ObserveItemTrailUseCase. 시장 분위기의 가짜 저장소 FakeMoodRulesRepository(작은 평균 규칙), FakeMarketDataRepository와 실제 ObserveMarketDataSnapshotUseCase, 시험용 디스패처)
  - Given 데이터 A / When `invoke("SPY")`를 모은다 / Then Ready이고 trail.current.value 100, rules는 작은 평균 규칙
  - Given 데이터 A / When `invoke("XXX")` / Then Unknown
  - Given 데이터 A에서 SPY만 뺌 / When `invoke("SPY")` / Then NoValue(kind는 Etf, rules)
  - Given Ready를 받은 뒤 / When SPY 2026-11-23을 99.0으로 바꿔 저장 / Then 새 Ready의 current.value 99.0
  - Given `invoke("SPY")`로 Ready를 받은 뒤 / When DGS10만 바꿔 저장 / Then 새 값이 나오지 않는다(SPY의 값의 흐름이 같음)
  - Given 모으는 동안 / Then 가짜 저장소의 받기 요청(fetch)이 없다

**확인 기준**
- 테스트 통과, 컴파일 오류 없음

### 단위 3: 화면 상태 (글, 차트 상태, ViewModel)

**만들거나 고칠 것**
- 신규 ItemTextFormatter (feature/itemchart/presentation)
- 신규 ItemLabels (feature/itemchart/presentation)
- 신규 ItemChartMapper, ItemAxis (feature/itemchart/presentation)
- 신규 ItemDetailUiState, ItemDetailContentUiState, CurrentValueCardUiState (feature/itemchart/presentation)
- 신규 ItemDetailViewModel (feature/itemchart/presentation)
- 신규 이동 경로의 인자 이름 `ITEM_SERIES_ID_ARG`, `ITEM_RANGE_ARG` (feature/itemchart/presentation)
- 수정 `app/src/main/res/values/strings.xml`

**지시**
- 이동 경로의 인자 이름: `const val ITEM_SERIES_ID_ARG = "seriesId"`, `const val ITEM_RANGE_ARG = "range"`. range의 값은 ChartRange의 이름(`THREE_MONTHS` 등)이다. (P-01, P-07)
- ItemTextFormatter: `class ItemTextFormatter`(Android에 기대지 않음). 반올림은 시장 분위기의 MoodTextFormatter와 같다(십진 표기 기준 사사오입, 음수 부호는 하이픈, 0에는 부호 없음). 시장 분위기의 코드는 쓰지 않고 이 기능 안에 둔다(P-13). 내놓는 것: (R-04, R-05, R-11, R-17, R-23, P-13)
  - `fun value(kind: ItemKind, value: Double): String`(R-05): Etf는 소수 두 자리("718.78"), BondSignal 가운데 HighIsGood(장단기 금리차)는 부호와 소수 두 자리와 "%p"("+0.28%p", 0이면 "0.00%p"), LowIsGood(하이일드 스프레드)·RealYield·Treasury10y·PolicyRate는 소수 두 자리와 "%"("3.63%"), Inflation은 비율에 100을 곱해 소수 한 자리와 "%"(0.037 → "3.7%").
  - `fun dateLine(kind: ItemKind, date: LocalDate): UiText`(R-23): Etf "11월 24일 종가 (미국)", Inflation "9월 값", 그 밖 "11월 23일 값".
  - `fun tooltipDate(kind: ItemKind, date: LocalDate): UiText`(R-17): Inflation은 "2026년 9월", 그 밖은 "2026년 10월 5일"(있는 문구 `chart_date`).
  - `fun signedPercentPoint(value: Double): String`("+0.99%p"), `fun inflationGap(rate: Double, target: Double): String`(상승률을 소수 한 자리 퍼센트로 반올림한 값에서 목표를 뺀 차이, 부호와 소수 한 자리와 "%p", (0.037, 0.02)는 "+1.7%p". 시장 분위기 R-69와 같다), `fun targetPercent(target: Double): String`(0.02는 "2", 0.025는 "2.5").
  - `fun ruleNumber(value: Double, signed: Boolean): String`: 규칙의 기준 숫자를 문구에 끼울 때. 끝의 0을 뗀다. signed면 양수에 "+"(0.5는 "+0.5", 0은 "0"), 아니면 그대로(4.0은 "4", 3.5는 "3.5").
  - `fun axisLabel(kind: ItemKind, tick: BigDecimal): String`(R-10): 세로 숫자. 끝의 0을 떼고(-0은 "0"), Etf는 숫자만("700", "12.5"), HighIsGood은 부호를 붙여 단위 없이("+0.5", "0", "-1"), 그 밖은 "%"를 붙인다("4%", "2.5%". 물가는 퍼센트로 바꾼 눈금이라 "3%").
- ItemLabels: 항목마다의 문구(리소스와 끼울 숫자의 자리)를 고른다. Etf, RealYield, Treasury10y, PolicyRate, Inflation은 종류로, BondSignal은 시리즈 ID로 고른다(T10Y2Y는 장단기 금리차, BAMLH0A0HYM2는 하이일드 스프레드). 문구가 없는 채권 신호 시리즈 ID면 null을 돌려주고 그 항목은 찾지 못한 것으로 본다(P-03). 문구는 아래 "화면의 글"이다. (R-01, R-04, R-07~R-09, R-28, P-03)
- 화면의 글 (R-01, R-03, R-04, R-07, R-08, R-09, R-12, R-17, R-23, R-28). 일수, 기간, 기준 숫자, 목표는 끼우는 자리로 두고 규칙의 값을 끼운다(R-12). 아래에서 {50}은 Etf의 짧은 평균 일수, {200}은 긴 평균 일수, {2}는 장세 주식 묶음의 평균 대비 항목(ScoringRule.AboveAverage)의 averageBand × 100(`targetPercent`처럼), {+0.5}·{0}은 장단기 금리차의 plusFrom·zeroFrom(`ruleNumber(…, signed = true)`), {4}·{6}은 하이일드 스프레드의 plusBelow·minusAbove(`ruleNumber(…, signed = false)`), {2년}은 매매 판단 메인 기간의 이름(`3개월`, `2년`처럼 기간의 이름, 있는 문구 `period_months`·`period_years`), {목표}는 `targetPercent(target)`, {SPY}는 그 ETF 기호다.

| 항목 | 위쪽 줄의 이름 / 옆 글 | 지금 값 아래 한 줄 | 차트 카드 작은 글 | 숫자 설명 세 줄 | 범례 | 말풍선의 줄 이름 |
|---|---|---|---|---|---|---|
| ETF | "{SPY} 종가" / 그 대상의 화면 이름(`TargetNames.nameRes(target.id)`, 없으면 옆 글 없음) | "{50}일 평균 758.64 · {200}일 평균 733.04". 평균 하나가 없으면 있는 것만, 둘 다 없으면 줄이 없다 | "종가와 평균 선" | "세로 숫자는 {SPY} 가격(달러)", "종가가 {50}일 평균보다 {2}% 넘게 위면 장세의 평균 대비가 +1, {2}% 넘게 아래면 -1", "{200}일 평균과의 차이는 주가 위치의 근거" | 선 "종가", 선(AVERAGE_SHORT) "{50}일 평균 (장세)", 점선(AVERAGE_LONG) "{200}일 평균 (주가 위치)" | "종가", "{50}일 평균", "{200}일 평균" |
| 장단기 금리차 | "장단기 금리차" / "T10Y2Y" | "10년물 - 2년물 · {+0.5}%p 이상이면 +1, {0}~{+0.5}%p면 0, {0} 미만이면 -1" | "날마다의 값" | "세로 숫자는 장단기 금리차(%p). 10년물 국채 금리에서 2년물 국채 금리를 뺀 값", "0 아래(장단기 금리 역전)면 시장이 경기가 나빠질 것을 걱정한다는 뜻으로 읽는다", "점선 {+0.5}%p 이상이면 채권 신호 +1, {0} 아래면 -1" | 선 "장단기 금리차", 점선 "점수 경계 {0}, {+0.5}%p" | "장단기 금리차" |
| 하이일드 스프레드 | "하이일드 스프레드" / 없음 | "{4}% 미만이면 +1, {4}~{6}%면 0, {6}% 넘으면 -1" | "날마다의 값" | "세로 숫자는 하이일드 스프레드(%). 신용이 낮은 회사채가 국채보다 얼마나 더 이자를 주는지", "높을수록 시장이 불안하다는 뜻", "점선 {4}% 아래면 채권 신호 +1, {6}% 위면 -1" | 선 "하이일드 스프레드", 점선 "점수 경계 {4}%, {6}%" | "하이일드 스프레드" |
| 실질금리 | "실질금리" / "DFII10" | "10년물 물가연동국채 금리 · 1년 전보다 +0.97%p". 적는 값(소수 두 자리로 반올림)이 0이면 "10년물 물가연동국채 금리 · 1년 전과 같음" | "날마다의 값" | "세로 숫자는 실질금리(%)", "실질금리 = 10년물 국채 금리에서 시장이 보는 물가를 뺀 값. 높을수록 주식에 부담", "금리 부담 점수는 이 값이 지난 {2년} 중 어디쯤인지로 낸다" | 선 "실질금리" | "실질금리" |
| 10년물 국채 | "10년물 국채" / "DGS10" | "미국 10년 만기 국채 금리" | "날마다의 값" | "세로 숫자는 미국 10년물 국채 금리(%)", "10년물 = 실질금리 + 시장이 보는 물가. 움직임은 대부분 실질금리에서 온다", "판정에는 쓰지 않고 금리 부담의 근거로 보인다" | 선 "10년물 국채" | "10년물 국채" |
| 기준금리 | "기준금리" / "DFF" | "연방기금 실효금리 (은행끼리 하루 빌리는 금리)" | "날마다의 값" | "세로 숫자는 미국 기준금리(%). 연준이 정하는 하루짜리 금리", "시장 금리가 앞으로의 기준금리를 미리 담아, 기준금리는 늦게 따라온다", "판정에는 쓰지 않고 금리 부담의 근거로 보인다" | 선 "기준금리" | "기준금리" |
| 물가 | "물가" / "CPIAUCSL" | "소비자물가 1년 상승률 · 목표 {목표}%보다 +1.7%p" | "달마다의 1년 상승률" | "세로 숫자는 소비자물가가 1년 전보다 오른 비율(%). 달마다 한 점", "점선은 목표 {목표}%", "판정에는 쓰지 않는다. 금리 부담이 쉽게 줄지 않을 까닭을 보인다" | 선 "물가", 점선 "목표 {목표}%" | "물가" |

- FRED의 옆 글은 시리즈 ID 그대로다(번역하지 않는 글). 지금 값 카드의 "지금 값", ETF의 단위 "달러", 값 없음 까닭 줄 "%1$d년 %2$d월부터의 값만 있습니다."와 그 뒤에 붙이는 " FRED가 최근 3년치만 줍니다."(하이일드 스프레드만), 말풍선의 줄 "{이름} {값}"("실질금리 2.95%", "종가 718.78"), 물가의 말풍선 날짜 "%1$d년 %2$d월", 날짜 줄 셋을 더한다. 있는 문구("지나온 흐름", 범위 단추, 아래 날짜, `chart_date`, 대상 이름, "값 없음", 기간의 이름)는 그대로 쓴다. 문구의 이름은 CLI가 정한다. (P-13)
- 화면 상태 (R-02~R-04, R-29~R-31, P-06)
  - `sealed interface ItemDetailUiState { data object Undecided; data class Calculating(val title: UiText, val subtitle: UiText?); data class Shown(val content: ItemDetailContentUiState); data object BackToMain }`
  - `data class ItemDetailContentUiState(val title: UiText, val subtitle: UiText?, val current: CurrentValueCardUiState, val chart: ChartCardUiState)`
  - `data class CurrentValueCardUiState(val dateText: UiText, val value: String, val unit: UiText?, val description: UiText?)`: unit은 ETF만 "달러". description은 지금 값 아래 한 줄.
- ItemChartMapper: `class ItemChartMapper @Inject constructor()`. ItemTrail, 규칙, 고른 범위로 화면 상태를 만든다. 문구의 숫자는 규칙에서 끼운다. 내놓는 것: (R-01, R-04, R-06~R-12, R-16, R-17, R-27, R-28, P-08~P-11, P-13)
  - `fun calculating(kind: ItemKind, rules: MoodRules): ItemDetailUiState.Calculating?`: 위쪽 줄의 이름과 옆 글. ItemLabels가 null이면 null.
  - `fun content(trail: ItemTrail, rules: MoodRules, range: ChartRange): ItemDetailContentUiState?`: ItemLabels가 null이면 null.
  - `fun axisOf(values: List<Double>): ItemAxis`, `data class ItemAxis(val min: Double, val max: Double, val ticks: List<BigDecimal>)`: 세로 범위와 세로 숫자 셋(아래 "세로").
- 지금 값 카드(R-04, R-05, R-23): dateText는 `dateLine(kind, current.date)`, value는 `value(kind, current.value)`, 아래 한 줄은 위 표. 실질금리의 차이는 `signedPercentPoint(yearChange)`, 물가의 차이는 `inflationGap(current.value, target)`. 지금 값 카드는 범위와 상관없다(R-14).
- 차트 카드 (R-06, R-07, R-08, R-09, R-14, R-27, R-28). ChartCardUiState에 subtitle(작은 글), explanations(세 줄), selectedRange(고른 범위), chart, legend(범례), noDataNote(값 없음 까닭), footnote(늘 null)를 싣는다.
  - 범위(R-27): 마지막 날은 trail.endDate, 시작은 `ChartBuilder.startOf(range.months, endDate)`. 하루들은 `ChartBuilder.clip`으로 시작 이상 마지막 날 이하만. 가로 자리는 `ChartBuilder.xOf`(날짜에 비례한다. 시안 `Item-SPY`의 3개월 선은 거래일 순서로 그린 것이라 이 지시와 다르다. 이 지시가 맞다).
  - 그리는 값: 물가는 상승률에 100을 곱한 퍼센트(0.107143 → 10.7143)로 그리고, 점선도 퍼센트(0.02 → 2)로 바꾼다. 그 밖은 값 그대로.
  - 선(R-09, P-08): 주 선 하나(색 LINE, 기본 모양)는 자른 하루마다. 물가의 주 선은 valueDots 참. ETF는 그 뒤에 짧은 평균 선(AVERAGE_SHORT, THIN, lastPoint 거짓, 평균이 있는 날만), 긴 평균 선(AVERAGE_LONG, THIN, dashed 참, lastPoint 거짓, 평균이 있는 날만)을 이 순서로 둔다. 평균이 있는 날이 범위 안에 없으면 그 선은 점이 빈 채로 둔다(그리지 않음).
  - 점선(R-09, R-26): references마다 ChartReference(yOf(그 값)).
  - 세로(R-10, P-09): `axisOf(범위 안에 그리는 모든 선의 값 + 점선의 값)`의 min, max로 yOf를 내고, 세로 숫자는 ticks 셋을 `axisLabel`로 적어 yOf 자리에 둔다. axisOf의 규칙:
    - lo, hi는 받은 값의 최소, 최대. 여유는 (hi - lo) × 0.08이고, hi와 lo가 같으면 max(|lo| × 0.05, 0.05)다. min = lo - 여유, max = hi + 여유.
    - 눈금 간격은 10^k × {1, 2, 2.5, 5}(k는 정수) 가운데 (max - min) ÷ 4 이상인 가장 작은 것이다. 가운데 눈금은 (min + max) ÷ 2를 그 간격의 배수로 반올림한 것(사사오입)이고, ticks는 가운데 눈금 - 간격, 가운데 눈금, 가운데 눈금 + 간격이다. 소수 오차가 생기지 않게 간격과 눈금은 BigDecimal로 낸다.
    - 눈금이 범위 밖이면 범위를 넓힌다: min = min(min, 첫 눈금), max = max(max, 끝 눈금).
    - 그래서 세로 숫자는 늘 셋이고 고른 간격의 둥근 숫자다. 시안의 세로 숫자는 장마다 고른 법이 달라 이 규칙과 다른 곳이 있다(`Item-SPY`의 "693, 734, 776", `Item-RealYield`의 "1.5%" 등). 이 지시가 맞다. 실제 값(2026-11-24까지)으로 채팅이 돌려 보면 SPY 3개월 700·750·800, SMH 2년 200·400·600, 실질금리 2년 2%·2.5%·3%, 하이일드 스프레드 5년 3%·4%·5%, 장단기 금리차 5년 -1·0·+1, 물가 2년 2%·3%·4%다.
  - 아래 날짜(R-11): `ChartBuilder.xLabels(range.months, 시작, 마지막 날)`.
  - 값 없음(R-28, P-11): `ChartBuilder.noData(points의 첫 날, 시작, 마지막 날)`. 평균 선이 늦게 시작하는 것은 따지지 않는다. 있으면 noDataNote는 "{첫 날의 해}년 {달}월부터의 값만 있습니다."이고 하이일드 스프레드만 뒤에 " FRED가 최근 3년치만 줍니다."를 붙인다. 없으면 null.
  - 짚을 수 있는 날(R-16, R-17, P-10): 범위 안의 하루마다 하나. x는 그날의 가로 자리, ys는 주 선과 (ETF는) 그날 값이 있는 평균 선마다의 세로 자리(주 선, 짧은 평균, 긴 평균 순서), lines는 첫 줄 `tooltipDate(kind, 그날)`, 그 아래 같은 순서로 "{이름} {값}"(값은 `value`, ETF의 평균도 소수 두 자리). 그날 값이 없는 평균은 줄과 점을 뺀다.
  - 띠는 없다(bands 빈 목록).
- ItemDetailViewModel: `@HiltViewModel class ItemDetailViewModel @Inject constructor(savedStateHandle: SavedStateHandle, observeItemTrail: ObserveItemTrailUseCase, observeMoodStatus: ObserveMoodStatusUseCase, mapper: ItemChartMapper)`, `val uiState: StateFlow<ItemDetailUiState>`, `fun onRangeSelected(range: ChartRange)`. (R-14, R-15, R-19, R-29~R-32, R-34, P-06, P-07)
  - 인자: 시리즈 ID는 `ITEM_SERIES_ID_ARG`(없으면 빈 글), 처음 범위는 `ITEM_RANGE_ARG`를 ChartRange의 이름으로 읽은 것이다. 읽지 못하면(없거나 틀린 이름) TWO_YEARS다(P-01).
  - 고른 범위는 `MutableStateFlow<ChartRange>`(처음 값은 처음 범위)에만 든다. SavedStateHandle에 넣지 않는다(앱이 다시 만들어지면 처음 범위로, R-32). 기기를 돌려도 ViewModel이 살아 있어 남는다(R-15).
  - 상태: 첫 화면의 본문(observeMoodStatus()), 값의 흐름(observeItemTrail(시리즈 ID)), 고른 범위를 합쳐 위부터: 본문이 돌아갈 본문(`returnsToMain`)이면 BackToMain, 값의 흐름이 Unknown이면 BackToMain, 본문이 CALCULATING이면 `mapper.calculating(kind, rules)`(null이면 BackToMain), 그 밖(ASSESSMENT)이면 Ready일 때 `mapper.content(trail, rules, 고른 범위)`로 Shown(null이면 BackToMain), NoValue면 BackToMain. 둘 다 받기 전에는 Undecided다(stateIn의 처음 값). 새 값이 오거나 범위가 바뀔 때마다 다시 만들고, 범위는 그대로 남는다(R-19).
- `strings.xml`: 위의 문구를 더한다.

**테스트 지시**
아래에서 ItemChartMapper는 `ItemChartMapper()`로 만들고, 글은 UiText를 Android 없이 견줄 수 있게(리소스와 끼운 값으로) 본다. 시장 분위기의 MoodUiMapperChartTest와 같은 방법이면 된다.

- R-05 (ItemTextFormatter.value)
  - Etf: 718.78 → "718.78", 17.0 → "17.00", 15.333333 → "15.33"
  - 장단기 금리차: 0.28 → "+0.28%p", -0.5 → "-0.50%p", 0.0 → "0.00%p", -0.004 → "0.00%p"
  - 하이일드 스프레드 3.63 → "3.63%", 실질금리 2.795 → "2.80%", 10년물 4.9 → "4.90%", 기준금리 3.875 → "3.88%"
  - 물가 0.037 → "3.7%", 0.107143 → "10.7%", 0.03 → "3.0%"
- R-04, R-12 (ItemTextFormatter의 규칙 숫자와 차이): ruleNumber(0.5, 참) "+0.5", (0.0, 참) "0", (0.75, 참) "+0.75", (4.0, 거짓) "4", (3.5, 거짓) "3.5". signedPercentPoint(0.97) "+0.97%p". inflationGap(0.037, 0.02) "+1.7%p", (0.107143, 0.02) "+8.7%p", (0.015, 0.02) "-0.5%p". targetPercent(0.02) "2", (0.025) "2.5"
- R-23, R-17 (날짜 글): Etf, 2026-11-24 → "11월 24일 종가 (미국)". DFII10, 2026-11-23 → "11월 23일 값". 물가, 2026-09-01 → "9월 값". 말풍선 날짜: DFII10, 2026-10-05 → "2026년 10월 5일", 물가, 2026-09-01 → "2026년 9월"
- R-10, P-09 (axisOf와 axisLabel)
  - Given [689.8, 779.05] / Then ticks 700, 750, 800, min 682.66, max 800(끝 눈금이 범위 밖이라 넓힘)
  - Given [-1.08, 0.6, 0.0, 0.5] / Then ticks -0.5, 0, 0.5, min -1.2144, max 0.7344
  - Given [-1.2, 1.2] / Then ticks -1, 0, 1, min -1.392, max 1.392
  - Given [3.0] (하나뿐) / Then ticks 2.9, 3, 3.1, min 2.85, max 3.15
  - Given [10, 17] / Then ticks 10, 12.5, 15, min 9.44, max 17.56
  - axisLabel: Etf 700 → "700", 12.5 → "12.5". 장단기 금리차 -0.5 → "-0.5", 0(음의 0 포함) → "0", 1 → "+1". 하이일드 스프레드 4 → "4%". 실질금리 2.5 → "2.5%". 물가 3 → "3%"
- R-01, R-03 (위쪽 줄): calculating과 content의 title·subtitle이 항목마다 위 표와 같다: SPY "SPY 종가"·"전체 시장", SMH "SMH 종가"·"반도체", 대상 열넷 모두 옆 글이 있다. T10Y2Y "장단기 금리차"·"T10Y2Y", BAMLH0A0HYM2 "하이일드 스프레드"·null, DFII10 "실질금리"·"DFII10", DGS10 "10년물 국채"·"DGS10", DFF "기준금리"·"DFF", CPIAUCSL "물가"·"CPIAUCSL". Given 규칙의 채권 신호에 `BAA10Y`(HighIsGood) 항목을 더한 규칙과 그 종류 / Then calculating과 content가 null
- R-04, R-06~R-11, R-16, R-17, R-27, R-28 (ETF 값 E, 작은 평균 규칙, 범위 THREE_MONTHS)
  - 지금 값 카드: dateText "11월 23일 종가 (미국)", value "17.00", unit "달러", description "3일 평균 15.33 · 5일 평균 14.20"
  - 차트 카드: subtitle "종가와 평균 선", explanations "세로 숫자는 SPY 가격(달러)", "종가가 3일 평균보다 2% 넘게 위면 장세의 평균 대비가 +1, 2% 넘게 아래면 -1", "5일 평균과의 차이는 주가 위치의 근거", selectedRange THREE_MONTHS, footnote null, bands 빈 목록, references 빈 목록
  - 범례: [LINE LINE "종가", LINE AVERAGE_SHORT "3일 평균 (장세)", REFERENCE AVERAGE_LONG "5일 평균 (주가 위치)"]
  - 선 셋: 종가(LINE, NORMAL, lastPoint 참) 점 일곱, 첫 점 (0.891304, 0.931034), 마지막 점 (1.0, 0.068966). 3일 평균(AVERAGE_SHORT, THIN, lastPoint 거짓) 점 다섯(11-17부터). 5일 평균(AVERAGE_LONG, THIN, dashed 참, lastPoint 거짓) 점 셋(11-19부터)
  - 세로: 세로 숫자 "10" 0.931034, "12.5" 0.623153, "15" 0.315271 (axisOf의 min 9.44, max 17.56). 아래 날짜 "9월" 0.097826, "10월" 0.423913, "11월" 0.760870
  - 값 없음: noData (0, 0.891304)(시작 2026-08-23보다 첫 종가 11-13이 늦음), noDataNote "2026년 11월부터의 값만 있습니다."(덧붙임 없음)
  - 짚을 수 있는 날 일곱. 첫 날: x 0.891304, ys 하나, lines ["2026년 11월 13일", "종가 10.00"]. 11-17: ys 둘, lines ["2026년 11월 17일", "종가 12.00", "3일 평균 11.00"]. 마지막: x 1.0, ys 셋, lines ["2026년 11월 23일", "종가 17.00", "3일 평균 15.33", "5일 평균 14.20"]
- R-14 (범위): Given ETF 값 E에서 범위 ONE_YEAR / Then 차트 카드의 selectedRange ONE_YEAR, 아래 날짜 "25년 12월" 0.021918, "26년 4월" 0.353425, "26년 8월" 0.687671, 지금 값 카드는 THREE_MONTHS일 때와 같다
- R-09, R-25, R-27, R-28 (물가. 물가 값 C, 시험용 규칙, 범위 TWO_YEARS)
  - 지금 값 카드: dateText "9월 값", value "10.7%", unit null, description "소비자물가 1년 상승률 · 목표 2%보다 +8.7%p"
  - 차트 카드: subtitle "달마다의 1년 상승률", explanations 둘째 줄 "점선은 목표 2%", 범례 [LINE LINE "물가", REFERENCE null "목표 2%"]
  - 선 하나(valueDots 참) 점 열둘, 마지막 점 (1.0, 0.162946). 점선 하나 0.84375. 세로 숫자 "0%" 1.0, "5%" 0.609375, "10%" 0.21875 (min 0, max 12.8)
  - 아래 날짜 "24년 9월" 0, "25년 5월" 0.331507, "26년 1월" 0.667123, "26년 9월" 1.0
  - noData (0, 0.5), noDataNote "2025년 9월부터의 값만 있습니다."
  - 마지막 짚을 수 있는 날의 lines ["2026년 9월", "물가 10.7%"]. 2025-10의 짚을 수 있는 날은 없다
- R-04, R-08, R-09, R-28 (FRED 항목. 시험용 규칙과 데이터 A로 만든 받아 둔 값과 날짜들, 범위 FIVE_YEARS)
  - 장단기 금리차: value "+0.60%p", description "10년물 - 2년물 · +0.5%p 이상이면 +1, 0~+0.5%p면 0, 0 미만이면 -1", explanations 셋째 줄 "점선 +0.5%p 이상이면 채권 신호 +1, 0 아래면 -1", 범례 [LINE LINE "장단기 금리차", REFERENCE null "점수 경계 0, +0.5%p"], 점선 둘, noDataNote "2024년 11월부터의 값만 있습니다."(덧붙임 없음)
  - 하이일드 스프레드: value "3.00%", description "4% 미만이면 +1, 4~6%면 0, 6% 넘으면 -1", 범례 [LINE LINE "하이일드 스프레드", REFERENCE null "점수 경계 4%, 6%"], noDataNote "2024년 11월부터의 값만 있습니다. FRED가 최근 3년치만 줍니다."
  - 실질금리: value "2.00%", description "10년물 물가연동국채 금리 · 1년 전과 같음", explanations 셋째 줄 "금리 부담 점수는 이 값이 지난 2년 중 어디쯤인지로 낸다", 범례 [LINE LINE "실질금리"], 점선 없음. 데이터 A에서 DFII10 2025-11-21을 1.03으로 바꾸면 description "10년물 물가연동국채 금리 · 1년 전보다 +0.97%p"
  - 10년물 국채 value "4.00%", description "미국 10년 만기 국채 금리". 기준금리 value "3.50%", description "연방기금 실효금리 (은행끼리 하루 빌리는 금리)"
  - 범위 TWO_YEARS(시작 2024-11-23, 데이터 A의 첫 날 2024-11-25보다 이름) / Then 다섯 모두 noData (0, 0.002740)이고 noDataNote가 있다. 범위 ONE_YEAR / Then noData null, noDataNote null
- R-12 (문구의 숫자가 규칙에서 옴): Given 작은 평균 규칙에서 장세 평균 대비 기준 0.03, 메인 기간 평균 일수 40, 매매 판단 짧은 평균 일수 150, 매매 판단 메인 기간 `3y`, 장단기 금리차 HighIsGood(0.0, 0.75), 하이일드 스프레드 LowIsGood(3.5, 6.5), 물가 목표 0.025로 바꾼 규칙(ItemCatalog로 다시 찾은 종류) / Then ETF의 explanations 둘째 줄 "종가가 40일 평균보다 3% 넘게 위면 장세의 평균 대비가 +1, 3% 넘게 아래면 -1", 셋째 줄 "150일 평균과의 차이는 주가 위치의 근거", 범례 "40일 평균 (장세)", "150일 평균 (주가 위치)". 장단기 금리차 description "10년물 - 2년물 · +0.75%p 이상이면 +1, 0~+0.75%p면 0, 0 미만이면 -1", 범례 "점수 경계 0, +0.75%p". 하이일드 스프레드 description "3.5% 미만이면 +1, 3.5~6.5%면 0, 6.5% 넘으면 -1". 실질금리 셋째 줄 "… 지난 3년 중 …". 물가 "점선은 목표 2.5%", 범례 "목표 2.5%". 범위 단추 이름은 바뀌지 않는다(ChartRange의 고정 문구)
- R-14, R-15, R-19, R-29~R-32, R-34, R-38 (ItemDetailViewModel. 시장 분위기의 가짜 저장소와 실제 ObserveMarketDataSnapshotUseCase, ObserveMoodStatusUseCase(한 벌의 디스패처는 시장 분위기의 HeldDispatcher처럼 붙잡아 둘 수 있게), 작은 평균 규칙, 데이터 A, 키 둘 AVAILABLE)
  - Given 인자 (SPY, `THREE_MONTHS`) / Then Shown이고 chart.selectedRange THREE_MONTHS, title "SPY 종가", current.value "100.00"
  - Given 인자 (DFII10, `TWO_YEARS`) / Then selectedRange TWO_YEARS. Given (DFII10, `WRONG`), (DFII10, 범위 인자 없음) / Then TWO_YEARS
  - Given Shown(THREE_MONTHS) / When `onRangeSelected(ONE_YEAR)` / Then chart.selectedRange ONE_YEAR이고 current는 바뀌기 전과 같다
  - Given ONE_YEAR를 고른 뒤 / When SPY 2026-11-23을 99.0으로 바꿔 저장 / Then current.value "99.00"이고 selectedRange는 ONE_YEAR 그대로
  - Given ONE_YEAR를 고른 ViewModel / When 같은 SavedStateHandle로 ViewModel을 새로 만듦 / Then 새 ViewModel의 selectedRange는 THREE_MONTHS(처음 범위)이고, SavedStateHandle에 고른 범위가 들어 있지 않다
  - Given Shown / When Twelve Data 키를 INVALID로 / Then BackToMain. Given 받아 둔 값 없음, 받는 중, 계산이 끝남(LOADING) / Then BackToMain. 받기가 실패로 끝남(FAILED) / Then BackToMain
  - Given 한 벌의 디스패처를 붙잡아 둠(계산 중) / Then Calculating("SPY 종가", "전체 시장"). 놓아 계산이 끝나면 Shown
  - Given 인자 (XXX, `TWO_YEARS`) / Then BackToMain. Given 데이터 A에서 QQQ 종가만 뺌(첫 화면의 본문은 판정 그대로) / Then 인자 (SPY, `TWO_YEARS`)는 Shown이고 (QQQ, `TWO_YEARS`)는 BackToMain(지금 값을 낼 수 없음, R-30)
  - Given 본문이나 값의 흐름을 받기 전 / Then Undecided
  - Given 화면을 연 동안 / Then 가짜 저장소의 받기 요청이 없고, 범위를 바꿔도 없다(R-20)

**확인 기준**
- 테스트 통과, 컴파일 오류 없음

### 단위 4: 화면 그리기와 이동

**만들거나 고칠 것**
- 신규 ItemDetailScreen (feature/itemchart/presentation)
- 신규 ItemPreviewData (feature/itemchart/presentation)
- 수정 AppNavHost (맨 위 패키지)

**지시**
- ItemDetailScreen: `@Composable fun ItemDetailScreen(onBack: () -> Unit, onReturnToMain: () -> Unit, viewModel: ItemDetailViewModel = hiltViewModel())`. (R-02, R-03, R-13, R-18, R-29~R-31, R-36, P-12)
  - 화면의 틀은 이 기능 안에 둔다(시장 분위기의 DetailScaffold는 그 기능의 코드라 쓰지 않는다): 바탕 `background`, 위쪽 줄(`core/ui`의 DetailTopBar에 이름과 옆 글)을 제자리에 두고, 그 아래 본문만 위아래로 민다(바깥 여백 16, 카드 사이 16, 아래 내비게이션 막대 여백). 시장 분위기의 상세 화면과 같은 모양이다(R-36).
  - Undecided: 위쪽 줄도 그리지 않는다. Calculating: 위쪽 줄과 본문 자리에 `core/ui`의 CalculatingCard 하나(맨 아래 안내 없음). Shown: 지금 값 카드, ChartCard(범위 단추는 ViewModel의 `onRangeSelected`로), 맨 아래 안내(`core/ui`의 DataSourceFooter). BackToMain: onReturnToMain을 한 번 부른다.
  - 위쪽 줄의 뒤로 가기는 onBack을 부른다. 새로 고침 버튼과 메뉴 버튼은 두지 않는다(R-03).
  - 지금 값 카드(AppCard 바탕, 안쪽 여백 16, 덩어리 사이 12): 첫 줄은 왼쪽 "지금 값", 오른쪽 날짜 글(바닥선 맞춤, 사이 12), 둘째 줄은 큰 숫자 뒤에 단위(있을 때, 앞에 한 칸 띄움), 셋째 줄은 그 아래 한 줄(있을 때). 글자와 색은 단위 1의 테마 값이다.
- 시안과 같은 모양으로 만든다. 모양의 값은 시안의 HTML에서 가져오되 테마에 있는 값은 테마의 것을 쓴다. 문구와 동작은 이 지시의 글이 맞다. 시안의 숫자, 날짜, 세로 숫자, 선의 모양과 가로 자리는 예시다(세로 숫자와 가로 자리는 단위 3의 지시가 맞다). (R-13)

| 시안의 화면 이름 | 시안 안의 파일 | 이번에 보는 것 |
|---|---|---|
| 항목 상세 · SPY 종가와 평균 선 (장세 화면에서 들어옴, 3개월) | `project/Item-SPY.dc.html` | ETF의 위쪽 줄과 옆 글, 지금 값 카드(단위 "달러"), 종가·50일 평균(파랑 가는 선)·200일 평균(갈색 가는 점선 모양), 범례의 색 있는 점선 |
| 항목 상세 · 실질금리, 손가락으로 짚었을 때 (2년) | `project/Item-RealYield.dc.html` | FRED 항목의 위쪽 줄, 지금 값 카드, 선 하나를 짚었을 때. 10년물 국채, 기준금리도 이 모양이다 |
| 항목 상세 · 하이일드 스프레드, 고른 범위보다 값이 짧을 때 (5년) | `project/Item-HY.dc.html` | 옆 글 없는 위쪽 줄, 점선 둘, 값 없음 칸과 범례 아래의 까닭 줄 |
| 항목 상세 · 장단기 금리차 (5년, 0 아래로 간 때) | `project/Item-Spread.dc.html` | 부호가 있는 값과 세로 숫자, 점선 둘 |
| 항목 상세 · 물가, 달마다의 1년 상승률 (2년, 9월 값) | `project/Item-CPI.dc.html` | 달마다의 점, 목표 점선, 빠진 달은 점 없이 앞뒤를 이음 |
| 항목 상세 · 섹터 ETF(SMH)를 손가락으로 짚었을 때 (섹터의 주가 위치 화면에서 들어옴, 2년) | `project/Item-SMHTouch.dc.html` | 섹터 ETF의 옆 글, 짚었을 때 선 셋의 점과 말풍선 네 줄 |
| 상세 화면 · 판정을 계산하는 중 (전체 장세 화면으로 그림) | `project/Detail-Calculating.dc.html` | 계산 중. 위쪽 줄의 글만 항목 상세의 이름과 옆 글이다 |

- AppNavHost (R-18, R-29~R-31, R-34, P-01)
  - 항목 상세의 이동 경로 `item/{seriesId}/{range}`(인자 이름은 `ITEM_SERIES_ID_ARG`, `ITEM_RANGE_ARG`, 둘 다 글)를 더한다. ItemDetailScreen의 onBack은 맨 위가 그 화면일 때만 하나를 걷고(지금의 popIfTop), onReturnToMain은 시장 분위기 화면 위를 모두 걷는다(지금의 returnToMarketMood).
  - 장세·주가 위치·금리 부담 화면에 `onOpenItem = { link -> … }`을 넘긴다: `item/<link.seriesId>/<link.initialRange.name>`을 쌓는다(launchSingleTop). ItemLink는 시장 분위기의 Presentation 모델이라 항목 차트에 넘기지 않고, AppNavHost가 두 값을 꺼내 이동 경로에 싣는다. 이동 경로를 만드는 곳은 Routes에 둔다. 지금의 "항목 상세는 다음 변경이 잇는다" 주석은 지운다.
  - 섹터 화면을 거쳐 연 섹터의 장세·주가 위치 화면도 같은 RegimeScreen, PricePositionScreen이라 그대로 이어진다. 다른 이동은 그대로다.
- 미리보기(ItemPreviewData와 ItemDetailScreen의 미리보기): SPY 3개월, 실질금리를 짚은 2년, 하이일드 스프레드 5년(값 없음), 장단기 금리차 5년, 물가 2년, SMH를 짚은 2년, 계산 중. 짚은 모습은 `core/ui/chart`의 미리보기용 TouchedChartCard로 그린다. 미리보기 상태는 ItemChartMapper로 만들어도 되고 손으로 써도 된다. (R-13)

**확인 기준**
- 컴파일 오류 없음, 있던 테스트 통과

## 3. 수동 확인

- R-02: Given 판정이 보이는 앱, 장세 화면 / When 근거 줄을 눌러 항목 상세를 열고 맨 아래로 민다 / Then 위에서 아래로 위쪽 줄, 지금 값 카드, 차트 카드, 맨 아래 안내가 있고, 미는 동안 위쪽 줄은 제자리에 있다
- R-03: Given 항목 상세 / Then 위쪽 줄에 뒤로 가기, 항목 이름과 그 옆 작은 글(SPY는 "전체 시장", 실질금리는 "DFII10", 하이일드 스프레드는 없음)이 있고 새로 고침 버튼과 메뉴 버튼이 없다
- R-04 (표시): Given SPY, 실질금리, 물가의 항목 상세 / Then 지금 값 카드가 시안 "항목 상세 · SPY 종가와 평균 선 …", "항목 상세 · 실질금리, 손가락으로 짚었을 때 …", "항목 상세 · 물가, 달마다의 1년 상승률 …"의 지금 값 카드와 나란히 놓고 볼 때 배치, 간격, 크기, 색이 같다(숫자는 그날의 값)
- R-06 (표시): Given 항목 상세 / Then 차트 카드에 제목과 작은 글, 회색 칸의 숫자 설명 세 줄, 범위 단추 넷(고른 것 검은 바탕), 차트, 범례가 있고 시안의 차트 카드와 같은 모양이다
- R-09 (선의 색, 굵기, 모양, 마지막 점, 달마다의 점, 점선 범례): Given SPY와 물가의 항목 상세 / Then 종가는 검정 굵은 선과 마지막 점, 50일 평균은 파랑 가는 선, 200일 평균은 갈색 가는 점선 모양의 선(두 평균에 마지막 점 없음), 범례의 200일 평균은 갈색 점선이고, 물가는 달마다 작은 점이 있으며 시안 "항목 상세 · SPY 종가와 평균 선 …", "항목 상세 · 물가, 달마다의 1년 상승률 …"과 같다
- R-09 (시장 분위기의 차트가 그대로): Given 장세·주가 위치·금리 부담 화면 / Then 차트 카드와 다른 기간 카드의 작은 차트(선, 마지막 점, 범례의 점선, 짚었을 때의 점과 말풍선)가 이 변경 전과 같다
- R-13: Given 각 항목의 항목 상세(SPY 3개월, 실질금리 2년을 짚음, 하이일드 스프레드 5년, 장단기 금리차 5년, 물가 2년, SMH 2년을 짚음, 계산 중) / When 연다 / Then R-13에 적힌 시안과 나란히 놓고 볼 때 배치, 간격, 크기, 색이 같다. 세로 숫자는 시안과 다를 수 있다(고른 간격의 둥근 숫자 셋). 짚은 모습과 계산 중은 기기에서 맞추기 어려우면 미리보기로 본다
- R-14 (범위 단추를 누름): Given 장세 화면에서 연 SPY 항목 상세(처음 3개월이 골라져 있음) / When 범위 단추 넷을 차례로 누른다 / Then 누른 단추가 검은 바탕이 되고 차트만 그 범위로 바뀌며 지금 값 카드는 그대로다
- R-15 (기기를 돌려도 남음, 뒤로 가서 다시 열면 처음 범위): Given 항목 상세에서 5년을 고름 / When 기기를 돌린다 / Then 5년 그대로다. 뒤로 갔다가 같은 근거 줄을 다시 누르면 처음 범위(장세 화면에서는 3개월, 주가 위치·금리 부담 화면에서는 2년)다
- R-16 (짚기, 따라가기, 떼면 없앰, 값 없음 자리는 반응 없음): Given 실질금리 2년, SMH 2년 / When 차트를 짚고 옆으로 끈 뒤 손가락을 뗀다 / Then 가장 가까운 날에 세로 선과 점(SMH는 선 셋의 점), 검은 말풍선이 보이고 끄는 대로 따라가며 떼면 사라지고, 끄는 동안 화면이 위아래로 밀리지 않으며, 시안 "항목 상세 · 실질금리, 손가락으로 짚었을 때 …", "항목 상세 · 섹터 ETF(SMH)를 …"과 같다. 하이일드 스프레드 5년의 앞 값 없음 자리를 짚으면 아무것도 보이지 않는다
- R-18: Given 장세 화면에서 1년을 고른 뒤 근거 줄로 연 항목 상세 / When 위쪽 줄의 뒤로 가기를 누른다, 다시 열어 기기의 뒤로 가기를 누른다 / Then 둘 다 장세 화면으로 돌아오고 그 화면의 차트 카드는 1년 그대로다(시장 분위기 R-127의 항목 상세에 다녀오기)
- R-19 (짚고 있던 말풍선을 없앰): Given 받는 중에 항목 상세의 차트를 짚고 있음(맞추기 어려우면 넘김) / When 묶음이 저장되어 값이 바뀐다 / Then 말풍선이 사라지고 고른 범위는 그대로다
- R-23 (들어온 화면의 근거 숫자와 같음): Given 금리 부담 화면의 근거 네 줄, 장세 화면의 채권 신호 두 줄, 장세 화면의 주식 항목 줄 / When 줄마다 눌러 항목 상세를 연다 / Then 지금 값과 날짜가 들어온 화면의 숫자와 날짜와 같다(실질금리 2.79%면 2.79%, 물가 "9월 값"이면 "9월 값", ETF는 그 대상의 종가 날짜)
- R-28 (표시): Given 하이일드 스프레드의 항목 상세 / When 5년을 고른다 / Then 앞이 옅은 회색에 "값 없음"이고 범례 아래에 "2023년 11월부터의 값만 있습니다. FRED가 최근 3년치만 줍니다."가 있으며 시안 "항목 상세 · 하이일드 스프레드, 고른 범위보다 값이 짧을 때 (5년)"과 같다
- R-29 (실제 돌아감): Given 항목 상세를 연 채 / When 설정에 가서 Twelve Data 키를 지우고 돌아온다 / Then 첫 화면의 키 안내 카드가 보인다
- R-31 (표시): Given 항목 상세를 연 채 앱을 뒤로 보내고 기기에서 앱을 끝내게 한 뒤 / When 다시 연다 / Then 항목 상세의 위쪽 줄 아래에 계산 중 카드가 보였다가 항목 상세의 본문으로 바뀐다(순간이면 미리보기)
- R-32 (앱이 꺼졌다가 항목 상세부터 다시 보일 때): Given 범위를 5년으로 바꾼 항목 상세(장세 화면에서 엶)를 연 채 앱을 뒤로 보내고 기기에서 앱을 끝내게 함 / When 다시 연다 / Then 항목 상세가 처음 범위(3개월)로 열린다(R-31과 함께 본다)
- R-34 (근거 줄에 ›가 있고 눌러 항목 상세가 열림, 처음 범위): Given 기기에 설치한 이 변경의 앱 / When 장세 화면의 항목 줄 다섯, 주가 위치 화면의 근거 한 덩이, 금리 부담 화면의 근거 네 줄, 반도체의 장세 화면과 주가 위치 화면의 근거 줄을 차례로 누른다 / Then 줄마다 끝에 ›가 있고(누르는 자리 높이 44 이상), 누르면 그 항목의 항목 상세가 열린다: 장세 화면의 주식 줄 셋은 SPY(반도체는 SMH) 종가, 채권 신호 둘은 장단기 금리차와 하이일드 스프레드, 금리 부담 네 줄은 실질금리·10년물 국채·기준금리·물가, 주가 위치는 SPY(SMH) 종가다. 처음 범위는 장세 화면에서 3개월, 주가 위치·금리 부담 화면에서 2년이다. 다른 기간 카드의 근거 숫자와 묶음 이름 줄에는 ›가 없고 눌리지 않는다(시장 분위기 R-125, R-130, R-138)
- R-36: Given 항목 상세와 시장 분위기의 장세 화면 / Then 위쪽 줄의 모양, 계산 중 카드, 맨 아래 안내가 같다
- R-37: Given 항목 상세와 시장 분위기의 장세 화면 / Then 차트 카드의 모양(제목과 작은 글, 숫자 설명 칸, 범위 단추, 차트, 범례, 값 없음, 짚었을 때의 세로 선과 말풍선)이 같다