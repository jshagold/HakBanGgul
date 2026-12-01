기능: 시장 분위기
변경: 버전업-006 (CS-007)

## DECISION

### D-01 (전달 1) save를 직접 부르던 있던 테스트에 넘기는 받은 기간
단위 1. MarketDataRepositoryImplTest, ObserveMarketDataSnapshotUseCaseTest, ObserveMarketOverviewUseCaseTest의 있던 `save` 호출에는 받은 기간으로 빈 맵을 넘겼다. 예를 들어 MarketDataRepositoryImplTest의 R-55는 upsert가 2번(받은 때 둘)인지를 보는데, 받은 기간을 넘기면 upsert가 늘어 테스트의 뜻이 바뀐다. 빈 맵이면 받은 기간의 행을 적지 않아 있던 기대 값이 그대로 맞는다. 받은 기간을 적는 것은 새 테스트로 따로 본다.

### D-02 (전달 1) 시작 날짜를 기대하던 셋째 있던 테스트
단위 1. 테스트 지시 R-41은 "있던 두 테스트"의 시작 날짜를 고치라고 했는데, RefreshMarketDataUseCaseTest에는 시작 날짜(ETF 2017-11-23)를 기대하는 테스트가 하나 더 있었다("R-110 SMH, XLK만 최신이 아니면 Twelve Data는 SMH, XLK 하나를 0초에 보낸다"). 지시의 "RefreshMarketDataUseCaseTest의 시작 날짜 기대 값(ETF 2017-11-23 → 2012-11-23, DFII10 2020-11-23 → 2015-11-23)은 요구사항이 바뀐 것이라 새 값으로 고친다"에 드는 것으로 보고 이 테스트의 시작 날짜도 2012-11-23으로 고쳤다. 다른 기대 값(보낸 묶음과 때)은 고치지 않았다.

### D-03 (전달 1) 가짜 저장소의 받은 기간
단위 1. FakeMarketDataRepository의 `setStored`와 `setFetchedAt`은 받은 기간 칸(기본값 `FULL_YEARS` = 14)을 더해 받은 때와 함께 받은 기간을 적는다. `setStored`는 받은 때와 함께 받은 기간도 비운 뒤 다시 적는다. 받은 기간만 정하는 `setFetchedYears(seriesIds, years)`(null이면 지움)와 읽지 못하는 때를 켜는 `failOnReadFetchedYears`를 두었다. 있던 테스트 "받다가 앱이 꺼져 첫 묶음만 저장된 뒤 다시 받으면 남은 SMH, XLK만 받는다"는 지시대로 SMH, XLK의 받은 기간을 지우는 한 줄을 더했다(기대 값은 그대로).

### D-04 (전달 1) "같은 Given에서 FRED가 실패하면"의 Given
단위 1. 테스트 지시 R-143, R-43의 둘째 경우("같은 Given에서 FRED가 실패하면 FRED 여섯의 받은 기간은 없다")는 둘째 묶음도 실패하는 같은 Given에 FRED 실패를 더한 것으로 썼다. 그래서 받은 기간은 SPY·QQQ 14만 남는다.

### D-05 (전달 1) 받은 기간의 행을 읽는 법
단위 1. `getFetchedYears`는 `market_mood_fetch_years:` 행의 시각 칸(Long)을 `toInt()`로 바꿔 해로 낸다. 적을 때는 해를 그대로 Long으로 넣는다.

### D-06 (전달 1) 누적합을 쓰지 않는 때를 하나 더 둠
단위 2. DailySeries는 지시의 조건(절댓값 1,000,000 이상인 값이 있음)에 더해, 값 수 × 10^6 × 10^9이 Long의 최댓값 이상이면(값이 약 9,200개 넘게 백만 가까이일 때) 누적합이 넘칠 수 있어 쓰지 않고 차례대로 더한다. 숫자가 아닌 값(NaN)이 있는 시리즈도 `abs(값) < 1,000,000`이 거짓이라 누적합을 쓰지 않는다. 지금 받는 값에서는 언제나 누적합을 쓴다.

### D-07 (전달 1) 괴리를 내는 곳의 값
단위 2. ValuationCalculator의 괴리는 `series.values[i] / series.averageAt(i, days) - 1`로 기준 날짜까지의 날(i = 0…기준 날짜의 위치)만 낸다. 기준 날짜까지 자른 값의 사본과 `series.values`는 그 날들에서 같다. 사본은 순위와 위치 계산에 그대로 쓴다.

### D-08 (전달 1) 참조 계산을 옮긴 모양
단위 2. 참조 계산 셋(ReferenceRegimeCalculator, ReferenceValuationCalculator, ReferenceDailySeries)은 앱 코드를 고치기 전에 옮겼고, 클래스 이름과 서로 부르는 이름만 바꿨다. 테스트 쪽이라 Hilt가 필요 없어 `@Inject constructor()`를 뺐고, 맨 위에 참조 계산이라는 주석 두 줄을 더했다. 계산 코드는 한 글자도 바꾸지 않았다.

### D-09 (전달 1) 시간 재기
단위 2. 지시의 "시간을 재는 데이터"(CalcTestData.timingData)로 `MarketOverviewCalculator.assess(기본 규칙, 값들)`를 쟀다. 앱 코드를 고치기 전과 고친 뒤에 같은 방법으로 쟀다.
- 잰 방법: JVM 단위 테스트 하나로 잼(Gradle 테스트 JVM, 최대 힙 512MB). 한 번 계산한 뒤 다섯 번 더 돌려 데우고, 이어서 열 번을 `System.nanoTime`으로 재어 평균을 냄. JVM을 따로 띄워 두 번 쟀다. 재는 코드는 자동 테스트로 두지 않고 잰 뒤 지웠다.
- 잰 기계: Windows 11, Intel Core i7-12700(논리 코어 20), 메모리 32GB, OpenJDK 25.0.4. 휴대전화가 아니라 개발 PC라 값 자체보다 고치기 전과 뒤의 비가 뜻이 있다.
- 결과(두 번 잰 평균, 괄호는 각 번)
  - 9년 크기, 지금 코드: 58.7ms (57.7, 59.7)
  - 14년 크기, 지금 코드: 102.6ms (104.1, 101.0)
  - 14년 크기, 고친 뒤: 52.0ms (52.2, 51.8)
  - (참고) 9년 크기, 고친 뒤: 38.4ms (38.4, 38.3)
- 고친 뒤의 14년 크기가 지금 코드의 14년 크기보다 약 절반이고, 지금 코드의 9년 크기보다도 빠르다. 느려진 것은 없다.

### D-10 (전달 1) 데이터 S의 "n번째 날"
단위 2. 테스트 지시의 "n번째 날"은 데이터 S의 앞에서 n개 종가(2026-11-02부터의 평일 n개)로 `assess`한 것으로 썼다. 채권 신호(`T10Y2Y`, `BAMLH0A0HYM2`)는 37일 모두 넘긴다(장세 계산은 그날이나 그 전의 값을 쓴다).

## BACKLOG

없음

## SPEC-ISSUE

없음

## BUG

없음

## TECH-LIMIT

없음
