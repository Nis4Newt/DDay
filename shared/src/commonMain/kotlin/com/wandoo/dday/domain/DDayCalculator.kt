package com.wandoo.dday.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

/** D-Day 날짜 계산. 오늘 날짜는 항상 호출하는 쪽에서 넘겨준다(테스트하기 쉽게). */
class DDayCalculator(private val lunar: LunarConverter) {

    /** 양력 날짜의 음력 날짜. 화면에서 "이번 회차는 평달" 같은 설명을 만들 때 쓴다. */
    fun lunarOf(date: LocalDate): LunarDate = lunar.toLunar(date)

    /** [today] 이후(오늘 포함) 가장 가까운 회차. 반복이 없으면 baseDate. */
    fun nextOccurrence(event: DDayEvent, today: LocalDate): LocalDate? =
        if (!event.repeat.isRepeating) event.baseDate else upcoming(event, today, 1).firstOrNull()

    /**
     * [from] 이후(포함, 시작일 이후) 회차를 가까운 순으로 최대 [count]개. 기간 제한은 없다.
     * 반복 간격에 맞춘 구간부터 찾고, 모자라면 구간을 두 배씩 넓혀 [LAST_DATE]까지 찾는다.
     */
    fun upcoming(event: DDayEvent, from: LocalDate, count: Int): List<LocalDate> {
        if (count <= 0) return emptyList()
        val result = mutableListOf<LocalDate>()
        var lo = maxOf(from, event.baseDate)
        var span = periodDays(event.repeat) * (count + 1)
        while (result.size < count && lo <= LAST_DATE) {
            val hi = minOf(lo.plus(span, DateTimeUnit.DAY), LAST_DATE)
            result += occurrences(event, lo, hi)
            lo = hi.plus(1, DateTimeUnit.DAY)
            span *= 2
        }
        return result.take(count)
    }

    /**
     * [before]보다 앞선(시작일 이후) 회차 중 가까운 것 최대 [count]개, 날짜순(오래된 것 먼저). 기간 제한은 없다.
     * [before] 바로 전부터 반복 간격에 맞춘 구간씩 거슬러 올라가며, 구간은 두 배씩 넓힌다. 시작일에서 멈춘다.
     */
    fun previous(event: DDayEvent, before: LocalDate, count: Int): List<LocalDate> {
        if (count <= 0) return emptyList()
        val found = ArrayDeque<LocalDate>()
        var end = before.minus(1, DateTimeUnit.DAY)
        var span = periodDays(event.repeat) * (count + 1)
        while (found.size < count && end >= event.baseDate) {
            val start = maxOf(event.baseDate, end.minus(span, DateTimeUnit.DAY))
            occurrences(event, start, end).asReversed().forEach { if (found.size < count) found.addFirst(it) }
            end = start.minus(1, DateTimeUnit.DAY)
            span *= 2
        }
        return found.toList()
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

    /**
     * 생일의 [date] 회차가 몇 번째 생일인지(태어난 날은 0). 음력 생일은 음력 해로 센다.
     * 생일이 아니거나, 태어난 해를 모르면 null.
     */
    fun birthdayCount(event: DDayEvent, date: LocalDate): Int? {
        if (!event.isBirthday || event.birthYearUnknown) return null
        // 반복 없는 생일인데 태어난 날짜가 없으면 v1.0.30 이전에 표시할 해로 입력한 것이라 셀 수 없다.
        val born = event.birthDate ?: event.baseDate.takeIf { event.repeat.isRepeating } ?: return null
        return if (event.calendarType == CalendarType.LUNAR) {
            event.lunarDate?.let { lunar.toLunar(date).year - it.year }
        } else {
            date.year - born.year
        }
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

    /** 회차 사이의 대략적인 일수. 회차를 찾을 구간의 첫 크기로만 쓴다(모자라면 구간을 넓힘). */
    private fun periodDays(r: RepeatRule): Int = when (r.type) {
        RepeatType.NONE -> 1
        RepeatType.WEEKLY -> 7
        RepeatType.EVERY_N_DAYS -> r.interval
        RepeatType.EVERY_N_WEEKS -> r.interval * 7
        RepeatType.EVERY_N_MONTHS -> r.interval * 31
        RepeatType.MONTHLY_DAY,
        RepeatType.MONTHLY_NTH_WEEKDAY,
        RepeatType.MONTHLY_LAST_WEEKDAY,
        RepeatType.MONTHLY_LAST_DAY -> 31
        RepeatType.YEARLY -> 366
        RepeatType.LUNAR_YEARLY -> 385
    }.coerceAtLeast(1)

    companion object {
        /** 회차를 찾는 마지막 날짜. 회차가 끝없이 안 나오는 규칙에서도 찾기가 끝나도록 둔 안전장치. */
        val LAST_DATE = LocalDate(9999, 12, 31)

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
