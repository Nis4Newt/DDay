package com.wandoo.dday.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** DB 테이블 "tags"의 한 행. DB 버전 3에서 추가. [icon]은 이모지(없으면 빈 문자열). */
@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
)
