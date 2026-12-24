package com.wandoo.dday.data

import com.wandoo.dday.domain.CalendarType
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarDate
import com.wandoo.dday.domain.RemovalPolicy
import com.wandoo.dday.domain.RepeatDisplay
import com.wandoo.dday.domain.RepeatRule
import com.wandoo.dday.domain.RepeatType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** 화면/로직은 DB를 직접 보지 않고 이 클래스를 통해서만 일정을 읽고 쓴다. */
class EventRepository(private val dao: EventDao) {

    fun observeEvents(): Flow<List<DDayEvent>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    /** 새 일정을 저장하고 생성된 id를 돌려준다. */
    suspend fun add(event: DDayEvent): Long = dao.insert(event.copy(id = 0).toEntity())

    suspend fun update(event: DDayEvent) = dao.update(event.toEntity())

    suspend fun delete(id: Long) = dao.deleteById(id)
}

internal fun DDayEvent.toEntity() = EventEntity(
    id = id,
    title = title,
    memo = memo,
    calendarType = calendarType.name,
    baseEpochDay = baseDate.toEpochDays().toLong(),
    lunarYear = lunarDate?.year,
    lunarMonth = lunarDate?.month,
    lunarDay = lunarDate?.day,
    lunarIsLeap = lunarDate?.isLeapMonth ?: false,
    removalPolicy = removalPolicy.name,
    repeatType = repeat.type.name,
    repeatInterval = repeat.interval,
    repeatMonth = repeat.month,
    repeatDay = repeat.day,
    repeatNth = repeat.nth,
    repeatWeekday = repeat.weekday,
    repeatIsLeap = repeat.isLeapMonth,
    repeatDisplay = repeatDisplay.name,
    tagId = tagId,
    birthYearUnknown = birthYearUnknown,
    birthEpochDay = birthDate?.toEpochDays()?.toLong(),
)

internal fun EventEntity.toDomain(): DDayEvent {
    val lunar = if (lunarYear != null && lunarMonth != null && lunarDay != null) {
        LunarDate(lunarYear, lunarMonth, lunarDay, lunarIsLeap)
    } else null
    return DDayEvent(
        id = id,
        title = title,
        memo = memo,
        calendarType = CalendarType.valueOf(calendarType),
        baseDate = LocalDate.fromEpochDays(baseEpochDay.toInt()),
        lunarDate = lunar,
        removalPolicy = RemovalPolicy.valueOf(removalPolicy),
        repeat = RepeatRule(
            type = RepeatType.valueOf(repeatType),
            interval = repeatInterval,
            month = repeatMonth,
            day = repeatDay,
            nth = repeatNth,
            weekday = repeatWeekday,
            isLeapMonth = repeatIsLeap,
        ),
        repeatDisplay = RepeatDisplay.valueOf(repeatDisplay),
        tagId = tagId,
        birthYearUnknown = birthYearUnknown,
        birthDate = birthEpochDay?.let { LocalDate.fromEpochDays(it.toInt()) },
    )
}
