package com.nis4newt.dday.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nis4newt.dday.domain.CalendarType
import com.nis4newt.dday.domain.DDayEvent
import com.nis4newt.dday.domain.LunarConverter
import com.nis4newt.dday.domain.RemovalPolicy
import com.nis4newt.dday.domain.RepeatDisplay
import com.nis4newt.dday.domain.RepeatInterval
import kotlinx.datetime.LocalDate

/**
 * 일정 추가/수정 창. [editing]이 null이면 추가, 아니면 그 일정을 수정한다.
 * 저장이 성공하면 [onSave]로 완성된 일정을 넘기고, 창을 닫는 것은 호출한 쪽이 한다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventEditDialog(
    editing: DDayEvent?,
    initial: FormInput,
    today: LocalDate,
    converter: LunarConverter,
    onSave: (DDayEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(
                Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(if (editing == null) "일정 추가" else "일정 수정", style = MaterialTheme.typography.titleLarge)

                Label("날짜 종류")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("양력", input.calendarType == CalendarType.SOLAR) {
                        input = input.switchCalendar(CalendarType.SOLAR, today, converter)
                    }
                    Chip("음력", input.calendarType == CalendarType.LUNAR) {
                        input = input.switchCalendar(CalendarType.LUNAR, today, converter)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("년", input.year, Modifier.weight(1.4f)) { input = input.copy(year = it) }
                    NumberField("월", input.month, Modifier.weight(1f)) { input = input.copy(month = it) }
                    NumberField("일", input.day, Modifier.weight(1f)) { input = input.copy(day = it) }
                }
                if (input.calendarType == CalendarType.LUNAR) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(input.isLeapMonth, onCheckedChange = { input = input.copy(isLeapMonth = it) })
                        Text("윤달")
                    }
                }

                OutlinedTextField(
                    input.title, { input = input.copy(title = it) },
                    label = { Text("일정 제목") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    input.memo, { input = input.copy(memo = it) },
                    label = { Text("메모") }, minLines = 2, modifier = Modifier.fillMaxWidth(),
                )

                Label("일정 완료 후 제거")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RemovalPolicy.entries.forEach { p ->
                        Chip(p.label(), input.removalPolicy == p) { input = input.copy(removalPolicy = p) }
                    }
                }

                Label("반복")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RepeatInterval.entries.forEach { r ->
                        Chip(r.label(), input.repeatInterval == r) { input = input.copy(repeatInterval = r) }
                    }
                }
                if (input.repeatInterval != RepeatInterval.NONE) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RepeatDisplay.entries.forEach { d ->
                            Chip(d.label(), input.repeatDisplay == d) { input = input.copy(repeatDisplay = d) }
                        }
                    }
                }

                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("취소") }
                    Button(onClick = {
                        when (val result = input.toEvent(editing?.id ?: 0, converter)) {
                            is FormResult.Success -> onSave(result.event)
                            is FormResult.Error -> error = result.message
                        }
                    }) { Text(if (editing == null) "추가" else "수정") }
                }
            }
        }
    }
}

@Composable
private fun Label(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) =
    FilterChip(selected = selected, onClick = onClick, label = { Text(text) })

@Composable
private fun NumberField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) =
    OutlinedTextField(
        value, { onChange(it.filter(Char::isDigit).take(4)) },
        label = { Text(label) }, singleLine = true, modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )

private fun RemovalPolicy.label() = when (this) {
    RemovalPolicy.IMMEDIATELY -> "즉시"
    RemovalPolicy.AFTER_WEEK -> "일주일 후"
    RemovalPolicy.AFTER_MONTH -> "한 달 후"
    RemovalPolicy.NEVER -> "제거 안 함"
}

private fun RepeatInterval.label() = when (this) {
    RepeatInterval.NONE -> "반복 안 함"
    RepeatInterval.WEEKLY -> "매주"
    RepeatInterval.MONTHLY -> "매월"
    RepeatInterval.YEARLY -> "매년"
}

private fun RepeatDisplay.label() = when (this) {
    RepeatDisplay.ALL -> "매번 표기"
    RepeatDisplay.NEAREST_ONLY -> "근접 일정만 표시"
}
