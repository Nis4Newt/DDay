# BUG-008 data 패키지가 ui 패키지를 참조함

- 심각도: 낮음
- 상태: 열림
- 이슈: [#6](https://github.com/Nis4Newt/DDay/issues/6)
- 발견: 2026-12-15, v1.0.19, 전체 코드 리뷰 (코드로 확인)
- 위치: `shared/src/commonMain/kotlin/com/wandoo/dday/data/SettingsStore.kt:3`, `shared/src/androidMain/kotlin/com/wandoo/dday/data/AndroidSettingsStore.kt:4`

## 증상

사용자에게 보이는 문제는 없습니다. 코드 구조 문제입니다.

## 원인

저장 계층(`data`)이 화면 계층(`ui`)의 `ThemePalette`를 import합니다. 보통은 화면이 저장 계층을 쓰고, 반대 방향은 피합니다.

## 고치는 방향

`ThemePalette` enum(이름 목록)을 `domain`으로 옮기고, 색 계산(`Palettes.kt`의 색 함수)은 `ui`에 둡니다. enum 이름은 저장값이라 바꾸면 안 됩니다(패키지만 이동).
