package com.nis4newt.dday.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nis4newt.dday.data.EventRepository
import com.nis4newt.dday.domain.DDayCalculator
import com.nis4newt.dday.domain.DDayEvent
import com.nis4newt.dday.domain.LunarDate
import com.nis4newt.dday.domain.RepeatType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/**
 * 목록에 표시되는 한 줄. 반복 일정은 한 일정이 여러 줄이 될 수 있다.
 * [actualLunar]: 음력 매년 반복에서, 이 회차가 실제로 쓴 음력 날짜가 규칙과 다를 때(윤달 없음 → 평달, 30일 없음 → 29일)만 채운다.
 */
data class EventRow(val event: DDayEvent, val date: LocalDate, val days: Int, val actualLunar: LunarDate? = null) {
    /** 목록에서 줄을 구분하는 고유 키(같은 일정의 다른 회차도 구분된다). */
    val key: String get() = "${event.id}:${date.toEpochDays()}"
}

/**
 * 일정들을 날짜순 목록 줄로 펼친다. 앱 목록 화면과 홈 화면 위젯이 함께 쓴다.
 * [events]에는 제거 대상이 아닌 일정만 넘긴다.
 */
fun buildEventRows(events: List<DDayEvent>, today: LocalDate, calculator: DDayCalculator): List<EventRow> {
    val from = today.minus(1, DateTimeUnit.YEAR)
    return events
        .flatMap { e ->
            // 시작일이 먼 미래인 반복 일정도 사라지지 않도록, 끝은 시작일 기준으로도 늘린다.
            val to = maxOf(today, e.baseDate).plus(DDayCalculator.UPCOMING_YEARS, DateTimeUnit.YEAR)
            calculator.displayDates(e, today, from, to).map { date ->
                EventRow(e, date, DDayCalculator.daysBetween(today, date), actualLunarIfDifferent(e, date, calculator))
            }
        }
        .sortedWith(compareBy({ it.date }, { it.event.id }))
}

private fun actualLunarIfDifferent(e: DDayEvent, date: LocalDate, calculator: DDayCalculator): LunarDate? {
    val r = e.repeat
    if (r.type != RepeatType.LUNAR_YEARLY) return null
    val actual = calculator.lunarOf(date)
    return if (actual.month == r.month && actual.day == r.day && actual.isLeapMonth == r.isLeapMonth) null else actual
}

data class ListState(
    val loaded: Boolean = false,
    val today: LocalDate,
    val rows: List<EventRow> = emptyList(),
    /** 처음 열 때 포커스할 줄: 오늘 이후 가장 가까운 일정. 모두 과거면 마지막 줄. */
    val initialFocusIndex: Int = 0,
)

/**
 * 화면의 상태를 들고 있는 ViewModel. 화면이 회전해도 유지되고, 화면 코드는 계산 로직을 몰라도 된다.
 */
class EventListViewModel(
    private val repository: EventRepository,
    private val calculator: DDayCalculator,
) : ViewModel() {

    // 저장된 일정이 바뀌거나 날짜가 바뀌면(자정) 목록을 다시 계산한다.
    val state: StateFlow<ListState> = combine(repository.observeEvents(), todayFlow()) { events, today ->
        buildState(events, today)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListState(today = today()))

    fun add(event: DDayEvent) {
        viewModelScope.launch { repository.add(event) }
    }

    fun update(event: DDayEvent) {
        viewModelScope.launch { repository.update(event) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    private fun buildState(events: List<DDayEvent>, today: LocalDate): ListState {
        val (expired, alive) = events.partition { calculator.shouldRemove(it, today) }
        // 제거 시점이 지난 일정은 DB에서 지운다. 지우면 목록이 자동으로 다시 흘러온다.
        expired.forEach { delete(it.id) }

        val rows = buildEventRows(alive, today, calculator)
        val focus = rows.indexOfFirst { it.days >= 0 }.let { if (it >= 0) it else rows.lastIndex.coerceAtLeast(0) }
        return ListState(loaded = true, today = today, rows = rows, initialFocusIndex = focus)
    }

    /** 오늘 날짜를 내보내고, 다음 자정이 지나면 새 날짜를 다시 내보낸다. */
    private fun todayFlow(): Flow<LocalDate> = flow {
        while (true) {
            val tz = TimeZone.currentSystemDefault()
            val today = Clock.System.todayIn(tz)
            emit(today)
            val nextMidnight = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(tz)
            // 자정 직후에 깨어나도록 1초 여유를 둔다. 일찍 깨면 같은 날짜는 걸러진다.
            delay(nextMidnight - Clock.System.now() + 1.seconds)
        }
    }.distinctUntilChanged()

    private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
}
