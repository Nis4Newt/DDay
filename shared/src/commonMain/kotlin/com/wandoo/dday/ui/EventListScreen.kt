package com.wandoo.dday.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wandoo.dday.domain.BIRTHDAY_TAG
import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.DDayCalculator
import com.wandoo.dday.domain.DDayEvent
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.datetime.number
import kotlin.math.abs

@Composable
fun EventListScreen(
    state: ListState,
    appVersion: String,
    onAddClick: () -> Unit,
    onAddBirthdayClick: () -> Unit,
    onEditClick: (DDayEvent) -> Unit,
    onDeleteClick: (DDayEvent) -> Unit,
    onPaletteClick: () -> Unit,
    onTagClick: () -> Unit,
    onLoadEarlier: () -> Unit,
    onLoadLater: () -> Unit,
    onHome: () -> Unit,
) {
    Scaffold(
        topBar = {
            // 맨 위: 왼쪽 태그 버튼, 가운데 작은 앱 버전, 오른쪽 색상 버튼. 상태 표시줄(시계/배터리)과 겹치지 않게 그만큼 내린다.
            Box(Modifier.fillMaxWidth().statusBarsPadding()) {
                // 필터 중이면 버튼에 그 태그를 보여 준다(걸러 보는 중임을 알 수 있게).
                val filter = state.filterTag
                if (filter == null) {
                    TextButton(onClick = onTagClick, modifier = Modifier.align(Alignment.CenterStart)) { Text("태그") }
                } else {
                    FilledTonalButton(
                        onClick = onTagClick,
                        // 가운데 버전 글자와 겹치지 않도록 폭을 제한하고, 길면 말줄임
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp).widthIn(max = 140.dp),
                    ) {
                        Text(filter.label(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (appVersion.isNotEmpty()) {
                    Text(
                        "v$appVersion",
                        modifier = Modifier.align(Alignment.Center),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onPaletteClick, modifier = Modifier.align(Alignment.CenterEnd)) { Text("색상") }
            }
        },
        floatingActionButton = {
            // 위: 생일 추가, 아래: 일정 추가 (같은 크기)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FloatingActionButton(
                    onClick = onAddBirthdayClick,
                    modifier = Modifier.semantics { contentDescription = "생일 추가" },
                ) { Text(BIRTHDAY_TAG.icon, fontSize = 24.sp) }
                FloatingActionButton(
                    onClick = onAddClick,
                    modifier = Modifier.semantics { contentDescription = "일정 추가" },
                ) { Text("+", fontSize = 28.sp) }
            }
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            if (state.loaded && state.rows.isEmpty()) {
                Text(
                    if (state.filterTag != null) "이 태그의 일정이 없습니다."
                    else "일정이 없습니다.\n오른쪽 아래 버튼으로 추가하세요.\n+ 일정   ${BIRTHDAY_TAG.label()}",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                // 필터를 바꾸면 목록을 새로 만들어, 처음 열 때처럼 가장 가까운 일정을 가운데로 맞춘다.
                key(state.filterTag?.id) {
                    EventList(state, maxHeightDp = maxHeight.value, onEditClick, onDeleteClick, onLoadEarlier, onLoadLater, onHome)
                }
            }
        }
    }
}

@Composable
private fun EventList(
    state: ListState,
    maxHeightDp: Float,
    onEditClick: (DDayEvent) -> Unit,
    onDeleteClick: (DDayEvent) -> Unit,
    onLoadEarlier: () -> Unit,
    onLoadLater: () -> Unit,
    onHome: () -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // 포커스 = 지금 화면 가운데에 가장 가까운 줄. 스크롤하는 동안에도 매 프레임 다시 계산된다.
    val focusedKey by remember {
        derivedStateOf { listState.nearestToCenter()?.key as? String }
    }
    // 메모와 수정/제거 버튼을 펼친 줄. 줄을 눌렀을 때만 펼치고, 포커스가 다른 줄로 옮겨 가면 접는다.
    var expandedKey by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(focusedKey) {
        if (expandedKey != null && expandedKey != focusedKey) expandedKey = null
    }

    // 처음 목록이 뜨면 가장 가까운 미래(또는 오늘) 일정을 가운데로. 화면을 다시 만들 때는 스크롤 위치가 유지된다.
    var initialized by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.loaded) {
        if (state.loaded && !initialized && state.rows.isNotEmpty()) {
            listState.centerOn(state.rows[state.initialFocusIndex].key, state.initialFocusIndex, animate = false)
            initialized = true
        }
    }

    // 홈 버튼: 구간을 처음 상태로 되돌리고(ViewModel), 그 목록이 오면 가장 가까운 일정을 가운데로 맞춘다.
    var homeRequested by remember { mutableStateOf(false) }
    LaunchedEffect(homeRequested, state.atHome, state.rows) {
        if (homeRequested && state.atHome && state.rows.isNotEmpty()) {
            listState.centerOn(state.rows[state.initialFocusIndex].key, state.initialFocusIndex)
            homeRequested = false
        }
    }

    // 무한 스크롤: 목록에는 펼친 구간의 줄(최대 ROW_MAX)만 있고, 위/아래 끝에서 LOAD_MARGIN줄 안으로 들어오면
    // 그쪽으로 더 펼치고 반대쪽 먼 줄은 버린다. 앞쪽에 줄이 붙거나 빠져도 LazyColumn은 줄 key로 보던 위치를 지킨다.
    val latestState by rememberUpdatedState(state)
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            Triple(info.visibleItemsInfo.firstOrNull()?.index ?: -1, info.visibleItemsInfo.lastOrNull()?.index ?: -1, info.totalItemsCount)
        }
            .distinctUntilChanged()
            .collect { (first, last, total) ->
                // 처음 가운데 맞추기 전, 홈으로 돌아가는 중에는 불러오지 않는다.
                if (!initialized || homeRequested || first < 0) return@collect
                val s = latestState
                if (first <= LOAD_MARGIN && s.canLoadEarlier) onLoadEarlier()
                if (last >= total - 1 - LOAD_MARGIN && s.canLoadLater) onLoadLater()
            }
    }

    // 손으로 스크롤하다 멈추면, 가운데에 가장 가까운 줄을 정가운데로 맞춘다.
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { inProgress -> !inProgress }
            .collect {
                val nearest = listState.nearestToCenter() ?: return@collect
                val delta = nearest.offset + nearest.size / 2 - listState.layoutInfo.viewportCenter()
                if (abs(delta) > 2) listState.animateScrollBy(delta.toFloat())
            }
    }

    // 목록 위/아래에 화면 절반만큼 여백을 주어, 맨 처음/맨 끝 줄도 화면 가운데까지 올 수 있게 한다.
    val half = (maxHeightDp / 2).dp
    val focusedIndex = state.rows.indexOfFirst { it.key == focusedKey }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = half, bottom = half),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            itemsIndexed(state.rows, key = { _, row -> row.key }) { index, row ->
                val focused = index == focusedIndex
                // 포커스에서 멀수록 흐려지고 작아진다.
                val distance = if (focusedIndex < 0) 0 else abs(index - focusedIndex)
                EventItem(
                    row = row,
                    title = titleWithIcon(row.event.title, state.tagOf(row.event)),
                    focused = focused,
                    expanded = row.key == expandedKey,
                    distance = distance,
                    onClick = {
                        // 펼친 줄을 다시 누르면 접는다. 다른 줄은 먼저 가운데로 옮긴 뒤 펼친다.
                        if (row.key == expandedKey) {
                            expandedKey = null
                        } else scope.launch {
                            listState.centerOn(row.key, index)
                            expandedKey = row.key
                            listState.centerOn(row.key, index) // 펼쳐져 커진 크기로 다시 맞춘다.
                        }
                    },
                    onEdit = { onEditClick(row.event) },
                    onDelete = { onDeleteClick(row.event) },
                )
            }
        }

        // 맨 아래 홈 버튼: 오늘 기준 가장 가까운 일정으로 돌아간다. 멀리 스크롤해 그 줄을 버렸어도 다시 만든다.
        FilledTonalButton(
            onClick = {
                expandedKey = null
                homeRequested = true
                onHome()
            },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
        ) { Text("홈") }
    }
}

/** 위/아래 끝에서 몇 줄 남았을 때 더 펼칠지. */
private const val LOAD_MARGIN = 10

private fun LazyListLayoutInfo.viewportCenter(): Int = (viewportStartOffset + viewportEndOffset) / 2

/** 화면 가운데에 가장 가까운 줄. */
private fun LazyListState.nearestToCenter(): LazyListItemInfo? {
    val info = layoutInfo
    val center = info.viewportCenter()
    return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }
}

/** [key] 줄을 화면 정가운데로 옮긴다. 화면 밖에 있으면 먼저 그 줄까지 건너뛴다. */
private suspend fun LazyListState.centerOn(key: String, index: Int, animate: Boolean = true) {
    if (layoutInfo.visibleItemsInfo.none { it.key == key }) scrollToItem(index)
    withFrameNanos { } // 바뀐 크기(예: 펼침)로 다시 그려질 때까지 한 프레임 기다린다.
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return
    val delta = (item.offset + item.size / 2 - info.viewportCenter()).toFloat()
    if (animate) animateScrollBy(delta) else scrollBy(delta)
}

@Composable
private fun EventItem(
    row: EventRow,
    title: String,
    focused: Boolean,
    expanded: Boolean,
    distance: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val alpha by animateFloatAsState((1f - 0.22f * distance).coerceAtLeast(0.25f))
    val scale by animateFloatAsState((1f - 0.06f * distance).coerceAtLeast(0.7f))
    val event = row.event

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha; scaleX = scale; scaleY = scale }
            .clickable(onClick = onClick),
        // 모든 줄은 테두리 없는 옅은 색 상자. 포커스된 줄만 조금 진한 색.
        colors = CardDefaults.cardColors(
            containerColor = if (focused) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.date.format(), style = MaterialTheme.typography.bodySmall)
                    Text(title, style = MaterialTheme.typography.titleMedium) // 태그 아이콘 + 제목
                    // 보조 설명: 반복 규칙(예: "매달 마지막 날") 또는 반복 없는 음력 일정의 음력 날짜
                    val lunar = event.lunarDate
                    val sub = event.repeat.describe()
                        ?: if (event.calendarType == CalendarType.LUNAR && lunar != null) {
                            "음력 ${if (lunar.isLeapMonth) "윤" else ""}${lunar.month}.${lunar.day}"
                        } else null
                    if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall)
                    row.birthdayCount?.let { Text(birthdayCountLabel(it), style = MaterialTheme.typography.bodySmall) }
                    // 음력 매년 반복에서 윤달/30일이 없어 다른 날짜로 대신한 회차
                    row.actualLunar?.let { l ->
                        Text(
                            "이번 회차: 음력 ${if (l.isLeapMonth) "윤" else "평달 "}${l.month}.${l.day}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(DDayCalculator.label(row.days), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            if (expanded) {
                if (event.memo.isNotBlank()) {
                    Text(event.memo, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                }
                Box(Modifier.fillMaxWidth()) {
                    Row(Modifier.align(Alignment.CenterEnd)) {
                        TextButton(onClick = onEdit) { Text("수정") }
                        TextButton(onClick = onDelete) { Text("제거") }
                    }
                }
            }
        }
    }
}

internal fun kotlinx.datetime.LocalDate.format(): String =
    "$year.${month.number.toString().padStart(2, '0')}.${day.toString().padStart(2, '0')}"
