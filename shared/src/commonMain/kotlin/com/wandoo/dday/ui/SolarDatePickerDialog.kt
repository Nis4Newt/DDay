package com.wandoo.dday.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerFormatter
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

private const val MILLIS_PER_DAY = 86_400_000L

/** 입력 범위(1900~2100)와 같게 맞춘 달력의 연도 범위. */
private val PICKER_YEARS = 1900..2100

/** 달력(DatePicker)은 날짜를 "UTC 자정의 밀리초"로 주고받는다. 그 값과 [LocalDate] 사이 변환. */
internal fun LocalDate.toPickerMillis(): Long = toEpochDays() * MILLIS_PER_DAY

internal fun pickerMillisToDate(millis: Long): LocalDate =
    LocalDate.fromEpochDays(millis.floorDiv(MILLIS_PER_DAY))

/** 달력 위쪽의 "2026년 12월" 표기. */
internal fun koreanMonthYear(date: LocalDate): String = "${date.year}년 ${date.month.number}월"

/** 고른 날짜 표기. 예: "2026년 12월 14일 (월)" */
internal fun koreanDate(date: LocalDate): String =
    "${koreanMonthYear(date)} ${date.day}일 (${weekdayLabel(date.dayOfWeek.isoDayNumber)})"

/**
 * 달력의 월/날짜 글자를 폰 언어와 상관없이 한국어로 만든다.
 * 기본 포맷터는 폰 언어를 따르므로, 폰이 영어면 "December 2026"처럼 나온다.
 */
@OptIn(ExperimentalMaterial3Api::class)
private object KoreanDateFormatter : DatePickerFormatter {
    override fun formatMonthYear(monthMillis: Long?, locale: CalendarLocale): String? =
        monthMillis?.let { koreanMonthYear(pickerMillisToDate(it)) }

    override fun formatDate(dateMillis: Long?, locale: CalendarLocale, forContentDescription: Boolean): String? =
        dateMillis?.let { koreanDate(pickerMillisToDate(it)) }
}

/**
 * 양력 날짜를 달력에서 고르는 창. [initial]이 처음 선택된 날짜로 보인다.
 * "확인"을 누르면 고른 날짜를 [onPick]으로 넘긴다. 창을 닫는 것은 호출한 쪽이 한다.
 * 제목/선택한 날짜/월 표기는 한국어로 고정한다. 직접 입력 모드(연필 버튼)는 영어 형식이 섞이고,
 * 입력 창에 이미 숫자 칸이 있으므로 숨긴다.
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
        DatePicker(
            state = state,
            dateFormatter = KoreanDateFormatter,
            title = { Text("날짜 선택", Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) },
            headline = {
                Text(
                    state.selectedDateMillis?.let { koreanDate(pickerMillisToDate(it)) } ?: "날짜를 고르세요",
                    Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            showModeToggle = false,
        )
    }
}
