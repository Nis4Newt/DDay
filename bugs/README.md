# 버그 리포트

알려진 버그와 정리할 것을 버그 하나당 문서 하나로 모아 둡니다. 심각도별로 폴더를 나눕니다.

| 폴더 | 심각도 | 기준 |
|---|---|---|
| [high/](high/) | 높음 | 사용자가 평소 사용 중에 겪을 수 있고, 화면에 틀린 내용이 보이거나 데이터가 잘못됨 |
| [medium/](medium/) | 보통 | 특정 조건에서만 생기거나, 불편하지만 우회할 수 있음 |
| [low/](low/) | 낮음 | 사용자에게는 거의 안 보임. 코드/설정/문서 정리, 테스트 공백 |

## 목록

| 번호 | 심각도 | 제목 | 상태 | 이슈 |
|---|---|---|---|---|
| [BUG-001](high/BUG-001-widget-stale-rows.md) | 높음 | 위젯이 약 45초 동안 일정/태그 변경을 반영하지 못함 | 해결 (v1.0.20) | - |
| [BUG-002](low/BUG-002-tag-delete-not-atomic.md) | 낮음 | 태그 삭제가 트랜잭션이 아님 | 열림 | [#1](https://github.com/Nis4Newt/DDay/issues/1) |
| [BUG-003](medium/BUG-003-repeat-type-change-keeps-old-day.md) | 보통 | 반복 종류를 "매달 n일"로 바꾸면 일 칸에 이전 값이 남음 | 해결 (v1.0.21) | - |
| [BUG-004](medium/BUG-004-long-interval-past-occurrence.md) | 보통 | 간격이 1년보다 긴 반복은 지난 회차가 안 보임 | 열림 | [#2](https://github.com/Nis4Newt/DDay/issues/2) |
| [BUG-005](low/BUG-005-expired-delete-in-build-state.md) | 낮음 | 만료 일정 삭제가 상태 계산 안에서 반복 실행됨 | 열림 | [#3](https://github.com/Nis4Newt/DDay/issues/3) |
| [BUG-006](low/BUG-006-lunar-one-time-fixed-date.md) | 낮음 | 음력 일회성 일정은 저장 시점의 양력 날짜로 고정됨 | 열림 | [#4](https://github.com/Nis4Newt/DDay/issues/4) |
| [BUG-007](low/BUG-007-allow-backup.md) | 낮음 | 백업 설정(allowBackup) 미정리 | 열림 | [#5](https://github.com/Nis4Newt/DDay/issues/5) |
| [BUG-008](low/BUG-008-settings-store-imports-ui.md) | 낮음 | data 패키지가 ui 패키지를 참조함 | 열림 | [#6](https://github.com/Nis4Newt/DDay/issues/6) |
| [BUG-009](low/BUG-009-unused-widget-colors.md) | 낮음 | 쓰지 않는 위젯 색 리소스 | 열림 | [#7](https://github.com/Nis4Newt/DDay/issues/7) |
| [BUG-010](low/BUG-010-ui-tooling-in-release.md) | 낮음 | 개발용 미리보기 라이브러리가 출시 앱에 포함됨 | 열림 | [#8](https://github.com/Nis4Newt/DDay/issues/8) |
| [BUG-011](low/BUG-011-stale-docs.md) | 낮음 | CLAUDE.md, 기획 문서의 낡은 내용 | 열림 | [#9](https://github.com/Nis4Newt/DDay/issues/9) |
| [BUG-012](low/BUG-012-test-gaps.md) | 낮음 | ViewModel, 위젯, 태그 삭제 테스트 없음 | 열림 | [#10](https://github.com/Nis4Newt/DDay/issues/10) |

출처: 2026-12-15 전체 코드 리뷰 (커밋 `9c7b062`, v1.0.19). 코드 읽기로 찾았고, 기기에서 재현하지는 않았습니다.

## 규칙

- 새 버그는 다음 번호로 문서를 만들고, 심각도 폴더에 넣고, 위 목록에 한 줄 추가합니다.
- 파일 이름: `BUG-번호-영문-요약.md`
- 고치면 문서의 상태를 "해결"로 바꾸고 고친 버전과 커밋을 적습니다. 목록의 상태도 바꿉니다. 문서는 지우지 않습니다.
- 심각도가 바뀌면 폴더를 옮기고 목록의 링크를 고칩니다.

## GitHub 이슈와 PR

- 열린 버그는 GitHub 이슈로도 올립니다. 제목 `[BUG-번호] 제목`, 라벨은 `severity:high` / `severity:medium` / `severity:low`와 종류(`bug`, `enhancement`, `documentation`). 이슈 본문은 이 폴더의 문서 내용과 같습니다.
- 문서 맨 위와 위 목록에 이슈 번호를 적습니다. BUG-001, BUG-003은 이슈를 만들기 전에 고쳐서 이슈가 없습니다.
- 버그를 고칠 때는 `main`에서 브랜치(`fix/bug-번호-요약`)를 만들어 고치고, PR을 올립니다. PR 본문에 `Closes #이슈번호`를 넣으면 PR을 합칠 때 이슈가 자동으로 닫힙니다.
- PR을 올리려면 브랜치를 GitHub에 push해야 하므로, push는 사용자가 하라고 할 때만 합니다.

## 문서 양식

```markdown
# BUG-000 제목

- 심각도: 높음 / 보통 / 낮음
- 상태: 열림 / 해결 (v1.0.x, 커밋)
- 발견: 날짜, 버전, 방법
- 위치: 파일:줄

## 증상
## 재현
## 원인
## 고치는 방향
```
