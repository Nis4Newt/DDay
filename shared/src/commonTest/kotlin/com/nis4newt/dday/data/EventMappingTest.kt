package com.nis4newt.dday.data

import com.nis4newt.dday.domain.CalendarType
import com.nis4newt.dday.domain.DDayEvent
import com.nis4newt.dday.domain.LunarDate
import com.nis4newt.dday.domain.RemovalPolicy
import com.nis4newt.dday.domain.RepeatDisplay
import com.nis4newt.dday.domain.RepeatRule
import com.nis4newt.dday.domain.RepeatType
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
    fun repeatRuleRoundTrips() {
        val e = DDayEvent(
            id = 9, title = "회의", baseDate = LocalDate(2026, 1, 1),
            repeat = RepeatRule(RepeatType.MONTHLY_NTH_WEEKDAY, interval = 1, month = 3, day = 4, nth = 2, weekday = 5, isLeapMonth = true),
            repeatDisplay = RepeatDisplay.ALL,
        )
        assertEquals(e, e.toEntity().toDomain())
    }
}
