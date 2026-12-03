기능: 장세
변경: 신규 개발 (CS-009)

## DECISION

### D-01 (전달 1) 옮긴 선언을 둔 파일과 주석
단위 1(P-01, P-02). 지시대로 IndicatorGroupRule·IndicatorRule은 MoodRules.kt에서 떼어 `feature/regime/domain/IndicatorRule.kt`에, GroupAssessment·IndicatorAssessment·IndicatorEvidence는 MoodAssessment.kt에서 떼어 `feature/regime/domain/IndicatorAssessment.kt`에 그대로(주석 포함)옮겼다. PeriodLength·PeriodUnit, TrailPoint·Trailed, DecimalRounding은 패키지 선언만 바꿔 `core/model`로 옮겼다.
옮긴 선언의 주석은 고치지 않았다. RegimeAssessment 위의 "MoodAssessment의 장세 부분과 같은 필드다", Trail.kt의 "장세 MarketStage, 매매 판단 ValuationStage", DecimalRounding의 "계산기들(장세, 매매 판단)"은 다른 기능을 이름으로 말하지만 옮긴 뒤에도 틀리지 않고 가져오기도 생기지 않아 그대로 두었다.
고친 주석은 지시에 적힌 셋(DefaultMoodRules 위, SeriesExtremes 맨 위, DefaultRegimeRules 위에 옮긴 주석)뿐이다. DefaultRegimeRules 위에는 지시의 두 줄에 더해 "채권 신호의 시리즈는 시장 데이터의 기본 규칙에서 가져온다. 티커나 시리즈의 출처·종류를 여기에 다시 적지 않는다."를 달았다(DefaultMoodRules의 같은 뜻의 주석을 장세 쪽에도 둔 것).

### D-02 (전달 1) DefaultRegimeRules의 모양
단위 1(P-06). `val rules: RegimeRules`는 DefaultMoodRules의 `regime = RegimeRules(...)` 블록을 글자 그대로 옮겼다(들여쓰기만 맞춤). 채권 신호의 시리즈를 꺼내는 `private fun series(id)`는 DefaultMoodRules의 것과 같은 몸통과 같은 `requireNotNull` 글로 DefaultRegimeRules 안에 두었다. DefaultMoodRules의 `series(id)`는 매매 판단의 시리즈(DFII10 등)에 아직 쓰여 남겼다.

### D-03 (전달 1) highAt을 둔 곳
단위 1(P-04). `highAt`은 RegimeCalculator.kt 파일 맨 아래에 파일 안에서만 보이는 `private fun DailySeries.highAt(...)`로 두었다(클래스 밖의 최상위 private). 몸통과 주석은 그대로다.

### D-04 (전달 1) 데이터 L의 걸음 함수 `next`를 공개로 둠
테스트 지시(데이터 L을 IndicatorCalcTestData로). CalcTestData에서 `next`를 빼라고 했지만, CalcTestData에 남는 `realYieldL`도 같은 `next`로 걸음을 낸다. 같은 함수를 두 곳에 두지 않으려고 IndicatorCalcTestData의 `next`를 private이 아닌 `fun next(s: Long)`로 두고, `realYieldL`이 `IndicatorCalcTestData.next`를 부르게 했다. 몸통은 그대로라 실질금리 L의 값도 그대로다. IndicatorCalcTestData는 지시대로 `L_DATES`를 MarketDataTestData의 `weekdaysEndingAt`으로 내므로, 지표 계산의 테스트 데이터가 시장 데이터의 테스트 데이터를 가져오게 됐다(운영 코드에는 없다).

### D-05 (전달 1) CalcTestData와 CalculatorReferenceTest에 남은 것
테스트 지시. CalcTestData에는 `END`, `daily`, `realYieldL`, `realYieldDataL`, `timingData`가 남고, 데이터 L의 날과 종가는 `IndicatorCalcTestData.L_DATES`, `IndicatorCalcTestData.closesL`을 직접 부른다. 이번 변경으로 쓰지 않게 된 것은 없다. `timingData`는 이번 변경 전(커밋 `8318abc`)에도 쓰는 곳이 없었다.
CalculatorReferenceTest의 "R-142 R-72 R-74 R-77 데이터 L의 주가 위치가…"는 SPY 종가를 `CalcTestData.dataL()`에서 꺼냈다. dataL을 장세의 RegimeTestData로 옮겨, 같은 값을 `RegimeTestData.dataL().getValue("SPY")`로 꺼내게 했다(시장 분위기가 장세를 쓰는 방향이라 의존 방향에 맞다).

### D-06 (전달 1) 가져오기를 고친 곳
"가져오는 곳만 고치는" 목록의 파일은 가져오기만 바꾸거나 더했고 몸통은 바꾸지 않았다. 운영 코드에서 고친 파일은 목록과 같았다. 목록 밖에서 고친 것은 하나다: 위젯의 WidgetTestFixture가 MarketStage를 패키지 이름까지 적어 쓰던 두 곳(`com.hak.hakbanggul.feature.marketmood.domain.MarketStage.BULL`, `.NEUTRAL`)을 장세의 패키지로 바꿨다.

### D-07 (전달 1) 번호와 꼬리표를 다시 찾은 결과
테스트 지시(옛 번호와 꼬리표). 고친 뒤 찾은 결과는 지시와 같다. 장세의 테스트 폴더: R 번호 R-01~R-12, R-14, R-15(R-13은 이름에 없음), P 번호 P-15뿐, 버전 꼬리표 넷 모두 "시장 분위기 버전업-…"(RegimeTestData와 RegimeCalculatorReferenceTest의 맨 위 주석, ReferenceRegimeCalculator, RegimeCalculatorTest의 `// R-10, P-15 … (시장 분위기 버전업-005)`). `core/model`의 테스트: 번호와 꼬리표마다 앞에 "장세" 또는 "시장 분위기"가 붙는다(PeriodLengthTest 주석의 `시장 분위기 R-123, R-133, P-74`는 하나의 "시장 분위기"가 셋을 덮는다). 지시에 적히지 않은 곳은 나오지 않았다.

## BACKLOG

### D-08 (전달 1) 쓰는 곳이 없는 시험 데이터 timingData
시장 분위기 테스트의 `CalcTestData.timingData`는 이번 변경 전부터 쓰는 테스트가 없다(계산 시간을 재던 테스트가 없어진 것으로 보인다). 다시 쓸 일이 없으면 지우고, 쓸 일이 있으면 그 테스트를 다시 둔다. 고칠 곳: app/src/test/.../feature/marketmood/domain/CalcTestData.

## SPEC-ISSUE

없음

## BUG

없음

## TECH-LIMIT

없음

## 테스트 결과

- 이 변경 전(커밋 `8318abc`): 테스트 883개, 883개 통과
- 이 변경 뒤: 테스트 886개, 886개 통과(실패 0, 건너뜀 0). 늘어난 3개는 RegimeCalculatorReferenceTest의 데이터 A 장세 경우(CalculatorReferenceTest의 한 테스트에서 떼어 냄), DefaultRegimeRulesTest의 `R-01 장세의 기간과 메인`(MoodRulesTest의 R-102에서 떼어 냄), MoodRulesTest의 새 `장세 R-15 …`다.
- 경계 검사 LayerBoundaryTest: 5개 모두 통과
