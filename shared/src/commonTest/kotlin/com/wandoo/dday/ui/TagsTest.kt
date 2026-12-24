package com.wandoo.dday.ui

import com.wandoo.dday.domain.BIRTHDAY_TAG
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.Tag
import com.wandoo.dday.domain.findTag
import com.wandoo.dday.domain.isBirthday
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TagsTest {
    private val birthday = Tag(id = 1, name = "생일", icon = "🎂")
    private val trip = Tag(id = 2, name = "여행")

    private fun event(id: Long, tagId: Long?) =
        DDayEvent(id = id, title = "일정$id", baseDate = LocalDate(2026, 12, 25), tagId = tagId)

    @Test
    fun filterKeepsOnlyThatTag() {
        val events = listOf(event(1, 1), event(2, 2), event(3, null), event(4, 1))
        assertEquals(listOf(1L, 4L), filterByTag(events, 1).map { it.id })
        assertEquals(events, filterByTag(events, null))
        assertEquals(emptyList<DDayEvent>(), filterByTag(events, 99))
    }

    @Test
    fun titleGetsIconOnlyWhenTagHasOne() {
        assertEquals("🎂 엄마 생신", titleWithIcon("엄마 생신", birthday))
        assertEquals("제주", titleWithIcon("제주", trip))
        assertEquals("제주", titleWithIcon("제주", null))
    }

    @Test
    fun tagLabel() {
        assertEquals("🎂 생일", birthday.label())
        assertEquals("여행", trip.label())
    }

    @Test
    fun tagNameValidation() {
        val existing = listOf(birthday, trip)
        assertEquals("태그 이름을 입력하세요.", validateTagName("  ", existing, null))
        assertEquals("이미 있는 태그 이름입니다.", validateTagName(" 생일 ", existing, null))
        // 수정 중인 태그 자신의 이름은 중복이 아님
        assertNull(validateTagName("생일", existing, editingId = 1))
        assertEquals("이미 있는 태그 이름입니다.", validateTagName("여행", existing, editingId = 1))
        assertNull(validateTagName("회사", existing, null))
        assertEquals(
            "태그 이름은 ${TAG_NAME_MAX}자까지 입력할 수 있습니다.",
            validateTagName("가".repeat(TAG_NAME_MAX + 1), existing, null),
        )
    }

    @Test
    fun builtInBirthdayTagIsFoundAndReserved() {
        val e = event(1, BIRTHDAY_TAG.id)
        assertTrue(e.isBirthday)
        assertFalse(event(2, 1).isBirthday) // 사용자가 직접 만든 "생일" 태그는 내장 태그가 아니다
        assertEquals(BIRTHDAY_TAG, listOf(trip).findTag(BIRTHDAY_TAG.id))
        assertEquals(BIRTHDAY_TAG, ListState(today = LocalDate(2026, 12, 15)).tagOf(e))
        assertEquals(listOf(1L), filterByTag(listOf(e, event(2, 1), event(3, null)), BIRTHDAY_TAG.id).map { it.id })
        // 새 태그나 다른 태그의 이름으로 "생일"은 쓸 수 없다.
        assertEquals("이미 있는 태그 이름입니다.", validateTagName("생일", emptyList(), null))
        assertEquals("이미 있는 태그 이름입니다.", validateTagName("생일", listOf(trip), editingId = 2))
    }

    @Test
    fun tagCountIsLimited() {
        assertEquals(10, TAG_MAX)
        assertTrue(canAddTag(0))
        assertTrue(canAddTag(TAG_MAX - 1))
        assertFalse(canAddTag(TAG_MAX))
    }

    @Test
    fun listStateFindsTagOfEvent() {
        val state = ListState(today = LocalDate(2026, 12, 15), tags = listOf(birthday, trip))
        assertEquals(birthday, state.tagOf(event(1, 1)))
        assertNull(state.tagOf(event(2, null)))
        assertNull(state.tagOf(event(3, 99))) // 지워진 태그
    }
}
