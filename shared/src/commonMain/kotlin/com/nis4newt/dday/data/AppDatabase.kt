package com.nis4newt.dday.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

@Database(entities = [EventEntity::class], version = 2)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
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
        // 출시 전 개발 단계: DB 버전이 바뀌면 기존 데이터를 지우고 새로 만든다.
        // 출시 후에는 사용자 데이터가 사라지므로, 이 줄을 빼고 Migration(데이터 이전 코드)을 작성해야 한다.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
