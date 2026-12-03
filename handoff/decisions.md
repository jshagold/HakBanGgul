기능: 지표 계산
변경: 신규 개발 (CS-009)

## DECISION

### D-01 (전달 1) 새 용어의 영어 이름과 주석
단위 1(P-01). `// 용어: 지표 계산`은 IndicatorCalcRules.kt의 맨 위(IndicatorCalcRules 선언 위)에 두었다. IndicatorCalcRules는 `// 용어: 지표 계산의 규칙`, DefaultIndicatorCalcRules는 `// 용어: 지표 계산의 기본 규칙`이다. IndicatorCalcRules.yearAgoDays 위에는 지시대로 `// 용어: 1년 전으로 보는 날 수`와 `// 달력의 날 수`를 달았다(ValuationRules에도 같은 용어 주석이 있고 영어 이름은 둘 다 `yearAgoDays`다).

### D-02 (전달 1) 옮긴 뒤 고친 주석
단위 1(P-01의 "옮긴 뒤 틀린 것을 가리키게 된 주석은 고친다"). 고친 곳:
- DailySeries 위: "장세와 매매 판단이 함께 쓴다" → "여러 기능(시장 분위기의 장세·매매 판단과 받아 둔 값과 날짜들)이 함께 쓴다"
- DailySeries.averageAt 위: "부르는 쪽이 count개가 있는지 먼저 본다" → "count가 1보다 작거나 그 위치까지 값이 count개가 안 되면 NaN이다"(지시)
- InflationRates 위: "ValuationCalculator와 ObserveMarketDataSnapshotUseCase가 함께 써" → "시장 분위기의 ValuationCalculator와 ObserveMarketDataSnapshotUseCase가 함께 써"
- ValuationCalculator.assessRateBurdens의 "1년 전 값: …" 주석을 yearChangeAt을 부르는 줄에 맞춰 "1년 전과의 차이: …"로 고침
- 시장 분위기 CalcTestData의 S_CLOSES 위에 "데이터 S의 종가는 지표 계산의 테스트 데이터(IndicatorCalcTestData)에 둔다"를 더함
SeriesExtremes로 옮긴 `highAt`, `drawdownAt`의 주석은 그대로다. 그 파일 맨 위에 지표 계산에 두지 않은 까닭(시장 분위기만 쓰는 값) 한 줄을 달았다.

### D-03 (전달 1) InflationRates.monthly와 latest를 짠 법
단위 1(P-06, R-06, R-07). `monthly`는 지금 `latest`가 하던 대로 값을 날짜순으로 놓고 달마다 처음 값 하나를 HashMap에 둔 뒤, 12달 전 달이 있는 달만 달 오름차순으로 InflationRate를 만든다. `latest`는 `monthly(values)` 가운데 기준 날짜가 든 달 이하인 마지막을 돌려준다. 같은 계산을 한 곳에만 두려는 것이다. values가 null이거나 비면 monthly가 빈 목록이라 latest는 null이다(지금과 같다).

### D-04 (전달 1) ValuationCalculator에서 1년 전과의 차이를 내는 자리
단위 1(P-05). `realYield.yearChangeAt(asOfDate, rules.yearAgoDays) ?: return emptyMap()`을 지금 `yearAgoIndex`를 보던 자리(실질금리의 날을 본 바로 뒤, 10년물·기준금리·물가보다 앞)에 두었다. 빈 맵을 돌려주는 조건과 그 차례가 지금과 같고, 1년 전과의 차이 값도 같은 두 값의 차라 그대로다(ValuationCalculatorTest의 R-79와 새 R-09 테스트 통과).

### D-05 (전달 1) ObserveMarketDataSnapshotUseCase의 FRED 시리즈마다의 날
단위 1(P-09, R-04). 시리즈의 값이 null이거나 비면 넣지 않고, 아니면 `DailySeries.of(값)`의 `floorIndex(전체 시장의 기준 날짜)`가 0 이상일 때 그 위치의 날을 넣는다. 같은 날의 값이 여럿이어도 날짜는 같으므로 지금의 "기준 날짜 이하의 가장 늦은 날"과 답이 같다(R-139 테스트 통과).

### D-06 (전달 1) 테스트 데이터와 새 테스트를 짠 법
테스트 지시. IndicatorCalcTestData에는 지시대로 데이터 S의 종가(S_CLOSES) 하나만 두었다. 그 위 설명 주석에 출처를 "(시장 분위기 버전업-006 단위 2의 견줌 데이터)"로 적었다. 그래서 고친 뒤 `버전업-0`을 찾으면 지시에 적힌 곳 말고 이 줄도 나오지만, "시장 분위기 "로 시작한다. 지표 계산 테스트 폴더에서 `P-[0-9]+`를 찾은 결과는 DailySeriesTest의 P-04 넷(맨 위 주석 하나, 이름 셋)뿐이다.
새 테스트:
- R-06: 값을 거꾸로 넘겨 날짜순으로 놓는지도 함께 본다. 달마다 값은 100.0부터 1.0씩 오르게 만드는 도우미(monthlyValues)를 두었다.
- R-07: 2024-09-01 ~ 2026-10-01(2025-10만 없음)의 달마다 값으로 만든다. "12달 전 달의 값이 있는 달이 없음"은 2026-01 ~ 2026-10의 열 달만 있는 값으로 만들었다.
- R-09(ValuationCalculatorTest): 이 파일에서 금리 부담을 내는 경우로 R-79의 첫 경우(작은 규칙, yearAgoDays 365)를 썼다.

### D-07 (전달 1) 참조 계산이 가져오는 곳
테스트 지시(옮기는 법). ReferenceRegimeCalculator, ReferenceValuationCalculator는 ReferenceDailySeries를 지표 계산의 테스트 패키지에서 가져온다. ReferenceValuationCalculator는 지금도 운영의 InflationRates를 부르므로 그것도 지표 계산에서 가져오게 했다(몸통은 그대로). ValuationCalculatorPeriodsTest도 InflationRates의 가져오는 곳만 바꿨다.

## BACKLOG

없음

## SPEC-ISSUE

### D-08 (전달 1) Changeset ID가 앞 변경과 같음
tasks.md 머리말의 `변경: 신규 개발 (CS-009)`는 바로 앞 변경(기능: 시장 데이터)의 Changeset ID와 같다. 기능 줄이 달라 CLAUDE.md의 가르는 법으로는 새 변경으로 보고 decisions.md를 새로 만들었다. 이 변경의 Changeset ID가 CS-010이어야 하는지 정해 주면, 다음 전달 때 두 파일의 머리말을 그대로 맞춘다.

## BUG

없음

## TECH-LIMIT

없음
