기능: 시장 데이터
변경: 신규 개발 (CS-009)

## DECISION

### D-01 (전달 1) 새 용어의 영어 이름과 주석
단위 1(P-01). tasks.md가 적은 용어 "이 기능의 규칙", "이 기능의 기본 규칙"은 저장소의 다른 용어(시장 분위기의 "기본 규칙" = DefaultMoodRules)와 섞이지 않게 `// 용어: 시장 데이터의 규칙`(MarketDataRules), `// 용어: 시장 데이터의 기본 규칙`(DefaultMarketDataRules)로 적었다. `// 용어: 시장 데이터`는 MarketDataRules.kt의 맨 위(MarketDataRules 선언 위)에 두었다. FredSeriesRule은 `// 용어: FRED 시리즈의 받는 규칙`, StoredMarketSnapshot은 `// 용어: 받아 둔 값과 기준 날짜`다.
MoodRules에서 빠진 필드에 붙어 있던 `// 용어: 받는 기간`, `// 용어: 여유 시간`은 같은 뜻의 MarketDataRules 필드(closeFetchYears, closeGraceMinutes)로 옮겼다. 한 용어에 이름 하나를 지키고, 그 용어를 처음 선언하는 곳이 이제 시장 데이터라서다.

### D-02 (전달 1) ObserveMarketDataSnapshotUseCase가 FRED 시리즈마다의 날을 내는 시리즈
단위 1(P-03, P-31). 지금까지 `seriesDates`는 MoodRules.fetchYearsBySeries()의 FRED·DAILY_VALUE 시리즈로 냈는데, 지시대로 그 함수를 MoodRules에서 뺐다. 그래서 같은 시리즈와 같은 차례(장세의 시리즈 항목 → 실질금리 → 10년물 → 기준금리 → 소비자물가, 시리즈 ID가 같으면 처음 것)를 MoodRules에서 직접 모으는 private 함수 `judgedSeries`를 ObserveMarketDataSnapshotUseCase 안에 두었다. MarketDataRules의 fetchYearsBySeries를 쓰지 않은 까닭은, 이 값이 "판정이 쓰는 시리즈의 날"이라 시장 분위기의 규칙에서 내는 것이 맞고, 받는 규칙과 판정 규칙이 달라져도 화면의 날짜가 판정과 어긋나지 않게 하려는 것이다. 모델 MarketDataSnapshot과 값은 그대로다(기존 테스트 통과).

### D-03 (전달 1) MarketDataRefresher.start의 모양
단위 1(P-05, P-06). `start(condition)`은 앱 범위에서 코루틴을 띄워 바로 돌아오고, 그 안에서 받는 중이면 조건을 따지지 않고 끝내며, 아니면 조건(meets)을 따져 맞을 때 `refresh()`로 시작한다. 받는 중에 조건을 따지는 일(키·저장소 읽기)을 하지 않으려고 먼저 받는 중인지 본다. 조건을 따지는 사이 다른 받기가 시작되면 `refresh()`(startOrJoin)가 겹쳐 시작하지 않으므로 겹치지 않는 것은 그대로다.

### D-04 (전달 1) 테스트 데이터와 가짜를 나눈 법
테스트 지시(가짜와 테스트 데이터). 시장 데이터의 테스트 패키지에 둘을 두었다.
- MarketDataTestData: 데이터 A, B, Builder, 날짜 함수(START, END, date, weekdays, weekdaysEndingAt), 시리즈 ID 상수, 시험용 규칙 RULES(DefaultMarketDataRules에서 섹터를 QQQ, SMH, XLK로 줄인 것).
- MarketDataFakes.kt(옛 MarketMoodFakes.kt를 옮김): FakeMarketDataRepository, FakeMarketDataRulesRepository, FakeClock, SchedulerClock, DEFAULT_PACING, 그리고 가짜 저장소로 ObserveStoredMarketSnapshotUseCase를 만드는 확장 함수 `observeStoredSnapshot(rulesRepository, dispatcher)`.
시장 분위기의 MoodTestData는 판정용(시험용 MoodRules, withMainWindow 등, valuesForScores, closesForScores)만 갖고, 데이터 A, B와 날짜는 MarketDataTestData의 것을 그대로 내준다(같은 데이터를 두 곳에 두지 않으려고). MoodTestData.RULES의 대상은 MarketDataTestData.RULES의 대상을 가리킨다. FakeMoodRulesRepository는 시장 분위기의 MarketMoodFakes.kt에 남겼다.
`observeStoredSnapshot`의 디스패처 기본값은 Dispatchers.Unconfined다(받아 둔 값의 Flow를 직접 받던 때와 같은 때에 값을 내게). 계산 디스패처를 붙잡아 두고 값 둘을 잇달아 저장하는 ObserveMarketOverviewUseCaseTest만, 운영처럼 바깥과 같은 디스패처를 넘겼다(다른 디스패처면 안쪽이 두 값을 다 넘겨 conflate 시험이 운영과 다르게 돈다).

### D-05 (전달 1) 받기가 끝난 뒤의 RefreshState를 통째로 견주던 테스트
테스트 지시(옮기는 법), P-33. 새 값 hasFinishedRefresh 때문에 받기가 끝난 뒤의 상태는 늘 hasFinishedRefresh = true다. 받기가 끝난 뒤 RefreshState를 통째로 견주던 테스트 넷은 기대 값을 바꾸지 않고, 견줄 때 그 새 값만 빼고 견주게 했다(그 값은 R-36의 새 테스트가 본다).
- MarketDataRefresherBatchTest: "R-33 FRED와 첫 묶음이 저장되면 받는 중인 채 참이 되고 끝나면 거짓이다", "R-33 첫 묶음이 한도 넘음이면 받는 동안 계속 거짓이고 끝나면 RATE_LIMITED"(있던 `basic()`으로 견줌)
- MarketDataExposedUseCaseTest: "R-32 화면에서 시작한 받기가 끝나면 받는 중이 풀린다", "R-32 청으로 시작한 받기가 실패로 끝나면…", "R-32 청으로 시작한 받기가 성공으로 끝나면…"(`beforeFinished()`로 견줌)

### D-06 (전달 1) 시장 데이터 테스트에서 판정으로 확인하던 곳
테스트 지시(가짜와 테스트 데이터: 시장 데이터의 테스트는 시장 분위기의 운영 코드를 가져오지 않음). MarketDataRefresherBatchTest "R-33 FRED와 첫 묶음이 저장되면…"은 "그때의 판정은 새로 받은 SPY로 낸 것이다"를 ObserveMoodUseCase로 확인했다. 시장 데이터에서 판정을 쓸 수 없으므로 "그때 받아 둔 값에 새로 받은 SPY(2026-11-23 99.0)가 들어 있다"로 확인하게 바꿨다. 판정이 받아 둔 값으로 나오는 것은 시장 분위기의 테스트(MarketMoodExposedUseCaseTest의 R-23 등)가 본다.

### D-07 (전달 1) 남는 MoodRulesTest R-71에서 뺀 두 줄
테스트 지시(나눠 옮기는 파일: MoodRulesTest). "R-71 기본 규칙의 매매 판단 값"은 시장 분위기에 남기고 기대 값을 바꾸지 않았지만, 지시대로 ValuationRules에서 뺀 priceFetchYears(14), realYieldFetchYears(11)를 보던 두 줄은 지웠다(필드가 없다). 같은 값은 MarketDataRulesTest의 "R-12 기본 규칙의 시리즈마다 받는 기간은 스무 개이고 이 순서다"가 본다.

### D-08 (전달 1) 받기 테스트의 이름 번호에서 표가 둘로 적은 R-55
테스트 지시(옮기는 법) 표의 "R-55 → R-06, R-23". 테스트마다 뜻에 맞춰 하나로 바꿨다: 받기 관리자의 테스트(MarketDataRefresherTest, MarketDataRefresherBatchTest의 "부른 쪽/청한 쪽이 취소되어도 끝까지")는 R-06, 저장의 테스트(MarketDataRepositoryImplTest의 트랜잭션, RefreshMarketDataUseCaseTest의 "첫 묶음만 저장된 뒤 다시 받으면")는 R-23. 이름의 번호 말고 `// R-NN` 섹션 주석의 번호도 같은 표로 바꿨다.

### D-09 (전달 1) "판정 조건 하나로만 받던 테스트"
테스트 지시(뜻이 바뀌는 테스트, R-02). 판정 조건을 뺀 뒤 기대 값을 바꿔야 하는 테스트는 없었다. tasks.md가 적은 넷은 이름의 까닭만 고쳤다: "R-02 SPY의 받아 둔 종가가 없으면 1시간 전에 받았어도 받는다", "R-02 P-45 SPY의 받아 둔 종가가 없으면 나머지가 최신이어도 받는다", "R-31 WHEN_STALE SPY의 받아 둔 종가가 없으면 1시간 전에 성공했어도 받는다", "R-02 받아 둔 값에 매매 판단의 시리즈가 없어 그 받은 때가 없으면 1시간 전에 받았어도 받는다". "R-03 받는 중에는 refresh와 onScreenShown이…"는 onScreenShown을 지워 "refresh와 start가"로 고쳤다.

### D-10 (전달 1) ObserveSourceKeysUseCaseTest의 경우를 시장 데이터의 규칙으로 옮김
테스트 지시(옮기는 법). 이 테스트는 "장세 항목에서 FRED 묶음을 빼도 매매 판단의 FRED 시리즈가 있으면 두 출처"를 MoodRules의 regime을 고쳐 만들었다. MarketDataRules에는 장세가 없으므로 fredSeries에서 장세의 채권 신호 시리즈(T10Y2Y, BAMLH0A0HYM2)를 빼는 것으로 같은 경우를 만들었다. 기대 값(TWELVE_DATA, FRED 순서, 둘 다 AVAILABLE)은 그대로다.

### D-11 (전달 1) 옮긴 파일의 낡은 주석 고침
P-01은 옮긴 클래스의 주석을 바꾸지 말라고 하지만, 옮긴 뒤 틀린 것을 가리키게 된 주석은 고쳤다: FetchPacing("MoodRules에 두지 않는다" → 규칙(MarketDataRules)), MarketDataRepository·RefreshMarketDataUseCase·MarketDataRefresher("시장 분위기 안에서만" → "시장 데이터 안에서만"), RefreshCondition.WHEN_STALE(판정 조건을 빼고 짧게 받은 FRED 시리즈를 더함), ObserveSourceKeysUseCase(쓰는 출처의 설명), DefaultMoodRules("대상을 더할 때는 여기에" → DefaultMarketDataRules에). 내놓는 것 목록은 지시(P-04)대로 양쪽 UseCase 주석을 고쳤다.

### D-12 (전달 1) 새 테스트를 둔 곳
- R-02(Specify Q-04), R-36(받기 관리자): MarketDataRefresherTest 끝
- R-10, R-34, R-35: 새 파일 ObserveStoredMarketSnapshotUseCaseTest
- R-30, R-31, R-32(MarketMoodExposedUseCaseTest에서 옮김): 새 파일 MarketDataExposedUseCaseTest
- R-07, R-12, R-13(MoodRulesTest에서 옮김): 새 파일 MarketDataRulesTest. 지시의 경우에 더해 series(id)와 같은 시리즈 ID가 둘일 때의 경우를 넣었다(지시의 함수 설명을 확인).
- R-36의 쓰는 쪽: MoodStatusTest, MarketMoodViewModelTest. R-31(새로 고침): MarketMoodViewModelTest
- RefreshMarketDataUseCaseTest의 "R-23 받아 둔 값이 바뀌면 판정을 다시 계산해 내보낸다": MarketMoodExposedUseCaseTest로 옮김(받아 둔 값은 ObserveStoredMarketSnapshotUseCase로 넘김)

### D-17 (전달 2) 전달 2의 고침
단위 1(D-16, D-14). 전달 2에서 더한 번호 표의 두 행대로, 시장 분위기의 번호가 그대로 남아 있던 이름 다섯과 그 `// R-NN` 섹션 주석만 바꿨다: ObserveSourceKeysUseCaseTest의 R-15 → R-35, MarketDataRefresherTest의 "R-21 받는 중이 아니면 refresh로…" → R-31, "R-28 연결 안 됨으로 끝난 뒤 refresh로…" → R-31, "R-47 실패 뒤 성공하면…" → R-36, RefreshMarketDataUseCaseTest의 "R-09 R-72 미국 동부 오후 3시 59분에도…" → "R-09 R-08". 전달 1에서 이미 시장 데이터 번호로 바꾼 이름(R-53에서 온 R-28, R-143에서 온 R-15 등)은 그대로 두었다. 주석 둘은 지시대로 `core/ui`의 TargetNames 위(DefaultMoodRules → DefaultMarketDataRules)와 DefaultMarketDataRules 위(화면의 TargetLabels → `core/ui`의 TargetNames)를 고쳤다. 테스트 866개 통과(경계 검사 LayerBoundaryTest 5개 포함), 컴파일 오류 없음.

### D-18 (전달 3) 전달 3의 고침
단위 1(D-16, 테스트 지시 > 옮기는 법의 "남은 옛 번호와 꼬리표"). 운영 코드는 고치지 않았다. 지시에 적힌 테스트 파일 일곱(RefreshMarketDataUseCaseTest, MarketDataRefresherTest, MarketDataRefresherBatchTest, MarketDataRefresherProgressTest, FetchFreshnessTest, MarketCloseTimesTest, MarketDataRepositoryImplTest)의 이름과 주석만 고쳤다: Plan 번호를 표대로 바꿈(P-44→P-22, P-45→P-23, P-57→P-25, P-58→P-26, P-62→P-28, P-75→P-29, P-76→P-30), 묶음 주석 셋을 지시에 적힌 줄로 바꿈, 버전 꼬리표 다섯 앞에 "시장 분위기 "를 붙임. 고친 뒤 `feature/marketdata` 테스트 폴더에서 `P-[0-9]+`와 `버전업-0`을 찾아, Plan 번호가 모두 P-22, P-23, P-25, P-26, P-28, P-29, P-30 가운데 하나이고 버전 꼬리표가 모두 "시장 분위기 "로 시작하는 것을 확인했다. 지시에 적히지 않은 곳은 나오지 않았다. 테스트 866개 통과(경계 검사 LayerBoundaryTest 5개 포함), 컴파일 오류 없음.

## BACKLOG

### D-13 (전달 1) 다른 기능의 테스트가 MarketDataRefresher를 직접 조립함
홈 화면 위젯(WidgetTestFixture), 항목 차트(ItemDetailViewModelTest), 시장 분위기(MarketMoodViewModelTest, DetailViewModelsTest, ObserveMoodStatusUseCaseTest)의 테스트가 시장 데이터 안쪽의 MarketDataRefresher, RefreshMarketDataUseCase, FetchFreshness를 직접 만들고 `refresh()`를 부른다. 운영 코드는 내놓는 UseCase만 쓰지만, 테스트가 안쪽 생성자에 매여 있어 시장 데이터의 안쪽을 바꾸면 다른 기능의 테스트가 함께 깨진다. 시장 데이터의 테스트 패키지에 RequestRefreshUseCase와 ObserveRefreshStateUseCase를 한 번에 만들어 주는 테스트 조립 도우미를 두고 다른 기능의 테스트가 그것을 쓰게 하면 좋다. 고칠 곳: app/src/test/.../feature/marketdata/domain(도우미), homewidget/domain/WidgetTestFixture, itemchart/presentation/ItemDetailViewModelTest, marketmood/presentation·domain의 테스트.

### D-14 (전달 1) 대상의 목록과 대상의 화면 이름이 두 기능에 나뉨
대상(ID와 티커)은 이제 DefaultMarketDataRules에 있고, 대상의 화면 이름은 시장 분위기의 TargetLabels와 strings.xml에 있다. 대상을 더하면 두 기능을 함께 고쳐야 하고, 한쪽만 고치면 이름 없는 대상이 생긴다(TargetNamesTest가 기본 규칙의 대상 열넷의 이름을 보긴 한다). 대상 이름을 어느 기능이 가질지 정하면 좋다. 고칠 곳: feature/marketmood/presentation/TargetLabels, feature/marketdata/domain/DefaultMarketDataRules.

## SPEC-ISSUE

### D-15 (전달 1) 전달 기록 표가 비어 있음
tasks.md 머리말의 전달 기록 표에 줄이 없다(상태도 "작성 중"). decisions.md의 "(전달 N)"에 쓸 번호가 없어 이 변경의 첫 전달로 보고 1을 적었다.

### D-16 (전달 1) 요구사항 번호 표에 없는 번호가 옮긴 테스트에 있음
테스트 지시(옮기는 법)의 표에 시장 분위기의 R-15, R-21, R-28, R-47, R-72가 없다. 이 번호는 시장 분위기에 남는 테스트가 아니라 시장 데이터로 옮긴 테스트에 붙어 있다(ObserveSourceKeysUseCaseTest의 R-15, MarketDataRefresherTest의 R-21·R-28·R-47, RefreshMarketDataUseCaseTest의 "R-09 R-72"). 지시("표에 없는 번호는 그대로 둔다")대로 그대로 두었으나, 시장 데이터에도 R-15(받은 기간), R-21, R-28이 따로 있어 같은 번호가 다른 뜻으로 읽힌다. 어느 시장 데이터 번호로 바꿀지 정해 주면 이름을 고친다(예상: R-15 → R-35, R-21·R-28 → R-31, R-47 → R-32).
