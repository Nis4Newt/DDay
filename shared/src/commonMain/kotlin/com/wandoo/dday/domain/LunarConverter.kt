package com.wandoo.dday.domain

import kotlinx.datetime.LocalDate

/**
 * 양력 <-> 음력 변환. 앱은 한국 음력 표를 쓰는 [KoreanLunarConverter]를 쓰고,
 * 표를 벗어난 날짜만 플랫폼 달력에 맡긴다(Android: `AndroidLunarConverter`, iOS는 추후).
 */
interface LunarConverter {
    /** 양력 날짜를 음력으로 변환한다. */
    fun toLunar(date: LocalDate): LunarDate

    /** 음력 날짜를 양력으로 변환한다. 존재하지 않는 날짜(없는 윤달, 30일이 없는 달 등)면 null. */
    fun toSolar(lunar: LunarDate): LocalDate?
}
