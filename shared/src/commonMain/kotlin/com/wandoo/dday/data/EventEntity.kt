package com.wandoo.dday.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * DB 테이블 "events"의 한 행. 도메인 모델([com.wandoo.dday.domain.DDayEvent])과 분리해 두어
 * DB 구조가 바뀌어도 앱 로직이 영향받지 않게 한다.
 * 날짜는 epoch day(1970-01-01부터의 일수), enum은 이름 문자열로 저장한다.
 */
@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val memo: String,
    val calendarType: String,
    /** 반복 없는 일정이면 그 날짜, 반복 일정이면 시작일(양력). */
    val baseEpochDay: Long,
    // 반복 없는 음력 일정의 원래 음력 날짜
    val lunarYear: Int?,
    val lunarMonth: Int?,
    val lunarDay: Int?,
    val lunarIsLeap: Boolean,
    val removalPolicy: String,
    // 반복 규칙(RepeatRule)
    val repeatType: String,
    val repeatInterval: Int,
    val repeatMonth: Int,
    val repeatDay: Int,
    val repeatNth: Int,
    val repeatWeekday: Int,
    val repeatIsLeap: Boolean,
    val repeatDisplay: String,
    /** 붙인 태그(tags.id). 없으면 null. DB 버전 3에서 추가. */
    val tagId: Long? = null,
    /** 태어난 해를 모르는 생일인지. DB 버전 4에서 추가. */
    @ColumnInfo(defaultValue = "0") val birthYearUnknown: Boolean = false,
    /** 반복 없는 생일에서 입력한 태어난 날짜(양력). 그 밖에는 null. DB 버전 5에서 추가. */
    val birthEpochDay: Long? = null,
)
