package com.wandoo.dday.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarConverter
import com.wandoo.dday.domain.RemovalPolicy
import com.wandoo.dday.domain.RepeatDisplay
import com.wandoo.dday.domain.RepeatType
import com.wandoo.dday.domain.Tag
import kotlinx.datetime.LocalDate

/** 반복 종류의 큰 분류. 화면 맨 위 줄의 버튼들이다. */
private enum class RepeatCategory(val label: String, val defaultType: RepeatType) {
    NONE("반복 안 함", RepeatType.NONE),
    WEEKLY("매주", RepeatType.WEEKLY),
    MONTHLY("매달", RepeatType.MONTHLY_DAY),
    YEARLY("매년", RepeatType.YEARLY),
    LUNAR_YEARLY("음력 매년", RepeatType.LUNAR_YEARLY),
    INTERVAL("기타", RepeatType.EVERY_N_DAYS),
}

private fun RepeatType.category(): RepeatCategory = when (this) {
    RepeatType.NONE -> RepeatCategory.NONE
    RepeatType.WEEKLY -> RepeatCategory.WEEKLY
    RepeatType.MONTHLY_DAY, RepeatType.MONTHLY_NTH_WEEKDAY,
    RepeatType.MONTHLY_LAST_WEEKDAY, RepeatType.MONTHLY_LAST_DAY -> RepeatCategory.MONTHLY
    RepeatType.YEARLY -> RepeatCategory.YEARLY
    RepeatType.LUNAR_YEARLY -> RepeatCategory.LUNAR_YEARLY
    RepeatType.EVERY_N_DAYS, RepeatType.EVERY_N_WEEKS, RepeatType.EVERY_N_MONTHS -> RepeatCategory.INTERVAL
}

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
    tags: List<Tag>,
    onSave: (DDayEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val type = input.repeatType
    val category = type.category()
    // 음력은 생일 창에서만 받는다. 예전에 음력으로 저장한 일정을 고칠 때만 음력 항목을 남겨 저장값을 지킨다.
    val allowLunar = remember { initial.usesLunar }

    if (showDatePicker) {
        SolarDatePickerDialog(
            // 입력된 날짜가 올바르면 그 날짜에서, 아니면 오늘에서 달력을 연다.
            initial = input.typedDate() ?: today,
            onPick = { input = input.withDate(it); showDatePicker = false },
            onDismiss = { showDatePicker = false },
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(
                Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(if (editing == null) "일정 추가" else "일정 수정", style = MaterialTheme.typography.titleLarge)

                OutlinedTextField(
                    input.title, { input = input.copy(title = it) },
                    label = { Text("일정 제목") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    input.memo, { input = input.copy(memo = it) },
                    label = { Text("메모") }, minLines = 2, modifier = Modifier.fillMaxWidth(),
                )

                // ── 태그 (선택) ──
                SectionDivider()
                Label("태그")
                if (tags.isEmpty()) {
                    Text(
                        "목록 화면 왼쪽 위 '태그'에서 태그를 만들 수 있습니다.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    // 태그가 많아도 한 줄을 차지하도록 펼침 목록(드롭다운)으로 고른다.
                    TagDropdown(tags, input.tagId) { input = input.copy(tagId = it) }
                }

                // ── 반복 종류 ──
                SectionDivider()
                Label("반복")
                ChipRow {
                    RepeatCategory.entries.filter { allowLunar || it != RepeatCategory.LUNAR_YEARLY }.forEach { c ->
                        Chip(c.label, category == c) {
                            if (c != category) input = input.selectRepeatType(c.defaultType, today, converter)
                        }
                    }
                }
                if (category == RepeatCategory.MONTHLY) {
                    ChipRow {
                        Chip("n일", type == RepeatType.MONTHLY_DAY) { input = input.copy(repeatType = RepeatType.MONTHLY_DAY) }
                        Chip("n번째 요일", type == RepeatType.MONTHLY_NTH_WEEKDAY) { input = input.copy(repeatType = RepeatType.MONTHLY_NTH_WEEKDAY) }
                        Chip("마지막 요일", type == RepeatType.MONTHLY_LAST_WEEKDAY) { input = input.copy(repeatType = RepeatType.MONTHLY_LAST_WEEKDAY) }
                        Chip("마지막 날", type == RepeatType.MONTHLY_LAST_DAY) { input = input.copy(repeatType = RepeatType.MONTHLY_LAST_DAY) }
                    }
                }
                if (category == RepeatCategory.INTERVAL) {
                    ChipRow {
                        Chip("n일마다", type == RepeatType.EVERY_N_DAYS) { input = input.copy(repeatType = RepeatType.EVERY_N_DAYS) }
                        Chip("n주마다", type == RepeatType.EVERY_N_WEEKS) { input = input.copy(repeatType = RepeatType.EVERY_N_WEEKS) }
                        Chip("n개월마다", type == RepeatType.EVERY_N_MONTHS) { input = input.copy(repeatType = RepeatType.EVERY_N_MONTHS) }
                    }
                }

                // ── 반복 규칙 값 ──
                when (type) {
                    RepeatType.WEEKLY, RepeatType.MONTHLY_LAST_WEEKDAY -> WeekdayChips(input.weekday) { input = input.copy(weekday = it) }
                    RepeatType.MONTHLY_NTH_WEEKDAY -> {
                        ChipRow {
                            (1..5).forEach { n -> Chip(nthLabel(n), input.nth == n) { input = input.copy(nth = n) } }
                        }
                        WeekdayChips(input.weekday) { input = input.copy(weekday = it) }
                    }
                    RepeatType.MONTHLY_DAY -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("매달 ")
                        NumberField("일", input.ruleDay, Modifier.width(96.dp), maxLength = 2) { input = input.copy(ruleDay = it) }
                    }
                    RepeatType.YEARLY, RepeatType.LUNAR_YEARLY -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (type == RepeatType.LUNAR_YEARLY) Text("음력")
                            NumberField("월", input.ruleMonth, Modifier.weight(1f), maxLength = 2) { input = input.copy(ruleMonth = it) }
                            NumberField("일", input.ruleDay, Modifier.weight(1f), maxLength = 2) { input = input.copy(ruleDay = it) }
                        }
                        if (type == RepeatType.LUNAR_YEARLY) {
                            LeapCheckbox(input.ruleLeap) { input = input.copy(ruleLeap = it) }
                        }
                    }
                    RepeatType.EVERY_N_DAYS, RepeatType.EVERY_N_WEEKS, RepeatType.EVERY_N_MONTHS -> {
                        val unit = when (type) {
                            RepeatType.EVERY_N_DAYS -> "일"
                            RepeatType.EVERY_N_WEEKS -> "주"
                            else -> "개월"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NumberField("간격", input.interval, Modifier.width(96.dp), maxLength = 3) { input = input.copy(interval = it) }
                            Text(" ${unit}마다")
                        }
                    }
                    RepeatType.NONE, RepeatType.MONTHLY_LAST_DAY -> Unit
                }

                // ── 날짜(반복 없음) 또는 시작일(반복) ──
                SectionDivider()
                if (type == RepeatType.NONE) {
                    Label("날짜")
                    if (allowLunar) {
                        ChipRow {
                            Chip("양력", input.calendarType == CalendarType.SOLAR) {
                                input = input.switchCalendar(CalendarType.SOLAR, today, converter)
                            }
                            Chip("음력", input.calendarType == CalendarType.LUNAR) {
                                input = input.switchCalendar(CalendarType.LUNAR, today, converter)
                            }
                        }
                    }
                } else {
                    Label(if (allowLunar) "반복 시작일 (양력)" else "반복 시작일")
                }
                DateFields(input, onChange = { input = it }, onPickDate = { showDatePicker = true })
                if (type == RepeatType.NONE && input.calendarType == CalendarType.LUNAR) {
                    LeapCheckbox(input.isLeapMonth) { input = input.copy(isLeapMonth = it) }
                }

                // ── 반복 없음: 제거 시점 / 반복: 표기 방식 ──
                SectionDivider()
                if (type == RepeatType.NONE) {
                    Label("일정 완료 후 제거")
                    ChipRow {
                        RemovalPolicy.entries.forEach { p ->
                            Chip(p.label(), input.removalPolicy == p) { input = input.copy(removalPolicy = p) }
                        }
                    }
                } else {
                    Label("목록 표기")
                    ChipRow {
                        RepeatDisplay.entries.forEach { d ->
                            Chip(d.label(), input.repeatDisplay == d) { input = input.copy(repeatDisplay = d) }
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

/**
 * 태그 펼침 목록. 누르면 "없음"과 태그들이 아래로 펼쳐진다(많으면 목록 안에서 스크롤).
 * 지워진 태그가 붙어 있던 일정은 "없음"으로 보인다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagDropdown(tags: List<Tag>, selectedId: Long?, onSelect: (Long?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selected = tags.firstOrNull { it.id == selectedId }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.label() ?: "없음",
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("없음") }, onClick = { onSelect(null); expanded = false })
            tags.forEach { t ->
                DropdownMenuItem(text = { Text(t.label()) }, onClick = { onSelect(t.id); expanded = false })
            }
        }
    }
}

// ── 아래는 일정 창과 생일 창(BirthdayEditDialog)이 함께 쓰는 입력 조각 ──

/** 태그, 반복, 날짜 같은 항목 묶음 사이의 가로선. */
@Composable
internal fun SectionDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outline)

/**
 * 년/월/일 칸. 양력 날짜면 달력 버튼도 보인다(달력이 양력만 보여주므로 음력에는 없다).
 * [showYear]가 false면 월/일만 받는다(연도를 모르는 생일).
 */
@Composable
internal fun DateFields(input: FormInput, onChange: (FormInput) -> Unit, onPickDate: () -> Unit, showYear: Boolean = true) =
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (showYear) {
            NumberField("년", input.year, Modifier.weight(1.4f), maxLength = 4) { onChange(input.copy(year = it)) }
        }
        NumberField("월", input.month, Modifier.weight(1f), maxLength = 2) { onChange(input.copy(month = it)) }
        NumberField("일", input.day, Modifier.weight(1f), maxLength = 2) { onChange(input.copy(day = it)) }
        if (input.usesSolarDate) {
            TextButton(onClick = onPickDate) { Text("달력") }
        }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChipRow(content: @Composable () -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }

@Composable
private fun WeekdayChips(selected: Int, onSelect: (Int) -> Unit) = ChipRow {
    (1..7).forEach { w -> Chip(weekdayLabel(w), selected == w) { onSelect(w) } }
}

@Composable
internal fun LeapCheckbox(checked: Boolean, onChange: (Boolean) -> Unit) = LabeledCheckbox("윤달", checked, onChange)

@Composable
internal fun LabeledCheckbox(text: String, checked: Boolean, onChange: (Boolean) -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onCheckedChange = onChange)
        Text(text)
    }

@Composable
internal fun Label(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
internal fun Chip(text: String, selected: Boolean, onClick: () -> Unit) =
    FilterChip(selected = selected, onClick = onClick, label = { Text(text) })

@Composable
private fun NumberField(label: String, value: String, modifier: Modifier, maxLength: Int, onChange: (String) -> Unit) =
    OutlinedTextField(
        value, { onChange(it.filter(Char::isDigit).take(maxLength)) },
        label = { Text(label) }, singleLine = true, modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
