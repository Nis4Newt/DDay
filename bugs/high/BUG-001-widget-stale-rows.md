# BUG-001 위젯이 약 45초 동안 일정/태그 변경을 반영하지 못함

- 심각도: 높음
- 상태: 해결 (v1.0.20)
- 발견: 2026-12-15, v1.0.19, 전체 코드 리뷰 (코드로 확인, 기기 재현 전)
- 위치: `androidApp/src/main/kotlin/com/wandoo/dday/widget/DDayWidget.kt:63-73`

## 증상

앱에서 일정을 고쳤는데 홈 화면 위젯에는 고치기 전 목록이 그대로 보입니다. 다음 자정 갱신이나 다른 갱신이 올 때까지 어긋날 수 있습니다.

## 재현

1. 홈 화면에 위젯을 둡니다.
2. 앱에서 일정 A를 추가합니다. 위젯이 새로 그려집니다.
3. 40초 안에 일정 B를 추가하거나 고치거나 지웁니다.
4. 위젯에 B의 변경이 보이지 않습니다.

태그 이름/아이콘을 바꿨을 때, 팔레트를 바꾼 직후 일정을 고쳤을 때도 같습니다.

## 원인

`provideGlance`에서 일정 목록(`loadUpcomingRows`)을 한 번만 읽고 `provideContent`에 넘깁니다.
Glance 위젯은 그린 뒤 약 45초 동안 세션이 살아 있고, 그동안 `updateAll`을 부르면 `provideGlance`를 다시 실행하지 않고 `provideContent` 안쪽만 다시 그립니다. 그래서 처음 읽은 목록이 그대로 쓰입니다.
팔레트는 v1.0.13에 같은 이유로 안쪽에서 `collectAsState`로 지켜보도록 고쳤지만, 일정과 태그는 아직 바깥에서 읽습니다.

## 고치는 방향

팔레트처럼 일정과 태그도 `provideContent` 안에서 지켜봅니다.
`repository.observeEvents()`와 `tagRepository.observeTags()`를 합쳐 `collectAsState`로 받고, 거기서 위젯 줄을 계산합니다. 오늘 날짜는 자정 알람이 위젯을 다시 그리므로 그때 다시 읽습니다.

## 해결 (v1.0.20)

- `provideGlance`에서 일정과 태그 흐름을 `combine`해 위젯 줄 흐름(`rowsFlow`)을 만들고, `provideContent` 안에서 `collectAsState`로 지켜봅니다.
- 첫 그림이 빈 목록으로 깜빡이지 않도록 `rowsFlow.first()`로 한 번 읽어 초기값으로 씁니다.
- 줄을 계산할 때마다 오늘 날짜를 새로 읽습니다(`upcomingRows`).
- 확인: 일정 하나를 추가한 직후(40초 안에) 다른 일정을 추가/수정/삭제하고, 태그 아이콘을 바꿨을 때 위젯에 바로 보이는지.
