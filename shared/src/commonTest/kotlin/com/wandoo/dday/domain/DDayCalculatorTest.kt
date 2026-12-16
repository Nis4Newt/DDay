package com.wandoo.dday.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 참고: 2026-01-01은 목요일, 2026-02-01과 2026-03-01은 일요일, 2026-04-01은 수요일. */
class DDayCalculatorTest {

    private object NoLunar : LunarConverter {
        override fun toLunar(date: LocalDate) = error("not used")
        override fun toSolar(lunar: LunarDate): LocalDate? = null
    }

    /** 음력 월/일을 같은 숫자의 양력 월/일로 취급하는 가짜 변환기. 윤달과 30일은 "없는 날짜". */
    private object FakeLunar : LunarConverter {
        override fun toLunar(date: LocalDate) = error("not used")
        override fun toSolar(lunar: LunarDate): LocalDate? =
            if (lunar.isLeapMonth || lunar.day > 29) null else LocalDate(lunar.year, lunar.month, lunar.day)
    }

    private val calc = DDayCalculator(NoLunar)
    private fun d(y: Int, m: Int, day: Int) = LocalDate(y, m, day)
    private fun event(
        start: LocalDate,
        rule: RepeatRule = RepeatRule(),
        removal: RemovalPolicy = RemovalPolicy.NEVER,
        display: RepeatDisplay = RepeatDisplay.ALL,
    ) = DDayEvent(title = "t", baseDate = start, repeat = rule, removalPolicy = removal, repeatDisplay = display)

    private fun occ(rule: RepeatRule, start: LocalDate, from: LocalDate, to: LocalDate, c: DDayCalculator = calc) =
        c.occurrences(event(start, rule), from, to)

    @Test
    fun labels() {
        assertEquals("D-Day", DDayCalculator.label(0))
        assertEquals("D-5", DDayCalculator.label(5))
        assertEquals("D+3", DDayCalculator.label(-3))
        assertEquals(10, DDayCalculator.daysBetween(d(2026, 1, 1), d(2026, 1, 11)))
        assertEquals(-1, DDayCalculator.daysBetween(d(2026, 1, 2), d(2026, 1, 1)))
    }

    @Test
    fun weeklyOnWeekdayFromStart() {
        val monday = RepeatRule(RepeatType.WEEKLY, weekday = 1)
        assertEquals(listOf(d(2026, 1, 5), d(2026, 1, 12), d(2026, 1, 19)), occ(monday, d(2026, 1, 1), d(2026, 1, 1), d(2026, 1, 20)))
    }

    @Test
    fun monthlyDaySkipsMonthsWithoutThatDay() {
        val r = RepeatRule(RepeatType.MONTHLY_DAY, day = 31)
        assertEquals(listOf(d(2026, 1, 31), d(2026, 3, 31), d(2026, 5, 31)), occ(r, d(2026, 1, 1), d(2026, 1, 1), d(2026, 6, 30)))
    }

    @Test
    fun monthlyNthWeekday() {
        val secondTue = RepeatRule(RepeatType.MONTHLY_NTH_WEEKDAY, nth = 2, weekday = 2)
        assertEquals(listOf(d(2026, 1, 13)), occ(secondTue, d(2026, 1, 1), d(2026, 1, 1), d(2026, 1, 31)))
        // 다섯 번째 목요일이 없는 2·3월은 건너뛴다.
        val fifthThu = RepeatRule(RepeatType.MONTHLY_NTH_WEEKDAY, nth = 5, weekday = 4)
        assertEquals(listOf(d(2026, 1, 29), d(2026, 4, 30)), occ(fifthThu, d(2026, 1, 1), d(2026, 1, 1), d(2026, 4, 30)))
    }

    @Test
    fun monthlyLastWeekdayAndLastDay() {
        val lastFri = RepeatRule(RepeatType.MONTHLY_LAST_WEEKDAY, weekday = 5)
        assertEquals(listOf(d(2026, 1, 30), d(2026, 2, 27)), occ(lastFri, d(2026, 1, 1), d(2026, 1, 1), d(2026, 2, 28)))
        val lastDay = RepeatRule(RepeatType.MONTHLY_LAST_DAY)
        assertEquals(listOf(d(2026, 1, 31), d(2026, 2, 28), d(2026, 3, 31)), occ(lastDay, d(2026, 1, 1), d(2026, 1, 1), d(2026, 3, 31)))
    }

    @Test
    fun yearlyFeb29FallsBackToFeb28() {
        val r = RepeatRule(RepeatType.YEARLY, month = 2, day = 29)
        assertEquals(
            listOf(d(2024, 2, 29), d(2025, 2, 28), d(2026, 2, 28), d(2027, 2, 28), d(2028, 2, 29)),
            occ(r, d(2024, 1, 1), d(2024, 1, 1), d(2028, 12, 31)),
        )
    }

    @Test
    fun everyNDaysAndWeeks() {
        val tenDays = RepeatRule(RepeatType.EVERY_N_DAYS, interval = 10)
        assertEquals(listOf(d(2026, 1, 21), d(2026, 1, 31)), occ(tenDays, d(2026, 1, 1), d(2026, 1, 15), d(2026, 2, 1)))
        val twoWeeks = RepeatRule(RepeatType.EVERY_N_WEEKS, interval = 2)
        assertEquals(listOf(d(2026, 1, 1), d(2026, 1, 15), d(2026, 1, 29)), occ(twoWeeks, d(2026, 1, 1), d(2026, 1, 1), d(2026, 2, 11)))
    }

    @Test
    fun everyNMonthsUsesNearestDayInMonth() {
        val monthly = RepeatRule(RepeatType.EVERY_N_MONTHS, interval = 1)
        assertEquals(
            listOf(d(2026, 1, 31), d(2026, 2, 28), d(2026, 3, 31), d(2026, 4, 30)),
            occ(monthly, d(2026, 1, 31), d(2026, 1, 1), d(2026, 4, 30)),
        )
        val quarterly = RepeatRule(RepeatType.EVERY_N_MONTHS, interval = 3)
        assertEquals(listOf(d(2026, 7, 31), d(2026, 10, 31)), occ(quarterly, d(2026, 1, 31), d(2026, 6, 1), d(2026, 12, 31)))
    }

    @Test
    fun noOccurrencesBeforeStartDate() {
        val r = RepeatRule(RepeatType.YEARLY, month = 6, day = 1)
        assertEquals(listOf(d(2026, 6, 1), d(2027, 6, 1)), occ(r, d(2026, 6, 1), d(2020, 1, 1), d(2027, 12, 31)))
    }

    @Test
    fun nearestOnlyPicksNextUpcoming() {
        val e = event(d(2020, 3, 1), RepeatRule(RepeatType.YEARLY, month = 3, day = 1), display = RepeatDisplay.NEAREST_ONLY)
        assertEquals(listOf(d(2026, 3, 1)), calc.displayDates(e, d(2026, 2, 1)))
        assertEquals(d(2027, 3, 1), calc.nextOccurrence(e, d(2026, 3, 2)))
        // 간격이 2년보다 긴 반복도 다음 회차를 찾는다.
        val far = event(d(2026, 1, 1), RepeatRule(RepeatType.EVERY_N_DAYS, interval = 999))
        assertEquals(d(2028, 9, 26), calc.nextOccurrence(far, d(2026, 1, 2)))
        // 999개월(약 83년) 간격도 찾는다.
        val veryFar = event(d(2026, 1, 1), RepeatRule(RepeatType.EVERY_N_MONTHS, interval = 999), display = RepeatDisplay.NEAREST_ONLY)
        assertEquals(listOf(d(2109, 4, 1)), calc.displayDates(veryFar, d(2026, 1, 2)))
    }

    @Test
    fun allDisplayShowsLatestPastAndAtMost12Upcoming() {
        val weekly = event(d(2026, 1, 5), RepeatRule(RepeatType.WEEKLY, weekday = 1))
        val today = d(2026, 3, 4) // 수요일
        val shown = calc.displayDates(weekly, today)
        assertEquals(13, shown.size)
        assertEquals(d(2026, 3, 2), shown.first()) // 지난 회차는 가장 최근 1개
        assertEquals(d(2026, 3, 9), shown[1])
        assertEquals(d(2026, 5, 25), shown.last()) // 다가올 회차 12개

        // 기간 제한이 없으므로 매년 반복도 개수(12회)로만 제한된다.
        val yearly = event(d(2026, 1, 1), RepeatRule(RepeatType.YEARLY, month = 6, day = 1))
        val years = calc.displayDates(yearly, today)
        assertEquals(12, years.size)
        assertEquals(d(2037, 6, 1), years.last())
    }

    @Test
    fun longIntervalKeepsPastOccurrence() {
        // BUG-004 (#2): 18개월 반복의 직전 회차가 1년보다 전이어도 보인다.
        val e = event(d(2024, 12, 1), RepeatRule(RepeatType.EVERY_N_MONTHS, interval = 18))
        val shown = calc.displayDates(e, d(2027, 7, 1))
        assertEquals(d(2026, 6, 1), shown.first())
        assertEquals(d(2027, 12, 1), shown[1])
        assertEquals(13, shown.size)
    }

    @Test
    fun veryLongIntervalNeverDisappears() {
        // BUG-004 (#2): 120개월 반복은 지난 회차도 1년 밖, 다음 회차도 5년 밖이었지만 이제 둘 다 보인다.
        val e = event(d(2020, 1, 1), RepeatRule(RepeatType.EVERY_N_MONTHS, interval = 120))
        val shown = calc.displayDates(e, d(2024, 6, 1))
        assertEquals(listOf(d(2020, 1, 1), d(2030, 1, 1), d(2040, 1, 1)), shown.take(3))
        assertEquals(13, shown.size)
    }

    @Test
    fun noPastOccurrenceBeforeStartDate() {
        val e = event(d(2026, 3, 10), RepeatRule(RepeatType.WEEKLY, weekday = 1))
        assertEquals(null, calc.previousOccurrence(e, d(2026, 3, 4)))
        assertEquals(d(2026, 3, 16), calc.displayDates(e, d(2026, 3, 4)).first())
        // 오늘이 회차면 지난 회차가 아니라 다가올 회차(D-Day)다.
        val daily = event(d(2026, 1, 1), RepeatRule(RepeatType.EVERY_N_DAYS, interval = 1))
        assertEquals(listOf(d(2026, 3, 3), d(2026, 3, 4)), calc.displayDates(daily, d(2026, 3, 4)).take(2))
    }

    @Test
    fun rareMonthlyRuleStillFindsTwelve() {
        // 다섯 번째 목요일은 1년에 4-5번뿐이라 구간을 넓혀 가며 12개를 찾는다.
        val fifthThu = event(d(2026, 1, 1), RepeatRule(RepeatType.MONTHLY_NTH_WEEKDAY, nth = 5, weekday = 4))
        val shown = calc.displayDates(fifthThu, d(2026, 1, 1))
        assertEquals(12, shown.size)
        assertEquals(listOf(d(2026, 1, 29), d(2026, 4, 30)), shown.take(2))
    }

    @Test
    fun ruleWithoutOccurrencesStops() {
        // 회차가 하나도 없는 규칙(변환 실패)도 끝없이 찾지 않고 빈 목록을 돌려준다.
        val e = event(d(2026, 1, 1), RepeatRule(RepeatType.LUNAR_YEARLY, month = 1, day = 1))
        assertEquals(emptyList(), calc.displayDates(e, d(2026, 6, 1)))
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
        val yearly = RepeatRule(RepeatType.YEARLY, month = 1, day = 10)
        assertFalse(calc.shouldRemove(event(base, yearly, RemovalPolicy.IMMEDIATELY), d(2030, 1, 1)))
    }

    @Test
    fun lunarYearlyFallsBackToNormalMonthAndDay29() {
        val lunarCalc = DDayCalculator(FakeLunar)
        // FakeLunar에는 윤달이 없으므로 평달(5월 10일)로 대체된다.
        val leap = RepeatRule(RepeatType.LUNAR_YEARLY, month = 5, day = 10, isLeapMonth = true)
        assertEquals(listOf(d(2025, 5, 10), d(2026, 5, 10)), occ(leap, d(2024, 1, 1), d(2025, 1, 1), d(2026, 12, 31), lunarCalc))
        // FakeLunar에는 30일이 없으므로 29일로 대체된다.
        val day30 = RepeatRule(RepeatType.LUNAR_YEARLY, month = 3, day = 30)
        assertEquals(listOf(d(2026, 3, 29)), occ(day30, d(2025, 1, 1), d(2026, 1, 1), d(2026, 12, 31), lunarCalc))
    }
}
