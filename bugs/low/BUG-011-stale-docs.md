# BUG-011 CLAUDE.md, 기획 문서의 낡은 내용

- 심각도: 낮음
- 상태: 열림
- 이슈: [#9](https://github.com/Nis4Newt/DDay/issues/9)
- 발견: 2026-12-15, v1.0.19, 전체 코드 리뷰

## 내용

- `CLAUDE.md` Status: "builds and runs in Android Studio (v1.0.2)"는 낡았습니다. 지금은 v1.0.19, DB 버전 3입니다.
- `CLAUDE.md` Build & test: 명령이 "Unverified"로 남아 있습니다. 실제로 돌려 보고 고치거나 그대로 둘지 정합니다.
- `planning/05-widget.md` 갱신 시점: 위젯 세션이 살아 있는 약 45초 동안의 동작([BUG-001](../high/BUG-001-widget-stale-rows.md))이 적혀 있지 않습니다. BUG-001을 고칠 때 함께 적습니다. → v1.0.20에 적음.
- `planning/07-data-storage.md`의 "3 현재 (v1.0.17)"은 DB 버전 3이 생긴 앱 버전이라 틀린 것은 아닙니다. 헷갈리면 "v1.0.17부터"로 바꿉니다.

## 고치는 방향

위 문구를 고칩니다. 코드 변경은 없습니다.
