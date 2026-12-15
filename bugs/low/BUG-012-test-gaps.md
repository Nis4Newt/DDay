# BUG-012 ViewModel, 위젯, 태그 삭제 테스트 없음

- 심각도: 낮음
- 상태: 열림
- 이슈: [#10](https://github.com/Nis4Newt/DDay/issues/10)
- 발견: 2026-12-15, v1.0.19, 전체 코드 리뷰

## 내용

지금 테스트는 날짜 계산, 입력 폼, 태그 도우미 함수, DB 변환(매핑, 마이그레이션) 위주입니다. 아래는 테스트가 없어서, 바뀌어도 자동으로 잡히지 않습니다.

- `EventListViewModel`: 상태 계산(`buildState`), 태그 필터, 필터 중 태그 삭제 시 전체로 돌아가기, 자정 갱신
- 위젯 줄 만들기: 오늘 이후만, 가까운 순, 태그 아이콘
- `TagRepository.delete`: 태그를 쓰던 일정의 `tagId`가 비워지는지 (기기 테스트 필요)

## 고치는 방향

- `buildState`를 ViewModel 밖의 순수 함수로 빼서 `commonTest`에서 테스트합니다.
- 위젯 줄 계산(`loadUpcomingRows`의 계산 부분)도 순수 함수로 빼서 테스트합니다.
- 태그 삭제는 `DbMigrationTest`처럼 기기 테스트(`androidDeviceTest`)로 확인합니다.
- [BUG-001](../high/BUG-001-widget-stale-rows.md), [BUG-002](BUG-002-tag-delete-not-atomic.md), [BUG-005](BUG-005-expired-delete-in-build-state.md)를 고칠 때 함께 추가하면 좋습니다.
