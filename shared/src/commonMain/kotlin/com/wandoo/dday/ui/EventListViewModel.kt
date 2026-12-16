package com.wandoo.dday.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wandoo.dday.data.EventRepository
import com.wandoo.dday.data.TagRepository
import com.wandoo.dday.domain.DDayCalculator
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.Tag
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

data class ListState(
    val loaded: Boolean = false,
    val today: LocalDate,
    /** 지금까지 펼친 줄(필터가 있으면 그 태그의 일정만). 스크롤이 끝에 가까워지면 [window]를 넓혀 더 펼친다. */
    val rows: List<EventRow> = emptyList(),
    /** [rows]를 펼친 날짜 구간. */
    val window: RowWindow = RowWindow(today, today),
    /** 구간 앞/뒤에 아직 펼치지 않은 회차가 있는지. 화면이 위/아래 끝에 가까워졌을 때 더 불러올지 정한다. */
    val canLoadEarlier: Boolean = false,
    val canLoadLater: Boolean = false,
    /** 처음 열 때의 구간인지. 이때만 [initialFocusIndex]가 "오늘 기준 가장 가까운 일정"이다. */
    val atHome: Boolean = true,
    /** 처음 열 때(그리고 홈 버튼) 포커스할 줄: 오늘 이후 가장 가까운 일정. 모두 과거면 마지막 줄. [atHome]일 때만 뜻이 있다. */
    val initialFocusIndex: Int = 0,
    /** 전체 태그(만든 순서). */
    val tags: List<Tag> = emptyList(),
    /** 지금 걸러 보고 있는 태그. null이면 전체. */
    val filterTag: Tag? = null,
) {
    private val tagsById: Map<Long, Tag> by lazy { tags.associateBy { it.id } }

    /** 일정에 붙은 태그. 없거나 지워진 태그면 null. */
    fun tagOf(event: DDayEvent): Tag? = event.tagId?.let { tagsById[it] }
}

/** [tagId] 태그가 붙은 일정만 남긴다. null이면 그대로. */
fun filterByTag(events: List<DDayEvent>, tagId: Long?): List<DDayEvent> =
    if (tagId == null) events else events.filter { it.tagId == tagId }

/** 제목 앞에 태그 아이콘을 붙인다(아이콘이 없으면 제목 그대로). 목록과 위젯이 함께 쓴다. */
fun titleWithIcon(title: String, tag: Tag?): String =
    if (tag == null || tag.icon.isEmpty()) title else "${tag.icon} $title"

/**
 * 화면의 상태를 들고 있는 ViewModel. 화면이 회전해도 유지되고, 화면 코드는 계산 로직을 몰라도 된다.
 */
class EventListViewModel(
    private val repository: EventRepository,
    private val tagRepository: TagRepository,
    private val calculator: DDayCalculator,
) : ViewModel() {

    /** 걸러 볼 태그 id. 저장하지 않으므로 앱을 다시 켜면 전체로 돌아온다. */
    private val filterTagId = MutableStateFlow<Long?>(null)

    /** 스크롤로 넓힌 목록 구간. null이면 처음 구간(오늘 앞뒤로 ROW_PAGE줄)을 쓴다. */
    private val window = MutableStateFlow<RowWindow?>(null)

    /** 마지막으로 목록을 만든 일정(제거 대상 제외, 필터 적용). 더 불러올 때 쓴다. */
    private var shownEvents: List<DDayEvent> = emptyList()

    // 일정/태그/필터/구간이 바뀌거나 날짜가 바뀌면(자정) 목록을 다시 계산한다.
    val state: StateFlow<ListState> = combine(
        repository.observeEvents(), tagRepository.observeTags(), todayFlow(), filterTagId, window,
    ) { events, tags, today, filterId, w ->
        buildState(events, tags, today, filterId, w)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListState(today = today()))

    fun setFilter(tagId: Long?) {
        filterTagId.value = tagId
        window.value = null // 필터를 바꾸면 처음 열 때처럼 오늘 앞뒤로 다시 펼친다.
    }

    /** 목록 위쪽 끝에 가까워지면: 더 이전 회차를 펼치고, ROW_MAX를 넘으면 아래쪽(먼 미래) 줄을 버린다. */
    fun loadEarlier() {
        val s = state.value
        val wider = s.window.extendEarlier(shownEvents, s.today, calculator) ?: return
        window.value = wider.trimmed(shownEvents, s.today, calculator, keepLater = false)
    }

    /** 목록 아래쪽 끝에 가까워지면: 더 이후 회차를 펼치고, ROW_MAX를 넘으면 위쪽(먼 과거) 줄을 버린다. */
    fun loadLater() {
        val s = state.value
        val wider = s.window.extendLater(shownEvents, s.today, calculator) ?: return
        window.value = wider.trimmed(shownEvents, s.today, calculator, keepLater = true)
    }

    /** 홈 버튼: 처음 열 때의 구간(오늘 앞뒤로 ROW_PAGE줄)으로 되돌린다. 멀리 스크롤해 오늘 근처 줄을 버렸어도 다시 만든다. */
    fun goHome() {
        window.value = null
    }

    fun addTag(tag: Tag) {
        // 화면에서 막지만, 혹시 넘어와도 최대 개수를 넘기지 않는다.
        if (!canAddTag(state.value.tags.size)) return
        viewModelScope.launch { tagRepository.add(tag) }
    }

    fun updateTag(tag: Tag) {
        viewModelScope.launch { tagRepository.update(tag) }
    }

    fun deleteTag(id: Long) {
        if (filterTagId.value == id) setFilter(null)
        viewModelScope.launch { tagRepository.delete(id) }
    }

    fun add(event: DDayEvent) {
        viewModelScope.launch { repository.add(event) }
    }

    fun update(event: DDayEvent) {
        viewModelScope.launch { repository.update(event) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    private fun buildState(
        events: List<DDayEvent>, tags: List<Tag>, today: LocalDate, filterId: Long?, scrolled: RowWindow?,
    ): ListState {
        // 제거 시점이 지난 일정은 필터와 상관없이 DB에서 지운다. 지우면 목록이 자동으로 다시 흘러온다.
        val (expired, alive) = events.partition { calculator.shouldRemove(it, today) }
        expired.forEach { delete(it.id) }

        // 걸러 보던 태그가 지워졌으면 전체로 본다.
        val filterTag = filterId?.let { id -> tags.firstOrNull { it.id == id } }
        val shown = filterByTag(alive, filterTag?.id)
        shownEvents = shown
        // 스크롤로 옮겨 간 구간에는 오늘이 없을 수 있다(줄을 버렸으므로). 홈 버튼은 goHome으로 처음 구간을 다시 만든다.
        val w = scrolled ?: initialWindow(shown, today, calculator)
        val rows = buildEventRows(shown, today, w, calculator)
        val focus = rows.indexOfFirst { it.days >= 0 }.let { if (it >= 0) it else rows.lastIndex.coerceAtLeast(0) }
        return ListState(
            loaded = true, today = today, rows = rows, window = w, atHome = scrolled == null,
            canLoadEarlier = w.hasEarlier(shown, today, calculator),
            canLoadLater = w.hasLater(shown, today, calculator),
            initialFocusIndex = focus, tags = tags, filterTag = filterTag,
        )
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
