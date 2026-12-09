package com.nis4newt.dday.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** D-Day 날짜 계산. 오늘 날짜는 항상 호출하는 쪽에서 넘겨준다(테스트하기 쉽게). */
class DDayCalculator(private val lunar: LunarConverter) {

    /** 목록에 표시할 날짜들. 반복 설정과 표기 방식에 따라 달라진다. */
    fun displayDates(event: DDayEvent, today: LocalDate, from: LocalDate, to: LocalDate): List<LocalDate> =
        when {
            event.repeatInterval == RepeatInterval.NONE -> listOf(event.baseDate)
            event.repeatDisplay == RepeatDisplay.NEAREST_ONLY -> listOfNotNull(nextOccurrence(event, today))
            else -> occurrences(event, from, to)
        }

    /** [today] 이후(오늘 포함) 가장 가까운 회차. 반복이 없으면 baseDate. */
    fun nextOccurrence(event: DDayEvent, today: LocalDate): LocalDate? {
        if (event.repeatInterval == RepeatInterval.NONE) return event.baseDate
        val start = maxOf(today, event.baseDate)
        return occurrences(event, start, start.plus(2, DateTimeUnit.YEAR)).firstOrNull()
    }

    /** [from]..[to] 범위의 모든 회차(양 끝 포함). baseDate보다 앞선 회차는 없다. */
    fun occurrences(event: DDayEvent, from: LocalDate, to: LocalDate): List<LocalDate> {
        val lunarBase = event.lunarDate
        val dates = if (event.calendarType == CalendarType.LUNAR && lunarBase != null &&
            event.repeatInterval != RepeatInterval.WEEKLY // 음력 주 반복은 의미가 없어 양력 7일 간격으로 처리
        ) {
            lunarOccurrences(lunarBase, event.repeatInterval, from, to)
        } else {
            solarOccurrences(event.baseDate, event.repeatInterval, to)
        }
        return dates.filter { it >= event.baseDate && it >= from && it <= to }.distinct().sorted()
    }

    /** 반복 없는 일정이 제거 대상인지. 반복 일정은 제거하지 않는다. */
    fun shouldRemove(event: DDayEvent, today: LocalDate): Boolean {
        if (event.repeatInterval != RepeatInterval.NONE) return false
        val removalDate = when (event.removalPolicy) {
            RemovalPolicy.NEVER -> return false
            RemovalPolicy.IMMEDIATELY -> event.baseDate
            RemovalPolicy.AFTER_WEEK -> event.baseDate.plus(7, DateTimeUnit.DAY)
            RemovalPolicy.AFTER_MONTH -> event.baseDate.plus(1, DateTimeUnit.MONTH)
        }
        // 날짜가 "지나야" 완료이므로, 기준일이 지난 다음 날부터 제거한다.
        return today > removalDate
    }

    private fun solarOccurrences(base: LocalDate, interval: RepeatInterval, to: LocalDate): List<LocalDate> {
        if (interval == RepeatInterval.NONE) return listOf(base)
        val result = mutableListOf<LocalDate>()
        var k = 0
        while (true) {
            // 누적 오차를 피하려고 매번 base에서 k번째를 계산한다(예: 1/31 + 1개월 = 2/28).
            val date = when (interval) {
                RepeatInterval.WEEKLY -> base.plus(k * 7, DateTimeUnit.DAY)
                RepeatInterval.MONTHLY -> base.plus(k, DateTimeUnit.MONTH)
                else -> base.plus(k, DateTimeUnit.YEAR)
            }
            if (date > to) break
            result += date
            k++
        }
        return result
    }

    private fun lunarOccurrences(
        base: LunarDate,
        interval: RepeatInterval,
        from: LocalDate,
        to: LocalDate,
    ): List<LocalDate> {
        val result = mutableListOf<LocalDate>()
        // 음력 해는 양력 해와 최대 1달가량 어긋나므로 앞뒤로 1년씩 더 훑는다.
        for (year in (from.year - 1)..(to.year + 1)) {
            when (interval) {
                RepeatInterval.YEARLY ->
                    resolveLunar(year, base.month, base.day, base.isLeapMonth)?.let(result::add)
                RepeatInterval.MONTHLY ->
                    for (month in 1..12) resolveLunar(year, month, base.day, leap = false)?.let(result::add)
                else -> Unit
            }
        }
        return result
    }

    /**
     * 음력 -> 양력. 윤달이 없는 해에는 평달로, 30일이 없는 달에는 29일로 대체한다.
     */
    private fun resolveLunar(year: Int, month: Int, day: Int, leap: Boolean): LocalDate? {
        val days = if (day == 30) listOf(30, 29) else listOf(day)
        if (leap) {
            for (d in days) lunar.toSolar(LunarDate(year, month, d, isLeapMonth = true))?.let { return it }
        }
        for (d in days) lunar.toSolar(LunarDate(year, month, d, isLeapMonth = false))?.let { return it }
        return null
    }

    companion object {
        /** 양수=미래(D-N), 0=당일, 음수=지난 일정(D+N)인 일수 차이. */
        fun daysBetween(today: LocalDate, target: LocalDate): Int = today.daysUntil(target)

        fun label(days: Int): String = when {
            days == 0 -> "D-Day"
            days > 0 -> "D-$days"
            else -> "D+${-days}"
        }
    }
}
