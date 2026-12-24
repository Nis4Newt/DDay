# 1. 제품 개요

[목차로](index.md)

## 목표

서버 없이 기기 안에서만 동작하는 단순한 D-Day 앱.
생일, 기념일, 월세일처럼 다가오는(또는 지난) 날짜까지 며칠 남았는지를 한눈에 보는 것이 핵심입니다.

## 원칙

- **완전한 로컬 앱:** 서버, 백엔드, 네트워크가 없습니다. 모든 데이터는 기기에만 저장되고, 계정이나 로그인도 없습니다.
- **Android 먼저:** iOS 출시는 아직 정하지 않았습니다. 다만 나중에 iOS를 붙일 수 있도록 화면과 로직은 공용 코드에 둡니다.
- **한국 사용자 기준:** 화면 글자는 한국어이고, 음력과 윤달을 지원합니다.
- **단순함:** 한 화면(목록)과 입력 창 하나로 모든 일을 합니다.

## 기술 스택

| 항목 | 선택 | 이유 |
|---|---|---|
| 언어/플랫폼 | Kotlin Multiplatform (KMP) | iOS를 나중에 붙일 때 로직과 화면을 다시 만들지 않기 위해 |
| 화면 | Compose Multiplatform + Material 3 | Android와 iOS에서 같은 화면 코드를 쓸 수 있음 |
| 데이터 저장 | Room 2.8 (KMP 지원) + 내장 SQLite 드라이버 | Android 표준 DB 라이브러리, KMP에서도 동작 |
| 날짜 계산 | kotlinx-datetime | 공용 코드에서 쓸 수 있는 날짜 라이브러리 |
| 글꼴 | Pretendard (앱에 포함) | 무료(OFL), Android와 iOS에서 같은 모양. 위젯은 휴대폰 기본 글꼴 |
| 음력 변환 | 앱에 넣은 한국 음력 표 (1900~2100년) | 외부 라이브러리 없이 한국 음력과 윤달을 정확히 지원. 표 밖의 날짜만 Android 내장 `ChineseCalendar` (API 24 이상) |
| 위젯 | Jetpack Glance 1.1 | Compose 방식으로 위젯을 만드는 Android 라이브러리 |
| 개발 도구 | Android Studio | |

- 최소 지원: Android 7.0 (minSdk 24)
- 대상: compileSdk/targetSdk 37

## 모듈 구조

```
DDay/
├─ androidApp/   Android 앱 껍데기: MainActivity, 홈 화면 위젯
├─ shared/       공용 모듈 (Android와 앞으로의 iOS가 함께 씀)
│  ├─ commonMain/  화면(ui), 규칙 계산(domain), 데이터 저장(data)
│  ├─ androidMain/ Android 전용 구현 (음력 변환, DB 파일 위치)
│  └─ commonTest/  단위 테스트
├─ planning/     이 기획/설계 문서
├─ docs/         수동 테스트 목록
└─ store/        아이콘 원본과 Play 스토어용 이미지
```

- `androidApp`에는 업무 로직을 두지 않습니다. 화면을 띄우고 위젯을 그리는 일만 합니다.
- Android에만 있는 기능(예: 음력 변환)은 공용 인터페이스(`LunarConverter`) 뒤에 숨기고, Android 쪽 구현을 `androidMain`에 둡니다.
  iOS를 붙이면 같은 인터페이스의 iOS 구현만 추가하면 됩니다.

## 공용 코드 안의 역할 나눔

| 폴더 | 역할 | 주요 파일 |
|---|---|---|
| `domain` | 날짜 규칙과 D-숫자 계산. 화면/DB와 무관한 순수 로직 | `Models.kt`, `DDayCalculator.kt`, `LunarConverter.kt` |
| `data` | DB 저장과 불러오기 | `EventEntity.kt`, `EventDao.kt`, `TagEntity.kt`, `TagDao.kt`, `AppDatabase.kt`, `EventRepository.kt`, `TagRepository.kt`, `Migrations.kt` |
| `ui` | 화면과 화면 상태 | `EventListScreen.kt`, `EventEditDialog.kt`, `EventListViewModel.kt`, `EventForm.kt` 등 |

- "오늘 날짜"는 계산 함수 안에서 직접 읽지 않고 밖에서 넘겨줍니다. 그래야 테스트에서 날짜를 마음대로 정할 수 있습니다.

## 지금은 하지 않는 것

- 서버 동기화, 백업 서버, 계정
- 알림 (D-Day 당일 알림 등)
- iOS 빌드
- 일정별 색 지정, 검색 (앱 전체 색 톤은 [색상 팔레트](09-color-palette.md), 일정 분류는 [태그](10-tags.md)로 가능)
