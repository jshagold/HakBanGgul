# Tasks: 지표 계산 신규 개발

기능: 지표 계산
변경: 신규 개발 (CS-009)
기준 Plan: 1.0.0
상태: 구현 중

| 전달 | 날짜 | 이유 |
|---|---|---|
| 1 | 2026-12-03 | 최초 전달 |

## 1. 개요
지표 계산은 받아 둔 시리즈에서 여러 기능이 함께 쓰는 값(이동 평균, 그날이나 그 전의 가장 가까운 날의 값, 1년 전과의 차이, 물가의 1년 상승률)을 내는 기능이다. 지금은 이 계산이 시장 분위기(`feature/marketmood/domain`의 DailySeries, InflationRates)와 항목 차트(ItemTrailCalculator)에 두 벌 있다.
이번 변경은 기능 나누기(리팩토링)다. 시장 분위기의 DailySeries와 InflationRates를 새 기능 폴더 `feature/indicatorcalc/domain`으로 옮기고, 1년 전과의 차이와 달마다의 1년 상승률을 내는 함수를 더한다. 이 기능은 Domain의 순수 계산뿐이라 `data`, `di`, `presentation` 패키지가 없다. 쓰는 사람에게 보이는 것은 바뀌지 않는다. 옮기는 클래스의 이름과 동작은 아래에 적은 곳 말고는 그대로이고, 있던 테스트가 그대로 통과하는 것이 이번 변경의 확인이다.
시장 분위기는 옮긴 것을 쓰게 고친다. 항목 차트는 이 변경에서 고치지 않는다(항목 차트 안의 같은 계산은 뒤의 변경에서 이 기능으로 바꾼다). 장세·매매 판단의 계산 결과, 화면, 위젯, 받기, 저장은 건드리지 않는다. 이 지시는 커밋 `6b61c54`의 코드를 보고 썼다. 코드 규칙은 저장소 맨 위 `CLAUDE.md`를 따른다.

## 2. 구현 단위

### 단위 1: 지표 계산 기능 떼어 내기

옮기는 코드와 그것을 쓰는 시장 분위기의 코드를 함께 고쳐야 컴파일되므로 한 단위로 둔다.

**만들거나 고칠 것**

지표 계산 (feature/indicatorcalc/domain). "옮김"은 `feature/marketmood/domain`의 같은 이름 파일을 이 위치로 옮기는 것이다(패키지 선언과 가져오는 곳을 맞춤).
- 옮김·수정 DailySeries
- 옮김·수정 InflationRate, InflationRates (지금 InflationRates.kt 한 파일)
- 신규 IndicatorCalcRules
- 신규 DefaultIndicatorCalcRules

시장 분위기 (feature/marketmood/domain)
- 신규 SeriesExtremes (DailySeries의 확장 함수 `highAt`, `drawdownAt`)
- 수정 RegimeCalculator (가져오는 곳만)
- 수정 ValuationCalculator
- 수정 DefaultMoodRules
- 수정 ValuationRules (주석만)
- 수정 ObserveMarketDataSnapshotUseCase

테스트 (app/src/test/java/com/hak/hakbanggul/)
- 옮김·수정 feature/marketmood/domain의 DailySeriesTest → feature/indicatorcalc/domain (이름과 주석의 번호·꼬리표)
- 옮김·수정 feature/marketmood/domain의 ReferenceDailySeries → feature/indicatorcalc/domain (주석의 꼬리표만)
- 신규 feature/indicatorcalc/domain의 IndicatorCalcTestData (데이터 S의 종가)
- 신규 feature/indicatorcalc/domain의 InflationRatesTest, DefaultIndicatorCalcRulesTest
- 수정 feature/marketmood/domain의 CalcTestData (`S_CLOSES`가 IndicatorCalcTestData의 것을 가리킴)
- 수정 feature/marketmood/domain의 ReferenceRegimeCalculator, ReferenceValuationCalculator (가져오는 곳만)
- 수정 feature/marketmood/domain의 ValuationCalculatorTest, ObserveMarketDataSnapshotUseCaseTest, MoodRulesTest (새 테스트를 더함)

**지시**

옮기기 (P-01)
- 옮기는 클래스의 이름, 밖에 내놓는 함수, 동작, 주석(`용어:` 포함)은 아래에 적은 곳 말고는 바꾸지 않는다.
- 새 기능의 영어 이름은 `indicatorcalc`다. 새 기능 폴더에서 처음 선언하는 곳 위에 `// 용어: 지표 계산` 주석을 단다(IndicatorCalcRules 위). 새로 만드는 클래스의 이름과 그 용어: 지표 계산의 규칙 IndicatorCalcRules, 지표 계산의 기본 규칙 DefaultIndicatorCalcRules. 저마다 선언 위에 `// 용어:` 주석을 단다.
- 옮긴 뒤 틀린 것을 가리키게 된 주석은 고친다(예: DailySeries 위의 "장세와 매매 판단이 함께 쓴다", InflationRates 위의 쓰는 곳). 고친 곳은 DECISION에 적는다.
- 지표 계산의 코드는 다른 기능(`feature.` 아래 다른 패키지)을 가져오지 않는다. `core`(DailyValue)와 Kotlin·Java 표준만 쓴다.

DailySeries (P-01, P-02, P-04, P-05, R-01~R-05)
- `highAt(index, count)`와 `drawdownAt(index)`는 DailySeries에서 빼고, 시장 분위기의 새 파일 SeriesExtremes에 같은 이름의 확장 함수 `fun DailySeries.highAt(index: Int, count: Int): Double`, `fun DailySeries.drawdownAt(index: Int): Double`로 옮긴다. 몸통과 주석은 그대로다(DailySeries의 `dates`, `values`를 쓴다). 고점은 장세만, 1년 낙폭은 매매 판단만 쓰는 값이라 지표 계산에 두지 않는다. (P-02)
- `averageAt(index, count)`: count가 1보다 작거나 `index + 1 < count`이면 `Double.NaN`을 돌려준다(새). 그 밖은 지금 그대로(정수 누적합의 차, 누적합을 쓸 수 없으면 차례대로 더함). 지금 부르는 곳(RegimeCalculator, ValuationCalculator)은 먼저 따져 부르므로 결과는 바뀌지 않는다. 함수 위 주석의 "부르는 쪽이 count개가 있는지 먼저 본다"를 이 동작으로 고친다. (P-04, R-01~R-03)
- `floorIndex(day)`는 그대로다. (R-04)
- 새 함수 `fun yearChangeAt(asOfDate: LocalDate, yearAgoDays: Int): Double?`: `current = floorIndex(asOfDate)`, `yearAgo = floorIndex(asOfDate.minusDays(yearAgoDays.toLong()))`. 둘 가운데 하나라도 -1이면 null, 아니면 `values[current] - values[yearAgo]`. 위에 `// 1년 전과의 차이` 설명 주석을 단다(용어 주석은 시장 분위기에 이미 `yearChange`로 있다). (P-05, R-05)

InflationRates (P-06, R-06, R-07)
- 새 함수 `fun monthly(values: List<DailyValue>?): List<InflationRate>`: 값을 날짜순으로 놓고 달마다 처음 값 하나를 둔다(지금 `latest`와 같은 법). 그 달과 12달 전 달의 값이 모두 있는 달마다 `InflationRate(month, 그 달 값 ÷ 12달 전 달 값 - 1)`을 달 오름차순으로 낸다. values가 null이거나 비면 빈 목록.
- `latest(values, asOfDate)`는 `monthly(values)` 가운데 달이 asOfDate가 든 달 이하인 것의 마지막을 돌려주고, 없으면 null이다. 지금 `latest`와 답이 같아야 한다(기준 날짜가 든 달까지, 12달 전 달의 값이 있는 가장 최근 달, 같은 달은 날짜순 앞의 것). 주석의 "기준 날짜가 든 달까지만 본다"는 그대로 둔다.

이 기능의 규칙 (P-07, Specify Q-03)
- `data class IndicatorCalcRules(val yearAgoDays: Int)`. 필드 위에 `// 용어: 1년 전으로 보는 날 수`와 `// 달력의 날 수` 주석을 단다(같은 말이 ValuationRules에도 있다. 이 용어의 영어 이름은 그대로 `yearAgoDays`).
- `object DefaultIndicatorCalcRules { val rules = IndicatorCalcRules(yearAgoDays = 365) }` (DefaultMarketDataRules와 같은 모양). 1년 전으로 보는 날 수를 적는 곳은 여기 하나다.

시장 분위기 쪽 코드 (P-03, P-05, P-07, P-09)
- RegimeCalculator: DailySeries를 지표 계산에서 가져오고, `highAt`을 SeriesExtremes의 확장 함수로 쓴다. 그 밖은 그대로다.
- ValuationCalculator: DailySeries, InflationRates를 지표 계산에서 가져오고, `drawdownAt`을 SeriesExtremes의 확장 함수로 쓴다. `assessRateBurdens`의 1년 전 값을 찾는 부분(`yearAgoIndex`와 `yields[realYieldIndex] - realYield.values[yearAgoIndex]`)을 `realYield.yearChangeAt(asOfDate, rules.yearAgoDays)`로 바꾼다. null이면 지금처럼 빈 맵을 돌려준다. 실질금리의 날(`realYieldIndex`)이 없을 때 빈 맵인 것과 그 밖은 그대로다. 결과(1년 전과의 차이 값)는 지금과 같아야 한다.
- ValuationRules의 `yearAgoDays` 필드는 그대로 두고, 주석에 "값은 지표 계산의 기본 규칙(DefaultIndicatorCalcRules)에서 온다"를 더한다.
- DefaultMoodRules: `yearAgoDays = 365`를 `yearAgoDays = DefaultIndicatorCalcRules.rules.yearAgoDays`로 바꾼다. 그 밖의 값은 그대로다. 매매 판단의 계산기와 항목 차트의 ItemCatalog가 `valuation.yearAgoDays`를 쓰는 코드는 고치지 않는다. (P-07)
- ObserveMarketDataSnapshotUseCase: FRED 시리즈마다의 날(`seriesDates`)을 지금처럼 걸러 가장 늦은 날을 찾지 않고, 그 시리즈의 값으로 `DailySeries.of(값)`을 만들어 `floorIndex(broadMarketAsOfDate)`의 날로 낸다(-1이면 넣지 않음, 값이 없거나 비면 넣지 않음). InflationRates를 지표 계산에서 가져온다. 모델 MarketDataSnapshot과 그 값은 그대로다. (P-09, R-04)
- 항목 차트(`feature/itemchart`)는 고치지 않는다. (P-08)

**테스트 지시**

옮기는 법 (P-10)
- DailySeriesTest와 ReferenceDailySeries를 같은 이름으로 지표 계산의 테스트 패키지(`feature/indicatorcalc/domain`)로 옮긴다. 테스트의 경우와 기대 값은 바꾸지 않는다.
- 지표 계산의 테스트는 시장 분위기의 코드(운영과 테스트 모두)를 가져오지 않는다(테스트에서도 의존 방향을 지킨다). 그래서:
  - DailySeriesTest가 쓰는 `CalcTestData.S_CLOSES`(데이터 S의 종가)는 지표 계산의 테스트 패키지에 새 객체 IndicatorCalcTestData를 두고 `S_CLOSES`를 그리로 옮긴다. 시장 분위기의 CalcTestData는 `val S_CLOSES: List<Double> = IndicatorCalcTestData.S_CLOSES`로 그것을 가리킨다(같은 데이터를 두 곳에 두지 않음). 값은 그대로다.
  - 시장 분위기의 ReferenceRegimeCalculator, ReferenceValuationCalculator는 ReferenceDailySeries를 지표 계산의 테스트 패키지에서 가져온다. ReferenceDailySeries의 몸통(`highAt`, `drawdownAt` 포함)은 고치지 않는다(고치기 전의 계산을 남겨 둔 참조다).
- 옛 번호와 꼬리표는 아래만 바꾼다. 옮기는 두 파일에서 `P-[0-9]+`, `R-[0-9]+`, `버전업-0`을 찾은 결과는 아래 넷뿐이다(커밋 `6b61c54`).
  - DailySeriesTest 맨 위 주석 `// 버전업-006 단위 2 P-77: 누적합으로 낸 평균이 …` → `// 시장 분위기 버전업-006 단위 2, P-04: 누적합으로 낸 평균이 …`
  - DailySeriesTest의 테스트 이름 셋의 `P-77` → `R-03 P-04` (예: "R-03 P-04 데이터 S의 평균은 참조와의 차이가 참조 값의 1e-15배 이하")
  - ReferenceDailySeries 맨 위 주석의 `참조 계산(버전업-006 단위 2)` → `참조 계산(시장 분위기 버전업-006 단위 2)`
  - 고친 뒤 지표 계산의 테스트 폴더에서 `P-[0-9]+`와 `버전업-0`을 다시 찾아, Plan 번호가 모두 이 변경의 번호(P-01~P-10)이고 버전 꼬리표가 모두 "시장 분위기 "로 시작하는지 본다. 위에 적지 않은 곳이 나오면 DECISION에 적는다.
- 시장 분위기에 남는 테스트(RegimeCalculatorTest, ValuationCalculatorTest, ValuationCalculatorPeriodsTest, CalculatorReferenceTest, ObserveMarketDataSnapshotUseCaseTest, MoodRulesTest 등)의 경우와 기대 값은 바꾸지 않는다. 가져오는 곳만 맞춘다.
- 기대 값을 바꿔야 통과하는 테스트가 나오면 바꾸지 말고 SPEC-ISSUE로 적는다.

옮긴 테스트와 남는 테스트로 확인하는 것 (경우와 기대 값은 그대로)
- R-01, R-03: DailySeriesTest(옮김), RegimeCalculatorTest, ValuationCalculatorTest, CalculatorReferenceTest
- R-04: ObserveMarketDataSnapshotUseCaseTest의 FRED 시리즈마다의 날(R-139 테스트들)
- R-05: ValuationCalculatorTest의 1년 전과의 차이(`yearAgoDays`를 바꾼 경우 포함)
- R-07: ValuationCalculatorTest의 물가(2025년 10월이 빠져 9월 값을 쓰는 경우 등), ObserveMarketDataSnapshotUseCaseTest의 물가의 달
- R-08: MarketMoodExposedUseCaseTest의 "R-23 받아 둔 값이 바뀌면 판정을 다시 계산해 내보낸다"
- R-09의 기본 규칙 365: MoodRulesTest의 `yearAgoDays` 365

새 테스트 (지표 계산의 테스트 패키지. 테스트 이름은 이 지시의 R 번호로 시작한다)
- R-01 (DailySeriesTest): Given 값 1.0, 2.0, 3.0, 4.0(날마다 하나) / When `averageAt(1, 3)` / Then NaN. When `averageAt(2, 3)` / Then 2.0. When `averageAt(3, 0)` / Then NaN. When `averageAt(3, 1)` / Then 4.0.
- R-02 (DailySeriesTest): Given 데이터 S의 종가 / When count 1~6마다 모든 위치에서 `averageAt` / Then 위치가 count - 1보다 작으면 NaN, 그 밖은 NaN이 아니고 그 위치까지 최근 count개를 차례대로 더해 count로 나눈 값과의 차이가 그 값의 1e-15배 이하다.
- R-04 (DailySeriesTest): Given 2026-11-18 값 1.0, 2026-11-20 값 2.0, 2026-11-20 값 9.0(같은 날 둘째), 2026-11-23 값 3.0 / Then `dates`는 11-18, 11-20, 11-23이고 11-20의 값은 2.0(앞의 것). `floorIndex(11-19)`는 11-18의 위치, `floorIndex(11-20)`은 11-20의 위치, `floorIndex(11-22)`는 11-20의 위치, `floorIndex(11-17)`은 -1, `floorIndex(11-30)`은 11-23의 위치.
- R-05 (DailySeriesTest):
  - Given 2025-11-20 값 1.80, 2025-11-21 값 1.85, 2026-11-20 값 2.00 / When `yearChangeAt(2026-11-20, 365)` / Then 2.00 - 1.80(2025-11-20)과 1e-12 안에서 같다.
  - 같은 Given / When `yearChangeAt(2026-11-22, 365)` / Then 기준 날짜의 값은 2026-11-20의 2.00, 1년 전 날 2025-11-22의 값은 2025-11-21의 1.85라 2.00 - 1.85.
  - 같은 Given / When `yearChangeAt(2025-11-19, 365)` / Then null(기준 날짜나 그 전의 값이 없음).
  - 같은 Given / When `yearChangeAt(2026-11-20, 400)` / Then null(1년 전 날 2025-10-16이나 그 전의 값이 없음).
- R-06 (InflationRatesTest): Given 2024-01-01 ~ 2025-03-01의 달마다 값(2024-01은 100.0부터 달마다 1.0씩 오름), 단 2024-02 값은 없음, 그리고 2025-01-15 값 999.0(같은 달 둘째) / When `monthly` / Then 2025-01(값은 2025-01-01의 것 ÷ 2024-01의 것 - 1)과 2025-03만 나오고 2025-02는 없다(12달 전 2024-02가 없음). 달 오름차순이다. Given null 또는 빈 목록 / Then 빈 목록.
- R-07 (InflationRatesTest):
  - Given 2025-09-01 ~ 2026-10-01의 달마다 값(2025-10만 없음, 2024-09-01 ~ 2025-09-01도 있음) / When `latest(값, 2026-11-20)` / Then 2026-09의 것(2026-10은 12달 전 2025-10이 없어 건너뜀).
  - 위 Given에 2026-12-01 값을 더하고 2025-12-01 값도 있음 / When `latest(값, 2026-11-20)` / Then 2026-12는 기준 날짜가 든 달(2026-11) 뒤라 보지 않고, 답은 위와 같다.
  - Given 12달 전 달의 값이 있는 달이 없음 / Then null. Given null / Then null.
  - 같은 값으로 `latest`의 답이 `monthly` 가운데 2026-11 이하인 마지막과 같다.
- R-09 (DefaultIndicatorCalcRulesTest): `DefaultIndicatorCalcRules.rules.yearAgoDays`는 365다.
- R-09 (시장 분위기의 MoodRulesTest에 더함): `DefaultMoodRules.rules.valuation.yearAgoDays`는 `DefaultIndicatorCalcRules.rules.yearAgoDays`와 같다.
- R-09 (시장 분위기의 ValuationCalculatorTest에 더함): Given 이 파일에서 금리 부담을 내는 있는 경우 하나 / When `assessRateBurdens` / Then 메인 기간의 `yearChange`가 `DailySeries.of(DFII10 값).yearChangeAt(asOfDate, rules.yearAgoDays)`와 같다.
- R-09 (시장 분위기의 ObserveMarketDataSnapshotUseCaseTest에 더함): Given 데이터 B / Then `inflationMonth`가 `InflationRates.latest(CPIAUCSL 값, 전체 시장의 기준 날짜)?.month`와 같고, `seriesDates`의 날마다 `DailySeries.of(그 시리즈 값)`의 `floorIndex(전체 시장의 기준 날짜)`의 날과 같다.

**확인 기준**
- 테스트 통과(경계 검사 `architecture/LayerBoundaryTest` 포함), 컴파일 오류 없음
- `feature/indicatorcalc`의 운영 코드와 테스트 코드에 `com.hak.hakbanggul.feature.`로 시작하는 다른 기능의 가져오기가 없음

## 3. 수동 확인

없음. 바뀌는 것이 모두 Domain 안의 계산이고, 화면·위젯·받기·저장은 건드리지 않는다. 장세·매매 판단의 결과가 그대로인지는 남는 계산기 테스트와 참조 계산 견주기(CalculatorReferenceTest)가 본다.