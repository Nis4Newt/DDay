package com.nis4newt.dday.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * DB 테이블 "events"의 한 행. 도메인 모델([com.nis4newt.dday.domain.DDayEvent])과 분리해 두어
 * DB 구조가 바뀌어도 앱 로직이 영향받지 않게 한다.
 * 날짜는 epoch day(1970-01-01부터의 일수), enum은 이름 문자열로 저장한다.
 */
@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val memo: String,
    val calendarType: String,
    val baseEpochDay: Long,
    val lunarYear: Int?,
    val lunarMonth: Int?,
    val lunarDay: Int?,
    val lunarIsLeap: Boolean,
    val removalPolicy: String,
    val repeatInterval: String,
    val repeatDisplay: String,
)
