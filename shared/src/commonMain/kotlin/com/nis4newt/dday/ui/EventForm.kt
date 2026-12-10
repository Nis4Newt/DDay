package com.nis4newt.dday.ui

import com.nis4newt.dday.domain.CalendarType
import com.nis4newt.dday.domain.DDayEvent
import com.nis4newt.dday.domain.LunarConverter
import com.nis4newt.dday.domain.LunarDate
import com.nis4newt.dday.domain.RemovalPolicy
import com.nis4newt.dday.domain.RepeatDisplay
import com.nis4newt.dday.domain.RepeatInterval
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** 일정 추가/수정 창에서 사용자가 입력 중인 값. 숫자도 입력 중에는 글자이므로 문자열로 들고 있는다. */
data class FormInput(
    val title: String = "",
    val memo: String = "",
    val calendarType: CalendarType = CalendarType.SOLAR,
    val year: String = "",
    val month: String = "",
    val day: String = "",
    val isLeapMonth: Boolean = false,
    val removalPolicy: RemovalPolicy = RemovalPolicy.NEVER,
    val repeatInterval: RepeatInterval = RepeatInterval.NONE,
    val repeatDisplay: RepeatDisplay = RepeatDisplay.NEAREST_ONLY,
)

sealed interface FormResult {
    data class Success(val event: DDayEvent) : FormResult
    data class Error(val message: String) : FormResult
}

/** 새 일정 창의 초기값: 오늘 날짜(양력). */
fun newFormInput(today: LocalDate) = FormInput(
    year = today.year.toString(),
    month = today.month.number.toString(),
    day = today.day.toString(),
)

/** 수정 창의 초기값: 음력 일정은 음력 날짜를, 양력 일정은 양력 날짜를 채운다. */
fun DDayEvent.toFormInput(): FormInput {
    val lunar = lunarDate
    return if (calendarType == CalendarType.LUNAR && lunar != null) {
        FormInput(
            title, memo, calendarType, lunar.year.toString(), lunar.month.toString(), lunar.day.toString(),
            lunar.isLeapMonth, removalPolicy, repeatInterval, repeatDisplay,
        )
    } else {
        FormInput(
            title, memo, calendarType, baseDate.year.toString(), baseDate.month.number.toString(),
            baseDate.day.toString(), false, removalPolicy, repeatInterval, repeatDisplay,
        )
    }
}

/** 입력값을 검사하고 [DDayEvent]로 만든다. 잘못된 값이면 사용자에게 보여줄 메시지를 담아 돌려준다. */
fun FormInput.toEvent(id: Long, converter: LunarConverter): FormResult {
    if (title.isBlank()) return FormResult.Error("제목을 입력하세요.")
    val y = year.toIntOrNull()
    val m = month.toIntOrNull()
    val d = day.toIntOrNull()
    if (y == null || m == null || d == null) return FormResult.Error("날짜를 숫자로 입력하세요.")
    if (y !in 1900..2100) return FormResult.Error("연도는 1900~2100 사이로 입력하세요.")

    val baseDate: LocalDate
    var lunarDate: LunarDate? = null
    if (calendarType == CalendarType.SOLAR) {
        baseDate = runCatching { LocalDate(y, m, d) }.getOrNull()
            ?: return FormResult.Error("존재하지 않는 날짜입니다.")
    } else {
        val lunar = LunarDate(y, m, d, isLeapMonth)
        baseDate = converter.toSolar(lunar)
            ?: return FormResult.Error("존재하지 않는 음력 날짜입니다. (윤달/말일을 확인하세요)")
        lunarDate = lunar
    }
    return FormResult.Success(
        DDayEvent(
            id = id,
            title = title.trim(),
            memo = memo.trim(),
            calendarType = calendarType,
            baseDate = baseDate,
            lunarDate = lunarDate,
            removalPolicy = removalPolicy,
            repeatInterval = repeatInterval,
            repeatDisplay = repeatDisplay,
        )
    )
}

/**
 * 양력/음력을 바꾸면 날짜 칸을 그 달력 기준의 오늘 날짜로 채운다(입력하던 날짜를 환산하지 않는다).
 * 이미 선택된 종류를 다시 누르면 아무것도 바꾸지 않는다.
 */
fun FormInput.switchCalendar(to: CalendarType, today: LocalDate, converter: LunarConverter): FormInput {
    if (to == calendarType) return this
    return when (to) {
        CalendarType.LUNAR -> {
            val l = converter.toLunar(today)
            copy(calendarType = to, year = l.year.toString(), month = l.month.toString(),
                day = l.day.toString(), isLeapMonth = l.isLeapMonth)
        }
        CalendarType.SOLAR ->
            copy(calendarType = to, year = today.year.toString(), month = today.month.number.toString(),
                day = today.day.toString(), isLeapMonth = false)
    }
}
