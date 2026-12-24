# 7. 데이터 저장

[목차로](index.md)

## 원칙

- 모든 데이터는 기기 안의 DB 파일 하나에만 저장합니다. 서버로 보내지 않습니다.
- DB 코드는 공용 모듈(`commonMain`)에 두어 iOS에서도 그대로 쓸 수 있게 합니다.

## 데이터 모델

일정 하나 = DB 테이블 `events`의 한 줄.

| 항목 | 내용 |
|---|---|
| `id` | 자동 번호 |
| `title`, `memo` | 제목, 메모 |
| `calendarType` | 양력(`SOLAR`) / 음력(`LUNAR`) |
| `baseEpochDay` | 반복 없음이면 그 날짜, 반복이면 시작일 (항상 양력, 1970-01-01부터의 일수) |
| `lunarYear`, `lunarMonth`, `lunarDay`, `lunarIsLeap` | 입력한 음력 날짜 (반복 없는 음력 일정, 음력 생일) |
| `removalPolicy` | 완료 후 제거: `IMMEDIATELY` / `AFTER_WEEK` / `AFTER_MONTH` / `NEVER` |
| `repeatType` | 반복 종류 ([날짜와 반복 규칙](04-date-rules.md)) |
| `repeatInterval`, `repeatMonth`, `repeatDay`, `repeatNth`, `repeatWeekday`, `repeatIsLeap` | 반복 규칙 값. 반복 종류에 따라 필요한 것만 씀 |
| `repeatDisplay` | 목록 표기: `ALL`(매번 표기) / `NEAREST_ONLY`(근접 일정만) |
| `tagId` | 붙인 태그의 `id`. 없으면 비어 있음 (DB 버전 3에서 추가). 생일은 내장 생일 태그의 `-1` |
| `birthYearUnknown` | 태어난 해를 모르는 생일이면 1 (DB 버전 4에서 추가). 이때 저장된 태어난 해는 임의로 정한 시작 연도 |
| `birthEpochDay` | 반복 없는 생일에서 입력한 태어난 날짜(양력). 이때 `baseEpochDay`는 표시할 생일. 그 밖에는 비어 있음 (DB 버전 5에서 추가) |

태그 하나 = 테이블 `tags`의 한 줄 (DB 버전 3에서 추가, [태그](10-tags.md)).

| 항목 | 내용 |
|---|---|
| `id` | 자동 번호 |
| `name` | 태그 이름 (1~10자, 겹치지 않음) |
| `icon` | 이모지 한 개. 없으면 빈 문자열 |

- 내장 생일 태그(`id` = -1)는 이 테이블에 없고 코드(`BIRTHDAY_TAG`)에만 있습니다. 생일인지는 `tagId`가 -1인지로 구분합니다. 출시 후 이 번호를 바꾸면 안 됩니다. (#25)
- 태그를 지우면 그 태그를 쓰던 일정의 `tagId`를 비운 뒤 태그를 지웁니다.
- 색상 팔레트 같은 설정은 DB가 아니라 설정 파일(`SharedPreferences`)에 저장합니다. ([색상 팔레트](09-color-palette.md#저장))

- 화면/로직에서 쓰는 모델(`DDayEvent`)과 DB 모델(`EventEntity`)을 나눠 두었습니다. DB 구조가 바뀌어도 앱 로직은 영향을 받지 않습니다.
- 선택지 값(enum)은 **이름 문자열**로 저장합니다. 그래서 출시 후에는 enum 이름을 바꾸거나 지우면 안 됩니다. (추가는 괜찮음)

## DB 버전과 마이그레이션

DB 구조가 바뀌면 버전을 올리고, 기존 사용자의 데이터를 새 구조로 옮기는 **마이그레이션**을 만들어야 합니다.

| DB 버전 | 상태 | 처리 |
|---|---|---|
| 1 | 개발 중에만 쓴 버전 | 지우고 새로 만듦 |
| 2 | **출시 기준 버전** | 데이터를 절대 지우지 않음 |
| 3 | v1.0.17부터: 태그 테이블과 `events.tagId` 추가 | 2 → 3 자동 마이그레이션. 기존 일정은 태그 없음 |
| 4 | v1.0.29부터: `events.birthYearUnknown` 추가 | 3 → 4 자동 마이그레이션. 기존 일정은 모두 0(연도를 앎) |
| 5 | **현재** (v1.0.31부터): `events.birthEpochDay` 추가 | 4 → 5 자동 마이그레이션. 기존 일정은 비어 있음 |
| 6 이상 | 앞으로 | 반드시 마이그레이션을 만들어야 함 |

- 마이그레이션 없이 버전만 올리면 앱이 일부러 **열리지 않게(크래시)** 해 두었습니다. 실수로 사용자 데이터를 지우는 것보다, 개발 중에 바로 알아차리는 편이 낫기 때문입니다.

### 구조를 바꿀 때 순서

1. `AppDatabase`의 `version`을 올린다.
2. 빌드하면 생기는 새 스키마 JSON(`shared/schemas/.../6.json` 등)을 커밋한다.
3. 마이그레이션을 만든다.
   - 칸/테이블 추가: 자동 마이그레이션 (`autoMigrations`)
   - 칸 이름 변경/삭제: 자동 마이그레이션 + `@RenameColumn` / `@DeleteColumn`
   - 그 밖의 복잡한 변경: `Migrations.kt`의 `MANUAL_MIGRATIONS`에 직접 작성
4. 기기 테스트 `DbMigrationTest`로 기존 데이터가 남는지 확인한다.

## 백업 (v1.0.22)

폰을 바꾸거나 앱을 지웠다 다시 깔아도 일정이 돌아오도록 Android 자동 백업을 씁니다. 서버는 없고, 사용자의 Google 계정 백업(또는 새 폰으로 직접 옮기기)에 맡깁니다.

| 백업하는 파일 | 내용 |
|---|---|
| `dday.db`, `dday.db-wal` | 일정과 태그. `-wal`에는 아직 DB 본 파일에 합쳐지지 않은 최근 변경이 있어 함께 넣습니다 |
| `settings.xml` | 색상 팔레트 같은 설정 |

- 넣지 않는 것: `dday.db-shm`(열 때 새로 만들어짐), 위젯 상태(위젯 번호가 기기마다 달라 새 폰에서는 쓸모없음).
- 설정 파일 두 개를 같게 유지합니다: `res/xml/backup_rules.xml`(Android 11 이하), `res/xml/data_extraction_rules.xml`(Android 12 이상, 클라우드 백업과 기기 간 이동).
- 예전 버전의 DB가 복원되어도 앱을 열 때 마이그레이션으로 현재 버전이 됩니다. 그래서 위의 마이그레이션 규칙이 백업에도 중요합니다.
- 새 파일을 저장하게 되면(예: 다른 설정 파일) 두 백업 설정에도 넣을지 정합니다.

## 관련 코드

- `shared/.../data/EventEntity.kt`: DB 테이블
- `shared/.../data/EventDao.kt`: DB 읽기/쓰기 명령
- `shared/.../data/AppDatabase.kt`: DB 설정
- `shared/.../data/Migrations.kt`: 마이그레이션 규칙
- `shared/.../data/EventRepository.kt`: DB 모델 ↔ 앱 모델 변환
- `shared/.../data/TagEntity.kt`, `TagDao.kt`, `TagRepository.kt`: 태그 테이블과 저장
- `shared/schemas/`: 버전별 DB 구조 기록 (커밋 필수)
- `shared/src/androidDeviceTest/.../DbMigrationTest.kt`: 마이그레이션 기기 테스트
- `androidApp/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml`: 백업 대상 파일
