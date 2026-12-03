# Tasks: 장세 신규 개발

기능: 장세
변경: 신규 개발 (CS-009)
기준 Plan: 1.0.0
상태: 구현 중

| 전달 | 날짜 | 이유 |
|---|---|---|
| 1 | 2026-12-03 | 최초 전달 |

## 1. 개요
장세는 대상(전체 시장과 섹터)과 기간(3개월·6개월·1년)마다 시장이 어떤 흐름인지(불장, 중립, 약세, 물장)를 정하는 기능이다. 지금은 그 계산기와 규칙·결과 모델이 시장 분위기(`feature/marketmood/domain`)에 있다.
이번 변경은 기능 나누기(리팩토링)다. 장세의 코드를 새 기능 폴더 `feature/regime/domain`으로 옮기고, 장세와 매매 판단이 함께 쓰는 모델과 반올림은 `core/model`로 옮긴다. 이 기능은 Domain의 순수 계산뿐이라 `data`, `di`, `presentation` 패키지가 없다. 쓰는 사람에게 보이는 것은 바뀌지 않는다. 옮기는 코드의 이름과 동작은 아래에 적은 곳 말고는 그대로이고, 있던 테스트가 그대로 통과하는 것이 이번 변경의 확인이다.
시장 분위기, 홈 화면 위젯, 항목 차트는 옮긴 것을 가리키는 곳만 고친다. 매매 판단의 계산(ValuationCalculator), 판정(MoodCalculator, MoodAssessment), 화면, 받기, 저장은 옮기지도 바꾸지도 않는다. 이 지시는 커밋 `8318abc`의 코드를 보고 썼다. 코드 규칙은 저장소 맨 위 `CLAUDE.md`를 따른다.

## 2. 구현 단위

### 단위 1: 장세 기능 떼어 내기

옮기는 코드와 그것을 쓰는 시장 분위기·위젯·항목 차트의 가져오기를 함께 고쳐야 컴파일되므로 한 단위로 둔다.

**만들거나 고칠 것**

위치는 `app/src/main/java/com/hak/hakbanggul/` 기준이다. "옮김"은 `feature/marketmood/domain`의 파일(또는 그 안의 선언)을 그 위치로 옮기는 것이다(패키지 선언과 가져오는 곳을 맞춤).

장세 (feature/regime/domain)
- 옮김·수정 RegimeCalculator (RegimeCalculator.kt)
- 옮김 RegimeRules, RegimePeriod (RegimeRules.kt)
- 옮김 IndicatorGroupRule, IndicatorRule (지금 MoodRules.kt 안. 새 파일 IndicatorRule.kt에 둔다)
- 옮김 IndicatorInput (IndicatorInput.kt)
- 옮김 ScoringRule (ScoringRule.kt)
- 옮김 MarketStage (MarketStage.kt)
- 옮김 RegimeAssessment (RegimeAssessment.kt)
- 옮김 GroupAssessment, IndicatorAssessment, IndicatorEvidence (지금 MoodAssessment.kt 안. 새 파일 IndicatorAssessment.kt에 둔다)
- 신규 DefaultRegimeRules (DefaultRegimeRules.kt)

공용 (core/model)
- 옮김 PeriodLength, PeriodUnit (PeriodLength.kt)
- 옮김 TrailPoint, Trailed (Trail.kt)
- 옮김 DecimalRounding (DecimalRounding.kt)

시장 분위기 (feature/marketmood/domain)
- 삭제 위에서 옮긴 파일들(RegimeCalculator.kt, RegimeRules.kt, IndicatorInput.kt, ScoringRule.kt, MarketStage.kt, RegimeAssessment.kt, PeriodLength.kt, Trail.kt, DecimalRounding.kt)
- 수정 MoodRules (IndicatorGroupRule, IndicatorRule을 뺌)
- 수정 MoodAssessment (GroupAssessment, IndicatorAssessment, IndicatorEvidence를 뺌)
- 수정 DefaultMoodRules
- 수정 SeriesExtremes (`highAt`을 뺌)

가져오는 곳만 고치는 운영 코드 (커밋 `8318abc`에서 옮기는 이름을 쓰는 파일을 찾은 것. 컴파일이 되도록 고치고, 여기 없는 곳이 나오면 함께 고친다)
- 시장 분위기 Domain: MoodCalculator, MarketOverviewCalculator, MarketOverview, ObserveMarketDataSnapshotUseCase, ValuationCalculator, ValuationRules (지금은 같은 패키지라 가져오기가 없던 파일에 가져오기가 생긴다)
- 시장 분위기 Presentation: MoodUiMapper, TrailChartMapper, MoodCards, MarketMoodUiState, MarketMoodScreen, RegimeScreen, SectorScreen, RateBurdenScreen, MoodPreviewData, ChartRanges, MoodTextFormatter
- 홈 화면 위젯: WidgetContent, HomeWidgetUiState, MoodWidgetLayout
- 항목 차트: ItemCatalog, ItemKind, ItemTrailCalculator, ItemTextFormatter, ItemLabels

테스트 (app/src/test/java/com/hak/hakbanggul/)
- 옮김·수정 feature/marketmood/domain의 RegimeCalculatorTest → feature/regime/domain (이름과 주석의 번호, 테스트 데이터를 가져오는 곳)
- 옮김·수정 feature/marketmood/domain의 ReferenceRegimeCalculator → feature/regime/domain (주석의 꼬리표, 가져오는 곳)
- 신규 feature/regime/domain의 RegimeCalculatorReferenceTest (CalculatorReferenceTest의 장세 경우를 옮김)
- 신규 feature/regime/domain의 RegimeTestData (데이터 S, 데이터 L의 장세용 값)
- 신규 feature/regime/domain의 DefaultRegimeRulesTest (MoodRulesTest의 장세 부분을 옮기고 새 테스트 하나)
- 옮김·수정 feature/marketmood/domain의 DecimalRoundingTest, PeriodLengthTest → core/model (이름과 주석의 번호)
- 수정 feature/indicatorcalc/domain의 IndicatorCalcTestData (데이터 L의 날과 종가를 만드는 것을 받음)
- 수정 feature/marketmood/domain의 CalculatorReferenceTest (장세 경우를 뺌), CalcTestData (데이터 L을 IndicatorCalcTestData에서 가리킴, dataS·dataL을 뺌), MoodRulesTest (장세 부분을 뺌)
- 수정(가져오는 곳만) 옮기는 이름을 쓰는 그 밖의 테스트: 시장 분위기의 MoodCalculatorTest, MarketOverviewCalculatorTest, MarketMoodExposedUseCaseTest, MoodStatusTest, ObserveMarketDataSnapshotUseCaseTest, ObserveMarketOverviewUseCaseTest, ObserveMoodStatusUseCaseTest, ValuationCalculatorPeriodsTest, ReferenceValuationCalculator, MoodTestData, DetailViewModelsTest, MarketMoodViewModelTest, MoodTextFormatterTest, MoodUiMapperChartTest, MoodUiMapperTest, 위젯의 ObserveWidgetStateUseCaseTest, WidgetTestFixture, HomeWidgetStateHolderTest, 항목 차트의 ItemCatalogTest, ItemTestData, ItemTrailCalculatorTest, ItemChartMapperTest, ItemDetailViewModelTest

**지시**

옮기기 (P-01)
- 옮기는 클래스의 이름, 밖에 내놓는 함수, 몸통, 주석(`용어:` 포함)은 아래에 적은 곳 말고는 바꾸지 않는다. 이름을 다듬지 않는다(예: MarketStage를 RegimeStage로 바꾸지 않는다).
- 새 기능의 영어 이름은 `regime`이다. "장세"의 `용어:` 주석은 RegimeRules 위에 이미 있어 그대로 옮긴다.
- MoodAssessment와 MoodCalculator, MarketOverviewCalculator, ValuationCalculator는 시장 분위기에 그대로 둔다. MoodAssessment의 모양(필드)은 바꾸지 않는다.
- 옮긴 뒤 틀린 것을 가리키게 된 주석은 고친다(아래에 적은 것 말고도 나오면). 고친 곳은 DECISION에 적는다.
- 장세의 코드(`feature/regime`)는 지표 계산(`feature.indicatorcalc`)과 시장 데이터(`feature.marketdata`), `core`만 가져온다. 시장 분위기, 매매 판단, 위젯, 항목 차트를 가져오지 않는다.
- 장세의 운영 코드에 R·P 번호나 버전 꼬리표를 넣지 않는다.

공용 모델 (P-02, P-03)
- PeriodLength·PeriodUnit, TrailPoint·Trailed, DecimalRounding을 `core/model`(패키지 `com.hak.hakbanggul.core.model`)로 옮긴다. 이름, 몸통, 주석은 그대로다. `core`는 `feature`를 가져오지 않는다.
- 셋은 장세와 매매 판단이 함께 쓰고, 두 기능은 서로를 쓰지 않아서 두 기능 밖에 둔다. ValuationCalculator·ValuationRules는 이것들을 `core/model`에서 가져온다.

RegimeCalculator (P-04, P-05, P-07, P-10~P-15, R-01~R-11, R-13, R-14)
- `assess(rules: RegimeRules, period: RegimePeriod, closes: List<DailyValue>?, values: Map<String, List<DailyValue>>): RegimeAssessment?`와 `assessWithTrail(...): Trailed<RegimeAssessment, MarketStage>?`는 이름, 받는 값, 돌려주는 값, 동작을 그대로 둔다. `@Inject constructor()`도 그대로다(Hilt 모듈을 만들지 않는다). (P-05)
- 기준 날짜는 지금처럼 넘겨받은 종가의 마지막 거래일이다. 기준 날짜를 인자로 받게 바꾸지 않는다. (P-07)
- 시장 분위기의 SeriesExtremes에 있는 `fun DailySeries.highAt(index: Int, count: Int): Double`을 RegimeCalculator.kt 안의 `private fun DailySeries.highAt(...)`으로 옮긴다. 몸통과 주석(그 위치를 포함한 최근 count개의 최고, 부르는 쪽이 count개가 있는지 먼저 봄)은 그대로다. 고점 대비는 장세만 쓰는 값이라 내놓지 않는다. (P-04, R-03)
- 그 밖의 계산은 그대로다: 거래일은 그 대상의 종가가 있는 날(P-10), 계산할 수 있는 날은 종가 N + S개와 H개 이상이고 채권 신호 항목마다 그날이나 그 전의 값이 있는 날(P-11), 근거는 주식 항목 RatioEvidence(반올림 전)·채권 신호 ValueEvidence(값과 날짜)(P-12), 현재 상태는 소수 여섯 자리로 반올림한 뒤 단계를 가름(P-13), 주식 항목의 기준 견줌은 DecimalRounding(P-14), 지나온 흐름은 표시 단계를 따지며 낸 날마다의 값(P-15). 평균과 그날의 값은 지표 계산의 DailySeries(`averageAt`, `floorIndex`)로 낸다(R-13).
- 묶음과 항목의 규칙(IndicatorInput.TargetClose / Series, 기간마다의 숫자는 RegimePeriod에, 기간과 상관없는 숫자는 ScoringRule에)은 모델 그대로 옮긴다. (P-08, P-09, R-01, R-02)

이 기능의 기본 규칙 (P-06, R-01, R-02, R-15)
- `object DefaultRegimeRules { val rules: RegimeRules = ... }`를 새로 만든다. 선언 위에 `// 용어: 장세의 기본 규칙` 주석을 단다. 지금 DefaultMoodRules의 `regime = RegimeRules(...)` 값을 그대로 옮긴다: 묶음 `stocks` 0.7(`above_average` TargetClose AboveAverage(0.02), `from_high` TargetClose FromHigh, `average_slope` TargetClose AverageSlope), 묶음 `bond_signals` 0.3(`yield_curve` Series(`T10Y2Y`) HighIsGood(zeroFrom 0.0, plusFrom 0.5), `high_yield_spread` Series(`BAMLH0A0HYM2`) LowIsGood(plusBelow 4.0, minusAbove 6.0)), 경계 0.5와 -0.5, 유지 3, 기간 `3m`(PeriodLength(3, MONTHS), 50, 63, 0.05, 0.10, 20)·`6m`(PeriodLength(6, MONTHS), 100, 126, 0.07, 0.15, 40)·`1y`(PeriodLength(1, YEARS), 200, 252, 0.10, 0.20, 80), 메인 `3m`. ID, 순서, 숫자는 바꾸지 않는다.
- 채권 신호의 시리즈는 지금 DefaultMoodRules처럼 `DefaultMarketDataRules.rules.series(id)`에서 가져온다(없으면 `requireNotNull`의 같은 글로 멈춤). 티커와 시리즈 ID, 시리즈의 종류를 여기에 다시 적지 않는다.
- 위에 "장세의 항목을 더할 때는 여기에 한 줄, 시장 분위기의 IndicatorLabels와 strings.xml에 이름을 더한다"는 주석을 단다(지금 DefaultMoodRules의 같은 주석을 옮긴 것).
- DefaultMoodRules: `regime = DefaultRegimeRules.rules`로 바꾼다(장세 값을 여기 다시 적지 않는다). 위의 주석 "항목을 더할 때는 여기에 한 줄 …"은 "장세의 항목은 장세의 기본 규칙(DefaultRegimeRules)에 더한다"로 고친다. 그 밖(대상, 매매 판단의 값)은 그대로다.
- MoodRules의 `regime: RegimeRules` 필드는 남긴다. 화면, 한 벌의 계산, 항목 차트가 `rules.regime`을 쓰는 코드는 그대로다. 장세의 규칙을 내는 Repository를 만들지 않는다. (P-06)

시장 분위기 쪽 코드 (P-01, P-04)
- SeriesExtremes: `highAt`을 빼고 `drawdownAt`만 남긴다. 맨 위 주석을 "매매 판단의 1년 낙폭. 시장 분위기만 쓰는 값이라 지표 계산의 DailySeries에 두지 않고 확장 함수로 둔다. 매매 판단 신규 개발에서 매매 판단으로 옮긴다."로 고친다. 몸통은 그대로다.
- MoodRules.kt, MoodAssessment.kt: 옮긴 선언을 빼고, 남은 선언은 그대로 둔다. MoodAssessment는 MarketStage와 GroupAssessment를 장세에서 가져온다.
- ObserveMoodUseCase 등의 주석 "다른 기능에 내놓는 것은 … MoodRules와 그 안의 모델 포함"은 그대로 둔다.
- 홈 화면 위젯과 항목 차트는 가져오는 곳만 고친다. 위젯은 지금처럼 시장 분위기의 ObserveMoodUseCase로 판정을 받고, 항목 차트는 지금처럼 MarketDataSnapshot의 MoodRules로 규칙을 받는다.

**테스트 지시**

옮기는 법 (P-16)
- 테스트의 경우와 기대 값은 바꾸지 않는다. 기대 값을 바꿔야 통과하는 테스트가 나오면 바꾸지 말고 SPEC-ISSUE로 적는다.
- 장세의 테스트(`feature/regime/domain`)는 시장 분위기와 매매 판단의 코드(운영과 테스트 모두)를 가져오지 않는다. 지표 계산과 시장 데이터의 테스트 코드는 가져와도 된다(테스트에서도 의존 방향을 지킨다).
- RegimeCalculatorTest를 장세의 테스트 패키지로 옮긴다. 시장 분위기의 것을 쓰던 곳은 아래로 바꾼다. 같은 값이다.
  - `DefaultMoodRules.rules.regime` → `DefaultRegimeRules.rules`
  - MoodTestData의 `HIGH_YIELD`, `YIELD_CURVE`, `dataA`, `dataB`, `date`, `weekdays` → 시장 데이터의 MarketDataTestData의 같은 이름(MoodTestData는 이것들을 MarketDataTestData에 넘기기만 한다)
- ReferenceRegimeCalculator를 장세의 테스트 패키지로 옮긴다. 몸통은 고치지 않는다(고치기 전의 계산을 남겨 둔 참조다). ReferenceDailySeries는 지금처럼 지표 계산의 테스트 패키지에서 가져온다.
- 데이터 L의 날과 종가를 만드는 것(CalcTestData의 `L_DATES`, `next`, `closesL`)은 지표 계산의 IndicatorCalcTestData로 옮긴다(장세와 매매 판단의 테스트가 함께 쓴다. 데이터 S의 종가를 지표 계산 신규 개발에서 옮긴 것과 같은 까닭). 날짜는 MarketDataTestData의 `weekdaysEndingAt`으로 낸다. IndicatorCalcTestData 맨 위 주석은 "지표 계산의 테스트가 쓰는 값. 장세와 시장 분위기의 테스트 데이터가 이 값을 가리킨다."로 고친다.
- 장세의 테스트 패키지에 RegimeTestData를 새로 두고, CalcTestData의 `dataS()`(SPY 종가와 `T10Y2Y` 0.60, `BAMLH0A0HYM2` 3.00)와 `dataL()`(같은 모양)을 옮긴다. 데이터 S의 날(`S_DATES`)도 함께 옮긴다. 값은 그대로다. 시장 분위기의 CalcTestData에서는 `dataS`, `dataL`, `S_DATES`, `S_CLOSES`, `L_DATES`, `closesL`, `next`를 빼고, `realYieldL`, `realYieldDataL`, `timingData`, `END`는 남긴다(데이터 L의 날과 종가는 IndicatorCalcTestData의 것을 가리킨다). 남은 것이 쓰지 않게 되는 것은 지우지 않고 DECISION에 적는다.
- CalculatorReferenceTest의 장세 경우를 장세의 새 파일 RegimeCalculatorReferenceTest로 옮긴다. 견주는 법(점수·단계·이어진 거래일 수·기준 날짜·흐름은 정확히 같음, 근거 비율은 1e-12 안이고 100을 곱해 소수 한 자리로 반올림한 글이 같음)과 경우는 그대로다.
  - 데이터 S 날마다(n = 5..37)의 작은 기간, 데이터 S의 경계에 꼭 걸리는 날, 데이터 L의 기간마다(흐름 크기 3452, 3382, 3242)를 옮긴다. 규칙은 `DefaultRegimeRules.rules`다.
  - 데이터 A의 대상 넷 경우는 장세 부분(대상마다 기간마다 `assessWithTrail`이 참조와 같음)만 새 파일로 옮긴다. 규칙은 `DefaultRegimeRules.rules`, 대상은 `MarketDataTestData.RULES.targets()`, 값은 `MarketDataTestData.dataA().build()`다(지금 시장 분위기의 시험용 규칙의 장세와 대상과 같은 값).
  - 시장 분위기의 CalculatorReferenceTest에는 매매 판단 경우(데이터 L의 주가 위치, 실질금리 L의 금리 부담, 데이터 A의 대상 넷의 주가 위치와 금리 부담)만 남는다. 쓰지 않게 된 장세 견줌 도우미(`regime`, `referenceRegime`, `small`, `assertSameRegime`, `ratios`, `withoutRatios`, `closesUpTo`)는 뺀다. 맨 위 주석의 "근거 비율(장세 주식 항목, 짧은·긴 괴리)"을 "근거 비율(짧은·긴 괴리)"로 고친다.
- MoodRulesTest의 장세 부분을 장세의 DefaultRegimeRulesTest로 옮긴다: `R-100 장세의 묶음 …` 테스트 전체, `R-102 장세와 매매 판단의 기간과 메인` 가운데 장세의 기간과 메인 부분. 규칙은 `DefaultRegimeRules.rules`다. MoodRulesTest에는 매매 판단의 기간과 메인, R-71, R-09가 남는다. MoodRulesTest 맨 위 주석에 "장세의 묶음·항목·기간 테스트는 장세의 DefaultRegimeRulesTest로 옮겼다."를 더한다.
- DecimalRoundingTest와 PeriodLengthTest를 `core/model`의 테스트 패키지(`app/src/test/java/com/hak/hakbanggul/core/model/`)로 옮긴다.
- 그 밖의 테스트(위 "만들거나 고칠 것"의 가져오는 곳만 고치는 테스트)는 가져오는 곳만 고친다. MoodCalculatorTest, MarketOverviewCalculatorTest처럼 시장 분위기의 계산기를 거쳐 장세를 보는 테스트는 시장 분위기에 그대로 둔다. 그 테스트들의 이름의 번호는 바꾸지 않는다.

옛 번호와 꼬리표 (커밋 `8318abc`에서 옮기는 파일의 `R-[0-9]+`, `P-[0-9]+`, `Q-[0-9]+`, `버전업-[0-9]+`를 모두 찾은 결과다. 아래에 적은 대로만 바꾼다)
- RegimeCalculatorTest
  - 주석 `// R-101 세 값과 세 점수` → `// R-03 세 값과 세 점수`. 이름의 `R-101`로 시작하는 테스트 여섯은 `R-03`으로 바꾼다(뒤의 글은 그대로).
  - 주석 `// R-36 계산할 수 있는 날` → `// R-07, R-09 계산할 수 있는 날`. 이름: `R-36 종가 넷이면 null` → `R-07 R-09 종가 넷이면 null`, `R-36 종가 다섯이면 d5, 불장, 0_766667, 이어진 거래일 1` → `R-07 R-08 종가 다섯이면 d5, 불장, 0_766667, 이어진 거래일 1`, `R-36 고점 일수 6이면 …` → `R-07 R-09 고점 일수 6이면 …`, `R-36 T10Y2Y가 d5에만 있으면 …` → `R-07 T10Y2Y가 d5에만 있으면 …`, `R-36 T10Y2Y가 d6에만 있으면 null` → `R-07 R-09 T10Y2Y가 d6에만 있으면 null`.
  - 주석 `// R-37, R-38 대상마다의 거래일` → `// R-07, R-12 대상마다의 거래일과 기준 날짜`. 이름 `R-37 QQQ의 2026-11-23을 빼면 …` → `R-07 R-12 QQQ의 2026-11-23을 빼면 …`.
  - 주석 `// R-39, R-12` → `// R-04 채권 신호의 그날의 값과 그 날짜`. 이름 `R-39 데이터 B의 채권 신호 근거와 점수` → `R-04 데이터 B의 채권 신호 근거와 점수`.
  - 주석 `// R-100 주식 항목은 그 대상의 종가` → `// R-01, R-02 주식 항목은 그 대상의 종가`. 이름 `R-100 데이터 B에서 SMH의 종가로 내면 …` → `R-01 R-02 데이터 B에서 SMH의 종가로 내면 …`, `R-100 데이터 B에서 SPY의 종가로 내면 0, +1, -1과 0_15` → `R-02 R-05 데이터 B에서 SPY의 종가로 내면 0, +1, -1과 0_15`.
  - 주석 `// R-132, P-64 지나온 흐름 (버전업-005)` → `// R-10, P-15 지나온 흐름 (시장 분위기 버전업-005)`. 이름의 `R-132`로 시작하는 테스트 넷은 `R-10`으로 바꾼다. `R-132 assess는 assessWithTrail의 value와 같다`는 `R-10 R-14 assess는 assessWithTrail의 value와 같다`로 한다.
- ReferenceRegimeCalculator: 맨 위 주석 `참조 계산(버전업-006 단위 2)` → `참조 계산(시장 분위기 버전업-006 단위 2)`.
- RegimeCalculatorReferenceTest(새로, CalculatorReferenceTest에서 옮김)
  - 맨 위 주석: `// 시장 분위기 버전업-006 단위 2, R-11: 고친 계산기가 참조 계산(고치기 전의 계산)과 같은 답을 낸다.`와 견주는 법 한 줄(점수·단계·이어진 거래일 수·기준 날짜·흐름은 정확히 같고, 근거 비율은 1e-12 안이며 100을 곱해 소수 한 자리로 반올림한 값이 같다).
  - `R-142 R-101 R-35 데이터 S의 작은 기간을 날마다 참조와 같게 낸다` → `R-11 R-03 R-06 데이터 S의 작은 기간을 날마다 참조와 같게 낸다`
  - `R-35 R-101 데이터 S의 경계에 꼭 걸리는 날` → `R-06 R-03 데이터 S의 경계에 꼭 걸리는 날`
  - `R-142 R-132 데이터 L의 장세와 흐름이 기간마다 참조와 같다` → `R-11 R-10 데이터 L의 장세와 흐름이 기간마다 참조와 같다`
  - 데이터 A 장세 부분: `R-11 R-01 데이터 A의 대상 넷의 장세가 기간마다 참조와 같다`
- CalculatorReferenceTest(시장 분위기에 남음): `R-142 R-102 데이터 A의 대상 넷과 금리 부담이 참조와 같다` → `R-142 R-102 데이터 A의 대상 넷의 주가 위치와 금리 부담이 참조와 같다`. 남는 그 밖의 이름과 맨 위 주석의 `버전업-006 단위 2 R-142`는 그대로다.
- CalcTestData: 맨 위 주석 `// 버전업-006 단위 2의 견줌 데이터(데이터 S, 데이터 L, 실질금리 L)와 시간을 재는 데이터.` → `// 버전업-006 단위 2의 견줌 데이터(실질금리 L)와 시간을 재는 데이터. 데이터 S, 데이터 L의 장세용 값은 장세의 RegimeTestData에, 데이터 L의 날과 종가는 지표 계산의 IndicatorCalcTestData에 있다.`
- RegimeTestData(새로): 맨 위 주석 `// 장세의 견줌 데이터(시장 분위기 버전업-006 단위 2의 데이터 S, 데이터 L).`
- DefaultRegimeRulesTest(새로): `R-02 R-15 묶음, 항목, 입력, 점수 기준, 비중, 경계, 유지 일수`(MoodRulesTest의 `R-100 …`을 옮김), `R-01 장세의 기간과 메인`(MoodRulesTest의 `R-102 …` 가운데 장세 부분). MoodRulesTest에 남는 것의 이름은 `R-102 매매 판단의 기간과 메인`으로 바꾸고, 그 위 주석 `// R-102`는 그대로 둔다. 장세로 옮기는 테스트 위의 주석 `// R-100`은 `// R-02, R-15`로 한다.
- DecimalRoundingTest(`core/model`로 옮김)
  - 맨 위 주석 `// 버전업-006 단위 2: …` → `// 시장 분위기 버전업-006 단위 2: …`(뒤는 그대로)
  - `R-142 R-35 P-78 roundedAtLeast` → `장세 R-06 R-11, 장세 Plan P-03 roundedAtLeast`
  - `R-142 R-74 R-75 P-78 roundScore` → `시장 분위기 R-74 R-75 R-142, 장세 Plan P-03 roundScore`
  - `R-142 P-78 무작위 값` → `장세 R-11, 시장 분위기 R-142, 장세 Plan P-03 무작위 값`
- PeriodLengthTest(`core/model`로 옮김): 주석 `// R-123, R-133, P-74 PeriodLength.months` → `// 시장 분위기 R-123, R-133, P-74 PeriodLength.months`, 이름 `R-123 기간의 달 수` → `시장 분위기 R-123 기간의 달 수`.
- 고친 뒤 장세의 테스트 폴더와 `core/model`의 테스트 폴더에서 `R-[0-9]+`, `P-[0-9]+`, `버전업-[0-9]+`를 다시 찾아 본다: 장세의 테스트 폴더의 R 번호는 R-01~R-15뿐, P 번호는 P-15뿐, 버전 꼬리표는 모두 "시장 분위기 버전업-…". `core/model`의 테스트는 번호마다 앞에 "장세" 또는 "시장 분위기"가 붙는다. 위에 적지 않은 곳이 나오면 DECISION에 적는다.

옮긴 테스트와 남는 테스트로 확인하는 것 (경우와 기대 값은 그대로)
- R-01: DefaultRegimeRulesTest의 `R-01 장세의 기간과 메인`(기간 `3m`·`6m`·`1y`와 숫자, 메인 `3m`), RegimeCalculatorTest의 `R-01 R-02 …SMH…`, 시장 분위기의 MarketOverviewCalculatorTest(대상마다 기간마다)
- R-02: DefaultRegimeRulesTest의 `R-02 R-15 …`(묶음·항목의 순서·ID·입력·점수 기준·비중), RegimeCalculatorTest의 `R-01 R-02 …`, `R-02 R-05 …`
- R-03: RegimeCalculatorTest의 `R-03 …` 여섯, 시장 분위기의 MoodCalculatorTest의 R-101
- R-04: RegimeCalculatorTest의 `R-04 …`, 시장 분위기의 MoodCalculatorTest의 R-33·R-39·R-12
- R-05: RegimeCalculatorTest의 `R-02 R-05 …`, 시장 분위기의 MoodCalculatorTest의 R-34
- R-06: RegimeCalculatorReferenceTest의 `R-06 R-03 데이터 S의 경계에 꼭 걸리는 날`, `core/model`의 DecimalRoundingTest, 시장 분위기의 MoodCalculatorTest의 R-35
- R-07, R-08, R-09: RegimeCalculatorTest의 `R-07 …`, `R-07 R-08 …`, `R-07 R-09 …`, 시장 분위기의 MoodCalculatorTest의 R-36·R-08
- R-10: RegimeCalculatorTest의 `R-10 …` 넷
- R-11: RegimeCalculatorReferenceTest의 `R-11 …` 셋
- R-12: RegimeCalculatorTest의 `R-07 R-12 …`, 시장 분위기의 MarketMoodExposedUseCaseTest·ObserveMarketOverviewUseCaseTest(받아 둔 값이 바뀌면 다시 계산)
- R-13: 위 R-03, R-04, R-11의 테스트
- R-14: RegimeCalculatorTest 전체(화면과 Android 없이 도는 JVM 테스트), `R-10 R-14 …`

새 테스트
- R-15 (시장 분위기의 MoodRulesTest에 더함): Given 시장 분위기의 기본 규칙 / Then `DefaultMoodRules.rules.regime`은 `DefaultRegimeRules.rules`와 같은 객체다(assertSame). 이름은 `장세 R-15 시장 분위기의 기본 규칙의 장세는 장세의 기본 규칙과 같은 객체다`로 한다. 장세의 테스트 패키지는 시장 분위기를 가져오면 안 되므로 시장 분위기 쪽에 둔다. 장세가 규칙을 내주는 것 자체는 DefaultRegimeRulesTest의 `R-02 R-15 …`, `R-01 …`이 본다. (P-06, R-15)

**확인 기준**
- 테스트 통과(경계 검사 `architecture/LayerBoundaryTest` 포함), 컴파일 오류 없음
- `feature/regime`의 운영 코드와 테스트 코드에 `com.hak.hakbanggul.feature.`로 시작하는 가져오기가 `feature.indicatorcalc`, `feature.marketdata`의 것뿐
- `core/model`의 운영 코드에 `com.hak.hakbanggul.feature.` 가져오기가 없음
- `feature/marketmood/domain`에 RegimeCalculator, RegimeRules, MarketStage, IndicatorInput, ScoringRule, RegimeAssessment, PeriodLength, TrailPoint, DecimalRounding의 선언이 남아 있지 않음
- decisions.md 맨 아래에 테스트 전체의 개수와 통과 개수, 경계 검사 결과를 적는다(전과 견줄 수 있게, 이 변경 전 개수도 함께)

## 3. 수동 확인

없음. 바뀌는 것이 모두 Domain 안과 공용 모델의 자리이고, 화면·위젯·받기·저장은 가져오는 곳만 바뀐다. 장세의 결과가 그대로인지는 옮긴 계산기 테스트와 참조 계산 견주기(RegimeCalculatorReferenceTest)가 본다.