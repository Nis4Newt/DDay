package com.wandoo.dday.data

import com.wandoo.dday.domain.Tag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 화면/로직은 이 클래스를 통해서만 태그를 읽고 쓴다. */
class TagRepository(private val tagDao: TagDao, private val eventDao: EventDao) {

    fun observeTags(): Flow<List<Tag>> =
        tagDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun add(tag: Tag): Long = tagDao.insert(tag.copy(id = 0).toEntity())

    suspend fun update(tag: Tag) = tagDao.update(tag.toEntity())

    /** 태그를 지운다. 그 태그를 쓰던 일정은 남기고 태그만 뗀다. */
    suspend fun delete(id: Long) {
        eventDao.clearTag(id)
        tagDao.deleteById(id)
    }
}

internal fun Tag.toEntity() = TagEntity(id = id, name = name, icon = icon)

internal fun TagEntity.toDomain() = Tag(id = id, name = name, icon = icon)
