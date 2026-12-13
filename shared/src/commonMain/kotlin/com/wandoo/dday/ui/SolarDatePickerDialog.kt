package com.wandoo.dday.ui

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

/** 입력 범위(1900~2100)와 같게 맞춘 달력의 연도 범위. */
private val PICKER_YEARS = 1900..2100

/** 달력(DatePicker)은 날짜를 "UTC 자정의 밀리초"로 주고받는다. 그 값과 [LocalDate] 사이 변환. */
internal fun LocalDate.toPickerMillis(): Long = toEpochDays() * MILLIS_PER_DAY

internal fun pickerMillisToDate(millis: Long): LocalDate =
    LocalDate.fromEpochDays(millis.floorDiv(MILLIS_PER_DAY))

/**
 * 양력 날짜를 달력에서 고르는 창. [initial]이 처음 선택된 날짜로 보인다.
 * "확인"을 누르면 고른 날짜를 [onPick]으로 넘긴다. 창을 닫는 것은 호출한 쪽이 한다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolarDatePickerDialog(
    initial: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.toPickerMillis(),
        yearRange = PICKER_YEARS,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let { onPick(pickerMillisToDate(it)) } },
                enabled = state.selectedDateMillis != null,
            ) { Text("확인") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    ) {
        DatePicker(state = state)
    }
}
