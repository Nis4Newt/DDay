package com.wandoo.dday.ui

import com.wandoo.dday.domain.DDayCalculator
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarConverter
import com.wandoo.dday.domain.LunarDate
import com.wandoo.dday.domain.RepeatDisplay
import com.wandoo.dday.domain.RepeatRule
import com.wandoo.dday.domain.RepeatType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 목록 구간(무한 스크롤) 계산. #2: 기간/개수 상한 없이 시작일부터 모든 회차를 스크롤로 펼친다. */
class EventRowsTest {

    private object NoLunar : LunarConverter {
        override fun toLunar(date: LocalDate) = error("not used")
        override fun toSolar(lunar: LunarDate): LocalDate? = null
    }

    private val calc = DDayCalculator(NoLunar)
    private fun d(y: Int, m: Int, day: Int) = LocalDate(y, m, day)
    private var nextId = 1L
    private fun event(start: LocalDate, rule: RepeatRule = RepeatRule(), display: RepeatDisplay = RepeatDisplay.ALL) =
        DDayEvent(id = nextId++, title = "t", baseDate = start, repeat = rule, repeatDisplay = display)

    private val today = d(2026, 3, 4) // 수요일

    @Test
    fun initialWindowHasPageOnEachSide() {
        val daily = event(d(2020, 1, 1), RepeatRule(RepeatType.EVERY_N_DAYS, interval = 1))
        val w = initialWindow(listOf(daily), today, calc)
        val rows = buildEventRows(listOf(daily), today, w, calc)
        assertEquals(ROW_PAGE * 2, rows.size)
        assertEquals(ROW_PAGE, rows.count { it.days < 0 })
        assertEquals(today, rows.first { it.days >= 0 }.date)
    }

    @Test
    fun scrollingLoadsMoreWithoutLimit() {
        val daily = event(d(2020, 1, 1), RepeatRule(RepeatType.EVERY_N_DAYS, interval = 1))
        val events = listOf(daily)
        var w = initialWindow(events, today, calc)
        repeat(10) { w = w.extendLater(events, today, calc)!! }
        assertEquals(ROW_PAGE * 12, buildEventRows(events, today, w, calc).size)
        assertTrue(w.hasLater(events, today, calc)) // 앞으로는 끝이 없다.

        // 과거로는 시작일(2020-01-01)까지 펼칠 수 있고, 거기서 끝난다.
        while (w.hasEarlier(events, today, calc)) w = w.extendEarlier(events, today, calc)!!
        assertEquals(d(2020, 1, 1), w.from)
        assertNull(w.extendEarlier(events, today, calc))
        assertEquals(d(2020, 1, 1), buildEventRows(events, today, w, calc).first().date)
    }

    @Test
    fun trimmingKeepsAtMostRowMax() {
        val daily = event(d(2020, 1, 1), RepeatRule(RepeatType.EVERY_N_DAYS, interval = 1))
        val events = listOf(daily)
        var w = initialWindow(events, today, calc) // 60줄
        // 아래로 계속 펼치면 위쪽(과거) 줄을 버려 최대 ROW_MAX줄을 유지한다.
        repeat(5) { w = w.extendLater(events, today, calc)!!.trimmed(events, today, calc, keepLater = true) }
        val rows = buildEventRows(events, today, w, calc)
        assertEquals(ROW_MAX, rows.size)
        assertEquals(w.to, rows.last().date) // 아래쪽(방금 펼친 쪽)은 그대로
        assertTrue(rows.first().date > today) // 오늘 근처 줄은 버려졌다
        // 버린 쪽은 다시 스크롤하면 다시 펼칠 수 있고, 이번에는 아래쪽을 버린다.
        assertTrue(w.hasEarlier(events, today, calc))
        val back = w.extendEarlier(events, today, calc)!!.trimmed(events, today, calc, keepLater = false)
        val backRows = buildEventRows(events, today, back, calc)
        assertEquals(ROW_MAX, backRows.size)
        assertEquals(rows.first().date.let { it.toEpochDays() - ROW_PAGE }, backRows.first().date.toEpochDays())
        // ROW_MAX 이하면 자르지 않는다.
        val first = initialWindow(events, today, calc)
        assertEquals(first, first.trimmed(events, today, calc, keepLater = true))
    }

    @Test
    fun longIntervalShowsAllPastAndFuture() {
        // BUG-004 (#2): 120개월 반복은 지난 회차가 1년 밖, 다음 회차가 5년 밖이어도 보인다.
        val decade = event(d(2000, 1, 1), RepeatRule(RepeatType.EVERY_N_MONTHS, interval = 120))
        val w = initialWindow(listOf(decade), d(2024, 6, 1), calc)
        val dates = buildEventRows(listOf(decade), d(2024, 6, 1), w, calc).map { it.date }
        assertEquals(listOf(d(2000, 1, 1), d(2010, 1, 1), d(2020, 1, 1), d(2030, 1, 1)), dates.take(4))
        assertEquals(3 + ROW_PAGE, dates.size) // 지난 회차는 시작일까지 3개뿐, 다가올 회차는 한 페이지
    }

    @Test
    fun pagesCountRowsAcrossAllEvents() {
        // 매일 반복과 10년 반복이 섞여도 한 페이지는 전체 줄 수 기준이다(10년 반복 때문에 매일 반복이 수천 줄이 되지 않는다).
        val daily = event(d(2026, 1, 1), RepeatRule(RepeatType.EVERY_N_DAYS, interval = 1))
        val decade = event(d(2026, 1, 1), RepeatRule(RepeatType.EVERY_N_MONTHS, interval = 120))
        val w = initialWindow(listOf(daily, decade), today, calc)
        val future = buildEventRows(listOf(daily, decade), today, w, calc).filter { it.days >= 0 }
        assertEquals(ROW_PAGE, future.size)
        assertTrue(future.none { it.event == decade }) // 2036년 회차는 스크롤해야 나온다.
    }

    @Test
    fun oneTimeAndNearestOnlyShowOnce() {
        val once = event(d(2026, 5, 1))
        val nearest = event(d(2020, 3, 1), RepeatRule(RepeatType.YEARLY, month = 3, day = 10), RepeatDisplay.NEAREST_ONLY)
        val events = listOf(once, nearest)
        var w = initialWindow(events, today, calc)
        assertEquals(listOf(d(2026, 3, 10), d(2026, 5, 1)), buildEventRows(events, today, w, calc).map { it.date })
        // 더 펼칠 것이 없다.
        assertFalse(w.hasLater(events, today, calc))
        assertFalse(w.hasEarlier(events, today, calc))
        assertNull(w.extendLater(events, today, calc))
        w = w.include(d(2030, 1, 1))
        assertEquals(2, buildEventRows(events, today, w, calc).size)
    }

    @Test
    fun widgetShowsOneNearestDatePerEvent() {
        // #20: 반복 일정도 다음 회차 하나만, 지난 일정은 빼고, 가까운 순.
        val weekly = event(d(2026, 1, 5), RepeatRule(RepeatType.WEEKLY, weekday = 1))
        val daily = event(d(2026, 1, 1), RepeatRule(RepeatType.EVERY_N_DAYS, interval = 1))
        val decade = event(d(2020, 1, 1), RepeatRule(RepeatType.EVERY_N_MONTHS, interval = 120))
        val future = event(d(2026, 5, 1))
        val past = event(d(2026, 1, 1))
        val rows = nearestEventRows(listOf(weekly, daily, decade, future, past), today, calc, 50)
        assertEquals(listOf(daily, weekly, future, decade), rows.map { it.event })
        assertEquals(listOf(today, d(2026, 3, 9), d(2026, 5, 1), d(2030, 1, 1)), rows.map { it.date })
        // 일정이 상한보다 많으면 가까운 것부터 상한까지.
        assertEquals(2, nearestEventRows(listOf(weekly, daily, decade, future), today, calc, 2).size)
    }
}
