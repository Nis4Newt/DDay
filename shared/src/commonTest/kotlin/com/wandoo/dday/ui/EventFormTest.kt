package com.wandoo.dday.ui

import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.LunarConverter
import com.wandoo.dday.domain.LunarDate
import com.wandoo.dday.domain.RemovalPolicy
import com.wandoo.dday.domain.RepeatRule
import com.wandoo.dday.domain.RepeatType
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
    fun tagIsKeptThroughFormAndEvent() {
        val r = input().copy(tagId = 4).toEvent(id = 1, converter = FakeLunar)
        assertIs<FormResult.Success>(r)
        assertEquals(4L, r.event.tagId)
        assertEquals(4L, r.event.toFormInput().tagId)
        // 태그를 고르지 않으면 없음
        assertEquals(null, (input().toEvent(1, FakeLunar) as FormResult.Success).event.tagId)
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

    @Test
    fun editFormFillsUnusedRuleFieldsFromStartDate() {
        val today = LocalDate(2026, 12, 10)
        // 시작일 2026-05-14 (목요일, 그 달 둘째 주)
        fun saved(i: FormInput) = (i.toEvent(1, FakeLunar) as FormResult.Success).event.toFormInput()

        // 매주 화요일 일정을 수정하면서 매달 n일로 바꾸면, 일 칸은 저장된 기본값 1이 아니라 시작일의 14
        val weekly = saved(input(d = "14").copy(repeatType = RepeatType.WEEKLY, weekday = 2))
        assertEquals(2, weekly.weekday)
        assertEquals("14", weekly.ruleDay)
        assertEquals("14", weekly.selectRepeatType(RepeatType.MONTHLY_DAY, today, FakeLunar).ruleDay)

        // 매달 20일 일정을 매주로 바꾸면 요일은 저장된 기본값(월요일)이 아니라 시작일의 목요일
        val monthly = saved(input(d = "14").copy(repeatType = RepeatType.MONTHLY_DAY, ruleDay = "20"))
        assertEquals("20", monthly.ruleDay)
        assertEquals(4, monthly.weekday)
        assertEquals(2, monthly.nth)

        // 음력 매년(음력 3월 7일) 일정을 매달 n일로 바꾸면 일 칸은 음력 일이 아니라 시작일의 일
        val lunarYearly = saved(input(d = "14").copy(repeatType = RepeatType.LUNAR_YEARLY, ruleMonth = "3", ruleDay = "7"))
        assertEquals("7", lunarYearly.ruleDay)
        assertEquals("14", lunarYearly.selectRepeatType(RepeatType.MONTHLY_DAY, today, FakeLunar).ruleDay)
    }

    @Test
    fun calendarButtonOnlyForSolarDates() {
        assertEquals(true, input().usesSolarDate)
        assertEquals(false, input().copy(calendarType = CalendarType.LUNAR).usesSolarDate)
        assertEquals(true, input().copy(repeatType = RepeatType.WEEKLY).usesSolarDate) // 반복 시작일은 양력
    }

    @Test
    fun onlySavedLunarEventsUseLunarFields() {
        // #25: 새 일반 일정에는 음력이 없고, 예전에 음력으로 저장한 일정만 음력 칸을 보인다.
        assertEquals(false, newFormInput(LocalDate(2026, 12, 24)).usesLunar)
        fun saved(i: FormInput) = (i.toEvent(1, FakeLunar) as FormResult.Success).event.toFormInput()
        assertEquals(true, saved(input().copy(calendarType = CalendarType.LUNAR)).usesLunar)
        assertEquals(true, saved(input().copy(repeatType = RepeatType.LUNAR_YEARLY)).usesLunar)
        assertEquals(false, saved(input().copy(repeatType = RepeatType.YEARLY)).usesLunar)
    }

    @Test
    fun typedDateReadsValidDateOnly() {
        assertEquals(LocalDate(2026, 5, 1), input().typedDate())
        assertEquals(null, input(d = "31", m = "2").typedDate())
        assertEquals(null, input(y = "").typedDate())
    }

    @Test
    fun pickedDateFillsFields() {
        val r = input().withDate(LocalDate(1990, 12, 25))
        assertEquals(Triple("1990", "12", "25"), Triple(r.year, r.month, r.day))
    }

    @Test
    fun pickerMillisRoundTrip() {
        listOf(LocalDate(1900, 1, 1), LocalDate(1970, 1, 1), LocalDate(2026, 12, 13), LocalDate(2100, 12, 31)).forEach {
            assertEquals(it, pickerMillisToDate(it.toPickerMillis()))
        }
        assertEquals(0L, LocalDate(1970, 1, 1).toPickerMillis())
    }

    @Test
    fun pickerTextIsKorean() {
        assertEquals("2026년 12월", koreanMonthYear(LocalDate(2026, 12, 14)))
        assertEquals("2026년 12월 14일 (월)", koreanDate(LocalDate(2026, 12, 14)))
    }
}
