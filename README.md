# DDay

서버 없이 기기 안에서만 동작하는 단순한 로컬 D-Day(카운트다운/카운트업) 앱입니다.

## 개요
- 플랫폼: Android 우선. iOS는 미정이며, 이후 출시를 고려해 공용 코드 중심으로 제작합니다.
- 스택: Kotlin Multiplatform(KMP) + Compose Multiplatform, Android Studio에서 개발합니다.
- 서버/백엔드/네트워크 없음. 모든 데이터는 기기에 저장됩니다.
- 데이터 저장: Room(KMP 지원 버전)을 사용할 예정입니다.

## 구조
- `androidApp`: Android 앱 셸
- `shared`: 공용 모듈 (UI, 도메인, 데이터)

## 기능
(추후 작성)
