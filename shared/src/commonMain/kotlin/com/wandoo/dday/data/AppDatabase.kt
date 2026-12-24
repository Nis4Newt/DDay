package com.wandoo.dday.data

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [EventEntity::class, TagEntity::class],
    version = 5,
    autoMigrations = [
        // 2 → 3: 태그 테이블과 events.tagId 칸 추가(기존 일정은 태그 없음)
        AutoMigration(from = 2, to = 3),
        // 3 → 4: events.birthYearUnknown 칸 추가(기존 일정은 모두 "연도를 앎")
        AutoMigration(from = 3, to = 4),
        // 4 → 5: events.birthEpochDay 칸 추가(기존 일정은 비어 있음)
        AutoMigration(from = 4, to = 5),
    ],
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
    abstract fun tagDao(): TagDao
}

// 실제 구현(actual)은 Room 코드 생성기(KSP)가 만들어 준다. 직접 작성하지 않는다.
@Suppress("KotlinNoActualForExpect", "EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

/** 플랫폼별 빌더(DB 파일 위치 지정)에 공통 설정을 입혀 DB를 만든다. */
fun buildAppDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        // 버전이 바뀌면 마이그레이션으로 데이터를 옮긴다. 규칙은 Migrations.kt 참고.
        .addMigrations(*MANUAL_MIGRATIONS)
        // 출시 전 개발용 버전(1)의 DB만 지우고 새로 만든다. 출시 기준 버전(2) 이후는 절대 지우지 않는다.
        .fallbackToDestructiveMigrationFrom(dropAllTables = true, *PRE_RELEASE_DB_VERSIONS)
        .build()
