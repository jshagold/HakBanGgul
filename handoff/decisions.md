기능: 시장 분위기
변경: 버전업-005 (CS-006)

## DECISION

### D-01 (전달 1) 매매 판단의 흐름을 점수를 낸 날의 자리로 짝지음
단위 1. ValuationCalculator의 표시 단계 따지기(`stagesOf`)가 날마다의 표시 단계 목록과 점수를 낼 수 있는 첫날의 자리를 함께 내게 하고, 흐름은 그 첫날부터 날짜(종가의 날 또는 실질금리의 날)·점수·표시 단계를 차례로 짝지어 만든다. 점수를 낼 수 있는 날이 이어져 있다는 지금 코드의 전제(창이 한 번 차면 뒤의 날도 늘 찬다)를 그대로 쓴다. 장세도 날마다의 현재 상태를 한 번만 내어 계산 단계·표시 단계·흐름에 함께 쓴다.
이유: 개요의 "이미 날마다 내는 점수와 단계를 모아 싣는 것이라 계산이 늘지 않는다"를 지키기 위해서다.

### D-02 (전달 1) core/ui로 옮긴 작은 부품의 이름과 자리
단위 2. 옮기는 부품이 쓰는 작은 부품 가운데 MoodDivider는 기능 이름이 붙지 않게 `AppDivider`로 이름을 바꿔 `core/ui/AppCard.kt`에 AppCard·`Modifier.appCardBackground()`·IconButtonBox와 함께 두었다. CalculatingCard와 Spinner는 `core/ui/CalculatingCard.kt`, DataSourceFooter(FRED 약관 주소 상수 포함)는 `core/ui/DataSourceFooter.kt`, DetailTopBar는 `core/ui/DetailTopBar.kt`다. 모두 public이다. 설정 화면은 자기 private IconButtonBox를 그대로 쓴다(설정 코드는 고치지 않는다).
이유: 개요의 (5) 다음 변경의 항목 차트가 공용 화면 부품을 쓸 수 있게 하되, 같은 것을 두 곳에 두지 않기 위해서다.

### D-03 (전달 1) 차트 카드와 작은 차트에서 지시에 없던 모양 값
단위 2. 지시와 시안에 값이 없던 것을 이렇게 정했다. 숫자 설명 칸의 점은 "•" 글자를 글 왼쪽 12 자리에 그린다(시안은 목록의 기본 점). 범례의 점선 표시는 차트의 점선과 같은 점 3·틈 3에 점선 색이다. 작은 차트와 그 아래 값 없음 줄 사이는 시안의 다른 기간 카드 덩어리 사이 10을 테마에 `miniChartNoteGap`으로 더해 쓴다. 차트의 값 없음 까닭 줄은 숫자 설명과 같은 글자(12, 줄 높이 1.5)를 쓴다. 말풍선이 오른쪽에 모자라는지는 차트 칸의 오른쪽 끝으로 견준다. 그리기 함수(DrawScope)에는 Composable에서 읽은 테마 값을 넘긴다.
이유: 개요의 "차트는 라이브러리 없이 Compose Canvas로 core/ui/chart에 그린다"를 시안의 모양에 맞추되 값은 테마 한 곳에서 가져오기 위해서다.

## BACKLOG
없음

## SPEC-ISSUE
없음

## BUG
없음

## TECH-LIMIT
없음
