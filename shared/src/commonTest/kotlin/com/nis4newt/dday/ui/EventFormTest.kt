package com.nis4newt.dday.ui

import com.nis4newt.dday.domain.CalendarType
import com.nis4newt.dday.domain.LunarConverter
import com.nis4newt.dday.domain.LunarDate
import com.nis4newt.dday.domain.RemovalPolicy
import com.nis4newt.dday.domain.RepeatRule
import com.nis4newt.dday.domain.RepeatType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class EventFormTest {
    /** 음력 월/일을 같은 숫자의 양력으로 취급하는 가짜 변환기. 윤달과 30일은 "없는 날짜"로 본다. */
    private object FakeLunar : LunarConverter {
        override fun toLunar(date: LocalDate) = LunarDate(date.year, date.month.number, date.day)
        override fun toSolar(lunar: LunarDate): LocalDate? =
            if (lunar.isLeapMonth || lunar.day > 28) null else LocalDate(lunar.year, lunar.month, lunar.day)
    }

    private fun input(y: String = "2026", m: String = "5", d: String = "1", title: String = "시험") =
        FormInput(title = title, year = y, month = m, day = d)

    @Test
    fun validSolarInputBuildsEvent() {
        val r = input().toEvent(id = 5, converter = FakeLunar)
        assertIs<FormResult.Success>(r)
        assertEquals(LocalDate(2026, 5, 1), r.event.baseDate)
        assertEquals(5, r.event.id)
    }

    @Test
    fun rejectsBlankTitleBadNumbersAndImpossibleDates() {
        assertIs<FormResult.Error>(input(title = "  ").toEvent(0, FakeLunar))
        assertIs<FormResult.Error>(input(y = "").toEvent(0, FakeLunar))
        assertIs<FormResult.Error>(input(m = "2", d = "30").toEvent(0, FakeLunar))
        assertIs<FormResult.Error>(input(m = "13").toEvent(0, FakeLunar))
    }

    @Test
    fun lunarInputUsesConverterAndRejectsMissingDates() {
        val ok = input().copy(calendarType = CalendarType.LUNAR).toEvent(0, FakeLunar)
        assertIs<FormResult.Success>(ok)
        assertEquals(LunarDate(2026, 5, 1), ok.event.lunarDate)
        assertIs<FormResult.Error>(input(d = "30").copy(calendarType = CalendarType.LUNAR).toEvent(0, FakeLunar))
        assertIs<FormResult.Error>(input().copy(calendarType = CalendarType.LUNAR, isLeapMonth = true).toEvent(0, FakeLunar))
    }

    @Test
    fun rejectsOneTimeEventAlreadyPastItsRemovalDate() {
        val today = LocalDate(2026, 12, 10)
        val yesterday = input(m = "12", d = "9").copy(removalPolicy = RemovalPolicy.IMMEDIATELY)
        assertIs<FormResult.Error>(yesterday.toEvent(0, FakeLunar, today))
        assertIs<FormResult.Success>(yesterday.toEvent(0, FakeLunar)) // today 없이는 검사하지 않는다
        assertIs<FormResult.Success>(input(m = "12", d = "10").copy(removalPolicy = RemovalPolicy.IMMEDIATELY).toEvent(0, FakeLunar, today))
        assertIs<FormResult.Success>(yesterday.copy(removalPolicy = RemovalPolicy.NEVER).toEvent(0, FakeLunar, today))
    }

    @Test
    fun switchCalendarFillsTodayInThatCalendar() {
        val today = LocalDate(2026, 12, 10)
        val lunar = input().switchCalendar(CalendarType.LUNAR, today, FakeLunar)
        assertEquals(CalendarType.LUNAR, lunar.calendarType)
        assertEquals(listOf("2026", "12", "10"), listOf(lunar.year, lunar.month, lunar.day))
        val solar = lunar.copy(day = "3").switchCalendar(CalendarType.SOLAR, today, FakeLunar)
        assertEquals("10", solar.day)
        // 이미 선택된 종류를 다시 누르면 입력한 날짜를 유지한다.
        assertEquals("1", input().switchCalendar(CalendarType.SOLAR, today, FakeLunar).day)
    }

    @Test
    fun repeatRuleIsBuiltAndValidated() {
        val nth = input().copy(repeatType = RepeatType.MONTHLY_NTH_WEEKDAY, nth = 3, weekday = 2).toEvent(0, FakeLunar)
        assertIs<FormResult.Success>(nth)
        assertEquals(RepeatRule(RepeatType.MONTHLY_NTH_WEEKDAY, nth = 3, weekday = 2), nth.event.repeat)
        assertEquals(LocalDate(2026, 5, 1), nth.event.baseDate) // 시작일

        val feb29 = input().copy(repeatType = RepeatType.YEARLY, ruleMonth = "2", ruleDay = "29").toEvent(0, FakeLunar)
        assertIs<FormResult.Success>(feb29)
        assertIs<FormResult.Error>(input().copy(repeatType = RepeatType.YEARLY, ruleMonth = "2", ruleDay = "30").toEvent(0, FakeLunar))
        assertIs<FormResult.Error>(input().copy(repeatType = RepeatType.MONTHLY_DAY, ruleDay = "32").toEvent(0, FakeLunar))
        assertIs<FormResult.Error>(input().copy(repeatType = RepeatType.EVERY_N_DAYS, interval = "0").toEvent(0, FakeLunar))

        val lunarYearly = input().copy(repeatType = RepeatType.LUNAR_YEARLY, ruleMonth = "6", ruleDay = "30", ruleLeap = true)
            .toEvent(0, FakeLunar)
        assertIs<FormResult.Success>(lunarYearly)
        assertEquals(CalendarType.LUNAR, lunarYearly.event.calendarType)
    }

    @Test
    fun choosingRepeatWhileLunarDateResetsStartToSolarToday() {
        val today = LocalDate(2026, 12, 10)
        val lunarOneTime = input().copy(calendarType = CalendarType.LUNAR, isLeapMonth = true)
        val weekly = lunarOneTime.selectRepeatType(RepeatType.WEEKLY, today, FakeLunar)
        assertEquals(CalendarType.SOLAR, weekly.calendarType)
        assertEquals(listOf("2026", "12", "10"), listOf(weekly.year, weekly.month, weekly.day))
    }

    @Test
    fun editFormRestoresRepeatRule() {
        val event = (input().copy(repeatType = RepeatType.EVERY_N_MONTHS, interval = "3").toEvent(4, FakeLunar) as FormResult.Success).event
        val restored = event.toFormInput()
        assertEquals(RepeatType.EVERY_N_MONTHS, restored.repeatType)
        assertEquals("3", restored.interval)
        assertEquals(event, restored.toEvent(4, FakeLunar).let { (it as FormResult.Success).event })
    }
}
