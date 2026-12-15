# BUG-007 백업 설정(allowBackup) 미정리

- 심각도: 낮음
- 상태: 열림
- 이슈: [#5](https://github.com/Nis4Newt/DDay/issues/5)
- 발견: 2026-12-15, v1.0.19, 전체 코드 리뷰
- 위치: `androidApp/src/main/AndroidManifest.xml:5`

## 증상

지금은 문제가 보이지 않습니다. `android:allowBackup="true"`라서 Android 자동 백업이 DB 파일(`dday.db`)을 백업합니다. 새 휴대폰으로 옮길 때 일정이 따라오는 장점이 있지만, 어떤 파일을 백업할지 정해 두지 않았습니다.

## 원인

출시 준비 문서([08-release.md](../../planning/08-release.md))에 남은 작업으로 적혀 있고 아직 정하지 않았습니다. Android 12 이상용 `dataExtractionRules`도 없습니다.

## 고치는 방향

백업을 쓸지 먼저 정합니다.

- 쓴다면: `fullBackupContent`(Android 11 이하)와 `dataExtractionRules`(12 이상)에 DB와 설정 파일만 넣습니다. DB의 `-wal`/`-shm` 파일도 함께 다룹니다.
- 안 쓴다면: `allowBackup="false"`.
