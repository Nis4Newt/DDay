package com.nis4newt.dday.data

import com.nis4newt.dday.domain.CalendarType
import com.nis4newt.dday.domain.DDayEvent
import com.nis4newt.dday.domain.LunarDate
import com.nis4newt.dday.domain.RemovalPolicy
import com.nis4newt.dday.domain.RepeatDisplay
import com.nis4newt.dday.domain.RepeatInterval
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
    repeatInterval = repeatInterval.name,
    repeatDisplay = repeatDisplay.name,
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
        repeatInterval = RepeatInterval.valueOf(repeatInterval),
        repeatDisplay = RepeatDisplay.valueOf(repeatDisplay),
    )
}
