기능: 홈 화면 위젯
변경: 버전업-002 (CS-005)

## DECISION

### D-01 (전달 1) 고르는 판정을 바꾸는 때를 입력 하나하나마다 따짐
단위 1. ObserveWidgetStateUseCase는 판정, 받기 상태(`isRefreshing`, `broadMarketReceived`), 키, 눌러 받는 중을 `combine`으로 묶어 모으고, 묶은 값이 올 때마다 "받는 중이 아니거나 `broadMarketReceived`가 참이면(또는 첫 값이면) 고르는 판정 = 그때의 판정"을 따진다. 그래서 판정 Flow가 `broadMarketReceived`가 참이 된 뒤에 늦게 새 값을 내도(실제 앱에서 판정 계산이 다른 스레드에서 늦게 끝나는 때) 그 값을 고른다. 받기 상태 가운데 받을 차례인 ETF·아직 보내지 않은 종목 수는 위젯이 쓰지 않아 두 값만 꺼내 묶었다.
이유: 개요의 "그 받기에서 전체 시장의 값을 받은 때 한 번 바뀌게 한다"를 받기 상태와 판정이 오는 차례에 매이지 않고 지키기 위해서다.

## BACKLOG
없음

## SPEC-ISSUE
없음

## BUG
없음

## TECH-LIMIT
없음
