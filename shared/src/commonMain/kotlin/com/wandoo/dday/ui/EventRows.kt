package com.wandoo.dday.ui

import com.wandoo.dday.domain.DDayCalculator
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarDate
import com.wandoo.dday.domain.RepeatDisplay
import com.wandoo.dday.domain.RepeatType
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * 목록에 표시되는 한 줄. 반복 일정은 한 일정이 여러 줄이 될 수 있다.
 * [actualLunar]: 음력 매년 반복에서, 이 회차가 실제로 쓴 음력 날짜가 규칙과 다를 때(윤달 없음 → 평달, 30일 없음 → 29일)만 채운다.
 * [birthdayCount]: 매년 반복 생일에서 이 회차가 몇 번째 생일인지(태어난 날은 0). 태어난 해를 모르거나 생일이 아니면 null.
 */
data class EventRow(
    val event: DDayEvent,
    val date: LocalDate,
    val days: Int,
    val actualLunar: LunarDate? = null,
    val birthdayCount: Int? = null,
) {
    /** 목록에서 줄을 구분하는 고유 키(같은 일정의 다른 회차도 구분된다). */
    val key: String get() = "${event.id}:${date.toEpochDays()}"
}

/**
 * 목록에 펼친 날짜 구간(양 끝 포함).
 *
 * "매번 표기" 반복은 시작일부터 끝없이 회차가 있으므로 한 번에 다 만들 수 없다. 그래서 목록은 이 구간 안의 회차만 갖고,
 * 스크롤이 위/아래 끝에 가까워지면 [ROW_PAGE]줄씩 구간을 넓힌다. 기간이나 개수 상한은 없다. (#2)
 */
data class RowWindow(val from: LocalDate, val to: LocalDate) {
    fun include(date: LocalDate) = RowWindow(minOf(from, date), maxOf(to, date))
}

/** 처음 열 때와 더 불러올 때 펼치는 줄 수(앞뒤 각각). 화면 몇 개 분량. */
const val ROW_PAGE = 30

/** 목록이 한 번에 갖는 최대 줄 수. 더 펼쳐서 넘으면 지금 보는 곳에서 먼 쪽 줄부터 버린다(다시 스크롤하면 다시 펼침). */
const val ROW_MAX = 90

/**
 * 줄이 [ROW_MAX]를 넘으면 잘라낸 구간. [keepLater]면 앞쪽(이른 날짜)을, 아니면 뒤쪽을 버린다.
 * 날짜 단위로 자르므로, 경계 날짜에 줄이 여러 개면 [ROW_MAX]보다 조금 많을 수 있다.
 */
fun RowWindow.trimmed(events: List<DDayEvent>, today: LocalDate, calculator: DDayCalculator, keepLater: Boolean): RowWindow {
    val rows = buildEventRows(events, today, this, calculator)
    if (rows.size <= ROW_MAX) return this
    return if (keepLater) copy(from = rows[rows.size - ROW_MAX].date) else copy(to = rows[ROW_MAX - 1].date)
}

/** 일정들을 [window] 안의 날짜순 목록 줄로 펼친다. [events]에는 제거 대상이 아닌 일정만 넘긴다. */
fun buildEventRows(events: List<DDayEvent>, today: LocalDate, window: RowWindow, calculator: DDayCalculator): List<EventRow> =
    events
        .flatMap { e -> calculator.datesIn(e, window, today).map { date -> row(e, date, today, calculator) } }
        .sortedWith(compareBy({ it.date }, { it.event.id }))

/** 처음 열 때의 구간: 오늘 앞뒤로 [ROW_PAGE]줄씩. 오늘은 항상 구간 안이다. */
fun initialWindow(events: List<DDayEvent>, today: LocalDate, calculator: DDayCalculator): RowWindow {
    val later = nextDates(events, today, today, calculator, ROW_PAGE)
    val earlier = previousDates(events, today, today, calculator, ROW_PAGE)
    return RowWindow(earlier.firstOrNull() ?: today, later.lastOrNull() ?: today)
}

/** 구간 뒤로 [ROW_PAGE]줄을 더 펼친 구간. 더 없으면 null. */
fun RowWindow.extendLater(events: List<DDayEvent>, today: LocalDate, calculator: DDayCalculator): RowWindow? =
    nextDates(events, to.plus(1, DateTimeUnit.DAY), today, calculator, ROW_PAGE).lastOrNull()?.let { copy(to = it) }

/** 구간 앞으로 [ROW_PAGE]줄을 더 펼친 구간. 더 없으면 null. */
fun RowWindow.extendEarlier(events: List<DDayEvent>, today: LocalDate, calculator: DDayCalculator): RowWindow? =
    previousDates(events, from, today, calculator, ROW_PAGE).firstOrNull()?.let { copy(from = it) }

fun RowWindow.hasLater(events: List<DDayEvent>, today: LocalDate, calculator: DDayCalculator): Boolean =
    nextDates(events, to.plus(1, DateTimeUnit.DAY), today, calculator, 1).isNotEmpty()

fun RowWindow.hasEarlier(events: List<DDayEvent>, today: LocalDate, calculator: DDayCalculator): Boolean =
    previousDates(events, from, today, calculator, 1).isNotEmpty()

/**
 * 홈 화면 위젯의 줄: 일정마다 오늘 이후(오늘 포함) 가장 가까운 날짜 하나. "매번 표기" 반복도 다음 회차 하나만 (#20).
 * 지난 일정은 넣지 않는다. 가까운 순으로 정렬하고, 위젯은 스크롤로 더 불러올 수 없으므로 최대 [maxRows]줄.
 */
fun nearestEventRows(events: List<DDayEvent>, today: LocalDate, calculator: DDayCalculator, maxRows: Int): List<EventRow> =
    events
        .flatMap { e -> calculator.datesFrom(e, today, today, 1).map { date -> row(e, date, today, calculator) } }
        .sortedWith(compareBy({ it.date }, { it.event.id }))
        .take(maxRows)

private fun row(e: DDayEvent, date: LocalDate, today: LocalDate, calculator: DDayCalculator) =
    EventRow(
        e, date, DDayCalculator.daysBetween(today, date),
        actualLunarIfDifferent(e, date, calculator), calculator.birthdayCount(e, date),
    )

/** [from] 이후(포함) 모든 일정의 날짜 중 가까운 [count]개. */
private fun nextDates(events: List<DDayEvent>, from: LocalDate, today: LocalDate, calculator: DDayCalculator, count: Int) =
    events.flatMap { calculator.datesFrom(it, from, today, count) }.sorted().take(count)

/** [before] 이전 모든 일정의 날짜 중 가까운 [count]개, 날짜순. */
private fun previousDates(events: List<DDayEvent>, before: LocalDate, today: LocalDate, calculator: DDayCalculator, count: Int) =
    events.flatMap { calculator.datesBefore(it, before, today, count) }.sorted().takeLast(count)

/*
 * 한 일정이 목록에 내는 날짜. 반복 없음 = 그 날짜 하나, "근접 일정만" = 오늘 기준 다음 회차 하나,
 * "매번 표기" = 시작일부터 끝없이 이어지는 모든 회차.
 */

private fun DDayCalculator.singleDate(e: DDayEvent, today: LocalDate): LocalDate? = when {
    !e.repeat.isRepeating -> e.baseDate
    e.repeatDisplay == RepeatDisplay.NEAREST_ONLY -> nextOccurrence(e, today)
    else -> null
}

private fun showsAll(e: DDayEvent) = e.repeat.isRepeating && e.repeatDisplay == RepeatDisplay.ALL

private fun DDayCalculator.datesIn(e: DDayEvent, w: RowWindow, today: LocalDate): List<LocalDate> =
    if (showsAll(e)) occurrences(e, w.from, w.to) else listOfNotNull(singleDate(e, today)?.takeIf { it >= w.from && it <= w.to })

private fun DDayCalculator.datesFrom(e: DDayEvent, from: LocalDate, today: LocalDate, count: Int): List<LocalDate> =
    if (showsAll(e)) upcoming(e, from, count) else listOfNotNull(singleDate(e, today)?.takeIf { it >= from })

private fun DDayCalculator.datesBefore(e: DDayEvent, before: LocalDate, today: LocalDate, count: Int): List<LocalDate> =
    if (showsAll(e)) previous(e, before, count) else listOfNotNull(singleDate(e, today)?.takeIf { it < before })

private fun actualLunarIfDifferent(e: DDayEvent, date: LocalDate, calculator: DDayCalculator): LunarDate? {
    val r = e.repeat
    if (r.type != RepeatType.LUNAR_YEARLY) return null
    val actual = calculator.lunarOf(date)
    return if (actual.month == r.month && actual.day == r.day && actual.isLeapMonth == r.isLeapMonth) null else actual
}
