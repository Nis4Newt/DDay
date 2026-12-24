package com.wandoo.dday.data

import androidx.room.migration.Migration

/*
 * DB 마이그레이션 규칙
 *
 * 앱을 업데이트해도 휴대폰에 있는 DB 파일은 그대로 남는다. 테이블 구조(EventEntity 등)를 바꾸면
 * 옛 DB를 새 구조로 옮기는 코드가 필요하고, 이것이 마이그레이션이다.
 *
 * 구조를 바꿀 때 순서:
 * 1. AppDatabase의 version을 1 올린다. 빌드하면 shared/schemas에 새 버전 JSON이 생긴다(커밋할 것).
 * 2. 변경 종류에 따라 하나를 고른다.
 *    - 칸 추가(기본값 필수), 테이블 추가: 자동 마이그레이션.
 *      @Database(..., autoMigrations = [AutoMigration(from = 2, to = 3), AutoMigration(from = 5, to = 6)])
 *      (2 → 3: 태그 테이블과 events.tagId 추가, 3 → 4: events.birthYearUnknown, 4 → 5: events.birthEpochDay 추가)
 *    - 칸 이름 변경/삭제: 자동 마이그레이션 + AutoMigrationSpec에 @RenameColumn / @DeleteColumn.
 *    - 값 변환 등 그 밖의 경우: 아래 MANUAL_MIGRATIONS에 Migration을 추가한다. 예:
 *        object : Migration(5, 6) {
 *            override fun migrate(connection: SQLiteConnection) {
 *                connection.execSQL("UPDATE events SET repeatType = 'NEW' WHERE repeatType = 'OLD'")
 *            }
 *        }
 * 3. DbMigrationTest(androidDeviceTest)로 출시 기준 DB에서 데이터가 살아남는지 확인한다.
 *
 * 마이그레이션을 빠뜨리고 version만 올리면 앱이 시작할 때 오류로 멈춘다. 데이터를 몰래 지우지 않도록
 * 일부러 그렇게 둔다.
 *
 * enum(CalendarType, RepeatType 등)은 DB에 이름 문자열로 저장된다. 출시 후 항목 이름을 바꾸거나
 * 지우면 옛 데이터를 읽지 못하므로, 바꿔야 한다면 수동 마이그레이션으로 DB 값도 함께 바꾼다.
 */

/** 첫 출시 때의 DB 버전. 이 버전부터는 사용자 데이터가 있으므로 절대 지우지 않는다. */
const val RELEASE_BASELINE_DB_VERSION = 2

/** 출시 전 개발용 DB 버전. 이 버전의 DB는 데이터를 지우고 새로 만든다(개발 기기에만 존재). */
internal val PRE_RELEASE_DB_VERSIONS = intArrayOf(1)

/** 직접 작성한 마이그레이션 목록. 자동 마이그레이션은 여기가 아니라 @Database에 적는다. */
internal val MANUAL_MIGRATIONS: Array<Migration> = arrayOf()
