# BUG-009 쓰지 않는 위젯 색 리소스

- 심각도: 낮음
- 상태: 열림
- 이슈: [#7](https://github.com/Nis4Newt/DDay/issues/7)
- 발견: 2026-12-15, v1.0.19, 전체 코드 리뷰 (코드로 확인)
- 위치: `androidApp/src/main/res/values/widget_colors.xml`, `androidApp/src/main/res/values-night/widget_colors.xml`

## 증상

사용자에게 보이는 문제는 없습니다.

## 원인

위젯 글자색은 v1.0.13부터 팔레트에서 계산합니다(`WidgetColors.from`). 그래서 `widget_text`, `widget_text_secondary`는 어디서도 쓰지 않습니다. `widget_bg`, `widget_bg_clear`는 흐림 그림(`widget_fade_*`)의 기본값으로 아직 씁니다.

## 고치는 방향

`widget_text`, `widget_text_secondary` 두 줄을 지웁니다. 지운 뒤 빌드로 참조가 없는지 확인합니다.
