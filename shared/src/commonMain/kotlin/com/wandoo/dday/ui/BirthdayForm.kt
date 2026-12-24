package com.wandoo.dday.ui

import com.wandoo.dday.domain.BIRTHDAY_TAG
import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarConverter
import com.wandoo.dday.domain.RemovalPolicy
import com.wandoo.dday.domain.RepeatRule
import com.wandoo.dday.domain.RepeatType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/**
 * 생일 추가/수정 창에서 입력 중인 값.
 *
 * 생일은 날짜 하나(양력 또는 음력)만 받고, 매년 반복 규칙은 저장할 때 그 날짜의 월/일로 만든다.
 * 그래서 [form]은 항상 "반복 없음" 상태로 두고 날짜, 이름(title), 메모, 표시 방식, 제거 시점 칸만 쓴다.
 */
data class BirthdayInput(
    val form: FormInput,
    /** true = 매년 반복, false = 일회성. */
    val yearly: Boolean = true,
)

/** 새 생일 창의 초기값: 오늘(양력), 매년 반복. */
fun newBirthdayInput(today: LocalDate) = BirthdayInput(newFormInput(today))

/** 생일 수정 창의 초기값. 매년 반복이어도 입력했던 날짜(음력이면 음력 년/월/일)를 되돌려 채운다. */
fun DDayEvent.toBirthdayInput() = BirthdayInput(
    form = copy(repeat = RepeatRule()).toFormInput(),
    yearly = repeat.isRepeating,
)

/** 입력값을 검사하고 생일 일정으로 만든다. 태그는 항상 [BIRTHDAY_TAG]다. */
fun BirthdayInput.toEvent(id: Long, converter: LunarConverter, today: LocalDate): FormResult {
    if (form.title.isBlank()) return FormResult.Error("이름을 입력하세요.")
    val oneTime = form.copy(
        repeatType = RepeatType.NONE,
        tagId = BIRTHDAY_TAG.id,
        removalPolicy = if (yearly) RemovalPolicy.NEVER else form.removalPolicy, // 반복 일정은 제거 시점을 쓰지 않는다.
    )
    return when (val r = oneTime.toEvent(id, converter, today)) {
        is FormResult.Error -> r
        is FormResult.Success -> if (yearly) FormResult.Success(r.event.copy(repeat = r.event.yearlyRule())) else r
    }
}

/** 이 날짜의 월/일로 매년 돌아오는 규칙. 음력으로 입력했으면 음력 매년. */
private fun DDayEvent.yearlyRule(): RepeatRule {
    val lunar = lunarDate
    return if (calendarType == CalendarType.LUNAR && lunar != null) {
        RepeatRule(RepeatType.LUNAR_YEARLY, month = lunar.month, day = lunar.day, isLeapMonth = lunar.isLeapMonth)
    } else {
        RepeatRule(RepeatType.YEARLY, month = baseDate.month.number, day = baseDate.day)
    }
}
