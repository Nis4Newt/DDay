package com.wandoo.dday.ui

import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.DDayCalculator
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarConverter
import com.wandoo.dday.domain.LunarDate
import com.wandoo.dday.domain.RemovalPolicy
import com.wandoo.dday.domain.RepeatDisplay
import com.wandoo.dday.domain.RepeatRule
import com.wandoo.dday.domain.RepeatType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

/**
 * 일정 추가/수정 창에서 사용자가 입력 중인 값. 숫자도 입력 중에는 글자이므로 문자열로 들고 있는다.
 *
 * - [year]/[month]/[day]: 반복 없음이면 그 날짜(양력 또는 음력), 반복이면 시작일(양력).
 * - [weekday]/[nth]/[ruleMonth]/[ruleDay]/[ruleLeap]/[interval]: 반복 규칙 값. 종류에 따라 일부만 쓴다.
 */
data class FormInput(
    val title: String = "",
    val memo: String = "",
    val repeatType: RepeatType = RepeatType.NONE,
    val calendarType: CalendarType = CalendarType.SOLAR,
    val year: String = "",
    val month: String = "",
    val day: String = "",
    val isLeapMonth: Boolean = false,
    val weekday: Int = 1,
    val nth: Int = 1,
    val ruleMonth: String = "1",
    val ruleDay: String = "1",
    val ruleLeap: Boolean = false,
    val interval: String = "1",
    val removalPolicy: RemovalPolicy = RemovalPolicy.NEVER,
    val repeatDisplay: RepeatDisplay = RepeatDisplay.NEAREST_ONLY,
    /** 고른 태그. null이면 태그 없음. */
    val tagId: Long? = null,
)

sealed interface FormResult {
    data class Success(val event: DDayEvent) : FormResult
    data class Error(val message: String) : FormResult
}

/** 새 일정 창의 초기값: 모든 칸을 오늘 날짜 기준으로 채운다. */
fun newFormInput(today: LocalDate) = FormInput().withDefaultsFrom(today)

private fun FormInput.withDefaultsFrom(date: LocalDate) = copy(
    year = date.year.toString(),
    month = date.month.number.toString(),
    day = date.day.toString(),
    weekday = date.dayOfWeek.isoDayNumber,
    nth = minOf((date.day - 1) / 7 + 1, 5),
    ruleMonth = date.month.number.toString(),
    ruleDay = date.day.toString(),
)

/** 수정 창의 초기값: 저장된 일정을 입력 칸에 되돌려 채운다. */
fun DDayEvent.toFormInput(): FormInput {
    val base = FormInput(
        title = title,
        memo = memo,
        repeatType = repeat.type,
        calendarType = calendarType,
        removalPolicy = removalPolicy,
        repeatDisplay = repeatDisplay,
        tagId = tagId,
    ).withDefaultsFrom(baseDate)

    val lunar = lunarDate
    if (!repeat.isRepeating) {
        return if (calendarType == CalendarType.LUNAR && lunar != null) {
            base.copy(year = lunar.year.toString(), month = lunar.month.toString(),
                day = lunar.day.toString(), isLeapMonth = lunar.isLeapMonth)
        } else base
    }
    // 저장된 반복 종류가 쓰는 칸만 저장값으로 채운다. 쓰지 않는 칸에는 저장된 기본값(예: 1)이 들어 있으므로
    // 시작일 기준 값(withDefaultsFrom)을 그대로 두어, 수정 중에 반복 종류를 바꿔도 엉뚱한 값이 나오지 않게 한다.
    val solar = base.copy(calendarType = CalendarType.SOLAR) // 반복 일정의 시작일은 항상 양력
    return when (repeat.type) {
        RepeatType.NONE, RepeatType.MONTHLY_LAST_DAY -> solar
        RepeatType.WEEKLY, RepeatType.MONTHLY_LAST_WEEKDAY -> solar.copy(weekday = repeat.weekday)
        RepeatType.MONTHLY_NTH_WEEKDAY -> solar.copy(weekday = repeat.weekday, nth = repeat.nth)
        RepeatType.MONTHLY_DAY -> solar.copy(ruleDay = repeat.day.toString())
        RepeatType.YEARLY -> solar.copy(ruleMonth = repeat.month.toString(), ruleDay = repeat.day.toString())
        RepeatType.LUNAR_YEARLY -> solar.copy(
            ruleMonth = repeat.month.toString(), ruleDay = repeat.day.toString(), ruleLeap = repeat.isLeapMonth,
        )
        RepeatType.EVERY_N_DAYS, RepeatType.EVERY_N_WEEKS, RepeatType.EVERY_N_MONTHS ->
            solar.copy(interval = repeat.interval.toString())
    }
}

/**
 * 반복 종류를 바꾼다. 매년/음력 매년으로 바꾸면 월/일 칸을 그 달력 기준 오늘 날짜로 채우고,
 * 매달 n일로 바꾸면 일 칸을 시작일의 일로 채운다.
 * 반복 일정의 시작일은 양력이므로, 음력 날짜를 입력하던 중이면 날짜 칸을 오늘(양력)로 되돌린다.
 */
fun FormInput.selectRepeatType(type: RepeatType, today: LocalDate, converter: LunarConverter): FormInput {
    if (type == repeatType) return this
    var next = copy(repeatType = type)
    if (type != RepeatType.NONE && calendarType == CalendarType.LUNAR) {
        next = next.copy(
            calendarType = CalendarType.SOLAR, isLeapMonth = false,
            year = today.year.toString(), month = today.month.number.toString(), day = today.day.toString(),
        )
    }
    return when (type) {
        RepeatType.YEARLY -> next.copy(
            ruleMonth = today.month.number.toString(), ruleDay = today.day.toString(), ruleLeap = false,
        )
        RepeatType.LUNAR_YEARLY -> {
            val l = converter.toLunar(today)
            next.copy(ruleMonth = l.month.toString(), ruleDay = l.day.toString(), ruleLeap = l.isLeapMonth)
        }
        // 일 칸에 다른 종류의 값(음력 일 등)이 남아 있지 않도록 시작일의 일로 채운다.
        RepeatType.MONTHLY_DAY -> next.copy(ruleDay = (next.day.toIntOrNull() ?: today.day).toString())
        else -> next
    }
}

/**
 * 양력/음력을 바꾸면 날짜 칸을 그 달력 기준의 오늘 날짜로 채운다(입력하던 날짜를 환산하지 않는다).
 * 이미 선택된 종류를 다시 누르면 아무것도 바꾸지 않는다. 반복 없는 일정에서만 쓴다.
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

/** 음력을 쓰는 입력인지. 일반 일정은 음력을 새로 고를 수 없고, 예전에 음력으로 저장한 일정을 수정할 때만 음력 칸을 보인다. (#25) */
val FormInput.usesLunar: Boolean
    get() = repeatType == RepeatType.LUNAR_YEARLY || calendarType == CalendarType.LUNAR

/** 날짜 칸이 양력인지(반복 없는 양력 일정, 또는 반복 일정의 시작일). 양력일 때만 달력 버튼을 보인다. */
val FormInput.usesSolarDate: Boolean
    get() = repeatType != RepeatType.NONE || calendarType == CalendarType.SOLAR

/** 날짜 칸에 입력된 값을 날짜로 읽는다. 비었거나 없는 날짜면 null. */
fun FormInput.typedDate(): LocalDate? {
    val y = year.toIntOrNull() ?: return null
    val m = month.toIntOrNull() ?: return null
    val d = day.toIntOrNull() ?: return null
    return runCatching { LocalDate(y, m, d) }.getOrNull()
}

/** 달력에서 고른 날짜로 날짜 칸을 채운다. */
fun FormInput.withDate(date: LocalDate): FormInput =
    copy(year = date.year.toString(), month = date.month.number.toString(), day = date.day.toString())

/**
 * 입력값을 검사하고 [DDayEvent]로 만든다. 잘못된 값이면 사용자에게 보여줄 메시지를 담아 돌려준다.
 * [today]를 주면, 저장하자마자 "완료 후 제거"로 지워질 일정도 오류로 막는다.
 */
fun FormInput.toEvent(id: Long, converter: LunarConverter, today: LocalDate? = null): FormResult =
    when (val r = buildEvent(id, converter)) {
        is FormResult.Success ->
            if (today != null && DDayCalculator(converter).shouldRemove(r.event, today))
                FormResult.Error("완료 후 제거 시점이 이미 지난 일정입니다. 날짜나 제거 시점을 바꾸세요.")
            else r
        is FormResult.Error -> r
    }

private fun FormInput.buildEvent(id: Long, converter: LunarConverter): FormResult {
    if (title.isBlank()) return FormResult.Error("제목을 입력하세요.")
    val y = year.toIntOrNull()
    val m = month.toIntOrNull()
    val d = day.toIntOrNull()
    if (y == null || m == null || d == null) return FormResult.Error("날짜를 숫자로 입력하세요.")
    if (y !in 1900..2100) return FormResult.Error("연도는 1900~2100 사이로 입력하세요.")

    val repeating = repeatType != RepeatType.NONE
    val lunarOneTime = !repeating && calendarType == CalendarType.LUNAR

    val baseDate: LocalDate
    var lunarDate: LunarDate? = null
    if (lunarOneTime) {
        val lunar = LunarDate(y, m, d, isLeapMonth)
        baseDate = converter.toSolar(lunar)
            ?: return FormResult.Error("존재하지 않는 음력 날짜입니다. (윤달/말일을 확인하세요)")
        lunarDate = lunar
    } else {
        baseDate = runCatching { LocalDate(y, m, d) }.getOrNull()
            ?: return FormResult.Error(if (repeating) "시작일이 존재하지 않는 날짜입니다." else "존재하지 않는 날짜입니다.")
    }

    val rule = when (val r = buildRule()) {
        is RuleResult.Ok -> r.rule
        is RuleResult.Bad -> return FormResult.Error(r.message)
    }

    return FormResult.Success(
        DDayEvent(
            id = id,
            title = title.trim(),
            memo = memo.trim(),
            calendarType = when {
                repeatType == RepeatType.LUNAR_YEARLY -> CalendarType.LUNAR
                repeating -> CalendarType.SOLAR
                else -> calendarType
            },
            baseDate = baseDate,
            lunarDate = lunarDate,
            removalPolicy = removalPolicy,
            repeat = rule,
            repeatDisplay = repeatDisplay,
            tagId = tagId,
        )
    )
}

private sealed interface RuleResult {
    data class Ok(val rule: RepeatRule) : RuleResult
    data class Bad(val message: String) : RuleResult
}

private fun FormInput.buildRule(): RuleResult {
    val rm = ruleMonth.toIntOrNull()
    val rd = ruleDay.toIntOrNull()
    val n = interval.toIntOrNull()
    val rule = RepeatRule(type = repeatType)
    return when (repeatType) {
        RepeatType.NONE, RepeatType.MONTHLY_LAST_DAY -> RuleResult.Ok(rule)
        RepeatType.WEEKLY, RepeatType.MONTHLY_LAST_WEEKDAY -> RuleResult.Ok(rule.copy(weekday = weekday))
        RepeatType.MONTHLY_NTH_WEEKDAY -> RuleResult.Ok(rule.copy(nth = nth, weekday = weekday))
        RepeatType.MONTHLY_DAY ->
            if (rd == null || rd !in 1..31) RuleResult.Bad("일은 1~31 사이로 입력하세요.")
            else RuleResult.Ok(rule.copy(day = rd))
        RepeatType.YEARLY ->
            // 2월 29일도 허용하려고 윤년(2000년) 기준으로 날짜가 있는지 본다.
            if (rm == null || rm !in 1..12 || rd == null || rd !in 1..DDayCalculator.lengthOfMonth(2000, rm))
                RuleResult.Bad("존재하지 않는 월/일입니다.")
            else RuleResult.Ok(rule.copy(month = rm, day = rd))
        RepeatType.LUNAR_YEARLY ->
            if (rm == null || rm !in 1..12 || rd == null || rd !in 1..30) RuleResult.Bad("음력 월은 1~12, 일은 1~30 사이로 입력하세요.")
            else RuleResult.Ok(rule.copy(month = rm, day = rd, isLeapMonth = ruleLeap))
        RepeatType.EVERY_N_DAYS, RepeatType.EVERY_N_WEEKS, RepeatType.EVERY_N_MONTHS ->
            if (n == null || n !in 1..999) RuleResult.Bad("반복 간격은 1~999 사이로 입력하세요.")
            else RuleResult.Ok(rule.copy(interval = n))
    }
}
