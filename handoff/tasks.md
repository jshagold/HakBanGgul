# Tasks: 시장 데이터 신규 개발

기능: 시장 데이터
변경: 신규 개발 (CS-009)
기준 Plan: 1.0.0
상태: 구현 중

| 전달 | 날짜 | 이유 |
|---|---|---|
| 1 | 2026-12-03 | 최초 전달 |
| 2 | 2026-12-03 | D-16 (SPEC-ISSUE): 테스트 이름의 번호 표에 시장 분위기 R-15, R-21, R-28, R-47, R-72가 빠짐 → 표에 더함. D-14: 낡은 주석 둘을 고치는 지시를 더함. D-15: 전달 1로 넘긴 파일에 이 표가 빠져 있었음 |
| 3 | 2026-12-03 | D-16: 전달 2 확인에서 시장 데이터 테스트에 시장 분위기의 번호가 더 남은 것을 찾음(이름과 섹션 주석의 Plan 번호 P-44, P-45, P-57, P-58, P-62, P-75, P-76, 묶음 주석 셋의 요구사항 번호, 시장 분위기의 버전 꼬리표 다섯). 지시가 테스트 이름과 `// R-NN` 섹션 주석의 R 번호만 다뤄 빠졌음 → 대응과 고칠 곳을 더함 |

## 1. 개요
시장 데이터는 학반꿀이 쓰는 시장 값(대상 ETF 14개의 일 종가와 FRED 시리즈 여섯)을 어느 출처에서, 언제, 얼마나 받아 기기에 둘지 정하는 기능이다. 지금은 이 일이 시장 분위기(`feature/marketmood`) 안에 판정·화면과 섞여 있다.
이번 변경은 기능 나누기(리팩토링)다. 받기·저장·최신 가르기·나눠 받기·뒤에서 미리 받기 코드를 새 기능 폴더 `feature/marketdata`로 옮기고, 그 코드가 판정(MoodCalculator, ObserveMoodUseCase)과 판정의 규칙(MoodRules)을 쓰지 않게 끊는다. 쓰는 사람에게 보이는 것은 바뀌지 않는다. 옮기는 클래스의 이름과 동작은 그대로이고, 있던 테스트를 함께 옮겨 그대로 통과시키는 것이 이번 변경의 확인이다. 뜻이 바뀌는 곳은 아래 지시에 "뜻이 바뀜"으로 적은 셋뿐이다.
다른 기능(시장 분위기, 홈 화면 위젯, 항목 차트)의 코드는 옮긴 것을 가리키는 곳과 지시에 적은 곳만 고친다. 장세·매매 판단의 계산, 화면의 모양과 문구, 설정은 건드리지 않는다. 이 지시는 커밋 `82efd15`의 코드를 보고 썼다. 코드 규칙은 저장소 맨 위 `CLAUDE.md`를 따른다.
전달 2: 단위 1은 전달 1에서 구현했다(커밋 `5a6c594`). 전달 1에서 바뀐 지시는 둘뿐이고 나머지는 그대로다: 테스트 이름의 번호 표에 더한 두 행과 그 아래 줄(D-16), 옮기기의 낡은 주석 둘(D-14). 이 둘만 고치고 테스트 통과와 경계 검사를 다시 확인한다. decisions.md는 이어서 쓴다.
전달 3: 전달 2는 구현했다(커밋 `c122f19`). 전달 3에서 더한 지시는 하나다: 테스트 지시 > 옮기는 법의 "남은 옛 번호와 꼬리표(전달 3, D-16)". 그 지시의 테스트 파일 일곱의 이름과 주석만 고치고, 테스트 통과와 경계 검사를 다시 확인한다. 운영 코드는 고치지 않는다. decisions.md는 이어서 쓴다.

## 2. 구현 단위

### 단위 1: 시장 데이터 기능 떼어 내기

옮기는 코드와 그것을 쓰는 다른 기능의 코드를 함께 고쳐야 컴파일되므로 한 단위로 둔다.

**만들거나 고칠 것**

시장 데이터 (feature/marketdata). "옮김"은 `feature/marketmood`의 같은 이름 파일을 이 위치로 옮기는 것이다(패키지 선언과 가져오는 곳을 맞춤).
- 옮김 MarketDataRepository, StoredMarketData, FetchResult (feature/marketdata/domain)
- 옮김 SeriesRequest, RefreshStamp (feature/marketdata/domain)
- 옮김 MarketTarget, IndicatorSeries, SeriesKind (feature/marketdata/domain)
- 옮김 MarketCloseTimes, FetchPacing, RefreshProgressListener (feature/marketdata/domain)
- 옮김·수정 FetchFreshness (feature/marketdata/domain)
- 옮김·수정 RefreshMarketDataUseCase, RefreshOutcome, RefreshFailure (feature/marketdata/domain)
- 옮김·수정 MarketDataRefresher, RefreshState, RefreshCondition, RefreshRequestResult (feature/marketdata/domain)
- 옮김·수정 RequestRefreshUseCase, ObserveRefreshStateUseCase, ObserveSourceKeysUseCase (feature/marketdata/domain)
- 신규 MarketDataRules, FredSeriesRule (feature/marketdata/domain)
- 신규 DefaultMarketDataRules (feature/marketdata/domain)
- 신규 MarketDataRulesRepository (feature/marketdata/domain)
- 신규 StoredMarketSnapshot, ObserveStoredMarketSnapshotUseCase (feature/marketdata/domain)
- 옮김 TwelveDataTimeSeriesApi, FredObservationsApi, TwelveDataTimeSeriesDto, FredObservationsDto, MarketResponseMapper, MarketDataRepositoryImpl (feature/marketdata/data)
- 신규 MarketDataRulesRepositoryImpl (feature/marketdata/data)
- 신규 MarketDataModule, MarketDataEntryPoint (feature/marketdata/di)
- 옮김·수정 CloseRefreshWorker, CloseRefreshScheduler (feature/marketdata/presentation)

시장 분위기 (feature/marketmood)
- 수정 MoodRules, ValuationRules, DefaultMoodRules (feature/marketmood/domain)
- 수정 ObserveMoodUseCase, ObserveMarketOverviewUseCase, ObserveMarketDataSnapshotUseCase, ObserveMoodStatusUseCase, MoodStatus (feature/marketmood/domain)
- 수정 MarketMoodViewModel, DetailViewModels (feature/marketmood/presentation)
- 수정 MarketMoodModule (feature/marketmood/di): 옮긴 묶기와 제공을 뺀다
- 삭제 MarketMoodEntryPoint (feature/marketmood/di): MarketDataEntryPoint로 옮김
- 수정 그 밖에 옮긴 클래스를 가져오는 파일(가져오는 곳만)

홈 화면 위젯, 항목 차트, 앱
- 수정 홈 화면 위젯의 WidgetRefreshCoordinator, ObserveWidgetStateUseCase 등 옮긴 클래스를 가져오는 파일 (feature/homewidget, 가져오는 곳만)
- 수정 항목 차트의 ItemKind 등 옮긴 클래스를 가져오는 파일 (feature/itemchart, 가져오는 곳만)
- 수정 MainActivity (맨 위 패키지, 가져오는 곳만)
- 수정 core/ui의 TargetNames (주석만. 전달 2, D-14)

테스트 (app/src/test/java/com/hak/hakbanggul/)
- 옮김 feature/marketmood/data의 MarketDataRepositoryImplFetchTest, MarketDataRepositoryImplTest, MarketResponseMapperTest → feature/marketdata/data
- 옮김 feature/marketmood/domain의 FetchFreshnessTest, MarketCloseTimesTest, MarketDataRefresherTest, MarketDataRefresherBatchTest, MarketDataRefresherProgressTest, RefreshMarketDataUseCaseTest, ObserveSourceKeysUseCaseTest → feature/marketdata/domain
- 나눠 옮김 MarketMoodExposedUseCaseTest, MoodRulesTest, ObserveMarketDataSnapshotUseCaseTest, MarketMoodFakes (아래 테스트 지시)
- 수정 feature/marketdata의 RefreshMarketDataUseCaseTest, MarketDataRefresherTest, MarketDataRefresherBatchTest, MarketDataRefresherProgressTest, FetchFreshnessTest, MarketCloseTimesTest, data의 MarketDataRepositoryImplTest (테스트 이름과 주석의 번호·꼬리표만. 전달 3, D-16)
- 수정 그 밖에 MarketDataRefresher, RefreshMarketDataUseCase, ObserveMoodUseCase 등을 만들어 쓰는 테스트(MarketMoodViewModelTest, DetailViewModelsTest, ObserveMoodStatusUseCaseTest, MoodStatusTest, WidgetTestFixture, ItemDetailViewModelTest 등): 만드는 모양과 가져오는 곳만

**지시**

옮기기 (P-01)
- 옮기는 클래스의 이름, 밖에 내놓는 함수, 동작, 주석(`용어:` 포함)은 아래에 적은 곳 말고는 바꾸지 않는다. 계층(domain, data, di, presentation)도 지금과 같다.
- 새 기능의 영어 이름은 `marketdata`다. 새 기능 폴더에서 처음 선언하는 곳 위에 `// 용어: 시장 데이터` 주석을 단다(MarketDataRules 위). 새로 만드는 클래스의 이름과 그 용어는 아래와 같다: 이 기능의 규칙 MarketDataRules, 이 기능의 기본 규칙 DefaultMarketDataRules, FRED 시리즈의 받는 규칙 FredSeriesRule, 받아 둔 값과 기준 날짜 StoredMarketSnapshot. 저마다 선언 위에 `// 용어:` 주석을 단다.
- 옮긴 뒤 틀린 것을 가리키게 된 주석 둘을 고친다(전달 2, D-14): `core/ui`의 TargetNames 위 주석의 "DefaultMoodRules에 한 줄"을 "DefaultMarketDataRules에 한 줄"로, DefaultMarketDataRules 위 주석의 "화면의 TargetLabels와 strings.xml에 이름을 더한다"를 "`core/ui`의 TargetNames와 strings.xml에 이름을 더한다"로. 대상의 화면 이름은 지금처럼 `core/ui`의 TargetNames에서 대상 ID로 고른다.
- 시장 데이터의 코드는 다른 기능(`feature.` 아래 다른 패키지)을 가져오지 않는다. `core`와 Android·라이브러리만 쓴다. 옮긴 뒤에도 MoodRules, MoodCalculator, ObserveMoodUseCase 등 시장 분위기의 것을 쓰는 곳이 남으면 아래 지시대로 끊는다. 끊을 수 없으면 거꾸로 쓰지 말고 SPEC-ISSUE로 적는다. (Specify Q-02, P-01)

이 기능의 규칙 (P-02, P-03, P-17, R-07, R-08, R-12, R-13)
- FredSeriesRule: `series: IndicatorSeries`, `fetchYears: Int`(받는 기간, 해).
- MarketDataRules가 가진 것: `broadMarket: MarketTarget`(전체 시장), `sectors: List<MarketTarget>`(섹터, 이 순서가 화면의 순서), `closeFetchYears: Int`(대상의 종가의 받는 기간, 해), `fredSeries: List<FredSeriesRule>`(FRED 시리즈와 받는 기간, 이 순서), `closeGraceMinutes: Int`(장 마감의 여유 시간, 분). 함수:
  - `targets(): List<MarketTarget>`: 전체 시장, 그 뒤 섹터 순서.
  - `target(id: String): MarketTarget?`: 대상 ID로 찾음.
  - `series(id: String): IndicatorSeries?`: FRED 시리즈를 시리즈 ID로 찾음.
  - `fetchYearsBySeries(): Map<IndicatorSeries, Int>`: 받을 시리즈마다 받는 기간. 차례는 대상의 종가(`targets()` 순서, 모두 `closeFetchYears`) → `fredSeries`의 차례. 시리즈 ID가 같은 것이 여럿이면 처음 나온 것 하나만 두고 그중 긴 기간을 쓴다. 지금 MoodRules의 같은 함수와 같은 순서와 값을 낸다.
- DefaultMarketDataRules의 값(지금 DefaultMoodRules의 값 그대로):
  - 전체 시장: ID `broad_market`, `SPY`. 섹터 차례대로: `nasdaq_100` QQQ, `semiconductors` SMH, `technology` XLK, `financials` XLF, `energy` XLE, `health_care` XLV, `consumer_discretionary` XLY, `consumer_staples` XLP, `industrials` XLI, `materials` XLB, `utilities` XLU, `real_estate` XLRE, `communication_services` XLC. 모두 출처 TWELVE_DATA, 값의 종류 DAILY_CLOSE, 종가 시리즈 ID는 그 티커.
  - 종가의 받는 기간 14.
  - FRED 시리즈 차례대로(모두 출처 FRED): `T10Y2Y` DAILY_VALUE 6년, `BAMLH0A0HYM2` DAILY_VALUE 6년, `DFII10` DAILY_VALUE 11년, `DGS10` DAILY_VALUE 6년, `DFF` DAILY_VALUE 6년, `CPIAUCSL` MONTHLY_VALUE 6년. 소비자물가는 그 달 1일의 날짜로 담는 달마다의 값이라 MONTHLY_VALUE로 두어, 장이 끝나지 않은 날 거르기(DAILY_CLOSE만)와 섞이지 않게 한다(지금과 같다). (P-18)
  - 장 마감의 여유 시간 30분.
- MarketDataRulesRepository: `fun observe(): Flow<MarketDataRules>`. MarketDataRulesRepositoryImpl은 DefaultMarketDataRules를 내준다(지금 MoodRulesRepositoryImpl과 같은 방식).
- 티커와 FRED 시리즈 ID, 받는 기간, 여유 시간을 적는 곳은 DefaultMarketDataRules 하나다(단일 진실 공급원).

시장 분위기의 규칙 (P-03)
- MoodRules에서 `fetchYears`, `closeGraceMinutes`, `fetchYearsBySeries()`를 뺀다. ValuationRules에서 `priceFetchYears`, `realYieldFetchYears`를 뺀다. 그 밖의 필드와 함수(`broadMarket`, `sectors`, `targets()`, `target(id)` 등)는 그대로다.
- DefaultMoodRules는 대상(`broadMarket`, `sectors`)을 DefaultMarketDataRules의 것으로 채우고, 장세의 채권 신호 항목(`T10Y2Y`, `BAMLH0A0HYM2`)과 매매 판단의 시리즈(`DFII10`, `DGS10`, `DFF`, `CPIAUCSL`)는 DefaultMarketDataRules의 `series(ID)`로 가져온다. DefaultMoodRules에 티커나 시리즈의 출처·종류를 다시 적지 않는다. 그 밖의 값(장세·매매 판단의 숫자)은 그대로다.
- MoodRulesRepository와 그 구현, 계산기, 화면은 MoodRules를 지금처럼 쓴다.

받기 (P-05, P-07, P-12, P-19, P-20, P-21, P-22, P-23, P-24, P-25, P-26, P-27)
- FetchFreshness, RefreshMarketDataUseCase, MarketDataRefresher, ObserveSourceKeysUseCase, CloseRefreshScheduler는 MoodRules와 MoodRulesRepository 대신 MarketDataRules와 MarketDataRulesRepository를 받는다. 쓰는 함수(`targets()`, `broadMarket`, `fetchYearsBySeries()`, `closeGraceMinutes`)의 뜻은 그대로다.
- RefreshMarketDataUseCase는 MoodCalculator를 받지 않는다. 모든 요청이 끝난 뒤 받아 둔 값으로 판정을 낼 수 있는지 보는 일(`assessStored`, `canAssess`)을 지운다. 결과는 아래와 같다(뜻이 바뀜: 받아 저장했는데 판정을 낼 수 없어도 Success). (Specify Q-03, P-12, R-17)
  - 오류 가운데 무료 한도 넘음이 있으면 Failure(RATE_LIMITED), 아니면 연결 안 됨이 있으면 Failure(NO_CONNECTION), 아니면 모든 요청이 성공하고 보내지 않은 묶음이 없고 저장에 실패하지 않았으면 Success, 그 밖은 Failure(OTHER). 키 거절과 키를 쓸 수 없음(KEY_REJECTED, KEY_INVALID, KEY_MISSING), 읽을 수 없음, 저장하지 못함은 OTHER다. (R-17, R-18, R-19)
  - 그 밖의 동작(시작한 때·끝난 때·보낸 때 적기, 최신이 아닌 ETF만 받기, 시리즈마다 받는 기간 전부터 요청, 7종목씩 묶어 65초 간격, 첫 묶음도 앞선 요청으로부터 65초, 요청마다 10초 제한, 장이 끝나지 않은 날의 종가 거르기, 요청마다 값·받은 때·받은 기간 저장, 키 거절이면 남은 묶음을 보내지 않음, 리스너에 진행 알리기)은 그대로다. (R-04, R-09, R-12, R-13~R-16, R-22, R-23, R-26, R-33, P-10, P-11, P-13, P-16, P-19~P-22, P-24, P-27, P-29)
- MarketDataRefresher는 ObserveMoodUseCase를 받지 않는다. WHEN_STALE에서 "판정이 없음"(`mood == null`)을 뺀다(뜻이 바뀜). 남는 WHEN_STALE은: 출처의 키가 모두 쓸 수 있음이고, 최신이 아닌 대상이 있거나(받아 둔 종가가 없는 대상, 받은 기간이 없거나 짧은 대상 포함), FRED를 마지막으로 받은 때(FRED 시리즈마다 받은 때 가운데 가장 이른 때. 하나라도 없으면 없음)가 없거나 지금보다 뒤거나 6시간을 넘었거나, 짧게 받은 FRED 시리즈가 있을 때다. "FRED의 값을 받은 적이 없다"는 받은 때가 없는 것이라 따로 코드를 두지 않는다. WHEN_KEYS_AVAILABLE, WHEN_NOT_RECENTLY_STARTED는 그대로다. (Specify Q-04, P-07, P-23, P-25, P-26, P-30, R-02, R-31)
- MarketDataRefresher에 `fun start(condition: RefreshCondition)`을 더한다: 앱 범위에서 조건을 따져 맞으면 받기를 시작하고, 곧바로 돌아온다(기다리지 않는다). 받는 중이면 아무것도 하지 않는다. `onScreenShown()`은 지우고 그 자리는 `start(RefreshCondition.WHEN_STALE)`이 맡는다. 기다리는 `request(condition)`, 키가 모두 쓸 수 있음으로 바뀌면 받는 것, 겹쳐 시작하지 않는 것, 받기를 앱 범위에서 끝까지 돌리는 것은 그대로다. 조건 없이 시작하는 `refresh()`는 이 클래스 안(키가 바뀔 때)과 테스트에서만 쓰고 다른 기능에는 내놓지 않는다. (P-05, P-06, R-01, R-03, R-06, R-28, R-30)
- RequestRefreshUseCase에 `fun start(condition: RefreshCondition)`을 더한다(MarketDataRefresher.start를 부름). `suspend operator fun invoke(condition): RefreshRequestResult`는 그대로다. (P-06, R-30, R-31)

받기 상태에 더하는 값 (P-33, R-32, R-36, Specify Q-06. 뜻이 바뀜: 새 값)
- RefreshState의 생성자 인자 맨 뒤에 `hasFinishedRefresh: Boolean = false`를 더한다(용어: 앱이 켜진 뒤 끝난 받기가 있음). 앱이 켜진 뒤 끝난 받기(성공이든 실패든, 누가 시작했든)가 있으면 참이다.
- MarketDataRefresher가 받기가 끝나 받는 중을 풀 때 참으로 한다. 다음 받기를 시작할 때 다른 진행 값(전체 시장의 값을 받음, 받을 차례인 ETF, 아직 보내지 않은 종목 수)은 지금처럼 비우되 이 값은 지우지 않는다. 메모리에만 둔다(새로 만든 받기 관리자는 거짓).
- 그 밖의 RefreshState 필드와 기본값은 그대로다.

받아 둔 값과 기준 날짜 (P-31, R-10, R-34, R-35)
- StoredMarketSnapshot이 가진 것: `rules: MarketDataRules`, `values: Map<String, List<DailyValue>>`(시리즈 ID마다 받아 둔 값 그대로, 날짜 오름차순), `targetAsOfDates: Map<String, LocalDate>`(대상 ID마다 그 대상의 종가 시리즈의 가장 늦은 날. 종가가 없는 대상은 넣지 않음. `targets()` 차례), `broadMarketAsOfDate: LocalDate?`(전체 시장의 종가의 가장 늦은 날. 없으면 null).
- ObserveStoredMarketSnapshotUseCase: 생성자로 MarketDataRulesRepository, MarketDataRepository, `@DefaultDispatcher` CoroutineDispatcher를 받는다. `operator fun invoke(): Flow<StoredMarketSnapshot>`. 규칙과 받아 둔 값(값이 같으면 거름)을 합쳐 내고, 같은 값이면 내지 않으며, 계산용 디스패처에서 돈다. 화면이나 받기 관리자 없이 받아 둔 값으로 낸다. 기준 날짜를 내는 법은 지금 ObserveMarketDataSnapshotUseCase의 `targetAsOfDates`, `broadMarketAsOfDate`와 같다.

내놓는 것 (P-04)
- 다른 기능이 쓰는 것은 RequestRefreshUseCase, ObserveRefreshStateUseCase, ObserveStoredMarketSnapshotUseCase, ObserveSourceKeysUseCase와 그 모델(MarketDataRules, FredSeriesRule, MarketTarget, IndicatorSeries, SeriesKind, StoredMarketSnapshot, RefreshCondition, RefreshRequestResult, RefreshState, RefreshFailure)뿐이다. MarketDataRepository, MarketDataRefresher, RefreshMarketDataUseCase, FetchFreshness, FetchPacing, MarketCloseTimes, CloseRefreshScheduler는 다른 기능이 쓰지 않는다. 지금 시장 분위기의 UseCase 주석에 적힌 "다른 기능에 내놓는 것" 목록도 이것에 맞춰 고친다(시장 데이터 쪽과 시장 분위기 쪽 모두).

저장 (P-14, P-15, P-24, P-29, R-20~R-24)
- `core/network`의 ApiKeyInterceptor(키 붙이기, 키를 쓸 수 없으면 보내지 않기, 키 거절을 거절된 키와 함께 알리기), SourceCallExecutor, SourceResponseClassifier는 고치지 않는다. 옮긴 두 Api는 지금처럼 키를 붙이는 출처별 Retrofit으로 만든다. (P-08, P-09, R-27, R-29)
- MarketDataRepositoryImpl은 그대로 옮긴다. `sync_stamps`의 행 이름(`market_mood_fetched:`, `market_mood_fetch_years:`, `market_mood_refresh_started`, `market_mood_refresh_finished`, `twelve_data_last_request`)과 표, DB 버전은 바꾸지 않는다. 앱을 이 버전으로 바꾼 뒤에도 받아 둔 값과 받은 때·받은 기간을 그대로 읽어 다시 받지 않게 하려는 것이다.

조립과 뒤에서 미리 받기 (P-28, P-32, R-05)
- MarketDataModule(`@InstallIn(SingletonComponent::class)`): MarketDataRepository → MarketDataRepositoryImpl, MarketDataRulesRepository → MarketDataRulesRepositoryImpl을 `@Singleton`으로 묶고, 두 Api(키를 붙이는 출처별 Retrofit으로 만듦)와 FetchPacing(7종목, 65초, 10초)을 제공한다. 지금 MarketMoodModule의 것을 옮긴다. MarketMoodModule에는 MoodRulesRepository 묶기만 남는다.
- MarketDataEntryPoint: `marketDataRefresher()`, `closeRefreshScheduler()`와 그것을 얻는 함수(지금 `marketMoodEntryPoint(context)`와 같은 모양, 이름 `marketDataEntryPoint(context)`). CloseRefreshWorker가 이것을 쓴다.
- CloseRefreshWorker, CloseRefreshScheduler는 Presentation에 그대로 옮긴다. 작업 이름을 `hakbanggul.marketmood.close_refresh`에서 `hakbanggul.marketdata.close_refresh`로 바꾼다. Worker 클래스의 패키지가 바뀌어, 옛 이름으로 기다리던 작업은 돌 때 실패로 끝나고(앱은 멈추지 않음), 새 이름이면 앱을 바꾼 뒤 처음 연 때 KEEP으로 새 작업이 들어간다. 이 까닭을 작업 이름 위 주석에 적는다. 그 밖의 동작(다음 날마다의 장 마감까지 기다림, 연결이 있을 때, WHEN_STALE로 청해 끝나기를 기다림, 끝나면 APPEND_OR_REPLACE로 다음 차례, 앱을 열 때 KEEP)은 그대로다.
- MainActivity는 시장 데이터의 CloseRefreshScheduler를 가져오고, 하는 일은 그대로다.

다른 기능 쪽 코드 (P-03, P-04, P-06, P-31, P-33)
- 시장 분위기의 ObserveMoodUseCase, ObserveMarketOverviewUseCase는 받아 둔 값을 MarketDataRepository 대신 ObserveStoredMarketSnapshotUseCase의 `values`에서 받는다. 계산, 디스패처, 앱 범위에서 한 번 계산하기, 계산 중을 내는 것은 그대로다.
- 시장 분위기의 ObserveMarketDataSnapshotUseCase는 받아 둔 값과 대상마다·전체 시장의 기준 날짜를 ObserveStoredMarketSnapshotUseCase에서 받고, FRED 시리즈마다의 날(`seriesDates`)과 물가의 달(`inflationMonth`)은 지금처럼 스스로 낸다. 모델 MarketDataSnapshot(규칙은 MoodRules)의 모양과 값은 그대로다. 항목 차트는 이것을 지금처럼 쓴다.
- MarketMoodViewModel은 MarketDataRefresher 대신 RequestRefreshUseCase와 ObserveRefreshStateUseCase를 받는다: `onScreenShown()` → `requestRefresh.start(WHEN_STALE)`, `onRefreshClick()`과 `onRetryClick()` → `requestRefresh.start(WHEN_KEYS_AVAILABLE)`, 받기 상태 → ObserveRefreshStateUseCase. 새로 고침이 키가 모두 쓸 수 있을 때만 받게 되지만, 키를 쓸 수 없으면 본문이 키 안내라 보이는 것은 같다. (P-06)
- 상세 화면의 ViewModel 넷(DetailViewModels)과 ObserveMoodStatusUseCase도 받기 상태를 ObserveRefreshStateUseCase에서 받는다.
- MoodStatus.of의 받는 중·받지 못함 가름을 고친다(뜻이 바뀜: 지금 보이는 것을 지키려는 고침). 위에서부터: 키 가운데 하나라도 AVAILABLE이 아니면 KEY_GUIDE, 한 벌이 계산 중이면 CALCULATING, 한 벌이 있으면 ASSESSMENT, 받는 중이면 LOADING, 가장 최근 실패가 있거나 `hasFinishedRefresh`가 참이면 FAILED, 그 밖은 LOADING. 받기는 성공했는데 판정을 낼 수 없는 때가 받지 못함이 되고, 앱을 켠 뒤 받기 전은 지금처럼 받는 중이다. (P-33, Plan Q-03)
- MarketMoodViewModel의 받지 못함 본문의 글은 가장 최근 실패가 없으면 그 밖(OTHER)의 글("잠시 뒤 다시 해 주세요.")로 한다(지금은 실패가 있다고 여기고 꺼낸다). 실패가 있으면 지금처럼 그 원인의 글이다.
- 홈 화면 위젯, 항목 차트, 앱의 나머지는 가져오는 곳만 바꾼다. 위젯이 쓰는 청(기다리는 `invoke`)과 조건, 결과, 받기 상태는 그대로다.

**테스트 지시**

옮기는 법
- 옮기는 코드의 테스트는 같은 이름으로 시장 데이터의 테스트 패키지로 옮긴다. 테스트의 경우(Given / When / Then)와 기대 값은 아래 "뜻이 바뀌는 테스트"와 "새 테스트" 말고는 바꾸지 않는다. 만드는 모양(생성자에 넘기는 것, 규칙의 종류)과 가져오는 곳만 맞춘다.
- 테스트 이름의 요구사항 번호는 시장 분위기의 번호에서 이 지시의 번호로 바꾼다. 대응은 아래 표와 같다. 번호가 둘 이상 붙은 이름은 저마다 바꾸고, 표에 없는 번호(시장 분위기에 남는 R-04, R-18, R-58 등)는 그대로 둔다.

| 시장 분위기 | 시장 데이터 | 시장 분위기 | 시장 데이터 |
|---|---|---|---|
| R-20 (조건) | R-02 | R-49 | R-21 |
| R-22 (겹침) | R-03 | R-50, R-44 (거절 알림) | R-29 |
| R-23 (묶음마다 저장) | R-34 | R-51 | R-27 |
| R-30 | R-07 | R-53 | R-28 |
| R-37 | R-09 | R-54 | R-22 |
| R-38 | R-10 | R-55 | R-06, R-23 |
| R-39 (숫자가 아닌 값) | R-11 | R-56 | R-24 |
| R-41 | R-12 | R-57 | R-25 |
| R-42 | R-17 | R-59 | R-30 |
| R-43 | R-18 | R-60 | R-31 |
| R-45, R-46 (원인 순서) | R-19 | R-61 | R-32 |
| R-48 | R-20 | R-62 | R-26 |
| R-103 | R-04 | R-108 | R-33 |
| R-109 | R-13 | R-110 | R-14 |
| R-113 | R-16 | R-114 (아직 보내지 않은 수) | R-36 |
| R-115 | R-05 | R-139, R-140 (받아 둔 값) | R-35, R-34 |
| R-143 | R-15 | | |
| R-15 (키 안내 카드의 출처 줄) | R-35 | R-21 (새로 고침), R-28 (다시 시도) | R-31 |
| R-47 (받기에 성공하면 안내 띠를 없앰) | R-36 | R-72 (매매 판단이 쓰는 값) | R-08 |

- 전달 2에서 더한 두 행(D-16)으로 바꾸는 것은 시장 분위기의 번호가 그대로 남은 이름과 `// R-NN` 섹션 주석뿐이다: ObserveSourceKeysUseCaseTest의 R-15, MarketDataRefresherTest의 "R-21 받는 중이 아니면 refresh로 받기가 시작되고 받는 중이 된다", "R-28 연결 안 됨으로 끝난 뒤 refresh로 다시 받는다", "R-47 실패 뒤 성공하면 lastFailure가 null이 된다", RefreshMarketDataUseCaseTest의 "R-09 R-72 미국 동부 오후 3시 59분에도 매매 판단의 날마다의 값과 달마다의 값은 거르지 않는다". 전달 1에서 이미 이 표대로 시장 데이터의 번호로 바꾼 이름(시장 분위기 R-53에서 온 R-28, R-143에서 온 R-15 등)은 다시 바꾸지 않는다.

- 남은 옛 번호와 꼬리표(전달 3, D-16). 옮긴 테스트에 시장 분위기의 번호가 아직 남아 있다. 아래만 고치고, 테스트의 경우와 기대 값, 그 밖의 이름은 바꾸지 않는다.
  - 테스트 이름과 주석의 Plan 번호는 시장 분위기 Plan의 번호다. 아래 표로 시장 데이터 Plan의 번호로 바꾼다. 이 표의 번호는 하나에 하나다.

| 시장 분위기 Plan | 시장 데이터 Plan |
|---|---|
| P-44 | P-22 |
| P-45 | P-23 |
| P-57 | P-25 |
| P-58 | P-26 |
| P-62 | P-28 |
| P-75 | P-29 |
| P-76 | P-30 |

- 그 번호가 있는 곳(커밋 `c122f19` 기준): RefreshMarketDataUseCaseTest의 `// R-26, P-44 끝난 때`와 "R-15 P-75 저장할 때 요청한 기간을 받은 기간으로 넘긴다", MarketDataRefresherBatchTest의 `// R-02, P-45 받아 둔 종가가 없는 대상`과 `// R-26, P-44 끝난 때는 받는 중이 풀리기 전`, MarketDataRepositoryImplTest의 "R-24 P-75 받은 기간을 읽다가 예외가 나면 예외 없이 빈 맵", FetchFreshnessTest의 `// R-14, P-58 fredFetchedAt`과 "P-76 규칙의 받는 기간을 줄이면 이미 받은 값은 짧지 않다", MarketCloseTimesTest의 `// R-13, P-57 가장 최근 장 마감`과 `// R-05, P-62 다음 날마다의 장 마감`, MarketDataRefresherTest의 `// R-02, P-45, P-58 ETF는 장 마감, FRED는 6시간`, "R-02 P-58 …"로 시작하는 이름 여덟, "R-02 P-45 SPY의 받아 둔 종가가 없으면 나머지가 최신이어도 받는다", "R-31 P-58 WHEN_STALE …"로 시작하는 이름 둘, "R-15 P-76 받은 기간이 하나도 없으면 받는다".
- 묶음 주석 셋의 요구사항 번호와 Plan 번호는 위 두 표로 바꾼다. 바뀐 뒤의 줄은 아래와 같다. 시장 분위기 R-55는 저장의 테스트라 R-23이다(D-08과 같다).
  - MarketDataRepositoryImplTest `// 버전업-006: 받은 기간 (R-48, R-55, R-56, R-109, R-143, P-75)` → `// 시장 분위기 버전업-006: 받은 기간 (R-20, R-23, R-24, R-13, R-15, P-29)`
  - FetchFreshnessTest `// 버전업-006: 받은 기간 (R-109, R-143, P-76)` → `// 시장 분위기 버전업-006: 받은 기간 (R-13, R-15, P-30)`
  - MarketDataRefresherTest `// 버전업-006: 받은 기간 (R-20, R-60, R-115, R-143, P-76)` → `// 시장 분위기 버전업-006: 받은 기간 (R-02, R-31, R-05, R-15, P-30)`
- 시장 분위기의 버전을 가리키는 꼬리표는 앞에 "시장 분위기 "를 붙인다. 시장 데이터에는 버전업이 아직 없어 이 기능의 버전으로 읽히지 않게 하려는 것이다. 위의 셋 말고 둘이다: RefreshMarketDataUseCaseTest의 `// 버전업-006 단위 1: 받은 기간` → `// 시장 분위기 버전업-006 단위 1: 받은 기간`, MarketDataRefresherProgressTest의 맨 위 주석 끝 `(버전업-004 단위 2)` → `(시장 분위기 버전업-004 단위 2)`.
- 고친 뒤 시장 데이터의 테스트 폴더(`feature/marketdata`)에서 `P-[0-9]+`와 `버전업-0`을 찾아, 남은 Plan 번호가 모두 시장 데이터 Plan의 번호(P-22, P-23, P-25, P-26, P-28, P-29, P-30)이고 버전 꼬리표가 모두 "시장 분위기 "로 시작하는지 본다. 위에 적지 않은 곳이 나오면 같은 표로 바꾸고 DECISION에 적는다.

- 시험용 규칙: 지금 시장 분위기의 시험용 규칙(MoodTestData.RULES. 섹터를 QQQ, SMH, XLK로 줄임)과 같은 대상을 가진 시장 데이터의 시험용 규칙(DefaultMarketDataRules에서 섹터를 같은 셋으로 줄인 것)을 두고, 받기 테스트는 그것을 쓴다. 시장 분위기의 시험용 규칙의 대상은 그것과 같은 것을 가리킨다.
- 가짜와 테스트 데이터: FakeMarketDataRepository, FakeClock, SchedulerClock, DEFAULT_PACING과 시장 데이터의 규칙 가짜는 시장 데이터의 테스트 패키지에 둔다. 시장 데이터의 테스트는 시장 분위기의 운영 코드를 가져오지 않는다(테스트에서도 의존 방향을 지킨다). 값을 만드는 테스트 데이터(데이터 A, B 등)를 어떻게 나눌지는 CLI가 정하고 DECISION으로 적는다.
- 나눠 옮기는 파일
  - MarketMoodExposedUseCaseTest: R-59, R-60, R-61의 테스트(청, 조건, 받는 중이 풀림)는 시장 데이터로 옮기고 R-30, R-31, R-32로 바꾼다. R-58, R-81, R-23(계산 디스패처)의 테스트는 시장 분위기에 남긴다.
  - MoodRulesTest: "R-30 전체 시장과 섹터 열셋…"(→ R-07), "R-30 기본 규칙의 장 마감 여유 시간은 30분이다"(→ R-13), "R-41 …" 셋(→ R-12)은 시장 데이터의 규칙 테스트로 옮겨 DefaultMarketDataRules와 MarketDataRules로 확인한다. 기대 값은 그대로다(시리즈마다 받는 기간 스무 개와 그 차례, FRED 6년, 대상의 받는 기간이 1이면 종가 열넷이 모두 1). R-100, R-102, R-71의 테스트는 시장 분위기에 남기고 기대 값을 바꾸지 않는다(채권 신호와 매매 판단의 시리즈가 DefaultMarketDataRules의 것과 같다).
  - ObserveMarketDataSnapshotUseCaseTest: 대상마다·전체 시장의 기준 날짜를 보는 부분과 R-140(다른 값이면 새로 내고 같은 값이면 내지 않음)은 ObserveStoredMarketSnapshotUseCase의 테스트로도 옮긴다(아래 R-10, R-34, R-35). 시장 분위기의 테스트는 그대로 남겨 MarketDataSnapshot이 바뀌지 않았는지 본다.
  - RefreshMarketDataUseCaseTest의 "R-23 받아 둔 값이 바뀌면 판정을 다시 계산해 내보낸다"는 ObserveMoodUseCase의 테스트라 시장 분위기에 남긴다(받아 둔 값을 ObserveStoredMarketSnapshotUseCase로 넘기는 모양만 맞춤).

옮긴 테스트로 확인하는 것 (테스트의 경우와 기대 값은 그대로)
- R-01: 청으로 받기가 시작되고 끝난 뒤 돌아옴(MarketMoodExposedUseCaseTest, MarketDataRefresherTest), 키가 모두 쓸 수 있음으로 바뀌면 받음(MarketDataRefresherTest)
- R-02: "받아야 할 때"의 조건 넷과 시계가 뒤로 간 때(MarketDataRefresherTest, MarketDataRefresherBatchTest, FetchFreshnessTest)
- R-03, R-06: 겹쳐 시작하지 않음(기다리는 동안 포함), 화면을 벗어나거나 청한 쪽이 그만둬도 끝까지 받음(MarketDataRefresherTest, MarketDataRefresherBatchTest)
- R-04: 받을 ETF만 묶음, SPY가 첫 묶음, 7종목씩, 묶음 사이 65초, 첫 묶음도 앞선 요청으로부터 65초, 받을 ETF가 없으면 요청도 기다림도 없음, 모두 받아야 끝남, 보낸 때를 적고 읽음(RefreshMarketDataUseCaseTest, MarketDataRefresherBatchTest, MarketDataRepositoryImplTest)
- R-05: 다음 날마다의 장 마감(MarketCloseTimesTest), WHEN_STALE일 때만 받고 겹쳐 시작하지 않음(MarketDataRefresherTest)
- R-09, R-12, R-13, R-14, R-15, R-16: 장이 끝나지 않은 날 거르기, 시작 날짜, 최신 판정, 받는 것, 받은 기간, 받을 차례인 ETF(RefreshMarketDataUseCaseTest, FetchFreshnessTest, MarketCloseTimesTest, MarketDataRefresherProgressTest, MarketDataRepositoryImplTest)
- R-11, R-17의 읽을 수 없는 응답: MarketResponseMapperTest
- R-17의 10초 제한과 저장하지 못함, R-18, R-19: RefreshMarketDataUseCaseTest
- R-20, R-22, R-23, R-24, R-26: MarketDataRepositoryImplTest, MarketDataRepositoryImplFetchTest, RefreshMarketDataUseCaseTest, MarketDataRefresherTest
- R-25: MarketDataRefresherTest
- R-27, R-29: core의 ApiKeyInterceptorTest(옮기지 않음)
- R-28: MarketDataRefresherTest
- R-30, R-31, R-32, R-33, R-36(받는 중, ETF마다, 기다림과 아직 보내지 않은 수, 가장 최근 실패): MarketMoodExposedUseCaseTest에서 옮긴 것, MarketDataRefresherTest, MarketDataRefresherProgressTest, RefreshMarketDataUseCaseTest
- R-35의 출처마다 키: ObserveSourceKeysUseCaseTest
- R-31의 기다리지 않는 청: 지금 `onScreenShown()`을 부르는 테스트는 `start(RefreshCondition.WHEN_STALE)`을 부르게 바꾸고 기대 값은 그대로다.

뜻이 바뀌는 테스트
- R-17 (Specify Q-03): RefreshMarketDataUseCaseTest의 "R-42 모두 성공했는데 SPY 종가가 모자라 판정을 낼 수 없으면 OTHER이고 받은 때와 함께 저장한다"를 바꾼다. Given 출처가 SPY 종가를 최근 69 거래일만 주고 나머지는 데이터 A / When 받기 / Then 결과는 Success이고, 받은 값이 모두 저장되며 받은 때는 모두 받기를 시작한 때다. 이름도 결과에 맞게 고친다.
- R-17 (Specify Q-03): 같은 파일의 "R-42 R-109 출처가 DFII10 없이 돌려주면 OTHER이고…"를 바꾼다. Given 출처가 FRED를 `DFII10` 없이 성공으로 돌려줌 / When 받기 / Then 결과는 Success이고, 받은 값과 받은 때는 저장되며 `DFII10`의 받은 때는 그대로(없음)다. 지금 OTHER였던 까닭은 판정을 낼 수 없어서였다.
- R-02 (Specify Q-04): MarketDataRefresherTest의 "R-20 판정을 낼 수 없으면 1시간 전에 받았어도 받는다", "R-20 P-45 SPY를 빼 판정이 없으면 나머지가 최신이어도 받는다", "R-60 WHEN_STALE 판정을 낼 수 없으면 1시간 전에 성공했어도 받는다", "R-20 받아 둔 값에 매매 판단의 시리즈가 없으면 1시간 전에 받았어도 받는다"는 판정 조건을 뺀 뒤에도 다른 조건(SPY의 받아 둔 종가가 없어 최신이 아님, FRED 시리즈의 받은 때가 없음)으로 받으므로 기대 값은 그대로다. 이름의 까닭만 그 조건으로 고친다. 판정 조건 하나로만 받던 테스트가 더 있으면 기대 값을 "받지 않는다"로 바꾸고 DECISION에 그 테스트를 적는다.
- 위 다섯 말고 기대 값을 바꿔야 통과하는 테스트가 나오면 바꾸지 말고 SPEC-ISSUE로 적는다.

새 테스트
- R-02 (Specify Q-04): Given 키 둘 다 쓸 수 있음, 대상 넷(시험용 규칙)의 받아 둔 종가가 있고 모두 가장 최근 장 마감 뒤에 받았으며 받은 기간이 규칙과 같음, SPY의 받아 둔 종가는 최근 69 거래일뿐(판정을 낼 수 없음), FRED 여섯은 1시간 전에 받았고 받은 기간이 규칙과 같음 / When WHEN_STALE로 청 / Then SKIPPED이고 출처에 요청하지 않는다. 같은 Given / When `start(WHEN_STALE)` / Then 받기가 시작되지 않는다(받는 중이 되지 않음).
- R-02 경계: 위 Given에서 FRED를 6시간 1분 전에 받음 / When WHEN_STALE로 청 / Then REFRESHED.
- R-10, R-35 (ObserveStoredMarketSnapshotUseCase): Given 데이터 B를 받아 둠 / When 첫 값 / Then `values`는 받아 둔 값 그대로, `targetAsOfDates`는 대상마다 그 종가의 마지막 날, `broadMarketAsOfDate`는 SPY의 마지막 날, `rules`는 규칙 저장소가 내준 것. Given SPY가 없음 / Then `broadMarketAsOfDate`는 null, SPY의 대상은 `targetAsOfDates`에 없고 나머지 대상은 있다. Given 받아 둔 값이 없음 / Then `values`와 `targetAsOfDates`가 비고 `broadMarketAsOfDate`는 null. Given 받기 관리자나 화면 없이 가짜 저장소만 / Then 받아 둔 값으로 낸다. (지금 ObserveMarketDataSnapshotUseCaseTest의 같은 경우의 기대 날짜와 같다)
- R-34: Given 데이터 A를 받아 둔 채 모으는 중 / When 다른 값을 저장 / Then 새 값을 한 번 낸다. When 같은 값을 다시 저장 / Then 내지 않는다.
- R-36 (Specify Q-06): Given 새로 만든 받기 관리자 / Then 첫 받기 상태의 `hasFinishedRefresh`는 거짓. When 성공으로 끝나는 받기 / Then 끝난 뒤 참. Given 새 받기 관리자 / When 연결 안 됨으로 끝나는 받기 / Then 끝난 뒤 참이고 `lastFailure`는 NO_CONNECTION. Given 한 번 끝난 뒤 / When 다음 받기를 시작해 받는 중 / Then 받는 중인 동안에도 참이고, 전체 시장의 값을 받음·받을 차례인 ETF·아직 보내지 않은 수는 지금처럼 비워진다. Given 청이 SKIPPED로 끝남(받기를 시작하지 않음) / Then 거짓 그대로.
- R-36의 쓰는 쪽 (MoodStatus, 시장 분위기 Specify Q-73): Given 키 모두 AVAILABLE, 한 벌이 Ready(판정 없음), 받는 중 아님, 가장 최근 실패 없음, `hasFinishedRefresh` 참 / When MoodStatus.of / Then FAILED. 같은 Given에서 `hasFinishedRefresh` 거짓 / Then LOADING. 받는 중이면 `hasFinishedRefresh`와 상관없이 LOADING. 가장 최근 실패가 있고 받는 중 아님 / Then FAILED(지금과 같음).
- R-36의 쓰는 쪽 (MarketMoodViewModel): Given 키 둘 다 쓸 수 있음, 받아 둔 값 없음, 출처가 SPY 종가를 최근 69 거래일만 주고 나머지는 데이터 A / When 화면이 보이게 되어 받기가 끝남 / Then 본문은 받지 못함이고 그 글은 그 밖의 글("잠시 뒤 다시 해 주세요.")이다. 받기 전(화면이 보이기 전) 받아 둔 값이 없을 때의 본문은 지금처럼 받는 중이다.
- R-31 (새로 고침): Given 판정이 보이는 첫 화면, 키 둘 다 쓸 수 있음 / When 새로 고침 / Then 받기가 시작된다(받는 중). Given 키 하나가 MISSING / When 새로 고침 / Then 받기가 시작되지 않는다.

**확인 기준**
- 테스트 통과(경계 검사 `architecture/LayerBoundaryTest` 포함), 컴파일 오류 없음
- `feature/marketdata`의 운영 코드에 `com.hak.hakbanggul.feature.`로 시작하는 다른 기능의 가져오기가 없음

## 3. 수동 확인

- R-05 (작업을 새 이름으로 넣고 잇기): Given 이 버전을 덮어 깔고 앱을 한 번 연 날 / When 그날 미국 장 마감(한국 시간 다음 날 아침 5~6시)이 지나도록 앱을 열지 않았다가 다음 날 아침 앱을 연다 / Then 기다림 띠와 섹터 줄의 "받는 중" 없이 새 기준 날짜의 판정이 바로 보인다(날짜가 바뀌어야 볼 수 있다)
- R-20 (앱을 이 버전으로 바꾼 뒤에도 남아 있음): Given 그날 이미 값을 다 받은 앱 / When 이 버전을 덮어 깔고 연다 / Then 판정이 받아 둔 값으로 바로 보이고, 기다림 띠와 섹터 줄의 "받는 중"이 나오지 않으며, 새로 고침을 눌러도 몇 초 안에 끝난다
- R-21: Given 판정이 보이는 앱 / When 설정에서 FRED 키를 지웠다가 다시 저장하고 첫 화면으로 돌아온다 / Then 키를 지운 동안은 키 안내 카드이고, 다시 저장하면 받아 둔 값으로 판정이 바로 보인다
- R-30 (화면과 위젯에서 받는 것이 전과 같음): Given 판정이 보이는 앱과 홈 화면의 위젯 / When 비행기 모드에서 첫 화면의 새로 고침을 누르고, 비행기 모드를 끈 뒤 다시 누르고, 위젯의 새로 고침을 누른다 / Then 비행기 모드에서는 안내 띠 "새 값을 받지 못했습니다"가 보이고, 끈 뒤 새로 고침하면 띠가 사라지며, 위젯의 새로 고침도 진행 표시 뒤 끝난다