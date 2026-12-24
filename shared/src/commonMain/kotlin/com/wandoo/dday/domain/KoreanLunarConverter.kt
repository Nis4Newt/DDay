package com.wandoo.dday.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * 한국 음력 변환기. 휴대폰에 든 달력은 중국 음력이라 한국과 약 4%의 날이 다르므로(설날, 윤달이 다른 해도 있음),
 * 앱이 입력받는 범위(1900~2100년)는 아래 표로 직접 계산한다. (#14)
 *
 * 표를 벗어난 날짜("매번 표시" 생일을 2101년 뒤까지 스크롤할 때)는 [outside]에 맡긴다.
 */
class KoreanLunarConverter(private val outside: LunarConverter) : LunarConverter {

    override fun toLunar(date: LocalDate): LunarDate {
        if (date < FIRST_DAY || date >= yearStarts.last()) return outside.toLunar(date)
        // 음력 해는 양력 해와 같거나 하나 작다.
        val index = (date.year - FIRST_YEAR).let { if (it < YEARS.size && yearStarts[it] <= date) it else it - 1 }
        var left = yearStarts[index].daysUntil(date)
        for (m in monthsOf(YEARS[index])) {
            if (left < m.days) return LunarDate(FIRST_YEAR + index, m.month, left + 1, m.isLeap)
            left -= m.days
        }
        error("음력 표가 잘못됨: $date")
    }

    override fun toSolar(lunar: LunarDate): LocalDate? {
        val index = lunar.year - FIRST_YEAR
        if (index !in YEARS.indices) return outside.toSolar(lunar)
        var offset = 0
        for (m in monthsOf(YEARS[index])) {
            if (m.month == lunar.month && m.isLeap == lunar.isLeapMonth) {
                return if (lunar.day in 1..m.days) yearStarts[index].plus(offset + lunar.day - 1, DateTimeUnit.DAY) else null
            }
            offset += m.days
        }
        return null // 없는 달(그해에 없는 윤달 등)
    }

    private class Month(val month: Int, val isLeap: Boolean, val days: Int)

    private companion object {
        const val FIRST_YEAR = 1899

        /** 음력 1899년 1월 1일 */
        val FIRST_DAY = LocalDate(1899, 2, 10)

        /** 각 음력 해 1월 1일의 양력 날짜. 맨 끝은 표가 끝난 다음 날(음력 2101년 1월 1일). */
        val yearStarts: List<LocalDate> by lazy {
            YEARS.fold(mutableListOf(FIRST_DAY)) { starts, year ->
                starts.apply { add(last().plus(monthsOf(year).sumOf { it.days }, DateTimeUnit.DAY)) }
            }
        }

        /** 표의 값 하나를 그해의 달 목록(윤달은 같은 번호의 평달 바로 뒤)으로 푼다. */
        fun monthsOf(year: Int): List<Month> = buildList {
            val leapMonth = year shr 13
            for (m in 1..12) {
                add(Month(m, isLeap = false, days = if (year shr (m - 1) and 1 == 1) 30 else 29))
                if (m == leapMonth) add(Month(m, isLeap = true, days = if (year shr 12 and 1 == 1) 30 else 29))
            }
        }
    }
}

/**
 * 음력 1899~2100년. 한 해가 값 하나다.
 * - 0~11번 비트: 1~12월이 큰달(30일)이면 1, 작은달(29일)이면 0
 * - 12번 비트: 윤달이 큰달이면 1
 * - 13번 비트부터: 윤달의 달 번호(없으면 0)
 *
 * 2050년까지는 한국천문연구원 기준 음양력과 같다. 그 뒤는 공식 자료가 없어 합삭과 중기를 한국 시간(UTC+9)으로 계산한 값이다.
 * 만든 방법과 검증 결과는 planning/04-date-rules.md의 "음력" 절에 있다.
 */
private val YEARS = intArrayOf(
    0x00AD5, 0x10BD2, 0x00752, 0x00EA5, 0x0AB2A, 0x0064B, 0x00A9B, 0x09AA6, 0x0056A, 0x00B59, // 1899
    0x04BAA, 0x00752, 0x0CDA5, 0x00B25, 0x00A4B, 0x0A95B, 0x00AAD, 0x0056A, 0x045B5, 0x00BA9, // 1909
    0x0EDD2, 0x00D92, 0x00D25, 0x0AD2D, 0x00956, 0x002B5, 0x08ADD, 0x006D4, 0x00DA9, 0x04ECA, // 1919
    0x00E92, 0x0C6A6, 0x00527, 0x00A57, 0x0B956, 0x00ADA, 0x006D4, 0x07751, 0x00749, 0x0FB13, // 1929
    0x00A93, 0x0052B, 0x0D51B, 0x0096D, 0x00B6A, 0x09DA4, 0x00BA4, 0x00B49, 0x04D4B, 0x00A95, // 1939
    0x0EAAB, 0x0052D, 0x00AAD, 0x0BAAA, 0x00DB2, 0x00DA4, 0x07EA1, 0x00D4A, 0x10D95, 0x00A96, // 1949
    0x00556, 0x0C575, 0x00AD5, 0x006D2, 0x08755, 0x00EA5, 0x00E4A, 0x0664E, 0x00A9B, 0x0EAD6, // 1959
    0x0056A, 0x00B59, 0x0ABB2, 0x00752, 0x00725, 0x08B2B, 0x00A4B, 0x109AB, 0x002AD, 0x0056B, // 1969
    0x0D5A9, 0x00DA9, 0x00D92, 0x08D95, 0x00D25, 0x14E4D, 0x00A56, 0x002B6, 0x0CAED, 0x006D4, // 1979
    0x00DA9, 0x0AED2, 0x00E92, 0x00D26, 0x0652E, 0x00A57, 0x109B6, 0x00B5A, 0x006D4, 0x0A769, // 1989
    0x00749, 0x00693, 0x08A97, 0x0052B, 0x00A5B, 0x04AAE, 0x0036A, 0x0EDD5, 0x00BA4, 0x00B49, // 1999
    0x0AD53, 0x00A95, 0x0052D, 0x0752D, 0x00AAD, 0x12BAA, 0x005D2, 0x00DA5, 0x0AEAA, 0x00D4A, // 2009
    0x00A95, 0x08A9D, 0x00556, 0x00AB5, 0x04AD6, 0x006D2, 0x0C765, 0x00EA5, 0x00E4A, 0x0A656, // 2019
    0x00C9B, 0x0055A, 0x0656D, 0x00B69, 0x16F52, 0x00752, 0x00B25, 0x0DB0B, 0x00A4B, 0x004AB, // 2029
    0x0A2BB, 0x0056D, 0x00B69, 0x04DAA, 0x00D92, 0x0EEA5, 0x00D25, 0x00A4D, 0x0BA4D, 0x002B6, // 2039
    0x005B5, 0x076D1, 0x00EA9, 0x11E92, 0x00E92, 0x00D26, 0x0D516, 0x00A57, 0x004D6, 0x09355, // 2049
    0x006D5, 0x00EC9, 0x0674A, 0x00693, 0x0EAAB, 0x0052B, 0x00A5B, 0x0AABA, 0x0056A, 0x00B55, // 2059
    0x08BA9, 0x00B49, 0x10D93, 0x00A95, 0x0052D, 0x0D52D, 0x00AB5, 0x005AA, 0x085D5, 0x00DA5, // 2069
    0x00D4A, 0x06D4D, 0x00C95, 0x0EAAE, 0x00556, 0x00AB5, 0x0BAD2, 0x006D2, 0x00EA5, 0x08F2A, // 2079
    0x0064A, 0x10697, 0x00CAB, 0x0055A, 0x0D555, 0x00B69, 0x00752, 0x08755, 0x00B25, 0x0064B, // 2089
    0x06A4F, 0x004AB, // 2099
)
