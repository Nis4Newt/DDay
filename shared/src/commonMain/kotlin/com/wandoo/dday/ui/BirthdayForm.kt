package com.wandoo.dday.ui

import com.wandoo.dday.domain.BIRTHDAY_TAG
import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.DDayCalculator
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarConverter
import com.wandoo.dday.domain.LunarDate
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
    /** 연도 모름. 월/일만 받고, 연도 칸([form]의 year)은 쓰지 않는다. */
    val yearUnknown: Boolean = false,
    /** 연도 모름으로 저장했던 생일의 시작 연도. 수정해도 이미 보이던 지난 회차가 사라지지 않게 그대로 쓴다. */
    val startYear: Int? = null,
)

/** 새 생일 창의 초기값: 오늘(양력), 매년 반복. */
fun newBirthdayInput(today: LocalDate) = BirthdayInput(newFormInput(today))

/** 생일 수정 창의 초기값. 매년 반복이어도 입력했던 날짜(음력이면 음력 년/월/일)를 되돌려 채운다. */
fun DDayEvent.toBirthdayInput(): BirthdayInput {
    val form = copy(repeat = RepeatRule()).toFormInput()
    return BirthdayInput(
        // 연도 모름이면 저장된 연도는 태어난 해가 아니므로 비워 둔다(체크를 풀면 직접 입력).
        form = if (birthYearUnknown) form.copy(year = "") else form,
        yearly = repeat.isRepeating,
        yearUnknown = birthYearUnknown,
        startYear = if (birthYearUnknown) form.year.toIntOrNull() else null,
    )
}

/**
 * 입력값을 검사하고 생일 일정으로 만든다. 태그는 항상 [BIRTHDAY_TAG]다.
 * 연도 모름이면 매년 반복은 올해부터 시작하고, 일회성은 다가오는 생일 날짜 하루로 저장한다.
 */
fun BirthdayInput.toEvent(id: Long, converter: LunarConverter, today: LocalDate): FormResult {
    if (form.title.isBlank()) return FormResult.Error("이름을 입력하세요.")
    val oneTime = form.copy(repeatType = RepeatType.NONE, tagId = BIRTHDAY_TAG.id)
    if (!yearly && !yearUnknown) return oneTime.toEvent(id, converter, today)

    val dated = (if (yearUnknown) oneTime.withStartYear(startYear, converter, today) else oneTime)
        .copy(removalPolicy = RemovalPolicy.NEVER) // 반복 일정은 제거 시점을 쓰지 않는다.
    val event = when (val r = dated.toEvent(id, converter, today)) {
        is FormResult.Error -> return r
        is FormResult.Success -> r.event.copy(repeat = r.event.yearlyRule(), birthYearUnknown = yearUnknown)
    }
    if (yearly) return FormResult.Success(event)

    // 일회성 + 연도 모름: 다가오는 생일의 날짜가 정해지므로, 그 날짜를 입력한 것과 똑같이 저장한다.
    val next = DDayCalculator(converter).nextOccurrence(event, today) ?: event.baseDate
    val target = if (form.calendarType == CalendarType.LUNAR) {
        val l = converter.toLunar(next)
        oneTime.copy(year = l.year.toString(), month = l.month.toString(), day = l.day.toString(), isLeapMonth = l.isLeapMonth)
    } else {
        oneTime.withDate(next)
    }
    return target.toEvent(id, converter, today)
}

/**
 * 연도 모름일 때 시작 연도를 채운다. 올해(또는 저장돼 있던 시작 연도)부터 거슬러 올라가며 그 월/일이 실제로 있는 해를 쓴다
 * (2월 29일, 윤달, 음력 30일은 없는 해가 있다). 어느 해에도 없으면 올해로 두어 "존재하지 않는 날짜" 오류가 나게 한다.
 */
private fun FormInput.withStartYear(startYear: Int?, converter: LunarConverter, today: LocalDate): FormInput {
    val from = startYear ?: if (calendarType == CalendarType.LUNAR) converter.toLunar(today).year else today.year
    val year = (from downTo 1900).firstOrNull { copy(year = it.toString()).dateExists(converter) } ?: from
    return copy(year = year.toString())
}

private fun FormInput.dateExists(converter: LunarConverter): Boolean {
    if (calendarType == CalendarType.SOLAR) return typedDate() != null
    val y = year.toIntOrNull() ?: return false
    val m = month.toIntOrNull() ?: return false
    val d = day.toIntOrNull() ?: return false
    return converter.toSolar(LunarDate(y, m, d, isLeapMonth)) != null
}

/** 날짜 칸 아래의 안내. 태어난 해를 입력했으면 다음 생일이 몇 번째인지 미리 보여 준다. */
fun BirthdayInput.dateHint(converter: LunarConverter, today: LocalDate): String = when {
    !yearly && yearUnknown -> "다가오는 생일 하루만 표시합니다."
    !yearly -> "입력한 해의 생일 하루만 표시합니다."
    yearUnknown -> "몇 번째 생일인지는 표시하지 않습니다."
    else -> nextBirthdayText(converter, today) ?: "태어난 해를 입력하면 몇 번째 생일인지 표시합니다."
}

private fun BirthdayInput.nextBirthdayText(converter: LunarConverter, today: LocalDate): String? {
    val named = copy(form = form.copy(title = BIRTHDAY_TAG.name)) // 이름을 아직 안 썼어도 날짜만으로 계산한다.
    val event = (named.toEvent(0, converter, today) as? FormResult.Success)?.event ?: return null
    val calculator = DDayCalculator(converter)
    val next = calculator.nextOccurrence(event, today) ?: return null
    val count = calculator.birthdayCount(event, next)?.takeIf { it > 0 } ?: return null
    return "다음 생일: ${next.format()}, ${birthdayCountLabel(count)}"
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
