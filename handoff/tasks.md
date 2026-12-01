# Tasks: 시장 분위기 버전업-006

기능: 시장 분위기
변경: 버전업-006 (CS-007)
기준 Plan: 6.0.0
상태: 구현 중

| 전달 | 날짜 | 이유 |
|---|---|---|
| 1 | 2026-12-01 | 최초 전달 |

## 1. 개요
시장 분위기는 미국 장의 지금 장세(불장·물장)와, 지금 장이 평소와 비교해 어디쯤인지(주가 위치, 금리 부담)를 메인 기간과 다른 기간으로 나눠 근거와 지나온 흐름과 함께 보여 주는 기능이다. 쓰는 사람은 매일·매달 앱을 여는 장기 투자자이고, 판정은 신호가 아니라 지금의 상태다.
이번에 바뀌는 것은 둘이다. (1) 받는 기간을 늘린다: 종가 9년 → 14년, 실질금리 6년 → 11년. 다른 기간 콘텐츠(5년과 견줌)의 흐름과 차트의 5년 범위가 앞까지 차게 하려는 것이다. 값마다 받은 기간을 받은 때와 함께 적어 두고, 지금 규칙의 받는 기간보다 짧게 받은 값은 최신이 아닌 것으로 보아 다음 장 마감을 기다리지 않고 늘어난 기간으로 다시 받는다. 그래서 앱을 이 버전으로 바꾼 뒤 처음 첫 화면이 보이면 14종목과 FRED를 한 번 다시 받는다. (2) 받는 날이 늘어도 판정 계산이 느려지지 않게, 이동 평균을 누적합으로 내고 소수 여섯 자리 반올림을 경계 가까이에서만 한다. 계산 방법만 바뀌고 화면에 적는 값과 단계는 지금과 같아야 한다.
바꾸지 않는 것: 공식, 점수, 단계, 화면의 모양과 문구, 이동, 받는 때(장 마감, 6시간, 1분), Data 층의 받기(Api, 응답 읽기), 뒤에서 미리 받기, 다른 기능에 내주는 것의 모양(MoodAssessment, RefreshState, MarketDataSnapshot, MoodStatus 등), DB의 표 모양과 버전. 홈 화면 위젯과 항목 차트의 앱 코드(`feature/homewidget`, `feature/itemchart`)는 고치지 않는다(테스트가 쓰는 시장 분위기의 가짜가 바뀌어 고칠 것이 생기면 테스트 쪽만 맞춘다).

아래 테스트 지시에서 쓰는 것:
- "시험용 규칙"은 `MoodTestData.RULES`, "기본 규칙"은 `DefaultMoodRules.rules`, "데이터 A"는 `MoodTestData.dataA()`다. 시험용 규칙의 받는 기간은 기본 규칙과 같다(이번 변경 뒤 ETF 14년, `DFII10` 11년, 나머지 FRED 다섯 6년).
- "지금"은 따로 적지 않으면 2026-11-24T01:00:00Z(미국 동부 2026-11-23 월요일 오후 8시)다. 가장 최근 장 마감은 2026-11-23T21:30:00Z(오후 4시 + 여유 30분)다. "장 마감 뒤"는 받은 때가 2026-11-23T22:00:00Z인 것이다.
- "다 받은 기간"은 시리즈마다 규칙의 받는 기간(`fetchYearsBySeries()`의 값)과 같은 받은 기간이 적힌 것이다: ETF 14, `DFII10` 11, `T10Y2Y`·`BAMLH0A0HYM2`·`DGS10`·`DFF`·`CPIAUCSL` 6.
- 받기의 시작 날짜는 받는 때의 미국 동부 날짜(2026-11-23)에서 받는 기간을 뺀 날이다: ETF 2012-11-23, `DFII10` 2015-11-23, 나머지 FRED 2020-11-23.

## 2. 구현 단위

### 단위 1: 받는 기간과 받은 기간

**만들거나 고칠 것**
- 수정 DefaultMoodRules (feature/marketmood/domain)
- 수정 MarketDataRepository (feature/marketmood/domain)
- 수정 MarketDataRepositoryImpl (feature/marketmood/data)
- 수정 SyncStampEntity (core/database) — 주석만
- 수정 FetchFreshness (feature/marketmood/domain)
- 수정 RefreshMarketDataUseCase (feature/marketmood/domain)
- 수정 MarketDataRefresher (feature/marketmood/domain)
- 수정 테스트: FakeMarketDataRepository(`MarketMoodFakes.kt`), MoodRulesTest, FetchFreshnessTest, RefreshMarketDataUseCaseTest, MarketDataRefresherTest, MarketDataRepositoryImplTest, 그 밖에 `save`를 직접 부르거나 받은 때로 "최신"을 전제로 둔 테스트(아래 "있던 테스트")

**지시**
- 새 용어의 영어 이름: 받은 기간 `fetchedYears`(규칙의 받는 기간 `fetchYears`와 짝). 처음 선언하는 곳 위에 `// 용어: 받은 기간` 주석을 단다. 짧게 받은 값을 가르는 함수 이름은 아래 지시대로 쓴다.
- DefaultMoodRules: 매매 판단의 `priceFetchYears`를 9에서 14로, `realYieldFetchYears`를 6에서 11로 고친다. `fetchYears`(6)는 그대로다. 받는 코드와 시작 날짜를 내는 법(받는 때의 미국 동부 날짜에서 해를 뺌)은 고치지 않는다. 14년치 종가도 Twelve Data 한 요청(`outputsize=5000`)에 들고, 묶음과 크레딧은 그대로다. (R-41, P-08, P-29, P-72)
- MarketDataRepository (P-75)
  - `suspend fun save(values: Map<String, List<DailyValue>>, fetchedAt: Instant, fetchedYears: Map<String, Int>)`: 지금 하는 것(한 트랜잭션 안에서 시리즈마다 값을 통째로 바꾸고 받은 때를 적음)에 더해, 같은 트랜잭션 안에서 `values`의 시리즈마다 `fetchedYears`의 해를 받은 기간으로 적는다. `fetchedYears`에 없는 시리즈는 받은 기간을 적지 않는다(있던 것은 그대로). 기본값을 두지 않는다. 저장하지 못하면 지금처럼 IOException이고, 그때는 값, 받은 때, 받은 기간이 모두 바뀌지 않는다. (R-48, R-54, R-55, R-143)
  - `suspend fun getFetchedYears(): Map<String, Int>`: 시리즈 ID마다 받은 기간. 읽지 못하면 빈 맵이고 예외를 던지지 않는다(그러면 모두 짧게 받은 것이 되어 다시 받는다). 받아 둔 값(StoredMarketData)에는 싣지 않는다. (R-48, R-56, P-75)
  - 주석에 받은 기간이 무엇인지 적는다: 그 시리즈를 요청한 기간(규칙의 받는 기간)이고, 출처가 그만큼 주지 않아도 요청한 기간이다.
- MarketDataRepositoryImpl (P-11, P-56, P-75)
  - 받은 기간은 `sync_stamps`에 이름 `market_mood_fetch_years:<시리즈 ID>`의 행으로 두고, 시각 칸(`timestamp_millis`)에 해의 수를 담는다. 이름의 앞부분을 상수로 둔다. 이 앞부분은 받은 때의 앞부분 `market_mood_fetched:`로 시작하지 않아, 받은 때를 읽을 때 섞이지 않는다. 받은 기간을 읽을 때도 받은 때와 다른 때의 행이 섞이지 않는다.
  - `save`는 지금의 트랜잭션 안에서 시리즈마다 값을 바꾸고 받은 때를 적은 뒤 받은 기간의 행을 upsert한다.
  - `getFetchedYears`는 `syncStampDao.getByPrefix`로 그 앞부분의 행을 모두 읽어 시리즈 ID → 해(Int)로 낸다. 읽다가 예외가 나면 빈 맵이다(취소는 그대로 던진다). `getFetchedAt`과 같은 방식이다.
  - 받아 둔 값의 Flow는 지금처럼 `daily_values`만 본다. 받은 기간의 행이 바뀌어도 새 값을 내보내지 않는다.
  - DB 버전, 표, Entity의 칸, Dao는 바꾸지 않는다. 그래서 앱을 이 버전으로 바꿔도 받아 둔 값이 지워지지 않는다. 옮기는 코드(migration)도 두지 않는다. (P-11, P-75, P-76)
  - 클래스 주석과 상수 주석에 받은 기간의 행을 적는다.
- SyncStampEntity: 주석만 고친다. 시각 칸은 UTC 밀리초이고, `market_mood_fetch_years:`로 시작하는 행은 그 칸에 받은 기간(해의 수)을 담는다는 것과, 표가 받기의 때(시작, 끝, Twelve Data에 보낸 때), 시리즈마다 받은 때, 받은 기간을 둔다는 것. (P-75)
- FetchFreshness (P-57, P-76)
  - `staleTargets(rules: MoodRules, values: Map<String, List<DailyValue>>, fetchedAt: Map<String, Instant>, fetchedYears: Map<String, Int>, now: Instant): List<MarketTarget>`: 받은 기간을 받는다. 최신의 조건에 "받은 기간이 있고 규칙의 그 시리즈의 받는 기간(`rules.fetchYearsBySeries()`에서 그 시리즈 ID의 값) 이상"을 더한다. 나머지 조건(받아 둔 종가, 받은 때, 지금보다 뒤가 아님, 가장 최근 장 마감 이후)과 순서(targets() 순서)는 그대로다. (R-109, R-143)
  - `hasShortFredSeries(rules: MoodRules, fetchedYears: Map<String, Int>): Boolean`을 새로 둔다: 규칙의 FRED 시리즈(`fetchYearsBySeries()`의 키 가운데 출처가 FRED인 것) 가운데 하나라도 받은 기간이 없거나 규칙의 그 시리즈의 받는 기간보다 작으면 참. ETF는 보지 않는다. (R-20, R-143)
  - 짧은지는 "받은 기간 < 규칙의 받는 기간"이다. 규칙의 받는 기간을 줄이면(예: 14 → 10) 이미 받은 값은 짧지 않다. (P-76)
- RefreshMarketDataUseCase (R-41, R-110, R-143, P-75)
  - 받을 ETF를 정할 때 `getFetchedYears()`를 읽어 `staleTargets`에 넘긴다. 받은 기간을 읽지 못하면(빈 맵) 모든 ETF가 최신이 아니다.
  - FRED는 지금처럼 늘 모든 시리즈를 받는다(무엇을 받을지는 바뀌지 않는다).
  - 요청 하나를 저장할 때, 받은 값의 시리즈마다 그 시리즈를 요청한 기간(`rules.fetchYearsBySeries()`의 값)을 받은 기간으로 넘긴다. 출처가 그 기간보다 짧게 주어도(하이일드 스프레드 3년, XLRE·XLC, 시험 데이터) 요청한 기간을 적는다. 실패한 요청과 받지 않은 ETF는 저장하지 않으므로 받은 기간도 그대로다.
- MarketDataRefresher: WHEN_STALE(화면이 보이게 될 때, 다른 기능의 청, 뒤에서 미리 받기가 같은 코드)이 `getFetchedYears()`를 읽어 `staleTargets`에 넘기고, 조건에 `freshness.hasShortFredSeries(rules, fetchedYears)`를 더한다. 조건은 "판정 없음, 최신이 아닌 대상(받은 기간이 짧은 대상 포함), FRED를 받은 지 6시간이 넘음, 짧게 받은 FRED 시리즈" 가운데 하나다. 키가 모두 쓸 수 있음이 아니면 지금처럼 받지 않는다. 다른 조건(WHEN_KEYS_AVAILABLE, WHEN_NOT_RECENTLY_STARTED)과 겹쳐 시작하지 않기는 그대로다. (R-20, R-60, R-109, R-115, R-143, P-25, P-45, P-76)
- 앱을 이 버전으로 바꾼 뒤에는 받은 기간의 행이 하나도 없어, 위 규칙만으로 첫 화면이 보일 때(또는 위젯의 WHEN_STALE 청, 장 마감 뒤 미리 받기) 14종목과 FRED를 늘어난 기간으로 한 번 다시 받는다. 그 받기는 하루의 첫 받기와 같은 길(나눠 받기, 기다림 띠, 섹터 줄의 "받는 중")이고, 받는 동안 판정은 받아 둔 값으로 보인다. 이것을 위한 코드를 따로 두지 않는다. (R-20, R-143, P-76)
- 받기의 때(RefreshStamp)에는 받은 기간을 넣지 않는다. (P-26)
- 화면, 문구, 화면 상태, 시안의 모양은 바꾸지 않는다. 받아 둔 값이 길어져 차트의 값 없음 구간이 짧아지거나 없어지는 것은 계산이 그대로 따른다. (R-94, R-135)
- 테스트의 가짜와 있던 테스트 (있던 테스트의 경우와 기대 값을 줄이지 않는다)
  - FakeMarketDataRepository: `save`가 받은 기간을 받아 SaveCall에 함께 남기고(값, 받은 때, 받은 기간), 저장에 성공하면 가짜의 받은 기간 맵에 적는다. `getFetchedYears()`를 두고, 읽지 못하는 때를 켜는 칸(받은 때의 `failOnReadFetchedAt`과 같은 모양)을 둔다. `setStored`와 `setFetchedAt`은 받은 때와 함께 받은 기간도 둔다: 받은 기간을 넘기는 칸을 더하고 기본값은 14(받는 기간 가운데 가장 긴 것이라 어느 시리즈든 다 받은 기간이 된다)로 한다. 받은 때를 null로 두면(지우면) 받은 기간도 지운다. 받은 기간만 따로 정하는 길(예: `setFetchedYears(seriesIds, years)`)도 둔다.
  - 그래서 받은 때로 "최신"을 전제로 둔 있던 테스트(시장 분위기, 홈 화면 위젯, 항목 차트의 테스트)는 받은 기간이 다 받은 기간으로 함께 적혀 전제가 그대로다. 가짜를 거치지 않고 받은 때만 직접 넣던 테스트(예: `repository.fetchedAt[...] = ...`)는 받은 기간도 넣어 전제를 맞춘다.
  - `save`를 직접 부르던 테스트(MarketDataRepositoryImplTest, ObserveMarketDataSnapshotUseCaseTest, ObserveMarketOverviewUseCaseTest 등)는 받은 기간을 넘기게 고친다. 넘기는 값은 그 테스트의 뜻을 바꾸지 않는 것으로 한다.
  - FetchFreshnessTest의 `staleTargets` 호출은 받은 기간을 넘기게 고친다. 지금 경우는 모두 ETF 넷의 받은 기간을 14로 둔 채 그대로 둔다.
  - MoodRulesTest의 기본 규칙의 받는 기간 기대 값(종가 9 → 14, 실질금리 6 → 11)과, RefreshMarketDataUseCaseTest의 시작 날짜 기대 값(ETF 2017-11-23 → 2012-11-23, `DFII10` 2020-11-23 → 2015-11-23)은 요구사항이 바뀐 것이라 새 값으로 고친다. 그 밖의 있던 테스트의 기대 값은 고치지 않는다. 고치지 않고는 통과하지 않는 테스트가 있으면 기대 값을 바꾸지 말고 decisions.md에 SPEC-ISSUE로 적는다.
  - 홈 화면 위젯 테스트의 `ThrowingStartedAtRepository`처럼 MarketDataRepository를 위임으로 감싼 가짜는 새 함수를 따로 쓰지 않아도 된다.

**테스트 지시**
- R-41, P-29 (기본 규칙): Given 기본 규칙 / When `fetchYearsBySeries()` / Then 스무 개가 지금 순서대로이고 ETF 열넷이 14, `T10Y2Y` 6, `BAMLH0A0HYM2` 6, `DFII10` 11, `DGS10` 6, `DFF` 6, `CPIAUCSL` 6이다. `valuation.priceFetchYears`는 14, `valuation.realYieldFetchYears`는 11, `fetchYears`는 6이다
- R-41 (시작 날짜): Given 시험용 규칙, 받아 둔 값 없음 / When 받기 한 번 / Then Twelve Data 요청의 SPY, QQQ, SMH, XLK가 모두 2012-11-23부터, FRED 요청의 `DFII10`이 2015-11-23부터, `T10Y2Y`·`BAMLH0A0HYM2`·`DGS10`·`DFF`·`CPIAUCSL`이 2020-11-23부터다. Given SMH만 최신이 아님 / When 받기 한 번 / Then Twelve Data 요청은 SMH 하나가 2012-11-23부터다(있던 두 테스트의 기대 값을 이렇게 고친다)
- R-143, P-75 (저장하는 받은 기간): Given 시험용 규칙, 받아 둔 값 없음, 출처는 데이터 A(약 2년치)를 줌 / When 받기 한 번 / Then FRED를 저장한 호출의 받은 기간은 `T10Y2Y` 6, `BAMLH0A0HYM2` 6, `DFII10` 11, `DGS10` 6, `DFF` 6, `CPIAUCSL` 6이고, Twelve Data 묶음을 저장한 호출의 받은 기간은 그 묶음의 ETF마다 14다(출처가 2년치만 주어도 14). 받기가 끝난 뒤 `getFetchedYears()`는 이 열 개다
- R-143, R-43 (받지 못한 값은 그대로): Given 시험용 규칙, 묶음 크기 2(SPY·QQQ / SMH·XLK), 받아 둔 값과 받은 때는 데이터 A와 장 마감 전(2026-11-23T20:00:00Z)이고 받은 기간은 모두 없음, 둘째 묶음은 연결 안 됨으로 실패 / When 받기 한 번 / Then 받은 기간은 SPY·QQQ 14와 FRED 여섯(위와 같음)만 있고 SMH·XLK는 없다. 같은 Given에서 FRED가 실패하면 FRED 여섯의 받은 기간은 없다
- R-55, R-109 (있던 테스트 "받다가 앱이 꺼져 첫 묶음만 저장된 뒤 다시 받으면 남은 SMH, XLK만 받는다"): Given 첫 묶음(SPY, QQQ)만 장 마감 뒤에 받은 때와 받은 기간 14로 저장되어 있고 SMH, XLK는 장 마감 전에 받은 기간 없이 남아 있음 / When 다시 받기 / Then Twelve Data에는 SMH, XLK만 보낸다
- R-109, R-143 (FetchFreshness의 받은 기간): Given 시험용 규칙, 데이터 A, ETF 넷 모두 장 마감 뒤에 받음 / When `staleTargets` / Then 받은 기간이 넷 모두 14면 빈 목록. SPY만 받은 기간이 없으면 [SPY], 13이면 [SPY], 15면 빈 목록. 넷 모두 받은 기간이 없으면(앱을 바꾼 뒤) [SPY, QQQ, SMH, XLK]. 받은 기간 맵이 비면 [SPY, QQQ, SMH, XLK]
- P-76 (규칙의 받는 기간을 줄임): Given 시험용 규칙에서 `priceFetchYears`만 10으로 바꾼 규칙, ETF 넷 장 마감 뒤에 받음 / When `staleTargets` / Then 받은 기간 14면 빈 목록, 10이면 빈 목록, 9면 넷 모두
- R-20, R-143 (`hasShortFredSeries`): Given 시험용 규칙 / Then FRED 여섯이 다 받은 기간이면 거짓. `DFII10`만 10이면 참, 11이면 거짓, 12면 거짓. `CPIAUCSL`만 5면 참. `T10Y2Y`의 받은 기간이 없으면 참. 빈 맵이면 참. ETF의 받은 기간이 없거나 짧아도 FRED 여섯이 다 받은 기간이면 거짓
- R-20, R-143, P-76 (화면이 보이게 될 때): Given 키 둘 다 쓸 수 있음, 데이터 A, ETF 넷은 장 마감 뒤에 받음, FRED 여섯은 1시간 전(2026-11-24T00:00:00Z)에 받음 / When `onScreenShown` / Then 모두 다 받은 기간이면 받지 않는다(있던 테스트 그대로). `DFII10`만 받은 기간 6이면 받는다. SPY만 받은 기간 9면 받는다. 받은 기간이 하나도 없으면 받는다. 받은 기간을 읽지 못하면(빈 맵) 받는다. 받은 기간이 하나도 없어도 FRED의 키가 없으면 받지 않는다
- R-60, R-115, R-143 (WHEN_STALE 청): Given 위와 같고 받은 기간이 하나도 없음 / When `request(WHEN_STALE)` / Then REFRESHED이고, Twelve Data에는 SPY, QQQ, SMH, XLK를 2012-11-23부터, FRED에는 여섯을 위의 시작 날짜로 보낸다. 받기가 끝난 뒤 `getFetchedYears()`는 ETF 넷 14, `DFII10` 11, 나머지 FRED 넷 6이다. 이어서 같은 시각(받기가 끝난 가상 시각)에 다시 `request(WHEN_STALE)` / Then SKIPPED이고 요청이 늘지 않는다
- R-60 (다른 조건은 받은 기간을 보지 않음): Given 받은 기간이 하나도 없고 시작한 때가 30초 전 / When `request(WHEN_NOT_RECENTLY_STARTED)` / Then SKIPPED
- R-143, R-48, R-55, P-75 (저장소에 적기): Given 가짜 Dao, 가짜 TransactionRunner / When `save(SPY 값, DFII10 값, 2026-11-24T01:00:00Z, {SPY: 14, DFII10: 11})` / Then 값을 바꾸고 받은 때를 적는 것과 같은 트랜잭션 안에서 `market_mood_fetch_years:SPY` 행의 칸이 14, `market_mood_fetch_years:DFII10` 행의 칸이 11로 적힌다(트랜잭션 호출 1번, 모든 Dao 호출이 트랜잭션 안). `getFetchedYears()`는 {SPY: 14, DFII10: 11}이다
- R-143 (다시 적기): Given 위처럼 SPY 14로 저장함 / When `save(SPY 값, 같은 때, {SPY: 6})` / Then `getFetchedYears()`의 SPY는 6이고 DFII10은 11 그대로다
- R-143 (받은 기간에 없는 시리즈): Given SPY 14가 적혀 있음 / When `save(SPY 값과 QQQ 값, 같은 때, {QQQ: 14})` / Then SPY는 14 그대로, QQQ는 14다
- R-109, R-143 (행이 섞이지 않음): Given 받은 기간을 적은 뒤 `market_mood_fetched:SPY`, `market_mood_refresh_started`, `market_mood_refresh_finished`, `twelve_data_last_request`, `market_mood_refresh` 행도 있음 / When `getFetchedAt()`, `getFetchedYears()` / Then `getFetchedAt()`에는 받은 기간의 행이 들지 않고, `getFetchedYears()`에는 `market_mood_fetch_years:`로 시작하는 행만 든다
- R-56, P-75 (읽지 못함): Given 받은 기간을 적은 뒤 `getByPrefix`가 예외를 던짐 / When `getFetchedYears()` / Then 예외 없이 빈 맵
- R-55 (저장 실패): Given 트랜잭션이 예외를 던짐 / When `save(…, {SPY: 14})` / Then IOException이고 받은 기간의 행은 적히지 않는다
- R-48 (Flow): Given 받아 둔 값을 구독 중 / When 받은 기간의 행만 바뀜 / Then 받아 둔 값의 Flow는 새 값을 내보내지 않는다
- 있던 테스트(시장 분위기, 홈 화면 위젯, 항목 차트, LayerBoundaryTest)가 위 "있던 테스트"대로 맞춘 뒤 모두 통과한다

**확인 기준**
- 테스트 통과, 컴파일 오류 없음

### 단위 2: 계산 줄이기

**만들거나 고칠 것**
- 신규 DecimalRounding (feature/marketmood/domain)
- 수정 DailySeries (feature/marketmood/domain)
- 수정 RegimeCalculator (feature/marketmood/domain)
- 수정 ValuationCalculator (feature/marketmood/domain)
- 신규 참조 계산(테스트): 고치기 전의 계산을 옮긴 것 (app/src/test/…/feature/marketmood/domain)
- 수정 RegimeScreen, PricePositionScreen, RateBurdenScreen (feature/marketmood/presentation) — 미리보기 위의 주석만

**지시**
- 이 단위의 코드를 고치기 전에 두 가지를 먼저 한다.
  - 참조 계산: 지금(고치기 전)의 RegimeCalculator, ValuationCalculator, DailySeries를 테스트 쪽(`app/src/test/java/com/hak/hakbanggul/feature/marketmood/domain`)에 이름만 바꿔(예: `ReferenceRegimeCalculator`, `ReferenceValuationCalculator`, `ReferenceDailySeries`) 그대로 옮긴다. 이동 평균을 날마다 차례대로 더하고, 반올림을 늘 BigDecimal로 하는 지금의 계산이다. 이 단위에서 앱 코드를 고친 뒤에도 참조 계산은 고치지 않는다. 쓰는 모델(RegimeAssessment, Trailed 등)은 앱의 것을 쓴다. (R-142)
  - 시간 재기(처음): 아래 "시간을 재는 데이터"로 MarketOverviewCalculator의 한 벌 계산(`assess(기본 규칙, 값들)`)을 지금 코드로 잰다. 몇 번 돌려 데운 뒤 열 번의 평균을 낸다. 9년 크기와 14년 크기를 잰다. (P-14)
- 새 용어의 영어 이름: 이 단위에는 새 용어가 없다. 누적합은 내부 구현이라 이름을 정하지 않는다.
- DecimalRounding: `object DecimalRounding`. 계산기들이 쓰는 반올림을 한 곳에 둔다. 답은 늘 BigDecimal(`BigDecimal.valueOf(value)`, 소수 여섯 자리, HALF_UP)로 반올림한 것과 같다. (R-35, R-74, R-75, R-101, R-142, P-54, P-78)
  - `fun round(value: Double): Double`: 소수 여섯 자리로 반올림(HALF_UP)한 값. 지금 RegimeCalculator의 `round`와 같다.
  - `fun roundedAtLeast(value: Double, threshold: Double): Boolean`: `round(value) >= threshold`와 같은 답. value가 threshold + 1e-6 이상이면 참, threshold - 1e-6보다 작으면 거짓을 BigDecimal 없이 낸다. 그 사이면 `round(value) >= threshold`로 낸다.
  - `fun roundScore(value: Double): Int`: 소수 여섯 자리로 반올림한 뒤 정수로 반올림(HALF_UP)한 값. 지금 ValuationCalculator의 `roundScore`와 같다. value의 소수 부분(value - floor(value))이 0.5에서 1e-6보다 멀면 BigDecimal 없이 floor(value)에 소수 부분이 0.5보다 크면 1을 더한 값을 내고, 아니면 BigDecimal로 낸다. 점수는 0~100이라 음수를 다루지 않는다.
  - 1e-6은 상수로 두고, 소수 여섯 자리 반올림은 값을 0.5e-6보다 더 옮기지 못하므로 이 바깥에서는 답이 같다는 것을 주석에 적는다.
- DailySeries (R-11, R-68, R-72, R-101, P-32, P-77)
  - `of`로 만들 때 누적합을 한 번 낸다: 값마다 값 × 10^9을 반올림한 Long(`Math.round(value * 1e9)`)으로 바꿔 앞에서부터 더한 Long 배열(길이는 값 수 + 1, 첫 칸 0).
  - `averageAt(index, count)`: (두 누적합의 차를 Double로 바꿔 1e9로 나눈 것) ÷ count. 맞물리는 모양(이름, 받는 값, 돌려주는 값, 부르는 쪽이 count개가 있는지 먼저 봄)은 그대로다.
  - 값 가운데 절댓값이 1,000,000 이상인 것이 하나라도 있는 시리즈는 누적합을 쓰지 않고 지금처럼 그 위치까지 차례대로 더해 평균을 낸다(10^9을 곱해 반올림할 때 오차가 생길 수 있다). 지금 받는 값(ETF 종가, FRED 시리즈)은 모두 이보다 작다.
  - 주석에 까닭을 적는다: 정수끼리 더해 더하는 차례에 따른 오차가 없고, 날마다 count번 더하던 것이 뺄셈 한 번이 된다. Twelve Data의 종가는 소수 다섯 자리까지 오고, 분할을 반영한 옛 값도 소수 아홉 자리 안이다.
  - `highAt`, `floorIndex`, `drawdownAt`, 같은 날짜를 하나만 두는 것은 그대로다.
- RegimeCalculator (R-11, R-35, R-101, R-142, P-15, P-54, P-77, P-78)
  - 평균 대비, 평균의 기울기의 평균은 지금처럼 `close.averageAt`를 쓴다(DailySeries가 누적합으로 낸다).
  - 주식 세 항목의 견줌을 DecimalRounding으로 한다. 답은 지금과 같다.
    - 평균 대비: `roundedAtLeast(평균 괴리, m)`이면 +1, 아니고 `roundedAtLeast(평균 괴리, -m)`이면 0, 아니면 -1.
    - 고점 대비: `roundedAtLeast(낙폭, -a)`이면 +1(하락률이 a 이하), 아니고 `roundedAtLeast(-낙폭, b)`이면 -1(하락률이 b 이상), 아니면 0. 낙폭은 0 이하이고, 소수 여섯 자리 HALF_UP 반올림은 부호에 대해 대칭이라 `-round(낙폭) >= b`와 `round(-낙폭) >= b`가 같다.
    - 평균의 기울기: `roundedAtLeast(기울기, 0.0)`이면 +1, 아니면 -1.
  - 현재 상태의 반올림(P-15)은 `DecimalRounding.round`로 하고 그대로 늘 반올림한다.
  - 근거 값(RatioEvidence의 비율)은 반올림 전의 값 그대로다. 클래스 안의 `round`와 BigDecimal은 지운다.
- ValuationCalculator (R-68, R-72, R-74, R-75, R-142, P-53, P-77, P-78)
  - `deviations`의 덧셈을 지우고, 이미 만든 DailySeries(`series`)의 `averageAt`으로 괴리를 낸다: 그날의 종가 ÷ `series.averageAt(i, days)` - 1. 그 개수만큼의 종가가 없는 날은 지금처럼 NaN이다. 기준 날짜 뒤의 값은 지금처럼 쓰지 않는다(기준 날짜까지의 날만 낸다. 누적합의 차는 그날까지의 값만 쓴다).
  - 짧은 괴리와 긴 괴리는 지금처럼 대상마다 한 번만 내고 기간 넷이 함께 쓴다.
  - 점수의 반올림을 `DecimalRounding.roundScore`로 한다. 클래스 안의 `roundScore`와 BigDecimal은 지운다.
  - 위치(펜윅 트리), 점수의 평균(위치의 평균 일수), 단계, 금리 부담의 계산은 고치지 않는다.
- 시간 재기(나중): 이 단위를 마친 뒤 같은 데이터로 다시 잰다(14년 크기). 처음과 나중의 값(9년 지금, 14년 지금, 14년 고친 뒤), 잰 방법, 잰 기계를 decisions.md에 DECISION으로 적는다. 계산은 지금처럼 계산용 디스패처에서, 앱 전체에서 한 번 돈다(P-31, P-40). 재는 코드는 자동 테스트로 두지 않아도 된다(시간은 기계마다 다르다). 고친 뒤가 14년 지금보다 느리면 그것도 적는다. (P-14)
- FU-013: RegimeScreen, PricePositionScreen, RateBurdenScreen의 미리보기 위 주석 "근거 줄의 ›는 콜백을 넘긴 다 만든 모습이다(이 변경의 앱은 콜백이 없어 ›가 없다)."에서 괄호 부분을 지운다("근거 줄의 ›는 콜백을 넘긴 모습이다." 등). AppNavHost가 콜백을 넘기므로 틀린 말이다. 코드와 미리보기의 동작은 바꾸지 않는다.

**견줌 데이터** (테스트 지시에서 쓴다. 테스트 코드에서 만든다)
- "데이터 S": 2026-11-02(월)부터 이어진 평일 37개의 SPY 종가. 차례로 33.33 여섯, 99, 99, 102, 101, 101, 98, 100, 100, 100, 100, 95, 100, 100, 100, 90, 10.1, 10.2, 10.3, 10.1, 10.2, 10.3, 10.1, 10.2, 10.3, 0.07, 0.07, 0.07, 0.07, 1234.5678, 1234.5678, 1234.5679. 채권 신호는 같은 날들에 `T10Y2Y` 0.60, `BAMLH0A0HYM2` 3.00. 같은 종가가 이어지는 날, 평균 괴리가 꼭 +2%(9번째 날)·-2%(12번째 날), 하락률이 꼭 5%(17번째 날)·10%(21번째 날), 기울기가 꼭 0(19, 26, 29번째 날)과 차례대로 더하면 ±2.2e-16이 되는 날(27, 28, 30번째 날)이 들어 있다.
- "작은 기간": `RegimePeriod("t", PeriodLength(1, MONTHS), 3, 4, 0.05, 0.10, 2)` (평균 3, 고점 4, a 5%, b 10%, 기울기 2. RegimeCalculatorTest의 `small`과 같다).
- "데이터 L": 2026-11-23로 끝나는 평일 3,521개의 SPY 종가. 센트 단위 정수 걸음으로 만든다: s = 20261201, 센트 = 10000. k = 0부터 3520까지 차례로 s = (s × 1103515245 + 12345) mod 2^31(Long으로 계산)을 하고, k > 0이고 k가 1500~1529나 2000~2059가 아니면 센트 = max(1000, 센트 + (s mod 301) - 148)로 바꾼다. 그날의 종가는 센트 / 100.0이다(k가 1500~1529, 2000~2059인 날은 앞 날의 종가 그대로라 같은 종가가 30일, 60일 이어진다). 채권 신호는 같은 날들에 `T10Y2Y` 0.60, `BAMLH0A0HYM2` 3.00.
- "실질금리 L": 같은 3,521개의 날의 `DFII10`. s = 7, bp = 150. k = 0부터 차례로 s를 같은 식으로 바꾸고, k > 0이면 bp = min(400, max(-150, bp + (s mod 11) - 5))로 바꾼다. 그날의 값은 bp / 100.0이다. 금리 부담을 낼 때 `DGS10` 4.00, `DFF` 3.50(같은 날들), `CPIAUCSL`(2024-11부터 2026-11까지 매달 1일 300)을 함께 둔다.
- 채팅이 이 데이터로 지금 방식과 고친 방식을 같은 double 연산의 자바로 함께 계산해 봤다(2026-12-01): 데이터 S의 작은 기간 33일, 데이터 L의 기본 규칙 장세 세 기간(3,452·3,382·3,242일), 주가 위치(기본 규칙 기간 넷 8,220개, 시험용 규칙 기간 넷 13,934개), 실질금리 L의 금리 부담(기본 규칙 기간 넷 11,240개)에서 점수, 단계, 근거 글이 모두 같았다. 근거 비율의 차이는 가장 커도 4.1e-15였다.
- "시간을 재는 데이터": 기본 규칙의 대상 열넷마다 데이터 L과 같은 식으로 만든 종가(대상마다 s의 처음 값만 달리, 예: 20261201 + 대상의 순서). 14년 크기는 2026-11-23로 끝나는 평일 3,521개, 9년 크기는 그 가운데 마지막 2,262개. `T10Y2Y`는 마지막 1,566개(6년), `BAMLH0A0HYM2`는 마지막 780개(3년, FRED가 주는 만큼), `DFII10`은 실질금리 L의 마지막 2,870개(14년 크기, 11년)·마지막 1,566개(9년 크기, 6년), `DGS10`·`DFF`는 마지막 1,566개, `CPIAUCSL`은 2020-11부터 매달. 앱이 받는 양과 비슷하게 하려는 것이라 수는 조금 달라도 된다.

**테스트 지시**
- 견주는 법 (아래 R-142 테스트에서 "참조와 같다"): 고친 계산기와 참조 계산에 같은 것을 넣어, 돌려준 것이 모두 같다. 점수(항목, 묶음, 현재 상태, 주가 위치, 금리 부담), 단계(계산 단계, 표시 단계, 점수로 정한 단계), 이어진 거래일 수, 기준 날짜, 지나온 흐름의 점마다 날짜·값·표시 단계는 정확히 같다(==). 근거 값(장세 주식 항목의 비율, 짧은 괴리·긴 괴리)만 차이가 1e-12 이하이고, 100을 곱해 소수 한 자리로 반올림(HALF_UP)한 값이 같다. 1년 낙폭, 3개월 수익률, 금리 부담의 근거는 정확히 같다.
- R-142, R-101, R-35 (데이터 S, 날마다): Given 데이터 S, 기본 규칙의 장세 규칙, 작은 기간 / When 5번째 날부터 37번째 날까지 날마다 그날까지의 종가로 `assess` / Then 33일 모두 참조와 같다. 그 가운데 9번째 날의 평균 대비 +1, 12번째 날의 평균 대비 0, 17번째 날의 고점 대비 +1, 21번째 날의 고점 대비 -1, 19·26·27·28·29·30번째 날의 평균의 기울기 +1이다
- R-142, R-132 (데이터 L, 장세의 흐름): Given 데이터 L, 기본 규칙의 장세 규칙 / When 기간 셋(3m, 6m, 1y)마다 `assessWithTrail` / Then 참조와 같다(장세와 흐름 전체. 흐름은 3,452개, 3,382개, 3,242개 점이다)
- R-142, R-72, R-74, R-77, R-132 (데이터 L, 주가 위치): Given 데이터 L을 SPY의 종가로, 기준 날짜 2026-11-23 / When 기본 규칙의 매매 판단 규칙과 기간 넷으로 `assessPricePositions`, 시험용 규칙의 매매 판단 규칙과 기간 넷으로 `assessPricePositions` / Then 둘 다 기간마다 참조와 같다(맵의 키, 값, 흐름 전체). 기본 규칙에서 기간 넷이 모두 나온다
- R-142, R-75, R-77, R-132 (실질금리 L, 금리 부담): Given 실질금리 L과 그 곁의 `DGS10`·`DFF`·`CPIAUCSL`, 기준 날짜 2026-11-23 / When 기본 규칙의 매매 판단 규칙과 기간 넷으로 `assessRateBurdens` / Then 기간마다 참조와 같다
- R-142, R-102 (데이터 A): Given 데이터 A, 시험용 규칙 / When 대상 넷마다 장세 기간 셋으로 `assessWithTrail`, 매매 판단 기간 넷으로 `assessPricePositions`, 그리고 `assessRateBurdens` / Then 모두 참조와 같다
- P-77 (DailySeries의 평균): Given 데이터 S / When count 1~6마다 낼 수 있는 모든 위치에서 `averageAt` / Then 참조 DailySeries의 평균과의 차이가 참조 값의 1e-15배 이하다. Given 값 -0.35, 0.12, -0.01, -0.35, 0.12, -0.01, 0.0 / Then count 1~3의 모든 위치에서 차이가 1e-15 이하다
- P-77 (큰 값): Given 값 1500000.123, 1500000.456, 999999.999 / When `averageAt(2, 3)` / Then 차례대로 더해 3으로 나눈 값과 정확히 같다(==)
- R-142, R-35, P-78 (`roundedAtLeast`): 아래가 모두 `round(value) >= threshold`(BigDecimal)와 같고 그 값은 아래와 같다
  - 기준 0.02: 0.02 참, 0.0199995 참, 0.0199994999 거짓, 0.0199985 거짓, 0.021 참, 0.019 거짓
  - 기준 -0.05: -0.0500005 거짓, -0.0500004999 참, -0.05 참, -0.0499995 참
  - 기준 0.0: -4e-7 참, -6e-7 거짓, 5e-7 참, -5e-7 거짓, 0.0 참, 1e-16 참, -1e-16 참
- R-142, R-74, R-75, P-78 (`roundScore`): 아래가 모두 BigDecimal로 한 답과 같고 그 값은 아래와 같다: 12.5 → 13, 12.4999995 → 13, 12.4999994 → 12, 12.5000004 → 13, 12.49 → 12, 12.51 → 13, 0.4999996 → 1, 0.4999994 → 0, 99.5 → 100, 0.0 → 0, 100.0 → 100, 29.9999995 → 30, 30.4999999 → 31, 69.5 → 70
- R-142, P-78 (무작위 값): Given 시드를 고정한 무작위 값 10만 개씩: -0.2~0.2의 값과 기준(0.02, -0.02, -0.05, -0.1, 0.0, 0.05, 0.1을 돌아가며), 기준 ± 2e-6 안의 값, 0~100의 값, 정수 + 0.5 ± 2e-6 안의 값 / Then `roundedAtLeast`와 `roundScore`가 모두 BigDecimal로 한 답과 같다
- `round`: Given 0.1234565, -0.1234565, 0.7666666666 / Then BigDecimal로 한 답(0.123457, -0.123457, 0.766667)과 같다
- 있던 테스트(RegimeCalculatorTest, ValuationCalculatorTest, ValuationCalculatorPeriodsTest, MoodCalculatorTest, MarketOverviewCalculatorTest, 화면과 위젯과 항목 차트의 테스트, LayerBoundaryTest)가 기대 값을 고치지 않고 모두 통과한다. 통과하지 않는 테스트가 있으면 기대 값을 바꾸지 말고 decisions.md에 SPEC-ISSUE로 적는다

**확인 기준**
- 테스트 통과, 컴파일 오류 없음

## 3. 수동 확인

아래는 모두 앱을 이 버전으로 덮어 깐 날 한 번에 본다. 앱을 바꾼 뒤 처음 첫 화면이 보일 때 14종목과 FRED를 다시 받으므로(1분 남짓), 그 처음 한 번을 놓치지 않게 깐 뒤 곧바로 앱을 연다. 홈 화면 위젯이 놓여 있으면 깔자마자 위젯이 먼저 받기를 시작할 수 있다(홈 화면 위젯 R-47). 그때도 받는 중에 앱을 열면 같은 받기가 보인다.

- R-20: Given 앱을 이 버전으로 덮어 깔고 아직 앱을 열지 않음(받아 둔 값은 지난 버전이 9년치로 받은 것, 키 둘 다 저장됨) / When 앱을 연다 / Then 첫 화면이 보이면서 받기가 시작된다(새로 고침 자리에 진행 표시). 같은 날 장 마감 뒤에 이미 받아 둔 값이어도 받는다
- R-23 (화면이 멈칫하지 않음): Given 앱을 바꾼 뒤 처음 앱을 열어 다시 받는 중 / When 첫 묶음이 들어온 뒤 바로 장세 화면이나 주가 위치 화면으로 들어가 둘째 묶음이 들어올 때까지 보고, 범위 단추(3개월, 1년, 2년, 5년)를 빠르게 바꿔 본다 / Then 묶음이 들어올 때 첫 화면과 상세 화면이 멈칫하지 않고, 범위를 바꿀 때 끊기지 않는다. 받기가 끝난 뒤 앱을 껐다 켜면 계산 중 카드가 짧게 보인 뒤 판정이 나온다
- R-41 (실제 요청): Given 앱을 바꾼 뒤의 받기가 끝남 / When 상세 화면들을 본다 / Then 금리 부담 화면에서 5년을 골라도 앞이 값 없음이 아니고, 다른 기간 3년·5년 카드의 작은 차트도 앞이 비지 않는다. 주가 위치 화면(전체 시장)의 5년 범위와 5년 카드도 앞이 비지 않는다. 장세 화면에서 5년을 고르면 2023년 11월 앞만 값 없음이다. 섹터 커뮤니케이션(XLC)의 주가 위치 화면은 3년·5년 카드의 앞과 5년 범위의 앞이 빈다
- R-48 (앱을 껐다 켬): Given 앱을 바꾼 뒤의 받기가 끝나고 판정을 봄 / When 앱을 끝냈다가 다시 연다. 비행기 모드로 한 번 더 끝냈다가 연다 / Then 두 번 모두 계산 중 카드가 짧게 보인 뒤 판정이 나오고, 기다림 띠가 나오지 않으며 섹터 줄에 "받는 중"이 붙지 않는다(다시 받지 않는다). 비행기 모드에서도 판정과 늘어난 차트가 그대로 보인다
- R-94: Given 앱을 바꾼 뒤의 받기가 끝남 / When 장세 화면, 주가 위치 화면, 금리 부담 화면, 섹터 화면을 시안과 나란히 본다 / Then 배치, 간격, 크기, 색이 지난 버전과 같이 시안을 따른다(이번 변경으로 모양이 바뀌지 않는다). 시안의 값 없음 구간은 지난 받는 양으로 그린 것이라, 앱에서 그 구간이 짧거나 없는 것은 맞다(어디가 비는지는 R-41)
- R-103 (실제로 한도를 넘지 않음): Given 앱을 바꾼 뒤 처음 앱을 열어 14종목을 다시 받음 / When 받기가 끝날 때까지 첫 화면을 본다 / Then 안내 띠에 "무료 한도를 넘었습니다"가 나오지 않는다
- R-109 (같은 날 다시 새로 고침): Given 앱을 바꾼 뒤의 받기가 끝남 / When 첫 화면에서 새로 고침을 누른다 / Then 기다림 띠 없이 몇 초 안에 끝나고 섹터 줄에 "받는 중"이 붙지 않는다
- R-114 (표시): Given 앱을 바꾼 뒤 처음 앱을 엶 / When 첫 묶음을 보낸 뒤 다음 묶음을 기다리는 동안 첫 화면을 본다 / Then 위쪽 줄 아래에 파란 회색의 기다림 띠("섹터 7개는 1분쯤 뒤에 받습니다", 둘째 줄)가 보이고, 다음 묶음을 보내면 사라진다. 상세 화면에는 없다(시안 "첫 화면 · 새 값을 받는 중, 섹터 7개는 1분쯤 뒤 (받아 둔 값이 있는 섹터를 다시 받는 중)"과 비교)
- R-131 (짚고 있던 말풍선을 없앰): Given 앱을 바꾼 뒤 처음 앱을 열어 다시 받는 중, 첫 묶음이 들어온 뒤 장세 화면(또는 주가 위치 화면)에서 범위를 1년으로 바꿈 / When 큰 차트를 손가락으로 짚은 채 둘째 묶음이 저장될 때까지 둔다 / Then 둘째 묶음이 저장될 때 말풍선과 세로 선이 사라지고, 고른 범위(1년)는 그대로다
- R-135: Given 앱을 바꾼 뒤의 받기가 끝남 / When 장세 화면에서 5년을 고르고, 섹터 부동산(XLRE)의 주가 위치 화면에서 5년 카드를 본다 / Then 큰 차트의 앞이 옅은 회색과 "값 없음"으로 비고 범례 아래에 "장세는 2023년 11월부터 낼 수 있어 그 앞은 비어 있습니다."가 있다. XLRE의 5년 카드는 작은 차트의 앞이 비고 그 아래에 "5년과 견줄 값은 2023년 11월부터 있어 그 앞은 비어 있습니다."처럼 한 줄이 있다(시안 "금리 부담 화면 · 5년 범위 (앞이 값 없음), 다른 기간 카드의 작은 차트"의 값 없음 모양과 비교)
- R-143: Given 앱을 이 버전으로 덮어 깔고 처음 앱을 엶 / When 첫 화면을 본다 / Then 판정이 받아 둔 값으로 바로 보이고(계산 중 카드가 짧게 보일 수 있다), 받기가 시작되어 기다림 띠와 섹터 줄의 "받는 중"이 보이며, 1분 남짓 뒤 받기가 끝나 기다림 띠와 "받는 중"이 사라진다