package com.wandoo.dday.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.wandoo.dday.domain.BIRTHDAY_TAG
import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarConverter
import com.wandoo.dday.domain.RemovalPolicy
import com.wandoo.dday.domain.RepeatDisplay
import kotlinx.datetime.LocalDate

/**
 * 생일 추가/수정 창. [editing]이 null이면 추가, 아니면 그 생일을 수정한다.
 * 저장이 성공하면 [onSave]로 완성된 일정을 넘기고, 창을 닫는 것은 호출한 쪽이 한다.
 */
@Composable
fun BirthdayEditDialog(
    editing: DDayEvent?,
    initial: BirthdayInput,
    today: LocalDate,
    converter: LunarConverter,
    onSave: (DDayEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val form = input.form
    fun edit(next: FormInput) { input = input.copy(form = next) }

    if (showDatePicker) {
        SolarDatePickerDialog(
            initial = form.typedDate() ?: today,
            onPick = { edit(form.withDate(it)); showDatePicker = false },
            onDismiss = { showDatePicker = false },
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(
                Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(if (editing == null) "생일 추가" else "생일 수정", style = MaterialTheme.typography.titleLarge)

                OutlinedTextField(
                    form.title, { edit(form.copy(title = it)) },
                    label = { Text("이름") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    form.memo, { edit(form.copy(memo = it)) },
                    label = { Text("메모") }, minLines = 2, modifier = Modifier.fillMaxWidth(),
                )

                // 생일의 태그는 고정이라 고르는 칸 없이 보여 주기만 한다.
                SectionDivider()
                Label("태그")
                Text(BIRTHDAY_TAG.label(), style = MaterialTheme.typography.bodyLarge)

                SectionDivider()
                Label("날짜")
                ChipRow {
                    Chip("양력", form.calendarType == CalendarType.SOLAR) {
                        edit(form.switchCalendar(CalendarType.SOLAR, today, converter))
                    }
                    Chip("음력", form.calendarType == CalendarType.LUNAR) {
                        edit(form.switchCalendar(CalendarType.LUNAR, today, converter))
                    }
                }
                DateFields(form, onChange = ::edit, onPickDate = { showDatePicker = true }, showYear = !input.yearUnknown)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledCheckbox("연도 모름", input.yearUnknown) { input = input.copy(yearUnknown = it) }
                    if (form.calendarType == CalendarType.LUNAR) {
                        LeapCheckbox(form.isLeapMonth) { edit(form.copy(isLeapMonth = it)) }
                    }
                }
                Text(
                    remember(input) { input.dateHint(converter, today) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                SectionDivider()
                Label("반복")
                ChipRow {
                    Chip("매년 반복", input.yearly) { input = input.copy(yearly = true) }
                    Chip("일회성", !input.yearly) { input = input.copy(yearly = false) }
                }
                SectionDivider()
                if (input.yearly) {
                    Label("목록 표시")
                    ChipRow {
                        Chip("매번 표시", form.repeatDisplay == RepeatDisplay.ALL) {
                            edit(form.copy(repeatDisplay = RepeatDisplay.ALL))
                        }
                        Chip("가장 가까운 한 번만 표시", form.repeatDisplay == RepeatDisplay.NEAREST_ONLY) {
                            edit(form.copy(repeatDisplay = RepeatDisplay.NEAREST_ONLY))
                        }
                    }
                } else {
                    Label("생일이 지난 후 제거")
                    ChipRow {
                        RemovalPolicy.entries.forEach { p ->
                            Chip(p.label(), form.removalPolicy == p) { edit(form.copy(removalPolicy = p)) }
                        }
                    }
                }

                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("취소") }
                    Button(onClick = {
                        when (val result = input.toEvent(editing?.id ?: 0, converter, today)) {
                            is FormResult.Success -> onSave(result.event)
                            is FormResult.Error -> error = result.message
                        }
                    }) { Text(if (editing == null) "추가" else "수정") }
                }
            }
        }
    }
}
