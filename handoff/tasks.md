# Tasks: 시장 분위기 버전업-005

기능: 시장 분위기
변경: 버전업-005 (CS-006)
기준 Plan: 5.0.0
상태: 구현 중

| 전달 | 날짜 | 이유 |
|---|---|---|
| 1 | 2026-11-30 | 최초 전달 |
| 2 | 2026-11-30 | D-08 (BUG, SPEC-ISSUE로 전환): 다른 기간 카드의 작은 차트가 고른 범위로 그려짐(수동 확인 R-123 실패) → 작은 차트는 그 카드의 기간만큼 그리게 Specify·Plan을 같은 버전 안에서 고침 (Specify R-123·R-126·R-133~R-135·Q-58, Plan P-74·Q-39) |

## 1. 개요
시장 분위기는 여러 항목으로 지금 장세를 판정하고, 지금 장이 평소와 비교해 어디쯤인지(매매 판단: 주가 위치, 금리 부담)를 근거와 함께 보여 주는 첫 화면과 그 아래 화면들이다. 쓰는 사람은 매일·매달 앱을 여는 장기 투자자다. 판정은 신호가 아니라 지금의 상태다.
이번에 할 일은 판정이 지금 어디인지에 더해 어떻게 와 있는지를 보이는 것이다. (1) 장세·주가 위치·금리 부담 화면(섹터의 장세·주가 위치 화면 포함)의 메인 카드 아래에 판정이 지나온 흐름 차트 카드를, 다른 기간 카드마다 작은 차트를 둔다. 범위(3개월·1년·2년·5년)를 단추로 고르고(범위 단추는 차트 카드만 바꾼다), 큰 차트를 짚으면 그날의 값을 보인다. 다른 기간 카드의 작은 차트는 범위와 상관없이 그 카드의 기간만큼 그린다(장세 6개월·1년, 주가 위치·금리 부담 1년·3년·5년). (2) 근거 줄을 누를 수 있게 만든다(항목 상세는 다음 변경인 항목 차트 신규 개발이 만든다). (3) 금리 부담 근거를 항목마다 한 줄씩 네 줄로 나눈다. (4) FRED 다섯 시리즈를 6년 받는다. (5) 다음 변경의 항목 차트가 쓸 것(받아 둔 값과 날짜들, 첫 화면의 본문, 공용 화면 부품과 차트 카드)을 내준다.
지나온 흐름은 계산기가 표시 단계를 따지려고 이미 날마다 내는 점수와 단계를 모아 싣는 것이라 계산이 늘지 않는다. 차트는 라이브러리 없이 Compose Canvas로 `core/ui/chart`에 그린다(항목 차트가 같은 차트 카드를 쓰고, 기능끼리 화면 코드를 가져올 수 없어서).
바꾸지 않는 것: 장세와 매매 판단의 공식과 점수·단계(차트의 마지막 날 값은 카드의 값과 같다), 첫 화면과 섹터 화면의 모양(섹터 화면과 첫 화면에는 차트를 두지 않는다), 받는 때와 나눠 받기, 저장(DB 표의 모양), 뒤에서 미리 받기, 키를 붙이는 곳. 다른 기능에 내주던 것(ObserveMoodUseCase와 MoodAssessment·ValuationAssessment와 그 안의 모델, RequestRefreshUseCase, ObserveRefreshStateUseCase와 RefreshState)의 모양은 바꾸지 않는다. 설정과 홈 화면 위젯의 앱 코드(`feature/settings`, `feature/homewidget`)는 고치지 않는다.
전달 2에서 바뀐 것: 전달 1은 작은 차트를 차트 카드에서 고른 범위로 그리게 했다. 지난 1년과 비교하는 카드에 다른 구간의 차트가 붙어 카드의 기간과 차트의 구간이 어긋났다(수동 확인 R-123 실패, D-08). 다른 기간 카드는 기간이 기준인 따로 선 콘텐츠라, 그 카드에 딸린 차트도 그 기간을 따른다. 이미 만든 코드에서 바뀌는 곳: PeriodLength에 달 수(단위 3), ChartBuilder가 범위(ChartRange) 대신 구간의 달 수를 받음(단위 2), TrailChartMapper의 작은 차트 두 함수가 범위 대신 그 콘텐츠의 기간을 받음과 MoodUiMapper가 작은 차트에 그 기간을 넘김(단위 3), 미리보기(단위 4), 그리고 작은 차트가 범위를 따른다고 본 테스트의 기대 값. 범위 단추, 차트 카드, 짚기, 계산, 저장은 그대로다.
두 변경 사이(이 변경을 마치고 항목 차트 신규 개발을 마치기 전): 항목 상세가 아직 없어 AppNavHost는 근거 줄의 콜백을 넘기지 않는다(null). 콜백이 null이면 근거 줄에 ›를 그리지 않고 누를 수 없다(지금 앱과 같은 모습). 코드는 다 만든 모습(줄마다 ItemLink, 콜백이 있으면 ›와 누르기)으로 만든다.

아래 "시안"은 `https://claude.ai/artifact/LuRSF8bSPDqruAbnUSfye9`다. 단위 2와 단위 4에서 쓴다.

아래 테스트 지시에서 따로 적지 않으면: 규칙은 시험용 규칙(`MoodTestData.RULES`), 받아 둔 값은 데이터 A(`MoodTestData.dataA()`, 2024-11-25 ~ 2026-11-23의 평일, 주식 넷 100, T10Y2Y 0.60, BAMLH0A0HYM2 3.00, DFII10 2.00, DGS10 4.00, DFF 3.50, CPIAUCSL 2025-10까지 300, 그 뒤 309), 키 둘은 AVAILABLE이다. 데이터 A에서 전체 시장과 섹터의 장세는 모든 계산할 수 있는 날에 종합 점수 +0.766667(평균 대비 0, 고점 대비 +1, 기울기 +1, 채권 신호 +1·+1), 표시 단계 불장이고, 시험용 규칙의 주가 위치와 금리 부담은 모든 점수를 낼 수 있는 날에 50 · 보통이다. 날짜의 비율(가로 자리)은 소수 여섯 자리까지 맞으면 된다(오차 1e-6).

## 2. 구현 단위

### 단위 1: 계산과 다른 기능에 내주는 것 (지나온 흐름, FRED 6년, 첫 화면의 본문, 받아 둔 값과 날짜들)

**만들거나 고칠 것**
- 신규 TrailPoint, Trailed (feature/marketmood/domain)
- 신규 InflationRates (feature/marketmood/domain)
- 신규 MoodStatus (feature/marketmood/domain)
- 신규 ObserveMoodStatusUseCase (feature/marketmood/domain)
- 신규 MarketDataSnapshot (feature/marketmood/domain)
- 신규 ObserveMarketDataSnapshotUseCase (feature/marketmood/domain)
- 수정 RegimeCalculator (feature/marketmood/domain)
- 수정 ValuationCalculator (feature/marketmood/domain)
- 수정 PeriodContent, TargetOverview, MarketOverview (feature/marketmood/domain, `MarketOverview.kt`)
- 수정 MarketOverviewCalculator (feature/marketmood/domain)
- 수정 MoodCalculator (feature/marketmood/domain) — 계산기의 돌려주는 값이 바뀐 만큼만
- 수정 DefaultMoodRules (feature/marketmood/domain)
- 수정 시장 분위기와 홈 화면 위젯의 테스트 가운데 받는 기간(fetchYears)을 보는 기대 값 (테스트)

**지시**
- 새 용어의 영어 이름: 지나온 흐름 `trail`, 지나온 흐름의 하루 `TrailPoint`, 차트 카드 `ChartCard`, 작은 차트 `MiniChart`, 범위 `ChartRange`, 짚기 `touch`, 값 없음 `noData`, 숫자 설명 `explanation`, 항목 상세 `ItemDetail`, 근거 줄의 이동 `ItemLink`, 첫 화면의 본문 `MoodStatus`, 받아 둔 값과 날짜들 `MarketDataSnapshot`. 처음 선언하는 곳 위에 `// 용어: (한국어 이름)` 주석을 단다. 뒤 단위에서 처음 쓰는 이름도 같다.
- TrailPoint, Trailed (R-132, P-64)
  - `data class TrailPoint<S>(val date: LocalDate, val value: Double, val stage: S)`: 지나온 흐름의 하루. 값은 장세가 그날의 현재 상태(소수 여섯 자리로 반올림한 그 값), 매매 판단이 그날의 점수(정수를 Double로)다. stage는 그날의 표시 단계다(장세 MarketStage, 매매 판단 ValuationStage). (P-15)
  - `data class Trailed<V, S>(val value: V, val trail: List<TrailPoint<S>>)`: 콘텐츠 하나와 그 지나온 흐름. 흐름은 날짜 오름차순, 첫 계산할 수 있는 날부터 그 콘텐츠의 마지막 날까지다.
- RegimeCalculator (R-36, R-132, P-49, P-64)
  - 더한다: `fun assessWithTrail(rules: RegimeRules, period: RegimePeriod, closes: List<DailyValue>?, values: Map<String, List<DailyValue>>): Trailed<RegimeAssessment, MarketStage>?`. 지금 `assess`가 하는 계산 그대로이고, 표시 단계를 따지는 일을 날마다의 표시 단계 목록을 내게 고친다. 흐름은 계산할 수 있는 거래일마다 (그날, 그날의 현재 상태, 그날의 표시 단계)이고, 마지막 점의 값과 단계는 돌려주는 RegimeAssessment의 `compositeScore`, `displayedStage`와 같다. 날마다의 현재 상태를 두 번 계산하지 않는다(계산이 늘지 않는다, P-14).
  - `assess`는 그대로 두되 `assessWithTrail(...)?.value`를 돌려준다. 결과는 지금과 같다.
- ValuationCalculator (R-74, R-75, R-77, R-80, R-132, P-53, P-64, P-70)
  - `assessPricePositions`의 돌려주는 값을 `Map<String, Trailed<PricePositionAssessment, ValuationStage>>`로, `assessRateBurdens`를 `Map<String, Trailed<RateBurdenAssessment, ValuationStage>>`로 바꾼다. 받는 값은 그대로다.
  - 표시 단계를 따지는 일(`stagesOf`)을 날마다의 표시 단계 목록을 내게 고치고, 날마다의 점수(`scores`)와 그날을 묶어 흐름을 만든다. 주가 위치는 그 대상의 종가의 날 가운데 점수를 낼 수 있는 첫날부터 기준 날짜까지, 금리 부담은 실질금리의 날 가운데 점수를 낼 수 있는 첫날부터 실질금리의 날(R-78)까지다. 마지막 점의 값과 단계는 그 콘텐츠의 `score`, `displayedStage`와 같다. 낼 수 없는 기간은 지금처럼 맵에 넣지 않는다.
  - 물가의 1년 상승률은 InflationRates로 낸다(아래). `assess`(메인)는 두 함수의 `.value`를 쓴다. 결과는 지금과 같다.
- InflationRates: `object InflationRates { fun latest(values: List<DailyValue>?, asOfDate: LocalDate): InflationRate? }`, `data class InflationRate(val month: YearMonth, val rate: Double)`. 지금 ValuationCalculator의 `inflationOf`를 그대로 옮긴 것이다(그 달은 12달 전 달의 값도 있는 가장 최근 달, 기준 날짜가 든 달까지만, 같은 달이 여럿이면 날짜순 앞의 것). ValuationCalculator와 ObserveMarketDataSnapshotUseCase가 함께 써 같은 달이 나온다. (R-80, P-70)
- PeriodContent에 지나온 흐름을 싣는다: `data class PeriodContent<T, S>(val periodId: String, val length: PeriodLength, val isMain: Boolean, val value: T?, val trail: List<TrailPoint<S>> = emptyList())`. 콘텐츠를 낼 수 없으면 `value`는 null, `trail`은 빈 목록이다. TargetOverview의 `regimes`는 `List<PeriodContent<RegimeAssessment, MarketStage>>`, `pricePositions`는 `List<PeriodContent<PricePositionAssessment, ValuationStage>>`, MarketOverview의 `rateBurdens`는 `List<PeriodContent<RateBurdenAssessment, ValuationStage>>`다. 나머지 필드와 함수는 그대로다. (P-38, P-64)
- MarketOverviewCalculator는 콘텐츠마다 `assessWithTrail`, 두 함수의 Trailed로 `value`와 `trail`을 싣는다. MoodCalculator(전체 시장의 메인 판정)는 값만 쓰고, MoodAssessment와 매매 판단 모델에는 흐름을 싣지 않는다(위젯에 내주는 모델의 모양을 바꾸지 않는다). (P-38, P-39, P-64)
- DefaultMoodRules의 `fetchYears`를 2에서 6으로 바꾼다. 장세의 채권 신호 둘(T10Y2Y, BAMLH0A0HYM2), 10년물(DGS10), 기준금리(DFF), 소비자물가(CPIAUCSL)가 이 값을 쓰고 실질금리(DFII10)는 지금처럼 6년이다. 앱을 바꾼 뒤 바로 다시 받게 하는 코드는 두지 않는다(FRED를 다음에 받을 때 6년으로 통째로 바뀐다). 받기 코드는 고칠 것이 없다(시작 날짜가 규칙을 따라 바뀐다). (R-41, P-29, P-72)
- MoodStatus: `enum class MoodStatus { KEY_GUIDE, CALCULATING, ASSESSMENT, LOADING, FAILED }`. 첫 화면의 본문 종류다. (R-04, R-99, R-140, P-46, P-70)
  - `companion object { fun of(keys: Map<DataSource, ApiKeyAvailability>, overview: MarketOverviewState, refresh: RefreshState): MoodStatus }`: 위부터 키 가운데 하나라도 AVAILABLE이 아니면 KEY_GUIDE, overview가 Calculating이면 CALCULATING, Ready(한 벌)면 ASSESSMENT, Ready(null)이고 받는 중이거나 마지막 실패가 없으면 LOADING, 그 밖은 FAILED. 지금 MarketMoodViewModel의 `buildState`가 본문을 고르는 순서와 같다. 계산 중은 앱 전체에 하나인 ObserveMarketOverviewUseCase의 Calculating으로만 가려, 첫 화면·상세 화면·다른 기능이 같은 값을 본다(P-60).
  - `val returnsToMain: Boolean`: KEY_GUIDE, LOADING, FAILED면 참(상세 화면이 첫 화면으로 돌아가는 본문), CALCULATING, ASSESSMENT면 거짓.
- ObserveMoodStatusUseCase: `class ObserveMoodStatusUseCase @Inject constructor(observeOverview: ObserveMarketOverviewUseCase, observeSourceKeys: ObserveSourceKeysUseCase, refresher: MarketDataRefresher)`, `operator fun invoke(): Flow<MoodStatus>`. 셋을 합쳐 MoodStatus.of로 내고, 같은 값이 이어지면 내지 않는다. 다른 기능(항목 차트)이 쓴다. (R-140, P-22, P-70)
- MarketDataSnapshot (R-38, R-39, R-78, R-80, R-139, P-70)
  - `data class MarketDataSnapshot(val rules: MoodRules, val values: Map<String, List<DailyValue>>, val targetAsOfDates: Map<String, LocalDate>, val broadMarketAsOfDate: LocalDate?, val seriesDates: Map<String, LocalDate>, val inflationMonth: YearMonth?)`.
  - `values`: 받아 둔 값(StoredMarketData의 values) 그대로. 따로 거르지 않는다(저장할 때 장이 끝나지 않은 날을 걸렀고, 응답을 읽을 때 숫자가 아닌 값을 뺐다). (P-10)
  - `targetAsOfDates`: 규칙의 대상(`rules.targets()`)의 ID마다 그 대상의 기준 날짜(그 종가 시리즈의 가장 늦은 날). 종가가 없는 대상은 넣지 않는다.
  - `broadMarketAsOfDate`: 전체 시장의 기준 날짜. SPY 종가가 없으면 null.
  - `seriesDates`: 규칙의 받을 시리즈(`rules.fetchYearsBySeries()`) 가운데 출처가 FRED이고 값의 종류가 DAILY_VALUE인 것(지금은 T10Y2Y, BAMLH0A0HYM2, DFII10, DGS10, DFF)의 시리즈 ID마다, 전체 시장의 기준 날짜나 그 전의 날 가운데 값이 있는 가장 가까운 날. 그런 날이 없는 시리즈는 넣지 않고, 전체 시장의 기준 날짜가 없으면 빈 맵이다. DFII10의 날은 금리 부담 카드의 실질금리의 날과 같다.
  - `inflationMonth`: `InflationRates.latest(소비자물가 값, 전체 시장의 기준 날짜)`의 달. 낼 수 없거나 기준 날짜가 없으면 null.
  - 대상의 화면 이름은 싣지 않는다(화면 쪽이 `core/ui`의 TargetNames에서 대상 ID로 고른다, 단위 2).
- ObserveMarketDataSnapshotUseCase: `class ObserveMarketDataSnapshotUseCase @Inject constructor(rulesRepository: MoodRulesRepository, marketDataRepository: MarketDataRepository, @DefaultDispatcher dispatcher: CoroutineDispatcher)`, `operator fun invoke(): Flow<MarketDataSnapshot>`. 규칙과 받아 둔 값(시리즈의 값만, 같으면 다시 내지 않음)으로 만들고, 계산용 디스패처에서 돈다. 받아 둔 값이 바뀔 때마다(받기가 끝날 때, 묶음이 저장될 때) 새로 내고, 같은 값이면 내지 않는다. 한 벌(ObserveMarketOverviewUseCase)을 기다리지 않는다. 화면이나 받기 관리자 없이도 받아 둔 값으로 낸다. 다른 기능(항목 차트)이 쓴다. (R-139, R-140, P-70)
- 다른 기능에 내주는 것을 적은 주석(ObserveMoodUseCase 등의 "다른 기능에 내놓는 것은 …뿐이다")에 ObserveMoodStatusUseCase, ObserveMarketDataSnapshotUseCase와 그 모델(MoodStatus, MarketDataSnapshot, MoodRules와 그 안의 모델)을 더한다. (Plan 4번)
- 있던 테스트를 맞추는 법 (Plan 4번, Q-36)
  - 계산기의 돌려주는 값이 바뀐 곳(assessPricePositions, assessRateBurdens의 결과를 보는 테스트)은 `.value`로 보고 기대 값을 바꾸지 않는다. PeriodContent를 직접 만드는 테스트는 `trail`을 생략해도 된다(기본값).
  - 받는 기간을 보는 기대 값은 R-41이 바뀐 만큼만 맞춘다: MoodRulesTest의 "시리즈마다 받는 기간"에서 T10Y2Y, BAMLH0A0HYM2, DGS10, DFF, CPIAUCSL을 2 → 6. RefreshMarketDataUseCaseTest의 시작 날짜 기대 값 가운데 이 다섯의 2024-11-23 → 2020-11-23(두 곳). MarketDataRepositoryImplFetchTest는 시작 날짜를 직접 넘기는 테스트라 그대로 둔다. 홈 화면 위젯의 테스트에는 받는 기간을 보는 기대 값이 없다(커밋 `67fea61`). 그 밖의 경우와 기대 값은 줄이지 않는다.

**테스트 지시**
- R-132, P-64 (RegimeCalculator 지나온 흐름. RegimeCalculatorTest의 작은 기간 N 3, H 4, a 0.05, b 0.10, S 2와 그 데이터: 2026-11-02(월)부터 이어진 평일, 종가와 같은 날들에 T10Y2Y 0.60, BAMLH0A0HYM2 3.00, 기본 규칙의 장세 비중·경계·유지 일수 3)
  - Given 종가 100, 100, 100, 100, 100, 96, 95, 94, 93, 99 / When `assessWithTrail` / Then 흐름은 여섯 점: (2026-11-06, +0.766667, 불장), (2026-11-09, +0.066667, 불장), (2026-11-10, +0.066667, 불장), (2026-11-11, +0.066667, 중립), (2026-11-12, +0.3, 중립), (2026-11-13, +1.0, 중립). value는 기준 날짜 2026-11-13, 표시 단계 중립, 계산 단계 불장, 종합 점수 +1.0, 이어진 거래일 1
  - Given 같은 종가에서 마지막 날(99)을 뺌 / Then 흐름은 다섯 점이고 마지막 점은 (2026-11-12, +0.3, 중립), value의 표시 단계 중립·계산 단계 중립이다
  - Given 종가 넷(계산할 수 있는 날 없음) / Then null (있던 R-36 테스트와 같음)
  - Given 같은 입력 / Then `assess`의 결과는 `assessWithTrail(...)?.value`와 같다. 있던 RegimeCalculatorTest는 그대로 통과한다
- R-132, P-64 (ValuationCalculator 지나온 흐름. ValuationCalculatorPeriodsTest의 작은 규칙: 짧은 평균 2, 긴 평균 3, 비중 2 : 1, 평균 일수 1, 3개월 2, 1년 전 1일, 경계 30·70, 끝 날 2026-11-23, 기간 a는 위치 기간 3)
  - Given 종가 10, 12, 11, 13, 12, 15, 14(2026-11-23으로 끝나는 평일) / When `assessPricePositions(…, 2026-11-23, [a])` / Then a의 흐름은 (2026-11-19, 42, 보통), (2026-11-20, 100, 비싼 편), (2026-11-23, 50, 보통)이고 value의 점수 50, 표시 단계 보통이다(있던 "종가 일곱이면 a 50"과 같은 값)
  - Given 같은 종가, 기준 날짜 2026-11-20 / Then 흐름은 2026-11-20까지 두 점이고 마지막은 (2026-11-20, 100, 비싼 편)이다
  - Given 기본 값(`base()`)에서 DFII10을 1, 2, 3, 3, 1, 2, 4(2026-11-23으로 끝나는 평일)로 바꾸고 완충을 30으로 바꾼 규칙 / When `assessRateBurdens(…, 2026-11-23, [a])` / Then a의 흐름은 (2026-11-17, 100, 높음), (2026-11-18, 75, 높음), (2026-11-19, 0, 낮음), (2026-11-20, 50, 낮음), (2026-11-23, 100, 높음)이다. 2026-11-20은 점수로 정한 단계가 보통이지만 표시 단계는 낮음이다(50은 낮은 경계 + 완충 = 60보다 크지 않다)
  - Given 위에서 DFII10의 마지막 값(2026-11-23)을 뺌, 기준 날짜 2026-11-23 / Then 흐름은 2026-11-20에서 끝나고 value의 실질금리의 날은 2026-11-20, 점수 50, 점수로 정한 단계 보통, 표시 단계 낮음이다
  - Given 낼 수 없는 기간(위치 기간보다 값이 적음) / Then 맵에 없다 (있던 테스트와 같음)
  - 있던 ValuationCalculatorTest, ValuationCalculatorPeriodsTest는 `.value`로 보고 기대 값 그대로 통과한다
- R-80 (InflationRates): Given 데이터 A의 CPIAUCSL, 기준 날짜 2026-11-23 / Then 2026년 10월, 0.03. Given 2025-10-01 값을 뺌 / Then 2026년 9월(309 ÷ 300 - 1 = 0.03). Given 12달 전 값이 있는 달이 없음 / Then null. Given 기준 날짜 2026-09-15 / Then 2026년 9월(기준 날짜가 든 달까지만). 있던 물가 테스트(ValuationCalculatorTest)는 그대로 통과한다
- R-132, R-102 (MarketOverviewCalculator)
  - Given 데이터 A / Then 전체 시장의 장세 3m 콘텐츠의 흐름은 첫 점 2025-02-28(평일 70번째), 마지막 점 2026-11-23이고 모든 점이 (+0.766667, 불장)이다. 6m은 첫 점 2025-06-06, 1y는 2025-12-19
  - Given 데이터 A / Then 콘텐츠마다 흐름의 마지막 점의 날짜·값·단계가 그 콘텐츠의 value와 같다: 대상 넷의 장세 셋(마지막 날 = 기준 날짜, 값 = compositeScore, 단계 = displayedStage), 대상 넷의 주가 위치 넷(마지막 날 = 대상의 기준 날짜, 값 = score), 금리 부담 넷(마지막 날 = realYieldDate)
  - Given 데이터 A / Then 시험용 규칙의 주가 위치 2y 흐름의 첫 점은 2025-01-06(평일 31번째), 금리 부담 2y는 2024-12-24(평일 22번째)이고 모든 점이 (50, 보통)이다
  - Given 데이터 A에서 SMH의 종가를 마지막 30개만 남김(장세 3m은 종가 70개가 있어야 낸다) / Then SMH의 장세 콘텐츠 셋은 value가 null이고 trail은 빈 목록이다
  - Given 데이터 A / Then 판정(mood)은 지금과 같다(있던 MarketOverviewCalculatorTest, MoodCalculatorTest 그대로)
- R-41 (DefaultMoodRules): Given 기본 규칙 / Then `fetchYears`는 6이고 `fetchYearsBySeries()`는 종가 열넷 9, T10Y2Y 6, BAMLH0A0HYM2 6, DFII10 6, DGS10 6, DFF 6, CPIAUCSL 6(이 순서)이다. Given 시험용 규칙, 받기 한 번(SMH만 최신 아님, 있던 R-41 테스트) / Then FRED의 시작 날짜는 여섯 모두 2020-11-23이다
- R-04, R-99, R-140, P-70 (MoodStatus.of와 returnsToMain)
  - Given FRED 키 MISSING, 한 벌 Calculating / Then KEY_GUIDE. Given Twelve Data 키 INVALID, Ready(한 벌) / Then KEY_GUIDE
  - Given 키 둘 AVAILABLE, Calculating, 받는 중 / Then CALCULATING. 받는 중 아님, 마지막 실패 NO_CONNECTION / Then CALCULATING
  - Given Ready(한 벌), 마지막 실패 RATE_LIMITED / Then ASSESSMENT
  - Given Ready(null), 받는 중 / Then LOADING. Ready(null), 받는 중 아님, 실패 없음 / Then LOADING. Ready(null), 받는 중 아님, 실패 OTHER / Then FAILED
  - Given 키 맵이 비어 있음, Ready(한 벌) / Then ASSESSMENT (지금 첫 화면과 같다)
  - Then `returnsToMain`은 KEY_GUIDE, LOADING, FAILED가 참, CALCULATING, ASSESSMENT가 거짓
- R-140 (ObserveMoodStatusUseCase. ObserveMarketOverviewUseCase는 디스패처를 붙잡아 둘 수 있는 시험용 디스패처로 만든다)
  - Given 데이터 A / When 모으기 시작하고 디스패처를 돌리지 않음 / Then CALCULATING 하나. 돌리면 ASSESSMENT가 이어 나온다
  - Given ASSESSMENT를 받은 뒤 / When 받아 둔 값을 데이터 B로 바꿈(본문은 그대로 판정) / Then 새 값이 나오지 않는다(같은 값)
  - Given ASSESSMENT를 받은 뒤 / When Twelve Data 키를 INVALID로 / Then KEY_GUIDE. 다시 AVAILABLE이면 ASSESSMENT
  - Given 받아 둔 값 없음, 받는 중 / Then CALCULATING 다음 LOADING. 받기가 NO_CONNECTION으로 끝나면 FAILED
- R-139, R-140 (ObserveMarketDataSnapshotUseCase, 가짜 저장소, 화면과 받기 관리자 없이)
  - Given 데이터 B / Then values는 받아 둔 값과 같고, targetAsOfDates는 SPY·QQQ·SMH·XLK의 대상 ID 넷 모두 2026-11-23, broadMarketAsOfDate 2026-11-23, seriesDates는 T10Y2Y 2026-11-23, BAMLH0A0HYM2 2026-11-20, DFII10 2026-11-23, DGS10 2026-11-23, DFF 2026-11-23(키는 이 다섯뿐, CPIAUCSL 없음), inflationMonth 2026-10, rules는 시험용 규칙이다
  - Given 데이터 A에서 SMH를 2026-11-20 뒤로 자르고 DFII10의 2026-11-23을 뺌 / Then targetAsOfDates의 `semiconductors`는 2026-11-20, seriesDates의 DFII10은 2026-11-20이다. 같은 데이터로 낸 한 벌의 금리 부담 메인의 realYieldDate도 2026-11-20이다
  - Given 데이터 A에서 SPY를 뺌 / Then broadMarketAsOfDate null, seriesDates 빈 맵, inflationMonth null, targetAsOfDates에는 SPY의 대상(`broad_market`)이 없고 나머지 셋은 있다
  - Given 받아 둔 값 없음 / Then values 빈 맵, 날짜들 모두 비어 있거나 null
  - Given 모으는 중 / When 다른 값을 저장(묶음 저장과 같은 save) / Then 새 값이 나온다. 같은 값을 다시 저장(받은 때만 바뀜) / Then 나오지 않는다
- 있던 시장 분위기 테스트와 홈 화면 위젯의 테스트가 위의 "있던 테스트를 맞추는 법"대로 맞춘 뒤 모두 통과한다

**확인 기준**
- 테스트 통과, 컴파일 오류 없음

### 단위 2: 공용 화면 부품과 차트 (`core/ui`로 옮기기, 범위, 차트 상태와 자리, 차트 카드와 작은 차트, 테마)

**만들거나 고칠 것**
- 신규 TargetNames (core/ui)
- 신규 DetailTopBar (core/ui) — feature/marketmood/presentation/DetailTopBar.kt에서 옮김
- 신규 CalculatingCard, Spinner (core/ui) — MoodCards에서 옮김
- 신규 DataSourceFooter (core/ui) — MoodCards의 MoodFooter를 옮기고 이름을 바꿈
- 신규 AppCard (core/ui) — MoodCards의 MoodCard, cardBackground를 옮김
- 신규 ChartRange (core/ui)
- 신규 ChartUiState, ChartLine, ChartPosition, ChartBand, ChartReference, ChartAxisLabel, ChartTouchPoint, ChartNoData, ChartColor (core/ui/chart)
- 신규 ChartCardUiState, MiniChartUiState, ChartLegendItem, ChartLegendKind (core/ui/chart)
- 신규 ChartBuilder (core/ui/chart)
- 신규 ChartCard, MiniChart (core/ui/chart)
- 수정 AppColors, AppDimens, AppTypography, AppShapes (core/ui/theme)
- 수정 TargetLabels (feature/marketmood/presentation)
- 수정 MoodCards, DetailTopBar.kt에 남는 DetailScaffold·CalculatingDetailScaffold·ReturnToMainEffect, 다섯 화면 (feature/marketmood/presentation) — 옮긴 부품을 부르는 곳만
- 수정 `app/src/main/res/values/strings.xml`

**지시**
- 옮기기 (R-14, R-85, R-112, R-139, R-141, P-51, P-71)
  - DetailTopBar(뒤로 가기, 화면 이름과 그 옆의 작은 글), CalculatingCard와 Spinner, MoodFooter(이름을 DataSourceFooter로), MoodCard와 cardBackground(이름을 AppCard와 `Modifier.appCardBackground()`로)를 `core/ui`로 옮긴다. 모양, 글, 받는 값은 바꾸지 않는다. 옮기는 부품이 쓰는 작은 부품(IconButtonBox, MoodDivider 등)은 `core/ui`에 함께 옮기고 시장 분위기는 그것을 쓴다. 같은 것을 두 곳에 두지 않는다.
  - DetailScaffold, CalculatingDetailScaffold, ReturnToMainEffect는 시장 분위기에 남기고 옮긴 DetailTopBar를 쓴다.
  - 항목 차트(다음 변경)가 부를 수 있게 `core/ui`의 이 부품들은 다른 패키지에서 부를 수 있는 가시성(public 또는 internal, 모듈이 하나라 둘 다 된다)으로 둔다.
  - TargetNames: `object TargetNames { @StringRes fun nameRes(targetId: String): Int? }`. 지금 TargetLabels의 대상 ID → 문구 표를 옮긴 것이다. 없는 ID는 null이다. TargetLabels의 `nameRes`, `name`은 TargetNames를 쓰고, 문구가 없으면 지금처럼 error다. 문구는 이미 `strings.xml`에 있어 옮기지 않는다. 앞으로 대상을 더할 때는 DefaultMoodRules에 한 줄, TargetNames와 문구에 이름을 더한다. (P-13, P-36)
- ChartRange: `enum class ChartRange(val months: Int) { THREE_MONTHS(3), ONE_YEAR(12), TWO_YEARS(24), FIVE_YEARS(60) }`. 단추 이름 "3개월", "1년", "2년", "5년"은 보는 구간이라 규칙을 따르지 않는 고정 문구다(`@StringRes val labelRes`든 다른 방법이든 CLI가 정함). `fun startOf(end: LocalDate): LocalDate = end.minusMonths(months.toLong())`(달력으로 뺀다, 말일은 java.time 규칙대로). ChartRange는 범위 단추의 목록이라 넷 그대로 둔다. 작은 차트의 6개월·3년은 여기에 더하지 않는다(단추가 늘거나 단추용과 아닌 것을 가르는 표시가 더 든다). (R-126, R-133, R-136, P-67, P-74)
- 차트 상태 (core/ui/chart). 자리는 모두 0~1로 정규화한다: 가로 0은 범위의 시작, 1은 마지막 날, 세로 0은 위 끝, 1은 아래 끝. 글은 UiText다. Compose의 색은 싣지 않는다. (P-65, P-66)
  - `data class ChartPosition(val x: Float, val y: Float)`
  - `data class ChartLine(val points: List<ChartPosition>, val color: ChartColor)`: 날짜순으로 이은 실선. 마지막 점에 점을 찍는다.
  - `data class ChartBand(val start: Float, val end: Float, val color: ChartColor)`: 위아래 끝까지 칠하는 옅은 배경 띠(가로 구간).
  - `data class ChartReference(val y: Float)`: 가로 점선.
  - `data class ChartAxisLabel(val position: Float, val text: UiText)`: 세로 숫자(position은 세로 자리)나 아래 날짜(가로 자리).
  - `data class ChartTouchPoint(val x: Float, val ys: List<Float>, val lines: List<UiText>)`: 짚을 수 있는 날 하나. ys는 선마다의 세로 자리(선의 순서), lines는 말풍선의 줄(첫 줄은 날짜).
  - `data class ChartNoData(val start: Float, val end: Float)`: 값 없음 구간.
  - `data class ChartUiState(val lines: List<ChartLine>, val bands: List<ChartBand>, val references: List<ChartReference>, val yLabels: List<ChartAxisLabel>, val xLabels: List<ChartAxisLabel>, val touchPoints: List<ChartTouchPoint>, val noData: ChartNoData?)`
  - `enum class ChartColor { LINE, REGIME_BULL, REGIME_NEUTRAL, REGIME_WEAK, REGIME_BEAR, VALUATION_LOW, VALUATION_MIDDLE, VALUATION_HIGH }`. 항목 차트가 선의 색을 더할 때는 다음 변경에서 여기와 테마에 더한다.
  - `enum class ChartLegendKind { LINE, BAND, REFERENCE }`, `data class ChartLegendItem(val kind: ChartLegendKind, val color: ChartColor?, val text: UiText)`: 범례 하나(선 / 띠의 색 / 점선). 점선은 색이 없다(null).
  - `data class ChartCardUiState(val subtitle: UiText, val explanations: List<UiText>, val selectedRange: ChartRange, val chart: ChartUiState, val legend: List<ChartLegendItem>, val noDataNote: UiText?, val footnote: UiText?)`: 제목 "지나온 흐름"은 고정 문구라 싣지 않는다. 범위 단추는 ChartRange 넷을 늘 그 순서로 그린다. noDataNote는 값 없음 까닭 줄(있을 때만), footnote는 맨 아래 한 줄(장세의 띠 안내, 있을 때만).
  - `data class MiniChartUiState(val chart: ChartUiState, val noDataNote: UiText?)`
- ChartBuilder: `object ChartBuilder`, 순수 함수. 시장 분위기와 항목 차트가 같은 규칙으로 자리를 낸다. 구간은 범위(ChartRange)가 아니라 달 수로 받는다: 차트 카드는 고른 범위의 `months`, 작은 차트는 그 카드의 기간의 달 수(단위 3의 `PeriodLength.months`)를 넘긴다. (R-120, R-123, R-128, R-133~R-135, P-66, P-74)
  - `fun startOf(months: Int, end: LocalDate): LocalDate`: end에서 달력으로 months달 앞의 날(`end.minusMonths(months.toLong())`, ChartRange.startOf와 같은 규칙). (R-133)
  - `fun xOf(date: LocalDate, start: LocalDate, end: LocalDate): Float`: (start부터 date까지 날 수) ÷ (start부터 end까지 날 수). 날짜에 비례한다(값이 없는 주말·휴장일도 자리를 차지한다). start와 end가 같으면 1이다.
  - `fun yOf(value: Double, min: Double, max: Double): Float`: (max - value) ÷ (max - min). 범위 밖이면 0~1로 자른다.
  - `fun <T> clip(items: List<T>, start: LocalDate, end: LocalDate, dateOf: (T) -> LocalDate): List<T>`: 날짜가 start 이상 end 이하인 것만, 순서 그대로. 값이 없는 날은 목록에 없으니 앞뒤 값을 그대로 잇게 된다(R-133).
  - `fun bands(dates: List<LocalDate>, colors: List<ChartColor>, start: LocalDate, end: LocalDate, hasEarlier: Boolean): List<ChartBand>`: 범위로 자른 날들(날짜 오름차순)과 그날의 띠 색. 날 i의 띠는 앞 날의 가로 자리부터 그날의 가로 자리까지(그날로 끝나는 구간)다. 첫 날은 범위 시작 앞에도 값이 있으면(hasEarlier) 0부터 그날까지, 없으면 띠가 없다. 이웃한 띠의 색이 같으면 하나로 합친다. dates가 비면 빈 목록이다.
  - `fun xLabels(months: Int, start: LocalDate, end: LocalDate): List<ChartAxisLabel>`: 아래 날짜. 구간 안(start 이상 end 이하)의 달의 첫날 가운데 가장 이른 것부터 `months ÷ 3`개월마다(3개월 1, 6개월 2, 1년 4, 2년 8, 3년 12, 5년 20. 1보다 작으면 1). 글은 months가 3 이하이면 "9월"(달만), 그보다 길면 "25년 8월"(해의 끝 두 자리와 달)이다. 6개월도 해와 달이다(R-134). 대개 셋이고, start가 달의 첫날이면 넷이다(끝도 들어감).
  - `fun noData(firstDate: LocalDate, start: LocalDate, end: LocalDate): ChartNoData?`: 그 콘텐츠(값)의 첫 날이 start보다 늦으면 ChartNoData(0, xOf(firstDate)), 아니면 null.
  - 무엇을 그릴지(어느 값, 세로 범위, 점선, 띠의 색, 문구)는 기능마다의 매퍼가 정한다(시장 분위기는 단위 3의 TrailChartMapper).
- ChartCard와 MiniChart (core/ui/chart). 시안과 같은 모양으로 Canvas에 그린다. 모양의 값은 아래 테마 값과 시안의 HTML에서 가져오고, 문구와 동작은 이 지시의 글이 맞다. 시안의 숫자와 날짜, 선의 모양은 예시다(시안 `Chart-Regime`의 3개월 날짜 자리는 거래일 순서로 그린 것이라 이 지시의 날짜 비례와 다르다. 이 지시가 맞다). (R-117~R-123, R-128, R-131, R-134, R-135, R-141, P-65, P-68)
  - `@Composable fun ChartCard(state: ChartCardUiState, onRangeSelected: (ChartRange) -> Unit, modifier: Modifier = Modifier)`: AppCard 바탕(안쪽 여백 16, 덩어리 사이 12)에 위에서 아래로 제목 "지나온 흐름"(17 Bold)과 그 아래 작은 글(12 textMuted, 사이 2), 숫자 설명 칸(회색 바탕, 점 목록), 범위 단추 넷(고른 것은 검은 바탕 흰 글 Bold, 나머지는 흰 바탕 회색 테두리), 차트, 범례, 값 없음 까닭 줄(있을 때만, 12 줄 높이 1.5 textMuted), 맨 아래 한 줄(있을 때만, 11 줄 높이 1.5 textMuted).
  - 차트(높이 170, 폭은 카드 안쪽 폭): 그림 칸은 왼쪽 34, 오른쪽 6, 위 8, 아래 20을 비운 자리다. 그림 칸 바탕을 칠하고, 띠, 값 없음 구간(그 구간을 값 없음 회색으로 칠하고 가운데에 "값 없음" 11 textMuted), 점선, 선(굵기 2, 둥근 끝과 이음), 마지막 점(반지름 3.5, 흰 테 1.5) 순서로 그린다. 세로 숫자는 그림 칸 왼쪽 끝에서 5 왼쪽에 오른쪽 맞춤(10 textMuted, 글의 세로 가운데가 그 자리), 아래 날짜는 그림 칸 아래 끝에서 15 아래가 글의 바닥선(10 textMuted, 가운데 맞춤). 날짜 글이 차트의 왼쪽(오른쪽) 끝 밖으로 나가면 그 글은 그림 칸 왼쪽(오른쪽) 끝에 맞춘다.
  - 짚기(R-128, P-68): 짚기는 ChartCard 안의 상태(remember)로 두고 ViewModel에 넣지 않는다. 손가락이 닿으면 그 가로 자리에서 가장 가까운 짚을 수 있는 날(touchPoints의 x로 견줌)에 세로 선(그림 칸 위에서 아래까지, 굵기 1, 선의 색), 선마다의 점(반지름 5, 흰 테 2), 말풍선을 그린다. 끄는 동안 따라가고, 떼면(또는 몸짓이 취소되면) 없앤다. 짚은 가로 자리가 값 없음 구간 안이면 아무것도 그리지 않는다. 차트 위에서 끄는 몸짓은 차트가 가져 화면이 위아래로 밀리지 않게 한다. `state.chart`가 바뀌면(새 값, 범위를 바꿈) 짚기를 지운다(R-131).
  - 말풍선: 검은 바탕, 모서리 8, 세로 선에서 오른쪽으로 10 떨어지고 그림 칸 위 끝에서 2 아래. 오른쪽에 자리가 모자라면 세로 선의 왼쪽에 둔다. 안쪽 좌우 여백 10, 폭은 가장 긴 줄에 맞춤. 첫 줄(날짜)은 11 회색, 나머지는 13 Bold 흰 글. 첫 줄의 바닥선이 위 끝에서 15이고 줄마다 16씩 내려간다. 높이는 16 × 줄 수 + 16(세 줄이면 64).
  - 범례: 한 줄에 넘치면 다음 줄로(가로 사이 14, 줄 사이 6, 표시와 글 사이 5), 글 11 textMuted. 선 표시는 16 × 3 둥근(2) 막대, 띠 표시는 12 × 12 둥근(3) 칸(범례 색), 점선 표시는 폭 16의 굵기 2 점선.
  - `@Composable fun MiniChart(state: MiniChartUiState, modifier: Modifier = Modifier)`: 높이 64, 폭은 카드 안쪽 폭. 그림 칸은 왼쪽 4, 오른쪽 6, 위 8, 아래 20을 비운 자리다. 바탕, 띠, 점선, 선(굵기 1.5), 마지막 점(반지름 3.5, 흰 테 1.5), 아래 날짜(바닥선이 그림 칸 아래 끝에서 15)를 그리고, 세로 숫자와 범례는 두지 않는다. 값 없음 구간은 비워 둔다(회색과 "값 없음"을 그리지 않는다). 짚어도 반응하지 않는다. noDataNote가 있으면 작은 차트 아래에 그 줄(11 textMuted)을 둔다.
- 공용 테마에 시안 다섯 장(아래 단위 4의 표)에만 있는 값을 더한다. 1px = 1dp(글자는 1sp). 있는 값은 바꾸지 않고, 쓰는 곳이 다르면 값이 같아도 따로 둔다(지금 테마의 방식). 띠와 범례의 색은 시안이 투명도(띠 0.28, 범례 0.55)로 그린 것을 바탕 위에 섞은 불투명한 색으로 둔다(P-17). (R-94, R-120, P-17, P-65)
  - AppColors: 그림 칸 바탕 `#FAFBFC`, 값 없음 칸 `#EDEFF2`. 띠: 불장 `#F1C2C0`, 중립 `#E7EAED`, 약세 `#DBE7F9`, 물장 `#BCC9E4`, 싼 편·낮음 `#CFE8E4`, 보통 `#E7EAED`, 비싼 편·높음 `#F5E2C6`. 범례의 띠 표시: 불장 `#EA8D87`, 중립 `#D7DBE1`, 약세 `#BFD6F7`, 물장 `#839BCF`, 싼 편·낮음 `#A7D8CF`, 보통 `#D7DBE1`, 비싼 편·높음 `#F3CC93`. 선·세로 선·마지막 점·말풍선 바탕 `#1B1F24`, 점선과 근거 줄의 › `#8A93A0`, 말풍선의 날짜 `#C9CED6`, 말풍선의 글 `#FFFFFF`, 점의 흰 테 `#FFFFFF`. 숫자 설명 칸 바탕 `#F4F5F7`, 글 `#1B1F24`. 범위 단추: 고른 것 바탕·테두리 `#1B1F24`와 글 `#FFFFFF`, 나머지 바탕 `#FFFFFF`, 테두리 `#C9CED6`, 글 `#1B1F24`. 차트의 세로 숫자·날짜·범례 글은 textMuted `#4A5360`.
  - AppDimens: 차트 높이 170, 그림 칸 여백 왼쪽 34·오른쪽 6·위 8·아래 20, 세로 숫자와 그림 칸 사이 5, 날짜 바닥선 15, 선 굵기 2, 마지막 점 반지름 3.5·테 1.5, 점선 굵기 1·점 3·틈 3, 짚기 세로 선 굵기 1, 짚기 점 반지름 5·테 2, 말풍선 떨어짐 10·위 2·안쪽 좌우 10·첫 줄 바닥선 15·줄 사이 16·아래 여백 16. 작은 차트 높이 64, 그림 칸 여백 왼쪽 4·오른쪽 6·위 8·아래 20, 선 굵기 1.5. 차트 카드 안쪽 여백 16, 덩어리 사이 12, 제목과 작은 글 사이 2. 숫자 설명 칸 안쪽 여백 위아래 10·오른쪽 12·왼쪽 28(점 자리), 줄 사이 3. 범위 단추 사이 6, 최소 폭 56, 높이 36, 좌우 여백 12, 테두리 1. 범례 가로 사이 14, 줄 사이 6, 표시와 글 사이 5, 선 표시 16 × 3, 띠 표시 12, 점선 표시 폭 16·굵기 2. 근거 줄(누를 수 있는 줄): 최소 높이 44, 위아래 여백 4, 글과 › 사이 8, › 18. 항목 줄의 점수와 › 사이 2.
  - AppTypography: 차트의 세로 숫자와 날짜 10 Normal, 값 없음·범례·작은 차트 아래 줄·띠 안내 11 Normal(띠 안내는 줄 높이 1.5), 말풍선 날짜 11 Normal, 말풍선 글 13 Bold, 숫자 설명 12 줄 높이 1.5, 범위 단추 13 Bold(고른 것)·13 Medium(나머지). 있는 것(제목 17 Bold `groupName`, 작은 글 12 `sectionDescription`)은 그대로 쓴다.
  - AppShapes: 숫자 설명 칸 모서리 10(`notice`와 값이 같아도 따로), 범위 단추는 알약 모양(높이 36, 반지름 18), 말풍선 반지름 8, 범례의 선 표시 2·띠 표시 3.
- `strings.xml`(앱 공용): "지나온 흐름", "값 없음", 범위 단추 "3개월", "1년", "2년", "5년", 아래 날짜 "%1$d월", "%1$02d년 %2$d월"을 더한다. 이름은 CLI가 정한다.

**테스트 지시**
- R-133 (ChartRange.startOf): Given 2026-11-23 / Then THREE_MONTHS 2026-08-23, ONE_YEAR 2025-11-23, TWO_YEARS 2024-11-23, FIVE_YEARS 2021-11-23. Given 2026-05-31, THREE_MONTHS / Then 2026-02-28. Given 2028-02-29, ONE_YEAR / Then 2027-02-28
- R-120, R-133 (ChartBuilder.xOf, yOf)
  - Given start 2025-11-24, end 2026-11-24 / Then 2026-04-08은 0.369863, 2025-11-24는 0, 2026-11-24는 1. Given start와 end가 같음 / Then 1
  - Given -1~+1 / Then +1은 0, +0.5는 0.25, 0은 0.5, -0.32는 0.66, -1은 1, 1.2는 0. Given 0~100 / Then 70은 0.3, 30은 0.7, 14는 0.86
- R-133 (ChartBuilder.clip): Given 날짜 2026-08-21, 2026-08-24, 2026-08-26, 2026-11-23, 2026-11-24, start 2026-08-23, end 2026-11-23 / Then 2026-08-24, 2026-08-26, 2026-11-23 (순서 그대로)
- R-120 (ChartBuilder.bands, start 2026-11-01, end 2026-11-11)
  - Given 2026-11-02 불장, 11-04 불장, 11-06 약세, 11-11 약세, hasEarlier 거짓 / Then [불장 0.1~0.3, 약세 0.3~1.0]
  - Given 같은 날들, hasEarlier 참 / Then [불장 0.0~0.3, 약세 0.3~1.0]
  - Given 2026-11-02 보통, 11-03 비싼 편, 11-04 보통, hasEarlier 참 / Then [보통 0.0~0.1, 비싼 편 0.1~0.2, 보통 0.2~0.3]
  - Given 날 없음 / Then 빈 목록
- R-133 (ChartBuilder.startOf): Given months 6, end 2026-11-23 / Then 2026-05-23. months 36 / Then 2023-11-23. months 12 / Then ONE_YEAR.startOf(2026-11-23)와 같은 2025-11-23
- R-134 (ChartBuilder.xLabels). 아래 Given의 범위 이름은 그 달 수(3, 12, 24, 60)를 넘긴다는 뜻이다
  - Given THREE_MONTHS, start 2026-08-24, end 2026-11-24 / Then "9월" 0.086957, "10월" 0.413043, "11월" 0.75
  - Given ONE_YEAR, start 2025-11-24, end 2026-11-24 / Then "25년 12월" 0.019178, "26년 4월" 0.350685, "26년 8월" 0.684932
  - Given TWO_YEARS, start 2024-11-24, end 2026-11-24 / Then "24년 12월" 0.009589, "25년 8월" 0.342466, "26년 4월" 0.675342
  - Given FIVE_YEARS, start 2021-11-24, end 2026-11-24 / Then "21년 12월" 0.003834, "23년 8월" 0.336802, "25년 4월" 0.670318
  - Given THREE_MONTHS, start 2026-08-01, end 2026-11-01 / Then "8월" 0, "9월" 0.336957, "10월" 0.663043, "11월" 1
  - Given months 6, start 2026-05-24, end 2026-11-24 / Then "26년 6월" 0.043478, "26년 8월" 0.375, "26년 10월" 0.706522
  - Given months 36, start 2023-11-24, end 2026-11-24 / Then "23년 12월" 0.006387, "24년 12월" 0.340328, "25년 12월" 0.673358
  - Given months 6, start 2026-06-01, end 2026-12-01 / Then "26년 6월" 0, "26년 8월" 0.333333, "26년 10월" 0.666667, "26년 12월" 1
- R-135 (ChartBuilder.noData): Given 첫 날 2025-02-28, start 2021-11-23, end 2026-11-23 / Then (0, 0.653341). Given 첫 날 2024-12-24, start 2024-11-23 / Then (0, 0.042466). Given 첫 날이 start와 같음 / Then null. Given 첫 날이 start보다 이름 / Then null
- R-139 (TargetNames): Given 기본 규칙의 대상 열넷의 ID / Then 모두 `nameRes`가 null이 아니다. Given `unknown` / Then null. (이 테스트는 시장 분위기의 테스트 패키지에 둔다. `core`는 `feature`를 가져오지 않는다)
- R-141 (경계 검사): 있는 LayerBoundaryTest("core는 feature를 가져오지 않는다" 등)가 그대로 통과한다
- 있던 테스트가 모두 통과한다

**확인 기준**
- 테스트 통과, 컴파일 오류 없음

### 단위 3: 화면 상태 (차트 상태 만들기, 범위, 근거 줄의 이동, 금리 부담 근거 네 줄, 본문을 MoodStatus로)

**만들거나 고칠 것**
- 수정 PeriodLength (feature/marketmood/domain)
- 신규 TrailChartMapper (feature/marketmood/presentation)
- 신규 ChartRanges (feature/marketmood/presentation)
- 신규 ItemLink (feature/marketmood/presentation)
- 수정 MoodUiMapper (feature/marketmood/presentation)
- 수정 MoodTextFormatter (feature/marketmood/presentation)
- 수정 MarketMoodUiState와 화면 상태들 (feature/marketmood/presentation, `MarketMoodUiState.kt`)
- 수정 DetailUiState와 상세 화면 상태들 (feature/marketmood/presentation, `DetailUiState.kt`)
- 수정 MarketMoodViewModel (feature/marketmood/presentation)
- 수정 RegimeViewModel, PricePositionViewModel, RateBurdenViewModel, SectorViewModel (feature/marketmood/presentation, `DetailViewModels.kt`)
- 수정 `app/src/main/res/values/strings.xml`
- 수정 MoodUiMapperTest, DetailViewModelsTest, MarketMoodViewModelTest의 객체를 만드는 곳과 바뀐 기대 값 (테스트)
- 수정 MoodUiMapperChartTest, DetailViewModelsTest의 작은 차트가 범위를 따른다고 본 기대 값 (테스트, 전달 2)

**지시**
- PeriodLength에 달 수를 더한다: `val months: Int`(MONTHS는 amount, YEARS는 amount × 12. 3개월 3, 6개월 6, 1년 12, 2년 24, 3년 36, 5년 60). 다른 기간 카드의 작은 차트의 구간에 쓴다. 계산에는 쓰지 않는다. (R-123, R-133, P-74)
- ItemLink: `data class ItemLink(val seriesId: String, val initialRange: ChartRange)`. 근거 줄을 눌렀을 때 여는 항목: 시리즈 ID(대상의 ETF 기호 `SPY`, `SMH` 등, 또는 FRED 시리즈 ID)와 처음 범위. (R-125, R-130, R-138, P-69)
- ChartRanges: `object ChartRanges { fun forLength(length: PeriodLength): ChartRange }`. 기간의 이름과 같은 범위가 있으면 그것(3개월 → THREE_MONTHS, 1년 → ONE_YEAR, 2년 → TWO_YEARS, 5년 → FIVE_YEARS), 없으면 그 기간보다 긴 범위 가운데 가장 짧은 것, 그것도 없으면 FIVE_YEARS. 길이는 달로 견준다(1년 = 12개월). (R-126, R-130, P-67, Plan Q-34)
- MoodTextFormatter에 더한다 (P-16, R-120, R-129)
  - `fun chartDate(date: LocalDate): UiText`: "2026년 4월 8일".
  - `fun axisScore(value: Double): String`: 차트의 세로 숫자. 부호를 붙이고 끝의 0을 뗀다. +1은 "+1", 0.5는 "+0.5", 0은 "0", -0.5는 "-0.5", -1은 "-1". 매매 판단은 정수 그대로("30")라 이것을 쓰지 않는다.
- TrailChartMapper: `class TrailChartMapper @Inject constructor()`. 콘텐츠의 지나온 흐름과 구간, 한 벌의 규칙으로 차트 카드와 작은 차트를 만든다. 차트 카드의 구간은 고른 범위(`range.months`)이고, 작은 차트의 구간은 그 카드의 콘텐츠의 기간(`length.months`)이다. 구간으로 자르기와 자리는 ChartBuilder로 낸다. 구간의 마지막 날은 그 콘텐츠의 흐름의 마지막 날이고 시작은 `ChartBuilder.startOf(구간의 달 수, 마지막 날)`이다. 문구의 숫자(기간, 경계, 일수)는 한 벌의 규칙에서 끼운다. 함수의 이름과 나눔은 CLI가 정하되, 아래를 낸다. 아래의 "범위로 자른", "범위 시작"은 작은 차트에서는 그 카드의 기간의 구간이다. (R-116~R-124, R-128, R-129, R-132~R-136, P-46, P-52, P-66, P-74)
  - 작은 차트를 만드는 함수는 범위를 받지 않고 그 콘텐츠의 기간을 받는다: `regimeMini(rules, trail, length: PeriodLength)`, `valuationMini(rules, kind, length, trail)`(length는 값 없음 까닭 줄에도 끼운다). 작은 차트에 `ChartRanges.forLength`를 쓰지 않는다(6개월이 1년으로, 3년이 5년으로 넓어져 카드의 기간과 다른 구간을 그린다). (R-123, P-74)
  - 선: 범위로 자른 흐름의 날마다 (xOf(그날), yOf(값)). 장세는 세로 -1~+1을 한 줄로 편다(카드의 눈금처럼 칸마다 나누지 않는다, P-21), 매매 판단은 0~100. 색 LINE.
  - 띠: `ChartBuilder.bands`. 그날의 표시 단계의 색(장세 REGIME_*, 매매 판단 VALUATION_*). hasEarlier는 흐름에 범위 시작 앞의 날이 있는지다.
  - 점선: 장세는 위 경계, 0, 아래 경계(규칙의 장세 경계), 매매 판단은 낮은 경계, 높은 경계(규칙의 매매 판단 경계).
  - 세로 숫자(큰 차트만): 장세는 +1, 위 경계, 0, 아래 경계, -1을 `axisScore`로("+1", "+0.5", "0", "-0.5", "-1"), 매매 판단은 0, 낮은 경계, 높은 경계, 100("0", "30", "70", "100"). 자리는 yOf.
  - 아래 날짜: `ChartBuilder.xLabels(구간의 달 수, 시작, 마지막 날)`. 큰 차트는 고른 범위의 달 수, 작은 차트는 그 카드의 기간의 달 수.
  - 짚을 수 있는 날(큰 차트만): 범위로 자른 흐름의 날마다. 말풍선 줄은 첫 줄 `chartDate(그날)`, 장세는 "종합 점수 +0.30"(R-13의 종합 점수 적는 법, `groupScore`)과 "장세 약세"(그날의 표시 단계 이름) 두 줄, 주가 위치는 "주가 위치 14 · 싼 편", 금리 부담은 "금리 부담 96 · 높음"(그날의 점수와 표시 단계, 카드의 "14 · 싼 편"과 같은 글) 한 줄. 작은 차트는 빈 목록.
  - 값 없음: `ChartBuilder.noData(흐름의 첫 날, 시작, 마지막 날)`. 있으면 까닭 줄: 주가 위치와 금리 부담은 "2년과 견줄 값은 2022년 12월부터 있어 그 앞은 비어 있습니다."(그 콘텐츠의 기간 이름, 첫 날의 해와 달), 장세는 "장세는 2023년 11월부터 낼 수 있어 그 앞은 비어 있습니다."(첫 날의 해와 달). 큰 차트는 noDataNote, 작은 차트도 noDataNote(같은 글).
  - 차트 카드의 작은 글(R-118): 장세 "전체 장세 · 최근 3개월 (메인)"(섹터는 "반도체 장세 · 최근 3개월 (메인)"), 주가 위치 "주가 위치 · 지난 2년과 비교 (메인)", 금리 부담 "금리 부담 · 지난 2년과 비교 (메인)". 기간은 메인 기간의 이름이다.
  - 숫자 설명 세 줄(R-119): 장세 "선은 그날의 종합 점수(-1~+1)", "+1은 주식 세 항목과 채권 신호가 모두 좋은 쪽, -1은 모두 나쁜 쪽", "+0.5 이상 불장, 0~+0.5 중립, -0.5~0 약세, -0.5 아래 물장"(경계는 규칙에서, `axisScore`). 주가 위치 "100은 지난 2년 중 가장 비싼 쪽, 0은 가장 싼 쪽", "30 이하면 싼 편, 70 이상이면 비싼 편", "50은 지난 2년의 한가운데". 금리 부담 "100은 지난 2년 중 실질금리가 가장 높은 쪽, 0은 가장 낮은 쪽", "30 이하면 낮음, 70 이상이면 높음", "50은 지난 2년의 한가운데". 기간은 메인 기간의 이름, 경계는 규칙의 값이다.
  - 범례(R-121): 장세 [선 "종합 점수", 띠 불장, 띠 중립, 띠 약세, 띠 물장], 주가 위치 [선 "점수", 띠 싼 편, 띠 보통, 띠 비싼 편, 점선 "경계 30, 70"], 금리 부담 [선 "점수", 띠 낮음, 띠 보통, 띠 높음, 점선 "경계 30, 70"]. 띠의 글은 단계 이름이고 경계는 규칙의 값이다.
  - 맨 아래 한 줄(R-122): 장세 화면만 "배경은 그날의 장세(3거래일 규칙을 거친 단계)입니다. 선이 경계를 넘어도 3거래일 이어져야 배경이 바뀝니다."(3은 규칙의 유지 일수). 주가 위치·금리 부담은 없음.
  - 차트 카드는 그 화면의 메인 콘텐츠의 흐름만, 작은 차트는 그 다른 기간 카드의 콘텐츠의 흐름만 그린다(R-116, R-123). 작은 차트는 고른 범위와 상관없이 그 카드의 기간만큼 그린다(장세 6개월 카드는 6개월, 1년 카드는 1년, 매매 판단 1년·3년·5년 카드는 1년·3년·5년). 범위 단추는 차트 카드만 바꾼다. 값 없음도 그 카드의 기간의 구간으로 따진다. (R-123, R-126, R-135, P-74)
- MoodUiMapper: 생성자에서 TrailChartMapper를 받는다(`class MoodUiMapper @Inject constructor(private val charts: TrailChartMapper)`). (R-64, R-69, R-70, R-86~R-92, R-124, R-125, R-130, P-46, P-69, P-73)
  - 상세 화면의 세 함수는 고른 범위를 받는다: `regimeDetail(overview, targetId, range: ChartRange?)`, `pricePositionDetail(overview, targetId, range: ChartRange?)`, `rateBurdenDetail(overview, range: ChartRange?)`. range가 null이면 그 화면의 메인 기간의 범위(`ChartRanges.forLength(메인 기간의 이름)`)다. 상세 화면 상태에 차트 카드(`chart: ChartCardUiState`)를 싣고, 다른 기간 카드(OtherPeriodCardUiState.Regime, Valuation)에 작은 차트(`miniChart: MiniChartUiState`)를 싣는다. 작은 차트는 고른 범위가 아니라 그 카드의 콘텐츠의 기간(PeriodContent의 `length`)으로 만든다(P-74). Unavailable 카드에는 작은 차트가 없다(R-92). 메인 카드, 근거, 다른 기간 카드의 점수와 단계와 작은 차트는 범위와 상관없다. `sector`, `mainScreen`과 세 Calculating 함수는 범위를 받지 않고 차트를 싣지 않는다(R-93, Q-54).
  - 근거 줄의 이동(ItemLink). 처음 범위는 그 화면의 메인 기간의 범위이고 고른 범위와 상관없다(R-130).
    - IndicatorUiState에 `val link: ItemLink?`를 더한다. 장세 화면의 항목 줄 다섯 모두에 싣는다: 주식 묶음의 항목(IndicatorInput.TargetClose) 셋은 그 대상의 종가 시리즈 ID, 채권 신호 묶음의 항목(IndicatorInput.Series) 둘은 그 항목의 시리즈 ID. 처음 범위는 장세의 메인 기간의 범위.
    - ValuationCardUiState의 `evidence: List<UiText>`를 `evidence: List<EvidenceBlockUiState>`로 바꾼다. `data class EvidenceBlockUiState(val lines: List<UiText>, val link: ItemLink?)`. 주가 위치 화면의 메인 카드는 두 줄이 한 덩이(그 대상의 종가 시리즈 ID), 금리 부담 화면의 메인 카드는 한 줄씩 네 덩이(실질금리, 10년물, 기준금리, 소비자물가의 시리즈 ID, 규칙의 ValuationRules에서). 처음 범위는 매매 판단의 메인 기간의 범위. 근거를 넣지 않는 카드(첫 화면, 섹터 화면)는 빈 목록이다.
    - 다른 기간 카드의 근거 숫자(장세 6개월·1년의 두 줄)와 묶음 이름 줄에는 싣지 않는다(지금처럼 글만). (R-125, Q-55)
  - 금리 부담 근거 네 줄(R-69, R-70, P-73): 첫 줄 "실질금리 2.79% · 1년 전보다 +0.97%p · 오르는 중"(내리면 "내리는 중", 적는 차이가 0이면 "실질금리 2.79% · 1년 전과 같음"), 둘째 줄 "10년물 국채 4.92%", 셋째 줄 "기준금리 3.88%", 넷째 줄 "물가 3.7% · 목표 2%보다 +1.7%p · 9월 값"(지금 그대로). 10년물과 기준금리는 값의 날짜가 전체 시장의 기준 날짜와 다르면 그 줄 끝에 " · 11월 21일 값"을 붙인다. 실질금리의 날짜는 카드 이름 아래(지금 그대로)에만 붙이고 첫 줄에는 붙이지 않는다. 지금의 두 값을 한 줄에 적는 문구는 쓰지 않는다.
  - "다른 기간으로 보면" 아래의 설명(R-124)을 상세 화면 상태에 싣는다(`otherPeriodsDescription: UiText`): "기간마다 따로 낸 판정입니다. 위의 판정이 메인입니다." 뒤에 장세 화면 "작은 차트도 위가 불장 쪽(+1), 아래가 물장 쪽(-1)이고, 그 카드의 기간으로 낸 종합 점수입니다.", 주가 위치 화면 "작은 차트도 위가 비싼 쪽(100), 아래가 싼 쪽(0)이고, 그 카드의 기간과 견준 점수입니다.", 금리 부담 화면 "작은 차트도 위가 높은 쪽(100), 아래가 낮은 쪽(0)이고, 그 카드의 기간과 견준 점수입니다."를 붙인다.
  - `TargetLabels`는 단위 2대로 TargetNames를 쓴다. 나머지 카드와 글은 바꾸지 않는다.
- 상세 화면의 ViewModel (R-99, R-111, R-126, R-127, R-131, R-137, P-46, P-67, P-70)
  - 세 상세 화면 ViewModel은 고른 범위를 메모리에 든다: `private val range = MutableStateFlow<ChartRange?>(null)`(null은 메인 기간의 범위), `fun onRangeSelected(range: ChartRange)`. SavedStateHandle에 넣지 않는다(앱이 꺼졌다 다시 만들어지면 메인 범위로, 기기를 돌리거나 항목 상세에 다녀오면 ViewModel이 살아 있어 남는다). SectorViewModel은 범위가 없다.
  - `detailState`는 범위의 Flow와 받기 상태를 더 받는다. 상세 화면과 섹터 화면의 ViewModel은 생성자에서 MarketDataRefresher를 더 받는다(`(savedStateHandle, observeOverview, observeSourceKeys, refresher, mapper)`, RateBurdenViewModel은 savedStateHandle 없이). 위부터: `MoodStatus.of(키, 한 벌의 상태, refresher.state)`가 돌아갈 본문(`returnsToMain`)이면 BackToMain, CALCULATING이면 지금처럼 규칙으로 만든 위쪽 줄로 Calculating(찾지 못하면 BackToMain), 그 밖(ASSESSMENT)이면 지금처럼 Shown 또는 BackToMain. 결과는 4.0.0과 같다(받는 중과 받지 못함은 둘 다 돌아간다).
  - 한 벌이 바뀌거나(묶음이 저장될 때마다 포함) 범위가 바뀔 때마다 상태를 다시 만든다. 범위가 바뀌어 다시 만들 때 작은 차트도 함께 만들어도 되지만 같은 값이 나온다(P-74). 범위는 그대로 남는다(R-127, R-131, P-55). 받는 중인지와 띠는 상세 화면의 상태에 두지 않는다(P-47). stateIn의 처음 값 Undecided는 그대로다.
- MarketMoodViewModel의 본문은 `MoodStatus.of`로 정한다(KEY_GUIDE → KeyGuide, CALCULATING → Calculating, ASSESSMENT → Assessment, LOADING → Loading, FAILED → Failed). 새로 고침 버튼, 두 띠, 섹터 줄의 받는 중은 지금 그대로다. 결과는 4.0.0과 같다. (R-04, P-70)
- `strings.xml`: 위의 문구(차트 카드의 작은 글, 숫자 설명 화면마다 세 줄, 범례 "종합 점수"·"점수"·"경계 %1$d, %2$d", 장세의 띠 안내, 값 없음 까닭 줄 둘, 말풍선 날짜와 줄, 다른 기간 설명 뒤의 작은 차트 뜻 셋, 금리 부담 근거 "실질금리 %1$s · 1년 전보다 %2$s · %3$s", "실질금리 %1$s · 1년 전과 같음", "10년물 국채 %1$s", "기준금리 %1$s")를 더한다. 기간, 경계, 일수, 해와 달은 끼우는 자리로 둔다. 쓰지 않게 된 문구(`rate_evidence_year_change`, `rate_evidence_year_same`, `rate_evidence_rates`)는 지운다. 이름은 CLI가 정한다. (R-136, P-52)

**테스트 지시**
아래에서 한 벌은 시험용 규칙과 데이터 A로 낸 것이고, 데이터 A의 마지막 날은 2026-11-23(월)이다. MoodUiMapper는 `MoodUiMapper(TrailChartMapper())`로 만든다.

- R-123, R-133, P-74 (PeriodLength.months): Given 3개월, 6개월, 1년, 2년, 3년, 5년 / Then 3, 6, 12, 24, 36, 60
- R-126, R-130, P-67 (ChartRanges.forLength): Given 3개월 / Then THREE_MONTHS. 1년 / ONE_YEAR. 2년 / TWO_YEARS. 5년 / FIVE_YEARS. 1개월 / THREE_MONTHS. 6개월 / ONE_YEAR. 3년 / FIVE_YEARS. 10년 / FIVE_YEARS
- R-120, R-129 (MoodTextFormatter): Given 2026-04-08 / Then "2026년 4월 8일". Given 1.0, 0.5, 0.0, -0.5, -1.0, 0.4 / Then "+1", "+0.5", "0", "-0.5", "-1", "+0.4"
- R-116, R-117, R-118, R-119, R-120, R-121, R-122, R-128, R-129, R-134 (장세 화면의 차트 카드, 전체 시장, 범위 null)
  - Then subtitle "전체 장세 · 최근 3개월 (메인)", explanations는 위 장세 세 줄, selectedRange THREE_MONTHS, footnote "배경은 그날의 장세(3거래일 규칙을 거친 단계)입니다. 선이 경계를 넘어도 3거래일 이어져야 배경이 바뀝니다.", noDataNote null, noData null
  - Then 선 하나(LINE)의 점은 66개(2026-08-24 ~ 2026-11-23의 평일), 첫 점 (0.010870, 0.116667), 마지막 점 (1.0, 0.116667)
  - Then 띠는 [REGIME_BULL 0.0~1.0] 하나(범위 앞에도 값이 있음), 점선은 0.25, 0.5, 0.75, 세로 숫자는 "+1" 0, "+0.5" 0.25, "0" 0.5, "-0.5" 0.75, "-1" 1, 아래 날짜는 "9월" 0.097826, "10월" 0.423913, "11월" 0.760870
  - Then 짚을 수 있는 날은 66개이고 마지막은 x 1.0, ys [0.116667], 줄 ["2026년 11월 23일", "종합 점수 +0.77", "장세 불장"]
  - Then 범례는 [LINE "종합 점수", BAND REGIME_BULL "불장", BAND REGIME_NEUTRAL "중립", BAND REGIME_WEAK "약세", BAND REGIME_BEAR "물장"]
  - Given 섹터 `semiconductors` / Then subtitle "반도체 장세 · 최근 3개월 (메인)"이고 선은 SMH의 흐름이다
- R-135, R-133 (값 없음, 장세 화면)
  - Given 범위 FIVE_YEARS / Then noData (0, 0.653341), noDataNote "장세는 2025년 2월부터 낼 수 있어 그 앞은 비어 있습니다.", 첫 선 점의 x 0.653341, 띠의 첫 시작 0.653341(범위 앞에 값이 없음), 아래 날짜 "21년 12월" 0.004381, "23년 8월" 0.337349, "25년 4월" 0.670865
  - Given 범위 ONE_YEAR / Then noData null(장세 3m의 첫 날 2025-02-28이 시작 2025-11-23보다 이르다)
  - Given 다른 기간 카드 1년(첫 날 2025-12-19), 범위 null, ONE_YEAR, FIVE_YEARS 각각 / Then 셋 모두 그 카드의 작은 차트 noData (0, 0.071233), noDataNote "장세는 2025년 12월부터 낼 수 있어 그 앞은 비어 있습니다."(작은 차트의 구간은 범위와 상관없이 그 카드의 기간 1년, 2025-11-23 ~ 2026-11-23)
- R-116, R-117, R-119, R-120, R-121, R-129, R-135 (주가 위치·금리 부담 화면의 차트 카드, 범위 null = TWO_YEARS)
  - Given 주가 위치 화면, 전체 시장 / Then subtitle "주가 위치 · 지난 2년과 비교 (메인)", explanations "100은 지난 2년 중 가장 비싼 쪽, 0은 가장 싼 쪽", "30 이하면 싼 편, 70 이상이면 비싼 편", "50은 지난 2년의 한가운데", selectedRange TWO_YEARS, footnote null, noData (0, 0.060274), noDataNote "2년과 견줄 값은 2025년 1월부터 있어 그 앞은 비어 있습니다.", 띠 [VALUATION_MIDDLE 0.060274~1.0], 점선 0.7, 0.3, 세로 숫자 "0" 1, "30" 0.7, "70" 0.3, "100" 0, 마지막 점 (1.0, 0.5), 마지막 짚을 수 있는 날의 줄 ["2026년 11월 23일", "주가 위치 50 · 보통"], 범례 [LINE "점수", BAND VALUATION_LOW "싼 편", BAND VALUATION_MIDDLE "보통", BAND VALUATION_HIGH "비싼 편", REFERENCE "경계 30, 70"]
  - Given 금리 부담 화면 / Then subtitle "금리 부담 · 지난 2년과 비교 (메인)", explanations "100은 지난 2년 중 실질금리가 가장 높은 쪽, 0은 가장 낮은 쪽", "30 이하면 낮음, 70 이상이면 높음", "50은 지난 2년의 한가운데", noData (0, 0.042466), noDataNote "2년과 견줄 값은 2024년 12월부터 있어 그 앞은 비어 있습니다.", 마지막 짚을 수 있는 날의 줄 ["2026년 11월 23일", "금리 부담 50 · 보통"], 범례의 띠 글 "낮음", "보통", "높음"
  - Given 주가 위치 화면, 범위 ONE_YEAR / Then noData null, selectedRange ONE_YEAR, 아래 날짜 "25년 12월" 0.021918, "26년 4월" 0.353425, "26년 8월" 0.687671
- R-128, R-129 (짚기의 글, 데이터 B): Given 데이터 B의 장세 화면(전체 시장 메인이 "불장 표시, 중립 계산, 1일째") / Then 마지막 짚을 수 있는 날의 줄은 ["2026년 11월 23일", "종합 점수 +{그날의 종합 점수, groupScore}", "장세 불장"]이고 종합 점수 글은 같은 날 메인 카드의 compositeScoreText와 같다(R-132)
- R-123, R-88, R-91, R-92 (작은 차트)
  - 아래에서 작은 차트의 마지막 날은 모두 2026-11-23이고, 첫 날은 그 콘텐츠의 흐름의 첫 날이다(데이터 A의 평일 2024-11-25부터 센 차례. 장세는 6m이 140번째 2025-06-06, 1y가 280번째 2025-12-19. 주가 위치는 긴 평균 10과 위치 기간 W, 평균 일수 3으로 W + 11번째: 1y 2024-12-23, 3y 2025-01-20, 5y 2025-02-17. 금리 부담은 W + 2번째: 1y 2024-12-10, 3y 2025-01-07, 5y 2025-02-04. 2y의 2025-01-06, 2024-12-24와 같은 규칙이다)
  - Given 장세 화면, 범위 null / Then 다른 기간 카드 둘(6개월, 1년)의 miniChart는 세로 숫자와 짚을 수 있는 날이 비어 있고, 점선은 0.25, 0.5, 0.75다. 6개월 카드는 구간 2026-05-23 ~ 2026-11-23, 선은 6m 콘텐츠의 흐름(점 131개, 첫 점 x 0.010870), noData null, 아래 날짜 "26년 6월" 0.048913, "26년 8월" 0.380435, "26년 10월" 0.711957. 1년 카드는 구간 2025-11-23 ~ 2026-11-23, noData (0, 0.071233), 첫 점 x 0.071233, 아래 날짜 "25년 12월" 0.021918, "26년 4월" 0.353425, "26년 8월" 0.687671
  - Given 장세 화면, 범위 null과 ONE_YEAR / Then 6개월 카드의 miniChart는 `TrailChartMapper().regimeMini(rules, 6m의 흐름, PeriodLength(6, MONTHS))`와 같고, 두 범위에서 다른 기간 카드 둘의 miniChart가 서로 같다
  - Given 주가 위치 화면 / Then 다른 기간 카드 셋(1년, 3년, 5년)의 miniChart가 있고 점선 0.7, 0.3이다. 1년 카드: noData null, noDataNote null, 아래 날짜 "25년 12월" 0.021918, "26년 4월" 0.353425, "26년 8월" 0.687671. 3년 카드: 구간 2023-11-23 ~ 2026-11-23, noData (0, 0.386861), noDataNote "3년과 견줄 값은 2025년 1월부터 있어 그 앞은 비어 있습니다.", 아래 날짜 "23년 12월" 0.007299, "24년 12월" 0.341241, "25년 12월" 0.674270. 5년 카드: 구간 2021-11-23 ~ 2026-11-23, noData (0, 0.647317), noDataNote "5년과 견줄 값은 2025년 2월부터 있어 그 앞은 비어 있습니다.", 아래 날짜 "21년 12월" 0.004381, "23년 8월" 0.337349, "25년 4월" 0.670865
  - Given 금리 부담 화면 / Then 1년 카드 noData null, 3년 카드 noData (0, 0.375)와 noDataNote "3년과 견줄 값은 2025년 1월부터 있어 그 앞은 비어 있습니다.", 5년 카드 noData (0, 0.640197)와 noDataNote "5년과 견줄 값은 2025년 2월부터 있어 그 앞은 비어 있습니다."
  - Given 주가 위치 화면, 범위 null과 FIVE_YEARS / Then 두 범위에서 다른 기간 카드 셋의 miniChart가 서로 같다
  - Given 다른 기간 카드를 낼 수 없음(R-92, 있던 Unavailable 테스트의 데이터) / Then Unavailable이고 작은 차트가 없다
- R-126, R-127, R-131, R-137 (상세 화면 ViewModel, 범위)
  - Given RegimeViewModel(`broad_market`) / Then Shown의 chart.selectedRange THREE_MONTHS, 다른 기간 카드의 작은 차트는 그 카드의 기간(6개월 카드의 첫 아래 날짜 "26년 6월", 1년 카드의 첫 아래 날짜 "25년 12월")
  - Given 위 / When `onRangeSelected(ONE_YEAR)` / Then chart.selectedRange ONE_YEAR이고 차트 카드만 1년으로 바뀐다. 다른 기간 카드의 작은 차트 둘은 바뀌기 전과 같고(6개월 카드의 첫 아래 날짜 "26년 6월" 그대로), 메인 카드와 근거와 다른 기간 카드의 점수·단계·근거 글도 바뀌기 전과 같다
  - Given ONE_YEAR를 고른 뒤 / When 받아 둔 값을 데이터 B로 바꿈 / Then 새 상태(데이터 B의 종합 점수)이고 selectedRange는 ONE_YEAR 그대로
  - Given ONE_YEAR를 고른 ViewModel / When 같은 SavedStateHandle로 ViewModel을 새로 만듦 / Then 새 ViewModel의 selectedRange는 THREE_MONTHS
  - Given PricePositionViewModel, RateBurdenViewModel / Then 처음 selectedRange TWO_YEARS. `onRangeSelected(FIVE_YEARS)` / Then FIVE_YEARS이고 다른 기간 카드의 작은 차트는 바뀌기 전과 같다
  - Given SectorViewModel / Then SectorUiState에 차트가 없다(R-93)
- R-125, R-130, R-138, P-69 (ItemLink)
  - Given 장세 화면, 전체 시장 / Then 항목 줄 다섯의 link는 차례로 (SPY, THREE_MONTHS) 셋, (T10Y2Y, THREE_MONTHS), (BAMLH0A0HYM2, THREE_MONTHS). 범위 FIVE_YEARS로 만든 상태에서도 같다
  - Given 장세 화면, `semiconductors` / Then 주식 항목 줄 셋의 link는 (SMH, THREE_MONTHS), 채권 신호 둘은 같다
  - Given 주가 위치 화면, 전체 시장 / Then 메인 카드의 evidence는 덩이 하나(줄 둘)이고 link (SPY, TWO_YEARS). `semiconductors` / Then (SMH, TWO_YEARS)
  - Given 금리 부담 화면 / Then 메인 카드의 evidence는 덩이 넷(줄 하나씩)이고 link는 차례로 (DFII10, TWO_YEARS), (DGS10, TWO_YEARS), (DFF, TWO_YEARS), (CPIAUCSL, TWO_YEARS)
  - Given 첫 화면의 매매 판단 두 카드, 섹터 화면의 주가 위치 카드 / Then evidence는 빈 목록. 다른 기간 카드의 상태에는 link가 없다(필드 없음)
- R-64, R-69, R-70 (금리 부담 근거 네 줄)
  - Given 데이터 A / Then 금리 부담 화면의 메인 카드의 네 줄은 "실질금리 2.00% · 1년 전과 같음", "10년물 국채 4.00%", "기준금리 3.50%", "물가 3.0% · 목표 2%보다 +1.0%p · 10월 값"이고 이름 아래는 "실질금리 2.00%"
  - Given 데이터 A에서 DFII10의 2025-11-21을 1.50으로 바꿈(1년 전 값은 2026-11-23의 365일 앞인 2025-11-23(일요일)이나 그 전의 가장 가까운 날 2025-11-21의 값이다) / Then 첫 줄 "실질금리 2.00% · 1년 전보다 +0.50%p · 오르는 중". 2.50으로 바꿈 / Then "실질금리 2.00% · 1년 전보다 -0.50%p · 내리는 중"
  - Given 데이터 A에서 DFII10, DGS10, DFF의 2026-11-23을 뺌 / Then 이름 아래 "실질금리 2.00% · 11월 20일 값", 첫 줄 "실질금리 2.00% · 1년 전과 같음"(날짜 없음), 둘째 줄 "10년물 국채 4.00% · 11월 20일 값", 셋째 줄 "기준금리 3.50% · 11월 20일 값"
  - Given 첫 화면의 금리 부담 카드 / Then 이름 아래 글과 점수는 전과 같고 근거가 없다
  - 있던 금리 부담 근거 테스트(세 줄)는 이 네 줄 기대 값으로 바꾼다. 경우를 줄이지 않는다
- R-124 (다른 기간 설명): Given 장세 화면, 주가 위치 화면, 금리 부담 화면 / Then otherPeriodsDescription은 위의 세 글
- R-136 (문구의 숫자가 규칙에서 옴): Given 시험용 규칙에서 장세의 위 경계 0.4, 유지 일수 4, 매매 판단의 낮은 경계 25, 높은 경계 75로 바꾼 규칙 / Then 장세 화면의 셋째 설명 줄 "+0.4 이상 불장, 0~+0.4 중립, -0.5~0 약세, -0.5 아래 물장", 세로 숫자 "+0.4" 0.3, 점선 0.3, 0.5, 0.75, footnote의 "4거래일" 두 곳, 주가 위치 화면의 둘째 설명 줄 "25 이하면 싼 편, 75 이상이면 비싼 편", 범례 "경계 25, 75", 세로 숫자 "25" 0.75, "75" 0.25. 범위 단추 이름은 바뀌지 않는다(ChartRange의 고정 문구)
- R-99, R-111 (상세 화면 ViewModel과 MoodStatus): 있던 DetailViewModelsTest의 R-99, R-111 경우(키 INVALID면 BackToMain, 계산 중이면 Calculating, 받아 둔 값이 비어 Ready(null)이면 BackToMain, 그 대상의 메인을 낼 수 없으면 BackToMain)는 새 생성자(MarketDataRefresher를 넘김)로 기대 값 그대로 통과한다. 더한다: Given 받아 둔 값 없음, 받는 중 / Then 계산 중이면 Calculating, 계산이 끝나면 BackToMain(LOADING). Given 계산 중, 받기가 실패로 끝남 / Then Calculating 그대로(계산 중이면 돌아가지 않는다)
- R-04 (MarketMoodViewModel): 있던 MarketMoodViewModelTest는 기대 값 그대로 통과한다(본문을 MoodStatus.of로 정해도 같다)
- 있던 MoodUiMapperTest의 장세·주가 위치·금리 부담 화면 테스트는 범위 null로 부르고 기존 기대 값(카드, 근거, 다른 기간 카드) 그대로 통과한다. 근거 줄의 기대 값은 IndicatorUiState의 link, EvidenceBlockUiState로 바뀐 모양에 맞춘다

**확인 기준**
- 테스트 통과, 컴파일 오류 없음

### 단위 4: 화면 그리기와 이동 (차트 카드와 작은 차트, 누를 수 있는 근거 줄, 미리보기)

**만들거나 고칠 것**
- 수정 MoodCards (feature/marketmood/presentation)
- 수정 RegimeScreen, PricePositionScreen, RateBurdenScreen (feature/marketmood/presentation)
- 수정 MarketMoodScreen, SectorScreen (feature/marketmood/presentation) — 옮긴 공용 부품과 바뀐 카드 상태를 쓰는 곳만
- 수정 AppNavHost (맨 위 패키지)
- 수정 MoodPreviewData (feature/marketmood/presentation)
- 수정 RegimeScreen, RateBurdenScreen 등의 미리보기에서 작은 차트를 만드는 곳 (전달 2)

**지시**
- 상세 화면 셋은 `onOpenItem: ((ItemLink) -> Unit)?`을 받는다: `RegimeScreen(onBack, onReturnToMain, onOpenItem: ((ItemLink) -> Unit)? = null, viewModel)` 등. 근거 줄을 누르면 그 줄의 ItemLink로 부른다. 이동은 AppNavHost가 잇는다. (R-125, R-130, R-138, P-01, P-69)
- AppNavHost는 상세 화면 셋에 `onOpenItem = null`을 넘긴다(항목 상세의 이동은 다음 변경인 항목 차트 신규 개발이 잇는다). 다른 이동은 그대로다. (P-69, Specify Q-47)
- 상세 화면의 본문 순서(R-86, R-116): 장세 화면은 메인 카드, 차트 카드, 근거 제목과 묶음 카드, "다른 기간으로 보면"과 설명(상태의 otherPeriodsDescription), 다른 기간 카드들, 맨 아래 안내(DataSourceFooter). 주가 위치·금리 부담 화면은 "지난 2년과 비교하면" 제목, 메인 카드, 차트 카드, "다른 기간으로 보면"과 설명, 다른 기간 카드들, 맨 아래 안내. 차트 카드의 범위 단추는 ViewModel의 `onRangeSelected`로 넘긴다. 섹터 화면에는 차트를 두지 않는다.
- MoodCards (R-88, R-91, R-123, R-125, P-51, P-69)
  - 항목 줄(GroupCard 안): 콜백이 있고 그 줄에 link가 있으면 점수 오른쪽(사이 2)에 ›(18, 근거 줄의 › 색)를 두고 줄 전체를 누를 수 있게 한다(누르는 높이 44 이상). 콜백이 없거나 link가 없으면 지금 모습 그대로(› 없음, 누를 수 없음). `GroupCard(group, onOpenItem: ((ItemLink) -> Unit)? = null)`.
  - 매매 판단 카드의 근거: 콜백이 있으면 덩이마다 한 줄(위 구분선, 최소 높이 44, 위아래 여백 4, 왼쪽에 그 덩이의 줄들을 13 textMuted로 위아래로, 오른쪽에 ›(18), 사이 8)로 그리고 덩이 전체를 누를 수 있게 한다(시안 `Chart-Price`의 근거 한 덩이, `Chart-Rate`의 네 줄). 콜백이 없으면 지금 앱의 근거 모양(위 구분선 하나, 그 아래 여백 10, 줄 사이 2, 13 textMuted)으로 덩이들의 줄을 이어 그리고 누를 수 없다. `ValuationCard(card, onLinkClick, onOpenItem: ((ItemLink) -> Unit)? = null)`.
  - 다른 기간 카드: Regime과 Valuation 카드는 눈금과 안내 줄(있을 때) 아래에 작은 차트(MiniChart)를 둔다. 장세 카드는 그 아래에 근거 두 줄(지금 그대로, 누를 수 없음). 덩어리 사이는 지금처럼 10이다. Unavailable 카드는 지금 그대로다.
  - 옮긴 공용 부품(AppCard, CalculatingCard, DataSourceFooter, DetailTopBar)을 쓴다.
- 시안과 같은 모양으로 만든다. 모양의 값은 시안의 HTML에서 가져오되 테마에 있는 값은 테마의 것을 쓴다. 문구와 동작은 이 지시의 글이 맞다. 시안의 숫자, 날짜, 선의 모양은 예시다. (R-94, R-19)

| 시안의 화면 이름 | 시안 안의 파일 | 이번에 보는 것 |
|---|---|---|
| 전체 장세 화면 + 지나온 흐름 (3개월로 열림, 근거 줄을 누르면 항목 상세) | `project/Chart-Regime.dc.html` | 차트 카드의 자리와 모양, 항목 줄의 ›. 다른 기간 카드에 작은 차트가 없고 설명에 작은 차트의 뜻이 없는 것은 아래 둘째 장을 따른다 |
| 전체 장세 화면 · 지나온 흐름을 1년으로 보고 짚었을 때, 다른 기간 카드의 작은 차트 | `project/Chart-RegimeMore.dc.html` | 범위 1년, 짚었을 때의 세로 선·점·말풍선, 장세 다른 기간 카드의 작은 차트와 그 자리(눈금 아래, 근거 위) |
| 주가 위치 화면 + 지나온 흐름 · 안 1 (Hak이 고름): 다른 기간 카드마다 작은 차트 | `project/Chart-Price.dc.html` | 근거 한 덩이와 ›, 차트 카드, 다른 기간 카드의 작은 차트. 작은 차트의 첫 날짜가 왼쪽 끝에서 잘린 것은 둘째 장처럼 왼쪽에 맞춘다 |
| 금리 부담 화면 + 지나온 흐름 (근거 줄마다 항목 상세) | `project/Chart-Rate.dc.html` | 근거 네 줄과 줄마다의 ›, 차트 카드. 다른 기간 카드에 작은 차트가 없는 것은 아래 장을 따른다 |
| 금리 부담 화면 · 5년 범위 (앞이 값 없음), 다른 기간 카드의 작은 차트 | `project/Chart-RateMore.dc.html` | 큰 차트의 값 없음 칸과 "값 없음", 범례 아래의 까닭 줄, 작은 차트의 앞이 빈 모습과 그 아래 줄 |

- 시안의 작은 차트는 차트 카드에서 고른 범위의 구간으로 그렸다. 작은 차트의 모양(크기, 선, 띠, 점선, 아래 날짜, 값 없음 한 줄)은 시안을 따르고, 그리는 구간과 아래 날짜는 이 지시(그 카드의 기간)를 따른다. (R-94, P-74)
- 시안의 다섯 장은 근거 줄에 ›가 있는 다 만든 모습이다. 이 변경의 앱은 콜백이 없어 ›가 없다(P-69). ›가 있는 모습은 미리보기로 본다.
- 섹터의 장세 화면과 주가 위치 화면은 대상만 다르고 같은 모양이다. 상세 화면의 계산 중은 지금 그대로(위쪽 줄 아래 계산 중 카드 하나, 시안 `Detail-Calculating`)다.
- 미리보기(MoodPreviewData): 상세 화면 셋을 콜백을 넘긴 것(›가 있음)으로 하나씩, 장세 화면을 1년 범위로 하나, 금리 부담 화면을 5년 범위(값 없음이 있음)로 하나, 차트 카드를 짚은 모습을 볼 수 있게 하나(짚기를 미리보기에서 켤 수 있게 하는 방법은 CLI가 정함), 다른 기간 카드의 작은 차트에 값 없음 줄이 있는 것 하나를 둔다. 미리보기의 작은 차트도 범위가 아니라 그 카드의 기간으로 만든다(장세 6개월·1년, 매매 판단 1년·3년·5년. 범위를 바꾼 미리보기에서도 작은 차트는 같다). 기기에서 짚기와 범위 바꾸기는 수동 확인에서 본다. (R-123, P-74)

**확인 기준**
- 컴파일 오류 없음, 있던 테스트 통과

## 3. 수동 확인

- R-08 (표시 (링크 위에 둠, 다른 기간 카드에서는 작은 차트 위)): Given 장세와 종합 점수가 다른 날(그런 날이 아니면 미리보기) / When 첫 화면과 장세 화면을 연다 / Then 첫 화면 카드에서는 한 줄이 "근거와 다른 기간 ›" 위에, 장세 화면의 다른 기간 카드에서는 눈금 아래·작은 차트 위에 있고 시안 "첫 화면 · 장세와 종합 점수가 다른 날 …", "전체 장세 화면 · 메인과 다른 기간 카드의 …"과 같다
- R-14: Given 판정이 보임 / When 첫 화면, 장세 화면, 주가 위치 화면, 금리 부담 화면, 섹터 화면의 맨 아래로 민다 / Then 참고 안내, "데이터: Twelve Data, FRED", FRED 고지(영어), "FRED API 이용 약관"이 다섯 화면 모두 전과 같다
- R-19: Given 판정이 보임 / When 첫 화면을 연다 / Then R-19에 적힌 시안과 나란히 놓고 볼 때 배치, 간격, 크기, 색이 전과 같다(옮긴 카드 바탕, 계산 중 카드, 맨 아래 안내 포함)
- R-23 (화면이 멈칫하지 않음): Given 실제 키 둘 / When 앱을 열 때, 새로 고침 뒤, 묶음이 들어올 때, 상세 화면에서 범위 단추를 바꿀 때 / Then 화면이 멈추거나 끊기지 않고 위아래로 밀 수 있다
- R-41 (실제 요청): Given 실제 키 둘 / When FRED를 받은 뒤(받기 전이면 새로 고침을 한 번 누름) 금리 부담 화면에서 5년을 고른다 / Then 앞의 값 없음이 2022년 12월 앞까지만이다. 장세 화면에서 5년을 고르면 2023년 11월 앞이 값 없음이다
- R-64 (표시 (첫 화면의 카드는 전과 같음)): Given 판정이 보임 / When 첫 화면과 금리 부담 화면을 연다 / Then 첫 화면의 금리 부담 카드는 전과 같고, 금리 부담 화면의 메인 카드 눈금 아래에 근거 네 줄(실질금리 · 1년 전, 10년물 국채, 기준금리, 물가)이 한 줄씩 있다
- R-67 (표시 (링크 위에 둠, 다른 기간 카드에서는 작은 차트 위)): Given 숫자와 단계가 다른 날(그런 날이 아니면 미리보기) / When 첫 화면과 주가 위치 화면을 연다 / Then 다른 기간 카드에서는 한 줄이 눈금 아래·작은 차트 위에 있고 시안 "첫 화면 · … 주가 위치의 숫자와 단계가 다른 날", "주가 위치 화면 · 숫자와 단계가 다른 날 …"과 같다
- R-70 (표시): Given 실질금리·10년물·기준금리의 날짜가 기준 날짜와 다른 날(그런 날이 아니면 미리보기) / When 금리 부담 화면을 연다 / Then 이름 아래 "실질금리 2.79% · 11월 21일 값", 근거 첫 줄은 날짜 없이, 10년물과 기준금리 줄 끝에 " · 11월 21일 값"이 있고 시안 "금리 부담 화면 + 지나온 흐름 …"의 금리 부담 카드와 같다
- R-85: Given 상세 화면 셋 / When 연다 / Then 위쪽 줄(뒤로 가기, 화면 이름, 대상)이 전과 같다
- R-86 (표시): Given 판정이 보임 / When 장세 화면, 주가 위치 화면, 금리 부담 화면을 연다 / Then 메인 카드 바로 아래에 차트 카드가 있고, 그 아래 근거(장세만), "다른 기간으로 보면"과 설명, 다른 기간 카드들, 맨 아래 안내 순서다
- R-87 (표시): Given 전체 시장과 반도체 / When 장세 화면을 연다 / Then 시안 "전체 장세 화면 + 지나온 흐름 …", "섹터의 장세 화면 · 반도체 SMH"(위쪽 줄과 묶음 카드의 글)와 나란히 놓고 볼 때 같다
- R-88 (표시): Given 장세 화면 / Then 6개월·1년 카드가 시안 "전체 장세 화면 · 지나온 흐름을 1년으로 보고 짚었을 때, 다른 기간 카드의 작은 차트"의 그 카드(눈금, 작은 차트, 근거 두 줄)와 같다. 작은 차트는 모양만 시안과 견주고, 구간은 그 카드의 기간이다(6개월 카드는 아래 날짜가 6개월, 1년 카드는 1년을 덮는다. 시안은 고른 범위 1년으로 그렸다)
- R-89 (표시): Given 전체 시장과 반도체 / When 주가 위치 화면을 연다 / Then 시안 "주가 위치 화면 + 지나온 흐름 · 안 1 …", "섹터의 주가 위치 화면 · 반도체 SMH"(위쪽 줄)와 같다
- R-90 (표시): Given 금리 부담 화면 / Then 시안 "금리 부담 화면 + 지나온 흐름 …"과 같다(다른 기간 카드의 작은 차트의 모양은 "금리 부담 화면 · 5년 범위 …"를 따르고, 구간은 그 카드의 기간이다)
- R-91 (표시): Given 주가 위치 화면 / Then 1년·3년·5년 카드가 시안 "주가 위치 화면 + 지나온 흐름 · 안 1 …"의 다른 기간 카드(눈금, 작은 차트)와 같다. 작은 차트는 모양만 시안과 견주고, 구간은 그 카드의 기간이다(1년·3년·5년. 시안은 고른 범위 2년으로 그렸다)
- R-92 (표시): Given 아직 낼 수 없는 기간(지금 값으로는 나오지 않아 미리보기) / Then 그 카드에 "아직 없음"과 한 줄만 있고 눈금과 작은 차트가 없으며 시안 "주가 위치 화면 · … 아직 낼 수 없는 기간 (XLC)"과 같다
- R-93 (표시): Given 반도체 / When 섹터 화면을 연다 / Then 시안 "섹터 화면 · 반도체 SMH"와 같고 차트 카드가 없다
- R-94: Given 상세 화면 셋과 섹터 화면, 계산 중(미리보기) / When 연다 / Then R-94에 적힌 시안과 나란히 놓고 볼 때 배치, 간격, 크기, 색이 같다
- R-111 (표시 (위쪽 줄 아래에 계산 중 카드, 끝나면 그 화면)): Given 상세 화면을 연 채 앱을 뒤로 보내고 기기에서 앱을 끝내게 한 뒤 다시 열어 상세 화면부터 보임 / Then 위쪽 줄 아래에 계산 중 카드가 보였다가 그 화면의 본문(차트 카드 포함)으로 바뀐다(순간이면 미리보기)
- R-112 (표시): Given 판정을 본 적이 있음 / When 앱을 끝내고 다시 연다 / Then 첫 화면의 계산 중 카드가 시안 "첫 화면 · 받아 둔 값으로 판정을 계산하는 중 …"과 같다(순간이면 미리보기)
- R-116 (표시 (메인 카드 바로 아래)): Given 전체 시장과 반도체의 장세·주가 위치 화면, 금리 부담 화면 / Then 메인 카드 바로 아래에 차트 카드가 있고 시안 "… + 지나온 흐름" 세 장과 같다
- R-117 (표시): Given 위 화면들 / Then 차트 카드에 제목과 작은 글, 회색 칸의 숫자 설명 세 줄, 범위 단추 넷(고른 것 검은 바탕), 차트, 범례, (장세만) 띠 안내가 있고 시안 "… + 지나온 흐름" 세 장과 같다
- R-120 (그리기 (옅은 띠, 점선, 마지막 값의 점)): Given 위 화면들 / Then 차트에 단계마다 옅은 배경 띠, 경계의 점선(장세 셋, 매매 판단 둘), 선, 마지막 값의 점, 왼쪽 세로 숫자, 아래 날짜가 시안과 같은 모양이다
- R-123 (표시 (눈금과 안내 아래, 그 카드의 기간)): Given 장세·주가 위치·금리 부담 화면 / Then 다른 기간 카드마다 눈금(과 안내 줄) 아래에 작은 차트가 있고, 세로 숫자와 범례 없이 아래 날짜가 있으며, 시안 "전체 장세 화면 · 지나온 흐름을 1년으로 …", "금리 부담 화면 · 5년 범위 …", "주가 위치 화면 + 지나온 흐름 · 안 1 …"의 다른 기간 카드와 모양이 같다. 아래 날짜가 그 카드의 기간을 덮는다(장세 6개월 카드는 6개월, 1년 카드는 1년, 주가 위치·금리 부담 1년·3년·5년 카드는 1년·3년·5년). 시안의 작은 차트는 고른 범위로 그린 것이라 구간은 견주지 않는다
- R-125 (›와 누르는 높이 44): Given 콜백을 넘긴 미리보기(장세·주가 위치·금리 부담 화면) / Then 장세 화면의 항목 줄 다섯, 주가 위치 화면의 근거 한 덩이, 금리 부담 화면의 근거 네 줄 끝에 ›가 있고 누르는 자리의 높이가 44 이상이며, 시안 "… + 지나온 흐름" 세 장의 근거 줄과 같다. 다른 기간 카드의 근거 숫자와 묶음 이름 줄에는 ›가 없다
- R-125 (콜백이 없으면 ›가 없고 눌리지 않음 (이 변경을 마친 앱)): Given 기기에 설치한 이 변경의 앱 / When 장세·주가 위치·금리 부담 화면의 근거 줄을 본다 / Then ›가 없고 눌러도 아무 화면도 열리지 않는다
- R-126 (범위 단추를 누름): Given 장세 화면(처음 3개월이 골라져 있음), 주가 위치·금리 부담 화면(처음 2년) / When 범위 단추 넷을 차례로 누른다 / Then 누른 단추가 검은 바탕이 되고 차트 카드만 그 범위로 바뀐다. 다른 기간 카드의 작은 차트는 바뀌지 않는다(그 카드의 기간 그대로). 메인 카드, 근거, 다른 기간 카드의 점수와 단계도 그대로다
- R-127 (기기를 돌려도 남음, 뒤로 가서 다시 열면 메인 범위): Given 장세 화면에서 1년을 고름 / When 기기를 돌린다 / Then 1년 그대로다. 뒤로 갔다가 장세 화면을 다시 열면 3개월이다
- R-128 (짚기, 따라가기, 떼면 없앰, 값 없음 자리는 반응 없음, 작은 차트는 반응 없음): Given 장세 화면을 1년으로 봄 / When 차트를 짚고 옆으로 끈 뒤 손가락을 뗀다 / Then 짚은 자리에서 가장 가까운 날에 세로 선과 점, 말풍선(날짜, "종합 점수 …", "장세 …")이 보이고 끄는 대로 따라가며 떼면 사라지고, 끄는 동안 화면이 위아래로 밀리지 않으며, 시안 "전체 장세 화면 · 지나온 흐름을 1년으로 보고 짚었을 때 …"와 같다. 금리 부담 화면을 5년으로 보고 앞의 값 없음 자리를 짚으면 아무것도 보이지 않는다. 작은 차트를 짚어도 반응이 없다. 주가 위치·금리 부담 화면의 말풍선은 날짜와 한 줄("주가 위치 14 · 싼 편")이다
- R-131 (짚고 있던 말풍선을 없앰): Given 받는 중에 상세 화면의 차트를 짚고 있음(맞추기 어려우면 미리보기) / When 묶음이 저장되어 값이 바뀐다 / Then 말풍선이 사라지고 고른 범위는 그대로다
- R-135 (표시): Given 금리 부담 화면 / When 5년을 고른다 / Then 큰 차트의 앞이 옅은 회색에 "값 없음"이고 범례 아래에 "2년과 견줄 값은 2022년 12월부터 있어 그 앞은 비어 있습니다."가 있으며, 다른 기간 카드는 고른 범위와 상관없이 그 카드의 기간으로 따져, 앞이 빈 카드(지금 데이터로 5년 카드)는 작은 차트의 앞을 비우고 그 아래에 한 줄이 있어 시안 "금리 부담 화면 · 5년 범위 (앞이 값 없음) …"과 모양이 같다. 2년을 고른 처음 화면에서도 그 카드의 작은 차트는 같다. 장세 화면에서 5년을 고르면 "장세는 2023년 11월부터 낼 수 있어 그 앞은 비어 있습니다."다
- R-137 (앱이 꺼졌다가 상세 화면부터 다시 보일 때): Given 범위를 1년으로 바꾼 장세 화면을 연 채 앱을 뒤로 보내고 기기에서 앱을 끝내게 함 / When 다시 연다 / Then 장세 화면이 3개월로 열린다(R-111과 함께 본다)
- R-141 (옮긴 뒤에도 모양이 같음): Given 다섯 화면 / Then 위쪽 줄, 계산 중 카드, 맨 아래 안내, 카드 바탕이 전과 같다(R-19, R-94의 시안 비교에 든다)

- R-130(눌러 항목 상세가 열리고 돌아옴)과 R-138(화면이 콜백을 부름)은 항목 상세가 생기는 다음 변경(항목 차트 신규 개발)의 수동 확인에서 본다(Plan P-69). 여기에 두지 않는다.