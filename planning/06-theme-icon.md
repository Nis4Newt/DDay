# 6. 화면 테마와 아이콘

[목차로](index.md)

## 다크 모드

- 폰의 다크 모드 설정을 따릅니다. 앱 안에 따로 설정은 없습니다.
- 색은 사용자가 고른 **색상 팔레트**의 밝은/어두운 색 세트를 씁니다. 기본값은 Material 3 기본 색입니다. ([색상 팔레트](09-color-palette.md))
- **색 규칙:** 화면 코드에서는 색을 직접 적지 않고, 항상 테마의 색 역할(`MaterialTheme.colorScheme`의 `primary`, `surfaceVariant`, `error` 등)을 씁니다. 그래야 다크 모드에서 자동으로 맞는 색이 됩니다.

### 다크 모드 세부 동작

| 동작 | 처리 |
|---|---|
| 다크 모드에서 앱을 켤 때 | 흰 화면이 번쩍이지 않도록 창 배경도 어둡게 (`values-night/themes.xml`) |
| 상태 표시줄(시계, 배터리) 아이콘 | 배경에 맞춰 밝게/어둡게 자동 |
| 앱을 켜 둔 채 다크 모드를 바꿀 때 | 화면을 새로 만들지 않고 색만 바꿈. 열려 있던 입력 창과 입력 내용, 목록 위치가 유지됨 |

## 글꼴 (v1.0.32, [#29](https://github.com/Nis4Newt/DDay/issues/29))

- 앱의 모든 글자에 **Pretendard** 1.3.9를 씁니다. 크기와 줄 간격은 Material 3 기본값 그대로이고 글꼴만 바꿨습니다.
- 앱이 쓰는 굵기 세 가지(보통, 중간, 굵게)만 넣었습니다. APK가 약 3.3MB 커집니다.
- 파일은 공용 모듈의 `composeResources/font/`에 있어, iOS를 추가해도 그대로 쓸 수 있습니다.
- 라이선스는 OFL 1.1입니다. 폰트와 함께 배포해야 하므로 라이선스 문서(`composeResources/files/pretendard_license.txt`)를 앱에 포함합니다. 지우면 안 됩니다.
- 이모지처럼 폰트에 없는 글자는 휴대폰 글꼴로 나옵니다.
- **위젯은 휴대폰 기본 글꼴**입니다. 위젯 도구(Glance)가 앱에 넣은 폰트를 지원하지 않습니다.

## 앱 아이콘

- 사용자가 만든 아이콘: 진한 파랑(`#0F4C81`) 배경에 흰 글씨
- 원본: `store/app-icon-source-1024.png`
- Play 스토어용 512px: `store/play-icon-512.png`

### Android 아이콘 구성

| 파일 | 용도 |
|---|---|
| 배경색 `ic_launcher_background` (`#0F4C81`) + 전경 `ic_launcher_foreground.png` | Android 8 이상의 적응형 아이콘 |
| 전경 이미지를 `monochrome`으로도 사용 | Android 13 테마 아이콘 (배경화면 색에 맞춘 단색 아이콘) |
| `ic_launcher.png`, `ic_launcher_round.png` | Android 8 미만 |

- 적응형 아이콘은 기기마다 원, 둥근 사각형 등으로 잘립니다. 글씨가 잘리지 않도록 전경 글씨를 캔버스 폭의 56%로 줄여 안전 영역 안에 넣었습니다.

## 결정 사항

| 결정 | 이유 |
|---|---|
| 다크 모드는 폰 설정을 따름 (앱 내 설정 없음) | 단순하게 유지 |
| 기본 팔레트는 Material 3 기본 색 | 별도 색 디자인 없이도 밝은/어두운 모드가 모두 자연스러움. 다른 톤은 팔레트로 선택 |
| 글꼴은 Pretendard (#29) | 한글과 숫자가 고르게 보이고, Android와 iOS에서 같은 모양으로 쓸 수 있어서 (사용자 결정) |
| 다크 모드 전환 시 화면을 다시 만들지 않음 | 입력하던 내용이 사라지지 않도록 |

## 관련 코드

- `shared/.../ui/Theme.kt`: `DDayTheme`
- `shared/.../ui/Fonts.kt`: Pretendard 글꼴과 글자 스타일
- `androidApp/src/main/res/values(-night)/themes.xml`: 창 테마
- `androidApp/src/main/AndroidManifest.xml`: `configChanges="uiMode"`
- `androidApp/src/main/res/mipmap-*/`: 아이콘
