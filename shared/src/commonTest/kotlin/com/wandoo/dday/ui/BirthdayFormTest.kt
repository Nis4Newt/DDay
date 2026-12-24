package com.wandoo.dday.ui

import com.wandoo.dday.data.toDomain
import com.wandoo.dday.data.toEntity
import com.wandoo.dday.domain.BIRTHDAY_TAG
import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.DDayCalculator
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarConverter
import com.wandoo.dday.domain.LunarDate
import com.wandoo.dday.domain.RemovalPolicy
import com.wandoo.dday.domain.RepeatDisplay
import com.wandoo.dday.domain.RepeatRule
import com.wandoo.dday.domain.RepeatType
import com.wandoo.dday.domain.isBirthday
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** 생일 창(#25)의 입력 검사와 변환. */
class BirthdayFormTest {
    /** 음력 = 양력보다 한 달 이른 날짜인 가짜 변환기. 윤달과 29일 이후는 "없는 날짜"로 본다. */
    private object FakeLunar : LunarConverter {
        override fun toLunar(date: LocalDate) =
            date.minus(1, DateTimeUnit.MONTH).let { LunarDate(it.year, it.month.number, it.day) }
        override fun toSolar(lunar: LunarDate): LocalDate? =
            if (lunar.isLeapMonth || lunar.day > 28) null
            else LocalDate(lunar.year, lunar.month, lunar.day).plus(1, DateTimeUnit.MONTH)
    }

    private val today = LocalDate(2026, 12, 24)

    private fun input(y: String = "1990", m: String = "5", d: String = "1", name: String = "엄마", lunar: Boolean = false) =
        newBirthdayInput(today).let {
            it.copy(
                form = it.form.copy(
                    title = name, year = y, month = m, day = d,
                    calendarType = if (lunar) CalendarType.LUNAR else CalendarType.SOLAR,
                ),
            )
        }

    private fun BirthdayInput.save(): DDayEvent {
        val r = toEvent(id = 3, converter = FakeLunar, today = today)
        assertIs<FormResult.Success>(r)
        return r.event
    }

    @Test
    fun solarBirthdayRepeatsYearlyFromEnteredDate() {
        val e = input().save()
        assertTrue(e.isBirthday)
        assertEquals(LocalDate(1990, 5, 1), e.baseDate)
        assertEquals(RepeatRule(RepeatType.YEARLY, month = 5, day = 1), e.repeat)
        assertEquals(RepeatDisplay.NEAREST_ONLY, e.repeatDisplay)
        assertEquals(LocalDate(2027, 5, 1), DDayCalculator(FakeLunar).nextOccurrence(e, today))
    }

    @Test
    fun lunarBirthdayRepeatsByLunarDate() {
        val e = input(lunar = true).save()
        assertEquals(LocalDate(1990, 6, 1), e.baseDate) // 입력한 음력 날짜의 양력
        assertEquals(LunarDate(1990, 5, 1), e.lunarDate)
        assertEquals(RepeatRule(RepeatType.LUNAR_YEARLY, month = 5, day = 1), e.repeat)
        val calc = DDayCalculator(FakeLunar)
        assertEquals(LocalDate(1990, 6, 1), calc.upcoming(e, LocalDate(1980, 1, 1), 1).single()) // 입력한 해가 첫 회차
        assertEquals(LocalDate(2027, 6, 1), calc.nextOccurrence(e, today))
    }

    @Test
    fun oneTimeBirthdayHasNoRepeatAndKeepsRemovalPolicy() {
        val once = input(y = "2027").copy(yearly = false)
        val e = once.copy(form = once.form.copy(removalPolicy = RemovalPolicy.AFTER_WEEK)).save()
        assertTrue(e.isBirthday)
        assertEquals(RepeatType.NONE, e.repeat.type)
        assertEquals(RemovalPolicy.AFTER_WEEK, e.removalPolicy)
        // 일회성으로 고른 제거 시점은 매년 반복으로 바꾸면 쓰지 않는다(지난 날짜라도 저장된다).
        val yearly = input().let { it.copy(form = it.form.copy(removalPolicy = RemovalPolicy.IMMEDIATELY)) }
        assertEquals(RemovalPolicy.NEVER, yearly.save().removalPolicy)
        assertIs<FormResult.Error>(yearly.copy(yearly = false).toEvent(0, FakeLunar, today))
    }

    @Test
    fun editRestoresWhatWasEnteredAfterStorage() {
        val all = input(lunar = true).let { it.copy(form = it.form.copy(memo = "선물", repeatDisplay = RepeatDisplay.ALL)) }
        listOf(input(), all, input(y = "2027").copy(yearly = false), input(y = "2027", lunar = true).copy(yearly = false)).forEach {
            val e = it.save().toEntity().toDomain() // DB에 저장했다가 읽은 상태
            val restored = e.toBirthdayInput()
            assertEquals(it.yearly, restored.yearly)
            assertEquals(it.form.calendarType, restored.form.calendarType)
            assertEquals(listOf(it.form.year, "5", "1"), listOf(restored.form.year, restored.form.month, restored.form.day))
            assertEquals(e, restored.save())
        }
    }

    @Test
    fun rejectsBlankNameAndMissingDates() {
        val blank = input(name = " ").toEvent(0, FakeLunar, today)
        assertEquals("이름을 입력하세요.", assertIs<FormResult.Error>(blank).message)
        assertIs<FormResult.Error>(input(m = "2", d = "30").toEvent(0, FakeLunar, today))
        assertIs<FormResult.Error>(input(d = "30", lunar = true).toEvent(0, FakeLunar, today))
        assertIs<FormResult.Success>(input(y = "2000", m = "2", d = "29").toEvent(0, FakeLunar, today))
    }

    @Test
    fun countsBirthdaysFromBirthYear() {
        val calc = DDayCalculator(FakeLunar)
        val solar = input().save()
        assertEquals(0, calc.birthdayCount(solar, LocalDate(1990, 5, 1)))
        assertEquals(37, calc.birthdayCount(solar, LocalDate(2027, 5, 1)))
        assertEquals(37, nearestEventRows(listOf(solar), today, calc, 1).single().birthdayCount)
        assertEquals("37번째 생일", birthdayCountLabel(37))
        assertEquals("태어난 날", birthdayCountLabel(0))
        // 음력 12월 생일은 양력으로 다음 해 1월이지만 음력 해로 센다.
        val lunar = input(m = "12", lunar = true).save()
        assertEquals(LocalDate(1991, 1, 1), lunar.baseDate)
        assertEquals(0, calc.birthdayCount(lunar, lunar.baseDate))
        assertEquals(36, calc.birthdayCount(lunar, LocalDate(2027, 1, 1)))
        // 일회성과 일반 일정은 세지 않는다.
        assertEquals(null, calc.birthdayCount(input(y = "2027").copy(yearly = false).save(), LocalDate(2027, 5, 1)))
        assertEquals(null, calc.birthdayCount(solar.copy(tagId = null), LocalDate(2027, 5, 1)))
    }

    @Test
    fun unknownYearStartsThisYearAndIsNotCounted() {
        val calc = DDayCalculator(FakeLunar)
        // 연도 칸에 남은 값은 쓰지 않는다.
        val e = input(y = "").copy(yearUnknown = true).save()
        assertEquals(e, input(y = "1990").copy(yearUnknown = true).save())
        assertTrue(e.birthYearUnknown)
        assertEquals(LocalDate(2026, 5, 1), e.baseDate)
        assertEquals(LocalDate(2027, 5, 1), calc.nextOccurrence(e, today))
        assertEquals(null, calc.birthdayCount(e, LocalDate(2027, 5, 1)))

        val lunar = input(lunar = true).copy(yearUnknown = true).save()
        assertEquals(LunarDate(2026, 5, 1), lunar.lunarDate)
        // 2월 29일은 올해 없으므로 가장 최근 윤년부터
        assertEquals(LocalDate(2024, 2, 29), input(m = "2", d = "29").copy(yearUnknown = true).save().baseDate)
        assertIs<FormResult.Error>(input(m = "2", d = "30").copy(yearUnknown = true).toEvent(0, FakeLunar, today))
        assertIs<FormResult.Error>(input(m = "").copy(yearUnknown = true).toEvent(0, FakeLunar, today))
    }

    @Test
    fun editingUnknownYearKeepsStartAndLeavesYearBlank() {
        listOf(false, true).forEach { lunar ->
            val e = input(lunar = lunar).copy(yearUnknown = true).save().toEntity().toDomain()
            val restored = e.toBirthdayInput()
            assertTrue(restored.yearUnknown)
            assertEquals("", restored.form.year)
            // 몇 년 뒤에 수정해도 시작 연도가 그대로라 지난 회차가 사라지지 않는다.
            val later = assertIs<FormResult.Success>(restored.toEvent(3, FakeLunar, LocalDate(2030, 1, 1)))
            assertEquals(e, later.event)
            // 체크를 풀면 연도를 입력해야 한다.
            assertIs<FormResult.Error>(restored.copy(yearUnknown = false).toEvent(3, FakeLunar, today))
        }
    }

    @Test
    fun oneTimeUnknownYearUsesUpcomingDate() {
        val once = input(y = "").copy(yearly = false, yearUnknown = true)
        val e = once.copy(form = once.form.copy(removalPolicy = RemovalPolicy.IMMEDIATELY)).save()
        assertEquals(LocalDate(2027, 5, 1), e.baseDate)
        assertEquals(RepeatType.NONE, e.repeat.type)
        assertEquals(RemovalPolicy.IMMEDIATELY, e.removalPolicy)
        assertEquals(false, e.birthYearUnknown) // 날짜가 정해졌으므로 수정 창에는 그 연도가 보인다.

        assertEquals(LocalDate(2026, 12, 31), input(m = "12", d = "31").copy(yearly = false, yearUnknown = true).save().baseDate)
        val lunar = input(lunar = true).copy(yearly = false, yearUnknown = true).save()
        assertEquals(LocalDate(2027, 6, 1), lunar.baseDate)
        assertEquals(LunarDate(2027, 5, 1), lunar.lunarDate)
    }

    @Test
    fun hintShowsNextBirthdayNumberWhileTyping() {
        assertEquals("다음 생일: 2027.05.01, 37번째 생일", input(name = "").dateHint(FakeLunar, today))
        val typing = input(y = "19").dateHint(FakeLunar, today)
        assertEquals("태어난 해를 입력하면 몇 번째 생일인지 표시합니다.", typing)
        assertEquals("몇 번째 생일인지는 표시하지 않습니다.", input().copy(yearUnknown = true).dateHint(FakeLunar, today))
    }

    @Test
    fun titleShowsBirthdayIcon() {
        val state = ListState(today = today)
        assertEquals("${BIRTHDAY_TAG.icon} 엄마", titleWithIcon("엄마", state.tagOf(input().save())))
    }
}
