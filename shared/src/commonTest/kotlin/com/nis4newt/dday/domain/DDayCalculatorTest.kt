package com.nis4newt.dday.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DDayCalculatorTest {

    private object NoLunar : LunarConverter {
        override fun toLunar(date: LocalDate) = error("not used")
        override fun toSolar(lunar: LunarDate): LocalDate? = null
    }

    /** 음력 월/일을 같은 숫자의 양력 월/일로 매핑하는 가짜 변환기(윤달은 없음). */
    private object FakeLunar : LunarConverter {
        override fun toLunar(date: LocalDate) = error("not used")
        override fun toSolar(lunar: LunarDate): LocalDate? =
            if (lunar.isLeapMonth || lunar.day > 28) null else LocalDate(lunar.year, lunar.month, lunar.day)
    }

    private val calc = DDayCalculator(NoLunar)
    private fun d(y: Int, m: Int, day: Int) = LocalDate(y, m, day)
    private fun event(
        base: LocalDate,
        repeat: RepeatInterval = RepeatInterval.NONE,
        removal: RemovalPolicy = RemovalPolicy.NEVER,
        display: RepeatDisplay = RepeatDisplay.ALL,
    ) = DDayEvent(title = "t", baseDate = base, repeatInterval = repeat, removalPolicy = removal, repeatDisplay = display)

    @Test
    fun labels() {
        assertEquals("D-Day", DDayCalculator.label(0))
        assertEquals("D-5", DDayCalculator.label(5))
        assertEquals("D+3", DDayCalculator.label(-3))
        assertEquals(10, DDayCalculator.daysBetween(d(2026, 1, 1), d(2026, 1, 11)))
        assertEquals(-1, DDayCalculator.daysBetween(d(2026, 1, 2), d(2026, 1, 1)))
    }

    @Test
    fun weeklyOccurrences() {
        val result = calc.occurrences(event(d(2026, 1, 1), RepeatInterval.WEEKLY), d(2026, 1, 1), d(2026, 1, 22))
        assertEquals(listOf(d(2026, 1, 1), d(2026, 1, 8), d(2026, 1, 15), d(2026, 1, 22)), result)
    }

    @Test
    fun monthlyClampsToEndOfMonthWithoutDrift() {
        val result = calc.occurrences(event(d(2026, 1, 31), RepeatInterval.MONTHLY), d(2026, 1, 1), d(2026, 4, 30))
        assertEquals(listOf(d(2026, 1, 31), d(2026, 2, 28), d(2026, 3, 31), d(2026, 4, 30)), result)
    }

    @Test
    fun nearestOnlyPicksNextUpcoming() {
        val e = event(d(2020, 3, 1), RepeatInterval.YEARLY, display = RepeatDisplay.NEAREST_ONLY)
        assertEquals(listOf(d(2026, 3, 1)), calc.displayDates(e, d(2026, 2, 1), d(2025, 1, 1), d(2027, 1, 1)))
        assertEquals(d(2027, 3, 1), calc.nextOccurrence(e, d(2026, 3, 2)))
    }

    @Test
    fun occurrencesNeverBeforeBaseDate() {
        val result = calc.occurrences(event(d(2026, 6, 1), RepeatInterval.YEARLY), d(2020, 1, 1), d(2027, 12, 31))
        assertEquals(listOf(d(2026, 6, 1), d(2027, 6, 1)), result)
    }

    @Test
    fun removalPolicies() {
        val base = d(2026, 1, 10)
        assertFalse(calc.shouldRemove(event(base, removal = RemovalPolicy.IMMEDIATELY), base))
        assertTrue(calc.shouldRemove(event(base, removal = RemovalPolicy.IMMEDIATELY), d(2026, 1, 11)))
        assertFalse(calc.shouldRemove(event(base, removal = RemovalPolicy.AFTER_WEEK), d(2026, 1, 17)))
        assertTrue(calc.shouldRemove(event(base, removal = RemovalPolicy.AFTER_WEEK), d(2026, 1, 18)))
        assertTrue(calc.shouldRemove(event(base, removal = RemovalPolicy.AFTER_MONTH), d(2026, 2, 11)))
        assertFalse(calc.shouldRemove(event(base, removal = RemovalPolicy.NEVER), d(2030, 1, 1)))
        assertFalse(calc.shouldRemove(event(base, RepeatInterval.YEARLY, RemovalPolicy.IMMEDIATELY), d(2030, 1, 1)))
    }

    @Test
    fun lunarYearlyFallsBackFromLeapMonthToNormalMonth() {
        val lunar = DDayCalculator(FakeLunar)
        val e = DDayEvent(
            title = "t", calendarType = CalendarType.LUNAR, baseDate = d(2024, 5, 10),
            lunarDate = LunarDate(2024, 5, 10, isLeapMonth = true), repeatInterval = RepeatInterval.YEARLY,
        )
        // FakeLunar에는 윤달이 없으므로 평달(5월 10일)로 대체되어야 한다.
        assertEquals(listOf(d(2025, 5, 10), d(2026, 5, 10)), lunar.occurrences(e, d(2025, 1, 1), d(2026, 12, 31)))
    }

    @Test
    fun lunarDay30FallsBackTo29() {
        val converter = object : LunarConverter {
            override fun toLunar(date: LocalDate) = error("not used")
            override fun toSolar(lunar: LunarDate) =
                if (lunar.day == 30) null else LocalDate(lunar.year, lunar.month, lunar.day)
        }
        val e = DDayEvent(
            title = "t", calendarType = CalendarType.LUNAR, baseDate = d(2025, 3, 1),
            lunarDate = LunarDate(2025, 3, 30), repeatInterval = RepeatInterval.YEARLY,
        )
        assertEquals(listOf(d(2026, 3, 29)), DDayCalculator(converter).occurrences(e, d(2026, 1, 1), d(2026, 12, 31)))
        assertNull(converter.toSolar(LunarDate(2026, 3, 30)))
    }
}
