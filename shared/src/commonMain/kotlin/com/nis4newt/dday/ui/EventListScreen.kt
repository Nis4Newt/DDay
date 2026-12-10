package com.nis4newt.dday.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nis4newt.dday.domain.CalendarType
import com.nis4newt.dday.domain.DDayCalculator
import com.nis4newt.dday.domain.DDayEvent
import kotlinx.coroutines.launch
import kotlinx.datetime.number
import kotlin.math.abs

@Composable
fun EventListScreen(
    state: ListState,
    onAddClick: () -> Unit,
    onEditClick: (DDayEvent) -> Unit,
    onDeleteClick: (DDayEvent) -> Unit,
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) { Text("+", fontSize = 28.sp) }
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            if (state.loaded && state.rows.isEmpty()) {
                Text(
                    "일정이 없습니다.\n오른쪽 아래 + 버튼으로 추가하세요.",
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                EventList(state, maxHeightDp = maxHeight.value, onEditClick, onDeleteClick)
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
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // 지금 포커스된 줄의 key. 처음에는 null이고, 목록이 로드되면 가장 가까운 미래 일정으로 정한다.
    var focusedKey by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(state.loaded) {
        if (state.loaded && focusedKey == null && state.rows.isNotEmpty()) {
            focusedKey = state.rows[state.initialFocusIndex].key
            listState.scrollToItem(state.initialFocusIndex)
        }
    }

    // 목록 위/아래에 화면 절반만큼 여백을 주어, 포커스된 줄이 화면 가운데쯤에 오게 한다.
    val half = (maxHeightDp / 2).dp
    val focusedIndex = state.rows.indexOfFirst { it.key == focusedKey }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = (half - 56.dp).coerceAtLeast(0.dp), bottom = half),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        itemsIndexed(state.rows, key = { _, row -> row.key }) { index, row ->
            val focused = index == focusedIndex
            // 포커스에서 멀수록 흐려지고 작아진다.
            val distance = if (focusedIndex < 0) 0 else abs(index - focusedIndex)
            EventItem(
                row = row,
                focused = focused,
                distance = distance,
                onClick = {
                    focusedKey = row.key
                    scope.launch { listState.animateScrollToItem(index) }
                },
                onEdit = { onEditClick(row.event) },
                onDelete = { onDeleteClick(row.event) },
            )
        }
    }
}

@Composable
private fun EventItem(
    row: EventRow,
    focused: Boolean,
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
            .animateContentSize()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (focused) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        ),
        border = if (focused) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.date.format(), style = MaterialTheme.typography.bodySmall)
                    Text(event.title, style = MaterialTheme.typography.titleMedium)
                    val lunar = event.lunarDate
                    if (event.calendarType == CalendarType.LUNAR && lunar != null) {
                        Text(
                            "음력 ${lunar.month}.${lunar.day}${if (lunar.isLeapMonth) " (윤달)" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Text(DDayCalculator.label(row.days), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            if (focused) {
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

private fun kotlinx.datetime.LocalDate.format(): String =
    "$year.${month.number.toString().padStart(2, '0')}.${day.toString().padStart(2, '0')}"
