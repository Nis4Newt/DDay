package com.wandoo.dday.domain

import kotlinx.datetime.LocalDate

// 이 파일의 enum들은 DB에 항목 이름 문자열로 저장된다. 출시 후 이름을 바꾸거나 지우지 말 것
// (추가는 괜찮음). 꼭 바꿔야 하면 data/Migrations.kt의 수동 마이그레이션으로 DB 값도 바꾼다.

enum class CalendarType { SOLAR, LUNAR }

/** 일정 완료 후 제거 시점. 반복 없는 일정에만 적용된다. */
enum class RemovalPolicy { IMMEDIATELY, AFTER_WEEK, AFTER_MONTH, NEVER }

/** 반복 일정을 목록에 어떻게 보여줄지. ALL = 매번 표기, NEAREST_ONLY = 근접 일정만 표시. */
enum class RepeatDisplay { ALL, NEAREST_ONLY }

/** 반복 종류. 각 종류가 [RepeatRule]의 어떤 값을 쓰는지는 주석 참고. */
enum class RepeatType {
    /** 반복 없음(특정 날짜). */
    NONE,

    /** 매주 [RepeatRule.weekday]요일. */
    WEEKLY,

    /** 매달 [RepeatRule.day]일. 그 달에 없으면 건너뜀. */
    MONTHLY_DAY,

    /** 매달 [RepeatRule.nth]번째 [RepeatRule.weekday]요일(1~5). 그 달에 없으면 건너뜀. */
    MONTHLY_NTH_WEEKDAY,

    /** 매달 마지막 [RepeatRule.weekday]요일. */
    MONTHLY_LAST_WEEKDAY,

    /** 매달 마지막 날. */
    MONTHLY_LAST_DAY,

    /** 매년 [RepeatRule.month]월 [RepeatRule.day]일. 2월 29일은 없는 해에 2월 28일. */
    YEARLY,

    /** 시작일부터 [RepeatRule.interval]일마다. */
    EVERY_N_DAYS,

    /** 시작일부터 [RepeatRule.interval]주마다. */
    EVERY_N_WEEKS,

    /** 시작일부터 [RepeatRule.interval]개월마다. 그 달에 같은 날이 없으면 말일. */
    EVERY_N_MONTHS,

    /** 매년 음력 [RepeatRule.month]월 [RepeatRule.day]일(윤달이면 [RepeatRule.isLeapMonth]). */
    LUNAR_YEARLY,
}

/**
 * 반복 규칙. [type]에 따라 필요한 값만 쓰고 나머지는 무시한다.
 * [weekday]는 1=월요일 ~ 7=일요일.
 */
data class RepeatRule(
    val type: RepeatType = RepeatType.NONE,
    val interval: Int = 1,
    val month: Int = 1,
    val day: Int = 1,
    val nth: Int = 1,
    val weekday: Int = 1,
    val isLeapMonth: Boolean = false,
) {
    val isRepeating: Boolean get() = type != RepeatType.NONE
}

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
 * [baseDate]는 항상 양력이다. 반복 없는 일정이면 그 날짜, 반복 일정이면 반복 시작일이다.
 * 반복 없는 음력 일정은 원래 음력 날짜를 [lunarDate]에 함께 보관한다.
 */
data class DDayEvent(
    val id: Long = 0,
    val title: String,
    val memo: String = "",
    val calendarType: CalendarType = CalendarType.SOLAR,
    val baseDate: LocalDate,
    val lunarDate: LunarDate? = null,
    val removalPolicy: RemovalPolicy = RemovalPolicy.NEVER,
    val repeat: RepeatRule = RepeatRule(),
    val repeatDisplay: RepeatDisplay = RepeatDisplay.NEAREST_ONLY,
    /** 붙인 태그([Tag.id]). 없으면 null. */
    val tagId: Long? = null,
)

/** 일정 분류. [icon]은 이모지 한 개(없으면 빈 문자열). */
data class Tag(
    val id: Long = 0,
    val name: String,
    val icon: String = "",
)
