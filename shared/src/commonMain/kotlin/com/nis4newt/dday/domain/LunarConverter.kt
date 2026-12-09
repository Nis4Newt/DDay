package com.nis4newt.dday.domain

import kotlinx.datetime.LocalDate

/**
 * 양력 <-> 음력 변환. 플랫폼 달력에 의존하므로 구현은 플랫폼별로 둔다
 * (Android: `AndroidLunarConverter`, iOS는 추후).
 */
interface LunarConverter {
    /** 양력 날짜를 음력으로 변환한다. */
    fun toLunar(date: LocalDate): LunarDate

    /** 음력 날짜를 양력으로 변환한다. 존재하지 않는 날짜(없는 윤달, 30일이 없는 달 등)면 null. */
    fun toSolar(lunar: LunarDate): LocalDate?
}
