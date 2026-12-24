package com.wandoo.dday.data

import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarDate
import com.wandoo.dday.domain.RemovalPolicy
import com.wandoo.dday.domain.RepeatDisplay
import com.wandoo.dday.domain.RepeatRule
import com.wandoo.dday.domain.RepeatType
import com.wandoo.dday.domain.Tag
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EventMappingTest {
    @Test
    fun solarOneTimeEventRoundTrips() {
        val e = DDayEvent(id = 3, title = "시험", memo = "메모", baseDate = LocalDate(2026, 5, 1))
        assertEquals(e, e.toEntity().toDomain())
        assertNull(e.toEntity().lunarYear)
    }

    @Test
    fun lunarOneTimeEventRoundTrips() {
        val e = DDayEvent(
            id = 7, title = "제사", calendarType = CalendarType.LUNAR, baseDate = LocalDate(2025, 7, 25),
            lunarDate = LunarDate(2025, 6, 1, isLeapMonth = true), removalPolicy = RemovalPolicy.AFTER_MONTH,
        )
        assertEquals(e, e.toEntity().toDomain())
    }

    @Test
    fun tagRoundTrips() {
        val e = DDayEvent(id = 2, title = "생일", baseDate = LocalDate(2026, 8, 1), tagId = 5)
        assertEquals(e, e.toEntity().toDomain())
        assertNull(DDayEvent(title = "x", baseDate = LocalDate(2026, 1, 1)).toEntity().tagId)

        val tag = Tag(id = 5, name = "생일", icon = "🎂")
        assertEquals(tag, tag.toEntity().toDomain())
    }

    @Test
    fun birthYearUnknownRoundTrips() {
        val e = DDayEvent(id = 4, title = "엄마", baseDate = LocalDate(2026, 5, 1), tagId = -1, birthYearUnknown = true)
        assertEquals(e, e.toEntity().toDomain())
        val once = e.copy(birthYearUnknown = false, birthDate = LocalDate(1960, 5, 1)) // 1970년 이전(음수 epoch day)
        assertEquals(once, once.toEntity().toDomain())
    }

    @Test
    fun repeatRuleRoundTrips() {
        val e = DDayEvent(
            id = 9, title = "회의", baseDate = LocalDate(2026, 1, 1),
            repeat = RepeatRule(RepeatType.MONTHLY_NTH_WEEKDAY, interval = 1, month = 3, day = 4, nth = 2, weekday = 5, isLeapMonth = true),
            repeatDisplay = RepeatDisplay.ALL,
        )
        assertEquals(e, e.toEntity().toDomain())
    }
}
