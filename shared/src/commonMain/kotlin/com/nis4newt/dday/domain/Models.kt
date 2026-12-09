package com.nis4newt.dday.domain

import kotlinx.datetime.LocalDate

enum class CalendarType { SOLAR, LUNAR }

/** 일정 완료 후 제거 시점. */
enum class RemovalPolicy { IMMEDIATELY, AFTER_WEEK, AFTER_MONTH, NEVER }

enum class RepeatInterval { NONE, WEEKLY, MONTHLY, YEARLY }

/** 반복 일정을 목록에 어떻게 보여줄지. ALL = 매번 표기, NEAREST_ONLY = 근접 일정만 표시. */
enum class RepeatDisplay { ALL, NEAREST_ONLY }

/** 음력 날짜. [isLeapMonth]가 true면 윤달. */
data class LunarDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val isLeapMonth: Boolean = false,
)

/**
 * 일정 하나.
 *
 * [baseDate]는 항상 양력 기준의 첫 날짜다. 음력 일정이면 [lunarDate]에 원래 음력 날짜를
 * 함께 보관한다(반복 계산은 음력 기준으로 한다).
 */
data class DDayEvent(
    val id: Long = 0,
    val title: String,
    val memo: String = "",
    val calendarType: CalendarType = CalendarType.SOLAR,
    val baseDate: LocalDate,
    val lunarDate: LunarDate? = null,
    val removalPolicy: RemovalPolicy = RemovalPolicy.NEVER,
    val repeatInterval: RepeatInterval = RepeatInterval.NONE,
    val repeatDisplay: RepeatDisplay = RepeatDisplay.NEAREST_ONLY,
)
