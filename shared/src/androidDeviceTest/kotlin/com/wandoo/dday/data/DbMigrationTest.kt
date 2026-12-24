package com.wandoo.dday.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.platform.app.InstrumentationRegistry
import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.LunarDate
import com.wandoo.dday.domain.RemovalPolicy
import com.wandoo.dday.domain.RepeatDisplay
import com.wandoo.dday.domain.RepeatType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 출시 기준 버전(2)의 DB에 데이터를 넣어 두고, 현재 앱의 DB 설정으로 열었을 때
 * 마이그레이션을 거쳐 데이터가 그대로 남는지 확인한다.
 *
 * 아래 V2_* SQL은 shared/schemas/.../2.json에서 그대로 옮긴 것이다. 출시된 구조이므로 바꾸지 않는다.
 * 나중에 출시한 버전이 늘어나면, 그 버전의 구조로 만든 DB에서 시작하는 테스트도 추가한다.
 */
class DbMigrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dbFile: File = context.getDatabasePath("migration-test.db")

    @BeforeTest
    fun setUp() = deleteDatabaseFiles()

    @AfterTest
    fun tearDown() = deleteDatabaseFiles()

    @Test
    fun releaseBaselineDataSurvivesUpgrade() = runBlocking {
        createReleaseBaselineDatabase()

        val db = buildAppDatabase(Room.databaseBuilder<AppDatabase>(context, dbFile.absolutePath))
        try {
            val events = EventRepository(db.eventDao()).observeEvents().first().sortedBy { it.id }
            assertEquals(2, events.size)

            val lunar = events[0]
            assertEquals("할머니 생신", lunar.title)
            assertEquals("음력", lunar.memo)
            assertEquals(CalendarType.LUNAR, lunar.calendarType)
            assertEquals(LocalDate(2027, 3, 1), lunar.baseDate)
            assertEquals(LunarDate(2027, 1, 24, isLeapMonth = false), lunar.lunarDate)
            assertEquals(RemovalPolicy.NEVER, lunar.removalPolicy)
            assertEquals(RepeatType.NONE, lunar.repeat.type)

            val monthly = events[1]
            assertEquals("월세", monthly.title)
            assertEquals(CalendarType.SOLAR, monthly.calendarType)
            assertEquals(null, monthly.lunarDate)
            assertEquals(RepeatType.MONTHLY_NTH_WEEKDAY, monthly.repeat.type)
            assertEquals(2, monthly.repeat.nth)
            assertEquals(5, monthly.repeat.weekday)
            assertEquals(RepeatDisplay.NEAREST_ONLY, monthly.repeatDisplay)

            // 버전 3(태그): 기존 일정은 태그 없음, 태그 테이블은 비어 있음
            assertEquals(listOf(null, null), events.map { it.tagId })
            // 버전 4: 기존 일정은 모두 "연도를 앎"
            assertEquals(listOf(false, false), events.map { it.birthYearUnknown })
            // 버전 5: 태어난 날짜 없음
            assertEquals(listOf(null, null), events.map { it.birthDate })
            assertEquals(0, TagRepository(db.tagDao(), db.eventDao()).observeTags().first().size)
        } finally {
            db.close()
        }
    }

    /** Room 없이 SQL로 버전 2 구조의 DB 파일을 직접 만든다(첫 출시 버전 앱이 만든 DB와 같은 상태). */
    private fun createReleaseBaselineDatabase() {
        dbFile.parentFile?.mkdirs()
        val connection = BundledSQLiteDriver().open(dbFile.absolutePath)
        try {
            connection.execSQL(V2_CREATE_EVENTS)
            V2_SETUP_QUERIES.forEach { connection.execSQL(it) }
            connection.execSQL(
                "INSERT INTO events VALUES (1, '할머니 생신', '음력', 'LUNAR', " +
                    "${LocalDate(2027, 3, 1).toEpochDays()}, 2027, 1, 24, 0, 'NEVER', " +
                    "'NONE', 1, 0, 0, 0, 0, 0, 'ALL')",
            )
            connection.execSQL(
                "INSERT INTO events VALUES (2, '월세', '', 'SOLAR', " +
                    "${LocalDate(2026, 1, 1).toEpochDays()}, NULL, NULL, NULL, 0, 'NEVER', " +
                    "'MONTHLY_NTH_WEEKDAY', 1, 0, 0, 2, 5, 0, 'NEAREST_ONLY')",
            )
            connection.execSQL("PRAGMA user_version = $RELEASE_BASELINE_DB_VERSION")
        } finally {
            connection.close()
        }
    }

    private fun deleteDatabaseFiles() {
        listOf("", "-wal", "-shm", "-journal").forEach { File(dbFile.path + it).delete() }
    }

    private companion object {
        const val V2_CREATE_EVENTS =
            "CREATE TABLE IF NOT EXISTS `events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, `memo` TEXT NOT NULL, `calendarType` TEXT NOT NULL, " +
                "`baseEpochDay` INTEGER NOT NULL, `lunarYear` INTEGER, `lunarMonth` INTEGER, " +
                "`lunarDay` INTEGER, `lunarIsLeap` INTEGER NOT NULL, `removalPolicy` TEXT NOT NULL, " +
                "`repeatType` TEXT NOT NULL, `repeatInterval` INTEGER NOT NULL, " +
                "`repeatMonth` INTEGER NOT NULL, `repeatDay` INTEGER NOT NULL, " +
                "`repeatNth` INTEGER NOT NULL, `repeatWeekday` INTEGER NOT NULL, " +
                "`repeatIsLeap` INTEGER NOT NULL, `repeatDisplay` TEXT NOT NULL)"

        val V2_SETUP_QUERIES = listOf(
            "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
            "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                "VALUES(42, '935c9d9febf18ffcbecd5f01927e7f5b')",
        )
    }
}
