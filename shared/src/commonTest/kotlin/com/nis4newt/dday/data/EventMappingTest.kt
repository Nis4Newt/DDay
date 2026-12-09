package com.nis4newt.dday.data

import com.nis4newt.dday.domain.CalendarType
import com.nis4newt.dday.domain.DDayEvent
import com.nis4newt.dday.domain.LunarDate
import com.nis4newt.dday.domain.RemovalPolicy
import com.nis4newt.dday.domain.RepeatDisplay
import com.nis4newt.dday.domain.RepeatInterval
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EventMappingTest {
    @Test
    fun solarEventRoundTrips() {
        val e = DDayEvent(id = 3, title = "시험", memo = "메모", baseDate = LocalDate(2026, 5, 1))
        assertEquals(e, e.toEntity().toDomain())
        assertNull(e.toEntity().lunarYear)
    }

    @Test
    fun lunarEventRoundTrips() {
        val e = DDayEvent(
            id = 7, title = "생일", calendarType = CalendarType.LUNAR, baseDate = LocalDate(2025, 1, 29),
            lunarDate = LunarDate(2025, 1, 1, isLeapMonth = true),
            removalPolicy = RemovalPolicy.AFTER_MONTH, repeatInterval = RepeatInterval.YEARLY,
            repeatDisplay = RepeatDisplay.NEAREST_ONLY,
        )
        assertEquals(e, e.toEntity().toDomain())
    }
}
