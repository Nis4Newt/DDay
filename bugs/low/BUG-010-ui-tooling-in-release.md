# BUG-010 개발용 미리보기 라이브러리가 출시 앱에 포함됨

- 심각도: 낮음
- 상태: 열림
- 이슈: [#8](https://github.com/Nis4Newt/DDay/issues/8)
- 발견: 2026-12-15, v1.0.19, 전체 코드 리뷰 (코드로 확인)
- 위치: `shared/build.gradle.kts:44`

## 증상

사용자에게 보이는 문제는 없습니다. 출시 앱(APK) 크기가 조금 커집니다.

## 원인

`androidMain.dependencies`에 `implementation(libs.compose.uiTooling)`이 있어서 출시 빌드에도 들어갑니다. 이 라이브러리는 Android Studio 미리보기(Preview)용입니다. 같은 파일 74줄에 `androidRuntimeClasspath(libs.compose.uiTooling)`도 이미 있습니다.

## 고치는 방향

44줄을 지우고, 디버그 빌드에서만 쓰도록 둡니다. `androidApp`은 이미 `debugImplementation(libs.compose.uiTooling)`으로 되어 있습니다. 지운 뒤 Android Studio 미리보기가 계속 되는지 확인합니다.
