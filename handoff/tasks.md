# Tasks: 홈 화면 위젯 버전업-002

기능: 홈 화면 위젯
변경: 버전업-002 (CS-005)
기준 Plan: 3.0.0
상태: 구현 중

| 전달 | 날짜 | 이유 |
|---|---|---|
| 1 | 2026-11-27 | 최초 전달 |

## 1. 개요
홈 화면 위젯은 앱을 열지 않고 홈 화면에서 전체 시장의 지금 장세와 매매 판단, 기준 날짜를 보여 주고, 위젯이 놓여 있는 동안 앱을 열지 않아도 값이 새로 받아지게 하는 기능이다.
시장 분위기가 받기 한 번을 묶음으로 나눠(FRED 한 번, Twelve Data 묶음마다) 받는 즉시 저장하게 되어, 받는 도중에도 판정이 바뀐다. 그래서 이번에는 위젯이 받는 도중의 중간 판정(새 FRED와 옛 SPY 등)을 보이지 않고, 그 받기에서 전체 시장의 값(`RefreshState.broadMarketReceived`)을 받은 때 한 번 바뀌게 한다. 새로 고침의 진행 표시도 그때 멈춘다. 위젯은 전체 시장의 값만 보이므로 섹터를 받는 1분 남짓을 기다리지 않는다.
바꾸지 않는 것: 시장 분위기와 설정의 코드(`feature/marketmood`, `feature/settings`), `core`, 앱 맨 위 패키지(HakBanGgulApp, MainActivity, AppNavHost), 위젯의 모양·문구·테마·그림·위젯 정보·미리 보기, HomeWidgetUiState, HomeWidgetStateHolder, HomeWidgetUpdater, WidgetRefreshWorker, RefreshWidgetAction, Receiver들, 약 6시간마다 받기와 1분 규칙(1분은 시장 분위기가 따진다). 있던 테스트는 지우거나 줄이지 않는다. 생성자가 바뀌어 테스트 데이터를 고치는 것은 된다(단위 2).

## 2. 구현 단위

### 단위 1: 받는 동안 판정을 그대로 두기

**만들거나 고칠 것**
- 수정 ObserveWidgetStateUseCase (feature/homewidget/domain)
- 수정 WidgetTestFixture, ObserveWidgetStateUseCaseTest (`app/src/test/java/com/hak/hakbanggul/feature/homewidget/domain/`)
- 수정 HomeWidgetStateHolderTest (`app/src/test/java/com/hak/hakbanggul/feature/homewidget/presentation/`)

**지시**
- 새 용어는 없다. 전체 시장의 값을 받음은 있는 이름 `broadMarketReceived`(시장 분위기의 `RefreshState`)를 쓴다.
- ObserveWidgetStateUseCase는 `ObserveRefreshStateUseCase()`에서 `isRefreshing`과 함께 `broadMarketReceived`도 받는다. 생성자와 밖에 내놓는 것(`invoke(): Flow<WidgetState>`)은 그대로다. (R-36, P-20)
- 표를 고를 때 쓰는 판정은 판정 Flow의 지금 값이 아니라 "고르는 판정"이다. (R-17, R-19, P-20)
  - 받는 중이 아니거나(`isRefreshing` 거짓) `broadMarketReceived`가 참이면, 고르는 판정을 그때의 판정으로 바꾼다.
  - 받는 중이고 `broadMarketReceived`가 거짓인 동안에는, 판정 Flow가 새 값을 내도 고르는 판정을 바꾸지 않는다. 그 받기 전(받는 중이 아니던 때)이나 전체 시장의 값을 받은 뒤에 마지막으로 본 판정을 그대로 쓴다.
  - 처음 모으기 시작한 때의 첫 값은 그때의 판정을 고르는 판정으로 삼는다(받는 중이어도). 처음 내주는 값은 지금처럼 표대로다. (R-16, P-04)
  - 판정을 읽다 예외가 나 판정이 없는 것으로 본 값(null)도 같은 규칙을 따른다. (R-29)
- 키의 상태는 그대로 두지 않는다. 받는 중이어도 키의 상태가 바뀌면 바로 표에 넣는다(키 안내가 먼저). 키가 돌아와 판정을 고를 때는 고르는 판정을 쓴다. (R-18, Q-16)
- "고르는 판정이 없는데(null) 받는 중이면 전에 내준 것을 그대로 둔다"(P-04), 받지 못함을 0.5초 미루기, 버튼의 상태 고르기, `distinctUntilChanged`는 지금 그대로다. 지금 코드의 `input.mood == null` 자리를 고르는 판정이 null인지로 바꾸는 것이다. (R-19, P-04)
- 이 단위에서 WidgetRefreshCoordinator는 고치지 않는다.

**테스트 데이터에 더할 것** (WidgetTestFixture. 이름은 CLI가 정한다)
- 나눠 받기를 테스트가 정할 수 있게 한다: `start()` 전에 바꿀 수 있는 나눠 받기 값. 기본은 지금처럼 `DEFAULT_PACING`(한 묶음 7, 65초, 10초)이라 있던 테스트는 그대로다. 묶음 둘을 볼 때는 "두 개씩" `FetchPacing(2, 65.seconds, 10.seconds)`를 쓴다.
  - 시험용 규칙의 ETF는 넷이고 받는 순서는 SPY, QQQ, SMH, XLK다. 넷 모두 받으면 두 개씩으로 묶음은 [SPY, QQQ], [SMH, XLK]이고, 첫 묶음은 0초, 둘째 묶음은 65초에 보낸다(시작한 때·마지막으로 보낸 때가 없는 지금 테스트 데이터에서). 한 번 받기에 fetch는 FRED까지 3번이다.
- 묶음 하나만 붙잡기: Twelve Data 요청 가운데 그 시리즈 ID가 든 것만 테스트가 풀어 줄 때까지 돌아오지 않고, 나머지 요청(FRED, 다른 묶음)은 `repository.remote`에서 곧바로 답한다.
- 묶음 하나만 실패시키기: Twelve Data 요청 가운데 그 시리즈 ID가 든 것만 `FetchResult.Failure(NO_CONNECTION)`, 나머지는 `repository.remote`에서 답한다.
- 나쁜 출처: `repository.remote`를 `dataA().badDay("2026-11-19", "2026-11-20", "2026-11-23")`로 둔 것. FRED의 T10Y2Y, BAMLH0A0HYM2만 데이터 A와 다르다. 이것이 모두 저장되면 판정은 `ASSESSMENT_NEUTRAL` = `Assessment(NEUTRAL, 2026-11-23, MIDDLE_50, MIDDLE_50)`이다(있던 `R-30 받아 둔 값의 표시 단계가 바뀌면 이어서 나온다`와 같은 값). FRED만 저장되고 SPY는 옛 값(데이터 A)이어도 같은 판정이다. 이것이 "받는 도중의 중간 판정"이다.

**테스트 지시**
상황은 지금의 WidgetTestFixture와 같다(시계 2026-11-24T01:00:00Z 고정, 두 출처의 키 AVAILABLE, 받아 둔 값 데이터 A와 모든 시리즈의 받은 때 1시간 전, 시작한 때 없음, 시험용 규칙). 아래 "ETF 넷이 최신이 아님"은 `setFetchedAt(MoodTestData.STOCKS, null)`, 받기는 `refresher.refresh()`로 시작한다.

ObserveWidgetStateUseCase
- R-17, R-19 (전체 시장의 값을 받기 전에는 그대로, 받으면 섹터를 기다리지 않고 바뀜)
  - Given 두 개씩, ETF 넷이 최신이 아님, 나쁜 출처, SPY가 든 묶음을 붙잡음, 모으기 시작해 `WidgetState(ASSESSMENT_A, ENABLED)` / When 받기를 시작하고 0초에 FRED가 저장됨 / Then 받는 중이고 `broadMarketReceived`는 거짓이며, 같은 때 `ObserveMoodUseCase`로 직접 받은 판정은 NEUTRAL이다(중간 판정이 있다). 위젯의 상태는 여전히 `[WidgetState(ASSESSMENT_A, ENABLED)]` 하나다
  - When 이어서 붙잡은 묶음을 풀어 줌(0초) / Then 마지막 상태가 `WidgetState(ASSESSMENT_NEUTRAL, ENABLED)`이고, 이때 가상 시간은 0초, 받기는 아직 받는 중이다(둘째 묶음을 기다림)
  - When 이어서 받기가 끝날 때까지 돌림 / Then 받기가 65초에 끝나고, 내준 content는 처음부터 `[ASSESSMENT_A, ASSESSMENT_NEUTRAL]` 둘뿐이다
- R-17 (SPY가 최신이면 FRED를 받은 때)
  - Given 두 개씩, QQQ·SMH·XLK만 최신이 아님(SPY는 받은 때 1시간 전 그대로), 나쁜 출처, QQQ가 든 묶음을 붙잡음 / When 받기를 시작하고 0초에 FRED가 저장됨 / Then `broadMarketReceived`가 참이고 마지막 상태가 `WidgetState(ASSESSMENT_NEUTRAL, ENABLED)`, 받기는 아직 받는 중이다. 붙잡은 묶음을 풀고 끝까지 돌려도 content는 `[ASSESSMENT_A, ASSESSMENT_NEUTRAL]`이다
- R-19 (전체 시장의 값을 받지 못하면 받기가 끝날 때까지 그대로)
  - Given 두 개씩, ETF 넷이 최신이 아님, 나쁜 출처, SPY가 든 묶음만 실패 / When 받기를 시작해 64.999초까지 돌림 / Then 받는 중이고 `broadMarketReceived`는 한 번도 참이 아니며, 위젯의 content는 `[ASSESSMENT_A]`다
  - When 65초에 둘째 묶음까지 끝남 / Then 받는 중이 아니고, 마지막 상태가 `WidgetState(ASSESSMENT_NEUTRAL, ENABLED)`다(받기가 끝난 때의 판정). content는 `[ASSESSMENT_A, ASSESSMENT_NEUTRAL]`
- R-18 (받는 동안에도 키의 변화는 바로, 돌아오면 고르는 판정)
  - Given 두 개씩, ETF 넷이 최신이 아님, 나쁜 출처, SPY가 든 묶음을 붙잡음, 받기를 시작해 0초에 FRED가 저장됨 / When FRED의 키를 MISSING으로, 이어서 AVAILABLE로 바꿈(받는 중) / Then 상태가 차례로 `WidgetState(KeyGuide, DISABLED)`, `WidgetState(ASSESSMENT_A, ENABLED)`로 바로 바뀐다(돌아온 판정은 중간 판정 NEUTRAL이 아니라 A). 받기 관리자는 겹쳐 시작하지 않는다(fetch 2번 그대로)
  - When 붙잡은 묶음을 풀어 줌 / Then 마지막 상태가 `WidgetState(ASSESSMENT_NEUTRAL, ENABLED)`. 상태 전체는 `[A·ENABLED, KeyGuide·DISABLED, A·ENABLED, NEUTRAL·ENABLED]`
- R-31 (섹터의 값이 없어도 판정)
  - Given 받아 둔 값이 데이터 A에서 SMH가 통째로 빠짐 / When 첫 값 / Then `WidgetState(ASSESSMENT_A, ENABLED)`

HomeWidgetStateHolder
- R-16 (그대로 두는 동안 새로 모은 곳도 같은 것, 전체 시장의 값을 받기 전 포함)
  - Given 두 개씩, ETF 넷이 최신이 아님, 나쁜 출처, SPY가 든 묶음을 붙잡음, HomeWidgetStateHolder를 모으는 곳 하나 / When 받기를 시작해 0초에 FRED가 저장된 뒤 모으는 곳을 하나 더 만듦 / Then 두 곳의 마지막 main이 모두 `Stage(BULL, stage_bull, [11, 23], 두 줄 50 · 보통)`다
  - When 붙잡은 묶음을 풀어 줌 / Then 두 곳의 마지막 main이 모두 `Stage(NEUTRAL, stage_neutral, [11, 23], 두 줄 50 · 보통)`다

**확인 기준**
- 테스트 통과, 컴파일 오류 없음

### 단위 2: 새로 고침의 진행 표시를 전체 시장의 값을 받은 때 멈추기

**만들거나 고칠 것**
- 수정 WidgetRefreshCoordinator (feature/homewidget/domain)
- 수정 WidgetRefreshScheduler (feature/homewidget/presentation)
- 수정 WidgetTestFixture, WidgetRefreshCoordinatorTest, ObserveWidgetStateUseCaseTest (`app/src/test/java/com/hak/hakbanggul/feature/homewidget/domain/`)

**지시**
- WidgetRefreshCoordinator의 생성자에 `ObserveRefreshStateUseCase`를 더한다: `WidgetRefreshCoordinator(requestRefresh: RequestRefreshUseCase, observeRefreshState: ObserveRefreshStateUseCase)`. 밖에 내놓는 것(`isManualRefreshing: StateFlow<Boolean>`, `suspend fun request(trigger)`)은 그대로다. MANUAL 말고 다른 까닭의 동작은 그대로다. (P-21)
- MANUAL로 청할 때 (R-39, R-40, R-41, R-42, R-43, P-10, P-21)
  - 지금처럼 "눌러 받는 중"을 거짓에서 참으로 바꾼다. 이미 참이면 아무것도 하지 않고 곧바로 돌아온다.
  - 누른 때의 받기 상태가 받는 중이고 `broadMarketReceived`가 참이면: 1초 뒤에 "눌러 받는 중"을 거짓으로 돌린다. 청(`WHEN_NOT_RECENTLY_STARTED`)은 지금처럼 하고(그 받기에 합쳐진다), 받기가 끝날 때까지 기다린다. 1초와 청이 모두 끝난 뒤 돌아온다. (R-39의 마지막 문장)
  - 그 밖에는 청을 하면서 받기 상태를 지켜본다. 다음 가운데 먼저 오는 때에 "눌러 받는 중"을 거짓으로 돌린다.
    - 받기 상태가 받는 중이고 `broadMarketReceived`가 참이 된 때
    - 청이 돌아온 때. 결과가 SKIPPED면 지금처럼 1초 뒤
  - 진행 표시를 돌린 뒤에도 청은 받기가 끝날 때까지 기다렸다 돌아온다. WidgetRefreshWorker가 그때까지 앱을 살려 둬, 섹터를 다 받는다. (P-07, P-21)
  - 받기 상태를 지켜보는 일은 청이 돌아오면(또는 진행 표시를 돌리면) 그만둔다.
  - 어떻게 끝나든(실패, 예외, 취소) 지금처럼 거짓으로 돌린다. 다만 한 번의 청은 자기가 참으로 바꾼 "눌러 받는 중"만 거짓으로 돌린다. 이미 돌린 뒤 다른 누름이 다시 참으로 바꿨으면 건드리지 않는다(앞 청이 받기가 끝나 돌아오면서 뒤 누름의 1초를 끊지 않게).
- WidgetRefreshScheduler의 `requestManualRefresh()`: MANUAL 작업을 같은 이름의 작업으로 넣지 않고(`enqueueUniqueWork(..., KEEP)`) 이름 없이 넣는다(`enqueue`). 급한 작업으로 넣는 것(Android 12 이상)과 연결 조건을 붙이지 않는 것은 그대로다. 다른 함수는 고치지 않는다. (R-39, P-09, P-21)
  - 이유: 진행 표시가 멈춘 뒤에도 앞 MANUAL 작업은 섹터를 다 받을 때까지 돈다. 같은 이름에 KEEP이면 그동안 다시 누른 것이 작업으로 들어가지 않아, R-39의 "이미 받는 중이고 전체 시장의 값을 받았으면 진행 표시를 잠깐 보인다"가 되지 않는다. 겹쳐 누른 것은 WidgetRefreshCoordinator가 이미 막는다(눌러 받는 중이면 곧바로 돌아옴). 진행 표시와 비활성 버튼의 누름은 지금처럼 IgnoreWidgetClickAction이 받는다.
- 테스트 데이터: WidgetTestFixture가 WidgetRefreshCoordinator를 만들 때 `observeRefreshState`를 함께 넘긴다.

**테스트 지시**
상황은 단위 1과 같다. "누름"은 `coordinator.request(MANUAL)`을 다른 범위에서 부르는 것이다(지금의 `launchCaller`). 시간은 받기를 시작한 때(가상 시간 0)로부터 센다.

WidgetRefreshCoordinator
- R-39, R-40 (전체 시장의 값을 받은 때 풂, 청은 받기가 끝날 때까지)
  - Given 두 개씩, ETF 넷이 최신이 아님, SPY가 든 묶음을 붙잡음 / When 누름(0초) / Then 눌러 받는 중이 참이고 fetch는 2번(FRED, 첫 묶음)
  - When 붙잡은 묶음을 풀어 줌(0초) / Then 눌러 받는 중이 거짓, 청은 아직 돌아오지 않았고 받기는 받는 중이다
  - When 끝까지 돌림 / Then 청이 65초에 돌아오고, fetch는 3번, 눌러 받는 중이 지나온 값은 `[false, true, false]`다
- R-39 (앱에서 받는 중이고 전체 시장의 값을 받기 전에 누름)
  - Given 두 개씩, ETF 넷이 최신이 아님, SPY가 든 묶음을 붙잡음, `refresher.refresh()`로 받는 중 / When 누름 / Then 눌러 받는 중이 참. 붙잡은 묶음을 풀어 주면 거짓이 되고 청은 아직 돌아오지 않는다. 끝까지 돌리면 청이 65초에 돌아오고 fetch는 3번(겹쳐 받지 않음)
- R-39 (앱에서 받는 중이고 전체 시장의 값을 이미 받은 뒤 누름)
  - Given 두 개씩, ETF 넷이 최신이 아님, `refresher.refresh()`로 받기를 시작해 0초에 첫 묶음까지 저장됨(`broadMarketReceived` 참), 10초까지 돌림 / When 10초에 누름 / Then 10.999초에 눌러 받는 중이 참, 11초에 거짓. 청은 그때 돌아오지 않고 65초에 돌아온다. fetch는 3번
- R-39 (뒤 누름의 1초를 앞 청이 끊지 않음)
  - Given 두 개씩, ETF 넷이 최신이 아님 / When 0초에 누름(0초에 첫 묶음까지 저장되어 풀림), 64.5초에 다시 누름 / Then 65초에 받기가 끝나 첫 청이 돌아온 뒤에도 눌러 받는 중이 참이고, 65.5초에 거짓이 된다. 두 청 모두 65.5초까지 돌아온다. fetch는 3번
- R-39 (전체 시장의 값을 받지 못하면 받기가 끝날 때까지)
  - Given 두 개씩, ETF 넷이 최신이 아님, SPY가 든 묶음만 실패 / When 누름 / Then 64.999초에 눌러 받는 중이 참이고, 65초에 거짓이 되며 청이 돌아온다
- R-41, R-35 (시작하거나 끝낸 때 가운데 늦은 때로부터 1분)
  - Given ETF 넷이 최신이 아님, 시작한 때 2분 전, 끝낸 때(`RefreshStamp.FINISHED`) 30초 전 / When 누름 / Then fetch 0번, 0.999초에 눌러 받는 중이 참, 1초에 거짓이고 청이 돌아온다
  - Given ETF 넷이 최신이 아님, 시작한 때 2분 전, 끝낸 때 꼭 60초 전 / When 누름 / Then fetch 0번
  - Given ETF 넷이 최신이 아님, 시작한 때 2분 전, 끝낸 때 61초 전 / When 누름 / Then fetch 2번(기본 나눠 받기라 FRED와 묶음 하나)

ObserveWidgetStateUseCase
- R-40 (섹터를 받는 중이어도 버튼으로 돌아오고 판정이 새 값)
  - Given 두 개씩, ETF 넷이 최신이 아님, 나쁜 출처, SPY가 든 묶음을 붙잡음, 모으기 시작함 / When 누름, 0초에 FRED가 저장됨 / Then 마지막 상태가 `WidgetState(ASSESSMENT_A, IN_PROGRESS)`
  - When 붙잡은 묶음을 풀어 줌(0초) / Then 마지막 상태가 `WidgetState(ASSESSMENT_NEUTRAL, ENABLED)`이고 받기는 아직 받는 중이다. 끝까지 돌려도(65초) 마지막 상태는 같다. 지나온 content는 `[ASSESSMENT_A, ASSESSMENT_NEUTRAL]`이고 버튼은 ENABLED → IN_PROGRESS → ENABLED를 한 번씩 거친다. 풀리는 때와 판정이 바뀌는 때가 서로 다른 Flow라 그 사이에 `NEUTRAL·IN_PROGRESS`나 `A·ENABLED`를 한 번 거쳐도 된다(P-21)

있던 테스트: 기본 나눠 받기(한 묶음)에서는 전체 시장의 값을 받은 때와 받기가 끝난 때가 거의 같아 지금의 기대 값 그대로 통과해야 한다(예: `R-39 앱에서 받는 중에 누르면 그 받기가 끝날 때까지 눌러 받는 중이다`는 `holdFetch`가 FRED까지 붙잡는다). 바꾸지 않는다.

**확인 기준**
- 테스트 통과, 컴파일 오류 없음

## 3. 수동 확인

- 이 변경은 시장 분위기 버전업-004가 들어간 앱 위에 덮어 설치한다. R-47을 먼저 본다(설치하는 때에 보는 항목이라서).
- R-40, R-39의 섹터를 받는 동안의 모습은 섹터가 최신이 아닐 때(장 마감 뒤 새 종가가 나왔는데 앱의 장 마감 뒤 미리 받기가 아직 돌지 않은 때) 위젯의 새로 고침으로 하루의 첫 받기를 해야 보인다. 그런 때를 만드는 법은 manual-work.md의 확인 방법에 적는다.
- 위젯의 모양과 문구는 바뀌지 않는다. 위젯 시안: `https://claude.ai/artifact/LuRSF8bSPDqruAbnUSfye9`의 "위젯 · 작은 위젯 (2×1)", "위젯 · 큰 위젯 (2×2)".

- R-15: Given 앱에서 섹터 화면을 열고 그 섹터의 장세 화면까지 연 채 홈으로 나감. 따로 설정 화면을 연 채 홈으로 나감 / When 각각 위젯의 새로 고침 버튼 밖을 누른다 / Then 두 번 모두 앱의 첫 화면(시장 분위기 화면)이 보인다
- R-16 (표시): Given 키가 모두 저장되고 받아 둔 값이 있음 / When 위젯을 홈 화면에 새로 놓는다 / Then 놓자마자 판정(이미 놓인 위젯과 같은 것)이 보인다
- R-17 (놓인 위젯이 다시 그려짐): Given 위젯이 놓여 있고, 새로 받을 값이 있음 / When 앱에서 새로 고침으로 받은 뒤 홈으로 나간다 / Then 위젯의 날짜와 값이 앱의 첫 화면과 같게 바뀌어 있다
- R-19 (표시): Given 위젯이 판정을 보여 줌 / When 설정에서 FRED 키를 지웠다가 다시 저장하고 홈으로 나가 위젯을 본다 / Then 키 안내였다가 판정으로 돌아오고, 그 사이 "데이터를 받지 못했습니다"가 스치지 않는다
- R-25 (앱과 같음): Given 위젯이 판정을 보여 줌 / When 위젯과 앱의 첫 화면의 전체 장세 카드를 나란히 본다 / Then 장세의 단계와 기준 날짜가 같다
- R-39 (놓인 위젯 모두에 진행 표시): Given 두 위젯이 놓여 있음, 마지막으로 받기를 시작하거나 끝낸 지 1분이 넘음 / When 하나에서 새로 고침을 누른다 / Then 두 위젯 모두 버튼 자리가 진행 표시로 바뀌었다가 함께 버튼으로 돌아온다. 섹터를 받는 동안(진행 표시가 멈춘 뒤 1분 안) 다시 누르면 진행 표시가 잠깐(1초쯤) 보였다가 버튼으로 돌아온다
- R-40 (표시): Given 섹터가 최신이 아님(장 마감 뒤 새 종가가 나왔는데 앱이 아직 받지 않음), 앱은 꺼져 있음 / When 위젯의 새로 고침을 누르고 진행 표시가 멈추면 곧바로 앱을 연다 / Then 진행 표시가 몇 초 안에 멈추고 위젯의 날짜가 새 종가 날짜로 바뀐다. 그때 앱의 섹터 줄은 아직 "받는 중"이고, 1분쯤 뒤 모두 받아진다
- R-41 (1분 안에는 받지 않음, 앱을 끈 채로도): Given 앱이 꺼져 있음 / When 위젯의 새로 고침을 누르고, 진행 표시가 멈춘 뒤 잇달아 몇 번 더 누른다 / Then 둘째부터는 진행 표시가 잠깐만 보였다가 버튼으로 돌아온다
- R-46 (앱과 같음): Given 위젯이 판정을 보여 줌 / When 위젯과 앱의 첫 화면의 주가 위치·금리 부담 카드를 나란히 본다 / Then 큰 위젯의 점수와 단계, 작은 위젯의 단계가 두 카드와 같다
- R-47: Given 시장 분위기 버전업-004의 앱이 설치되어 있고 두 위젯이 놓여 있음, 앱을 강제 종료하지 않음, 마지막으로 받은 지 6시간이 넘었거나 새 종가가 나왔는데 아직 받지 않음 / When 이 변경의 앱을 Android Studio로 덮어 설치하고, 앱을 열지 않고 홈 화면으로 가서 잠시 기다린다 / Then 위젯이 판정을 보여 주고, 날짜와 값이 앱을 열었을 때의 첫 화면과 같게 바뀐다. 앱을 열지 않은 채 다음 날 날짜가 또 새 종가 날짜로 바뀌어 있다(뒤에서 받는 일이 이어짐)