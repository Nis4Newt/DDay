package com.wandoo.dday.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 한국 음력 표(#14). */
class KoreanLunarConverterTest {
    /** 표를 벗어난 날짜가 넘어왔는지 알아보기 위한 가짜 변환기. */
    private object Outside : LunarConverter {
        override fun toLunar(date: LocalDate) = LunarDate(1, 1, 1)
        override fun toSolar(lunar: LunarDate) = LocalDate(1, 1, 1)
    }

    private val converter = KoreanLunarConverter(Outside)

    private fun assertSame(solar: LocalDate, lunar: LunarDate) {
        assertEquals(lunar, converter.toLunar(solar))
        assertEquals(solar, converter.toSolar(lunar))
    }

    @Test
    fun koreanHolidays() {
        assertSame(LocalDate(2025, 1, 29), LunarDate(2025, 1, 1))
        assertSame(LocalDate(2026, 2, 17), LunarDate(2026, 1, 1))
        assertSame(LocalDate(2026, 9, 25), LunarDate(2026, 8, 15))
        // 중국과 하루 다른 설날
        assertSame(LocalDate(1988, 2, 18), LunarDate(1988, 1, 1))
        assertSame(LocalDate(1997, 2, 8), LunarDate(1997, 1, 1))
        assertSame(LocalDate(2027, 2, 7), LunarDate(2027, 1, 1))
        assertSame(LocalDate(2028, 1, 27), LunarDate(2028, 1, 1))
        // 중국과 하루 다른 부처님오신날
        assertSame(LocalDate(2023, 5, 27), LunarDate(2023, 4, 8))
    }

    @Test
    fun koreanLeapMonths() {
        assertSame(LocalDate(2025, 7, 25), LunarDate(2025, 6, 1, isLeapMonth = true))
        // 중국은 2012년 윤4월, 2017년 윤6월
        assertSame(LocalDate(2012, 4, 21), LunarDate(2012, 3, 1, isLeapMonth = true))
        assertNull(converter.toSolar(LunarDate(2012, 4, 1, isLeapMonth = true)))
        assertSame(LocalDate(2017, 6, 24), LunarDate(2017, 5, 1, isLeapMonth = true))
        assertNull(converter.toSolar(LunarDate(2017, 6, 1, isLeapMonth = true)))
    }

    @Test
    fun missingDatesAreNull() {
        assertNull(converter.toSolar(LunarDate(2026, 6, 1, isLeapMonth = true)))
        assertNull(converter.toSolar(LunarDate(2026, 13, 1)))
        assertNull(converter.toSolar(LunarDate(2026, 0, 1)))
        assertNull(converter.toSolar(LunarDate(2026, 1, 0)))
        assertNull(converter.toSolar(LunarDate(2026, 1, 31)))
        // 2017년 1월은 29일까지(2월 26일이 2월 1일)
        assertNull(converter.toSolar(LunarDate(2017, 1, 30)))
        assertSame(LocalDate(2017, 2, 26), LunarDate(2017, 2, 1))
    }

    /** 앱이 받는 1900~2100년의 모든 날을 왕복 변환하고, 표를 만든 원본 자료로 계산한 값과 전체가 같은지 본다. */
    @Test
    fun everyDayMatchesSource() {
        var date = LocalDate(1900, 1, 1)
        var hash = 7
        var days = 0
        while (date <= LocalDate(2100, 12, 31)) {
            val l = converter.toLunar(date)
            assertEquals(date, converter.toSolar(l))
            hash = hash * 31 + (l.year * 10000 + l.month * 100 + l.day) * 2 + if (l.isLeapMonth) 1 else 0
            days++
            date = date.plus(1, DateTimeUnit.DAY)
        }
        assertEquals(73414, days)
        assertEquals(-814603564, hash)
    }

    @Test
    fun datesOutsideTableUsePlatformCalendar() {
        assertSame(LocalDate(1899, 2, 10), LunarDate(1899, 1, 1))
        assertEquals(LunarDate(1, 1, 1), converter.toLunar(LocalDate(1899, 2, 9)))
        assertEquals(2100, converter.toLunar(LocalDate(2101, 1, 28)).year)
        assertEquals(LunarDate(1, 1, 1), converter.toLunar(LocalDate(2101, 1, 29)))
        assertEquals(LocalDate(1, 1, 1), converter.toSolar(LunarDate(1898, 1, 1)))
        assertEquals(LocalDate(1, 1, 1), converter.toSolar(LunarDate(2101, 1, 1)))
    }
}
