# BUG-002 태그 삭제가 트랜잭션이 아님

- 심각도: 낮음 (리뷰에서는 보통으로 올라왔으나 검토 후 낮춤)
- 상태: 열림
- 이슈: [#1](https://github.com/Nis4Newt/DDay/issues/1)
- 발견: 2026-12-15, v1.0.19, 전체 코드 리뷰 (코드로 확인)
- 위치: `shared/src/commonMain/kotlin/com/wandoo/dday/data/TagRepository.kt:18-21`

## 증상

지금은 사용자에게 보이는 문제가 없습니다.

## 내용

태그 삭제는 두 단계로 실행되고, 하나의 트랜잭션으로 묶여 있지 않습니다.

1. `eventDao.clearTag(id)`: 일정에서 태그를 뗌
2. `tagDao.deleteById(id)`: 태그를 지움

두 단계 사이에 앱이 강제 종료되면 "태그는 남아 있고 일정에서는 떨어진" 상태가 됩니다. 태그가 없는 일정은 정상 상태이고 태그도 그대로 있으므로 문제가 되지 않습니다.
리뷰에서는 "없는 태그 번호가 일정에 남는다"고 했지만, 지금 순서(떼고 나서 지움)에서는 그런 상태가 생기지 않습니다. 순서를 바꾸면 생길 수 있으니 순서를 유지해야 합니다.

## 고치는 방향

급하지 않습니다. 나중에 태그 삭제에 단계가 더 붙으면 DAO에 `@Transaction` 함수 하나로 묶거나 Room의 `useWriterConnection { it.immediateTransaction { ... } }`을 씁니다. 그 전까지는 `TagRepository.delete`의 순서를 바꾸지 않습니다.
