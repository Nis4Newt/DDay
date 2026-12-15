package com.wandoo.dday.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** DB에 접근하는 함수 모음. Room이 구현 코드를 자동 생성한다. */
@Dao
interface EventDao {
    /** 전체 일정. 데이터가 바뀔 때마다 새 목록이 자동으로 흘러나온다(화면이 자동 갱신됨). */
    @Query("SELECT * FROM events ORDER BY baseEpochDay")
    fun observeAll(): Flow<List<EventEntity>>

    @Insert
    suspend fun insert(event: EventEntity): Long

    @Update
    suspend fun update(event: EventEntity)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** 태그를 지우기 전에, 그 태그를 쓰던 일정에서 태그만 뗀다. */
    @Query("UPDATE events SET tagId = NULL WHERE tagId = :tagId")
    suspend fun clearTag(tagId: Long)
}
