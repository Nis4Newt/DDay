# BUG-006 음력 일회성 일정은 저장 시점의 양력 날짜로 고정됨

- 심각도: 낮음
- 상태: 열림 (가능성, 확인 필요)
- 이슈: [#4](https://github.com/Nis4Newt/DDay/issues/4)
- 발견: 2026-12-15, v1.0.19, 전체 코드 리뷰
- 위치: `shared/src/commonMain/kotlin/com/wandoo/dday/ui/EventForm.kt` (`buildEvent`), `shared/src/androidMain/.../AndroidLunarConverter.kt`

## 증상

평소에는 문제없습니다. 기기의 달력 데이터(ICU)가 업데이트되어 음력→양력 변환 결과가 달라지면, 저장된 양력 날짜와 함께 보여 주는 음력 날짜가 하루 어긋날 수 있습니다.

## 원인

음력 일회성 일정은 저장할 때 양력으로 바꾼 `baseDate`만 계산에 쓰고, 음력 값은 표시용으로만 둡니다. 음력 매년 반복은 매번 다시 계산하므로 영향이 없습니다.

## 고치는 방향

지금은 고치지 않아도 됩니다. 한국 음력과 중국 음력이 드물게 하루 다른 문제([CLAUDE.md](../../CLAUDE.md) Lunar calendar)와 함께 볼 일입니다. 고친다면 음력 일회성 일정도 표시할 때 음력 값에서 다시 계산합니다.
