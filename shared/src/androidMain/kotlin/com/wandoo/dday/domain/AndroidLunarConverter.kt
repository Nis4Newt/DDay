package com.wandoo.dday.domain

import android.icu.util.ChineseCalendar
import android.icu.util.TimeZone
import kotlinx.datetime.LocalDate

/**
 * Android 기본 ICU의 [ChineseCalendar]를 쓰는 음력 변환기 (API 24+).
 * 한국 시간(KST) 정오 기준으로 계산하지만 달의 시작과 윤달은 중국 음력을 따른다. 그래서 한국 음력 표([KoreanLunarConverter])가
 * 다루지 않는 날짜에만 쓴다. (#14)
 */
class AndroidLunarConverter : LunarConverter {

    private fun newCalendar() = ChineseCalendar(KST)

    /**
     * ICU 중국력의 EXTENDED_YEAR와 양력 연도의 차이. ICU(Android) 버전마다 기준이 달라서
     * 고정값을 쓰지 않고, 음력 연도가 확실한 날짜(2025-07-01 = 음력 2025년)로 계산한다.
     */
    private val extendedYearOffset: Int by lazy {
        val cal = newCalendar()
        cal.timeInMillis = noonKstMillis(LocalDate(2025, 7, 1))
        cal.get(ChineseCalendar.EXTENDED_YEAR) - 2025
    }

    override fun toLunar(date: LocalDate): LunarDate {
        val cal = newCalendar()
        cal.timeInMillis = noonKstMillis(date)
        return LunarDate(
            year = cal.get(ChineseCalendar.EXTENDED_YEAR) - extendedYearOffset,
            month = cal.get(ChineseCalendar.MONTH) + 1,
            day = cal.get(ChineseCalendar.DAY_OF_MONTH),
            isLeapMonth = cal.get(ChineseCalendar.IS_LEAP_MONTH) == 1,
        )
    }

    override fun toSolar(lunar: LunarDate): LocalDate? {
        val cal = newCalendar()
        cal.clear()
        cal.set(ChineseCalendar.EXTENDED_YEAR, lunar.year + extendedYearOffset)
        cal.set(ChineseCalendar.MONTH, lunar.month - 1)
        cal.set(ChineseCalendar.IS_LEAP_MONTH, if (lunar.isLeapMonth) 1 else 0)
        cal.set(ChineseCalendar.DAY_OF_MONTH, lunar.day)
        cal.set(ChineseCalendar.HOUR_OF_DAY, 12)
        val solar = LocalDate.fromEpochDays(Math.floorDiv(cal.timeInMillis + KST_OFFSET_MS, DAY_MS).toInt())
        // 없는 날짜(예: 29일뿐인 달의 30일)는 다음 달로 넘어가 버리므로, 되돌려 보고 다르면 null.
        return if (toLunar(solar) == lunar) solar else null
    }

    private fun noonKstMillis(date: LocalDate): Long =
        date.toEpochDays() * DAY_MS + 12 * HOUR_MS - KST_OFFSET_MS

    private companion object {
        val KST: TimeZone = TimeZone.getTimeZone("Asia/Seoul")
        const val KST_OFFSET_MS = 9 * 60 * 60 * 1000L
        const val HOUR_MS = 60 * 60 * 1000L
        const val DAY_MS = 24 * HOUR_MS
    }
}
