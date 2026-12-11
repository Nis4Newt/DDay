package com.nis4newt.dday.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

/** D-Day 날짜 계산. 오늘 날짜는 항상 호출하는 쪽에서 넘겨준다(테스트하기 쉽게). */
class DDayCalculator(private val lunar: LunarConverter) {

    /**
     * 목록에 표시할 날짜들. 반복 설정과 표기 방식에 따라 달라진다.
     * "매번 표기"는 [from]..[to] 안에서, 지난 회차는 가장 최근 1개, 다가올 회차(오늘 포함)는 최대 [MAX_UPCOMING]개.
     */
    fun displayDates(event: DDayEvent, today: LocalDate, from: LocalDate, to: LocalDate): List<LocalDate> =
        when {
            !event.repeat.isRepeating -> listOf(event.baseDate)
            event.repeatDisplay == RepeatDisplay.NEAREST_ONLY -> listOfNotNull(nextOccurrence(event, today))
            else -> {
                val (past, upcoming) = occurrences(event, from, to).partition { it < today }
                past.takeLast(1) + upcoming.take(MAX_UPCOMING)
            }
        }

    /** 양력 날짜의 음력 날짜. 화면에서 "이번 회차는 평달" 같은 설명을 만들 때 쓴다. */
    fun lunarOf(date: LocalDate): LunarDate = lunar.toLunar(date)

    /** [today] 이후(오늘 포함) 가장 가까운 회차. 반복이 없으면 baseDate. */
    fun nextOccurrence(event: DDayEvent, today: LocalDate): LocalDate? {
        if (!event.repeat.isRepeating) return event.baseDate
        val start = maxOf(today, event.baseDate)
        return occurrences(event, start, start.plus(searchYears(event.repeat), DateTimeUnit.YEAR)).firstOrNull()
    }

    /** [from]..[to] 범위의 모든 회차(양 끝 포함). 시작일(baseDate)보다 앞선 회차는 없다. */
    fun occurrences(event: DDayEvent, from: LocalDate, to: LocalDate): List<LocalDate> {
        val start = event.baseDate
        val lo = maxOf(from, start)
        if (lo > to) return emptyList()
        val r = event.repeat
        val dates: List<LocalDate> = when (r.type) {
            RepeatType.NONE -> listOf(start)
            RepeatType.WEEKLY -> {
                val first = start.plus((r.weekday - start.dayOfWeek.isoDayNumber).mod(7), DateTimeUnit.DAY)
                stepDays(first, 7, lo, to)
            }
            RepeatType.EVERY_N_DAYS -> stepDays(start, r.interval, lo, to)
            RepeatType.EVERY_N_WEEKS -> stepDays(start, r.interval * 7, lo, to)
            RepeatType.EVERY_N_MONTHS -> stepMonths(start, r.interval, lo, to)
            RepeatType.MONTHLY_DAY,
            RepeatType.MONTHLY_NTH_WEEKDAY,
            RepeatType.MONTHLY_LAST_WEEKDAY,
            RepeatType.MONTHLY_LAST_DAY -> eachMonth(lo, to).mapNotNull { (y, m) -> monthlyDate(r, y, m) }
            RepeatType.YEARLY -> (lo.year..to.year).map { y -> yearlyDate(y, r.month, r.day) }
            RepeatType.LUNAR_YEARLY ->
                // 음력 해는 양력 해와 최대 2달가량 어긋나므로 앞뒤로 1년씩 더 훑는다.
                ((lo.year - 1)..(to.year + 1)).mapNotNull { y -> resolveLunar(y, r.month, r.day, r.isLeapMonth) }
        }
        return dates.filter { it in lo..to }.distinct().sorted()
    }

    /** 반복 없는 일정이 제거 대상인지. 반복 일정은 제거하지 않는다. */
    fun shouldRemove(event: DDayEvent, today: LocalDate): Boolean {
        if (event.repeat.isRepeating) return false
        val removalDate = when (event.removalPolicy) {
            RemovalPolicy.NEVER -> return false
            RemovalPolicy.IMMEDIATELY -> event.baseDate
            RemovalPolicy.AFTER_WEEK -> event.baseDate.plus(7, DateTimeUnit.DAY)
            RemovalPolicy.AFTER_MONTH -> event.baseDate.plus(1, DateTimeUnit.MONTH)
        }
        // 날짜가 "지나야" 완료이므로, 기준일이 지난 다음 날부터 제거한다.
        return today > removalDate
    }

    /** [first]부터 [step]일 간격으로, [lo]..[to]에 드는 날짜들. 앞부분은 계산으로 건너뛴다. */
    private fun stepDays(first: LocalDate, step: Int, lo: LocalDate, to: LocalDate): List<LocalDate> {
        val skip = maxOf(0, first.daysUntil(lo) / step)
        return generateSequence(first.plus(skip * step, DateTimeUnit.DAY)) { it.plus(step, DateTimeUnit.DAY) }
            .takeWhile { it <= to }
            .toList()
    }

    /**
     * [start]부터 [step]개월 간격. 누적 오차를 피하려고 매번 start에서 k번째를 계산한다.
     * kotlinx-datetime은 없는 날짜를 그 달 말일로 맞춘다(1/31 + 1개월 = 2/28).
     */
    private fun stepMonths(start: LocalDate, step: Int, lo: LocalDate, to: LocalDate): List<LocalDate> {
        val monthsToLo = (lo.year - start.year) * 12 + (lo.month.number - start.month.number)
        var k = maxOf(0, monthsToLo / step - 1)
        val result = mutableListOf<LocalDate>()
        while (true) {
            val date = start.plus(k * step, DateTimeUnit.MONTH)
            if (date > to) break
            result += date
            k++
        }
        return result
    }

    private fun monthlyDate(r: RepeatRule, year: Int, month: Int): LocalDate? {
        val last = lengthOfMonth(year, month)
        return when (r.type) {
            RepeatType.MONTHLY_DAY -> if (r.day <= last) LocalDate(year, month, r.day) else null
            RepeatType.MONTHLY_NTH_WEEKDAY -> {
                val firstDow = LocalDate(year, month, 1).dayOfWeek.isoDayNumber
                val day = 1 + (r.weekday - firstDow).mod(7) + (r.nth - 1) * 7
                if (day <= last) LocalDate(year, month, day) else null
            }
            RepeatType.MONTHLY_LAST_WEEKDAY -> {
                val lastDow = LocalDate(year, month, last).dayOfWeek.isoDayNumber
                LocalDate(year, month, last - (lastDow - r.weekday).mod(7))
            }
            RepeatType.MONTHLY_LAST_DAY -> LocalDate(year, month, last)
            else -> null
        }
    }

    /** 2월 29일은 윤년이 아닌 해에 2월 28일로. */
    private fun yearlyDate(year: Int, month: Int, day: Int): LocalDate =
        LocalDate(year, month, minOf(day, lengthOfMonth(year, month)))

    /** 음력 -> 양력. 윤달이 없는 해에는 평달로, 30일이 없는 달에는 29일로 대체한다. */
    private fun resolveLunar(year: Int, month: Int, day: Int, leap: Boolean): LocalDate? {
        val days = if (day == 30) listOf(30, 29) else listOf(day)
        if (leap) {
            for (d in days) lunar.toSolar(LunarDate(year, month, d, isLeapMonth = true))?.let { return it }
        }
        for (d in days) lunar.toSolar(LunarDate(year, month, d, isLeapMonth = false))?.let { return it }
        return null
    }

    /** 다음 회차를 찾을 때 몇 년 앞까지 볼지. 간격이 긴 반복은 더 멀리 본다. */
    private fun searchYears(r: RepeatRule): Int = 2 + when (r.type) {
        RepeatType.EVERY_N_DAYS -> r.interval / 365
        RepeatType.EVERY_N_WEEKS -> r.interval * 7 / 365
        RepeatType.EVERY_N_MONTHS -> r.interval / 12
        else -> 0
    }

    companion object {
        /** "매번 표기" 반복 일정에서 한 일정당 보여 줄 다가올 회차 수. */
        const val MAX_UPCOMING = 12

        /** "매번 표기" 반복 일정을 앞으로 몇 년까지 펼칠지. */
        const val UPCOMING_YEARS = 5

        /** 양수=미래(D-N), 0=당일, 음수=지난 일정(D+N)인 일수 차이. */
        fun daysBetween(today: LocalDate, target: LocalDate): Int = today.daysUntil(target)

        fun label(days: Int): String = when {
            days == 0 -> "D-Day"
            days > 0 -> "D-$days"
            else -> "D+${-days}"
        }

        fun lengthOfMonth(year: Int, month: Int): Int =
            LocalDate(year, month, 1).plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day

        /** [from]이 속한 달부터 [to]가 속한 달까지의 (연, 월) 목록. */
        private fun eachMonth(from: LocalDate, to: LocalDate): List<Pair<Int, Int>> {
            val result = mutableListOf<Pair<Int, Int>>()
            var y = from.year
            var m = from.month.number
            while (y < to.year || (y == to.year && m <= to.month.number)) {
                result += y to m
                if (++m > 12) { m = 1; y++ }
            }
            return result
        }
    }
}
