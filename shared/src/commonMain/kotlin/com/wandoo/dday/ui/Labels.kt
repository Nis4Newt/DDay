package com.wandoo.dday.ui

import com.wandoo.dday.domain.RemovalPolicy
import com.wandoo.dday.domain.RepeatDisplay
import com.wandoo.dday.domain.RepeatRule
import com.wandoo.dday.domain.RepeatType

/** 화면에 표시하는 한국어 문구 모음. */

private val WEEKDAYS = listOf("월", "화", "수", "목", "금", "토", "일")

/** 1=월 ~ 7=일 */
fun weekdayLabel(weekday: Int): String = WEEKDAYS[weekday - 1]

fun nthLabel(nth: Int): String = listOf("첫", "두", "세", "네", "다섯")[nth - 1] + " 번째"

fun RemovalPolicy.label() = when (this) {
    RemovalPolicy.IMMEDIATELY -> "즉시"
    RemovalPolicy.AFTER_WEEK -> "일주일 후"
    RemovalPolicy.AFTER_MONTH -> "한 달 후"
    RemovalPolicy.NEVER -> "제거 안 함"
}

fun RepeatDisplay.label() = when (this) {
    RepeatDisplay.ALL -> "매번 표기"
    RepeatDisplay.NEAREST_ONLY -> "근접 일정만 표시"
}

/** 몇 번째 생일인지. 0은 태어난 날. */
fun birthdayCountLabel(count: Int): String = if (count == 0) "태어난 날" else "${count}번째 생일"

/** 반복 규칙을 한 줄로 설명한다. 예: "매달 두 번째 화요일". 반복이 없으면 null. */
fun RepeatRule.describe(): String? = when (type) {
    RepeatType.NONE -> null
    RepeatType.WEEKLY -> "매주 ${weekdayLabel(weekday)}요일"
    RepeatType.MONTHLY_DAY -> "매달 ${day}일"
    RepeatType.MONTHLY_NTH_WEEKDAY -> "매달 ${nthLabel(nth)} ${weekdayLabel(weekday)}요일"
    RepeatType.MONTHLY_LAST_WEEKDAY -> "매달 마지막 ${weekdayLabel(weekday)}요일"
    RepeatType.MONTHLY_LAST_DAY -> "매달 마지막 날"
    RepeatType.YEARLY -> "매년 ${month}월 ${day}일"
    RepeatType.EVERY_N_DAYS -> "${interval}일마다"
    RepeatType.EVERY_N_WEEKS -> "${interval}주마다"
    RepeatType.EVERY_N_MONTHS -> "${interval}개월마다"
    RepeatType.LUNAR_YEARLY -> "매년 음력 ${if (isLeapMonth) "윤" else ""}${month}월 ${day}일"
}
