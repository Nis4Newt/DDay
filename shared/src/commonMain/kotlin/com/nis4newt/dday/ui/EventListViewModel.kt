package com.nis4newt.dday.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nis4newt.dday.data.EventRepository
import com.nis4newt.dday.domain.DDayCalculator
import com.nis4newt.dday.domain.DDayEvent
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** 목록에 표시되는 한 줄. 반복 일정은 한 일정이 여러 줄이 될 수 있다. */
data class EventRow(val event: DDayEvent, val date: LocalDate, val days: Int) {
    /** 목록에서 줄을 구분하는 고유 키(같은 일정의 다른 회차도 구분된다). */
    val key: String get() = "${event.id}:${date.toEpochDays()}"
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

    val state: StateFlow<ListState> = repository.observeEvents()
        .map { events -> buildState(events) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListState(today = today()))

    fun add(event: DDayEvent) {
        viewModelScope.launch { repository.add(event) }
    }

    fun update(event: DDayEvent) {
        viewModelScope.launch { repository.update(event) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    private fun buildState(events: List<DDayEvent>): ListState {
        val today = today()
        val (expired, alive) = events.partition { calculator.shouldRemove(it, today) }
        // 제거 시점이 지난 일정은 DB에서 지운다. 지우면 목록이 자동으로 다시 흘러온다.
        expired.forEach { delete(it.id) }

        // 매번 표기 반복 일정은 끝이 없으므로 오늘 기준 앞 1년 ~ 뒤 2년만 펼친다.
        val from = today.minus(1, DateTimeUnit.YEAR)
        val rows = alive
            .flatMap { e ->
                // 시작일이 먼 미래인 반복 일정도 사라지지 않도록, 끝은 시작일 기준으로도 늘린다.
                val to = maxOf(today, e.baseDate).plus(2, DateTimeUnit.YEAR)
                calculator.displayDates(e, today, from, to).map { EventRow(e, it, DDayCalculator.daysBetween(today, it)) }
            }
            .sortedWith(compareBy({ it.date }, { it.event.id }))
        val focus = rows.indexOfFirst { it.days >= 0 }.let { if (it >= 0) it else rows.lastIndex.coerceAtLeast(0) }
        return ListState(loaded = true, today = today, rows = rows, initialFocusIndex = focus)
    }

    private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
}
