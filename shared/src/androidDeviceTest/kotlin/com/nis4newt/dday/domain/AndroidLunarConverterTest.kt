package com.nis4newt.dday.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** 실제 기기/에뮬레이터의 ICU 달력으로 알려진 음력 날짜를 확인한다. */
class AndroidLunarConverterTest {
    private val converter = AndroidLunarConverter()

    @Test
    fun lunarNewYear() {
        assertEquals(LocalDate(2025, 1, 29), converter.toSolar(LunarDate(2025, 1, 1)))
        assertEquals(LocalDate(2026, 2, 17), converter.toSolar(LunarDate(2026, 1, 1)))
        assertEquals(LunarDate(2026, 1, 1), converter.toLunar(LocalDate(2026, 2, 17)))
    }

    @Test
    fun leapMonth() {
        // 2025년에는 윤6월이 있고, 윤6월 1일은 양력 7월 25일이다.
        assertEquals(LocalDate(2025, 7, 25), converter.toSolar(LunarDate(2025, 6, 1, isLeapMonth = true)))
    }
}
