package com.wandoo.dday

import android.content.Context
import com.wandoo.dday.data.AndroidSettingsStore
import com.wandoo.dday.data.EventRepository
import com.wandoo.dday.data.SettingsStore
import com.wandoo.dday.data.TagRepository
import com.wandoo.dday.data.createAppDatabase
import com.wandoo.dday.domain.AndroidLunarConverter
import com.wandoo.dday.domain.KoreanLunarConverter
import com.wandoo.dday.domain.LunarConverter

/**
 * 앱 전체에서 하나만 만들어 공유하는 객체들(DB, 저장소, 음력 변환기, 설정)을 담는 곳.
 * 화면 회전 등으로 Activity가 다시 만들어져도 DB 연결이 중복 생성되지 않게 한다.
 */
class AndroidAppContainer private constructor(context: Context) {
    private val database = createAppDatabase(context)
    val repository: EventRepository = EventRepository(database.eventDao())
    val tagRepository: TagRepository = TagRepository(database.tagDao(), database.eventDao())
    val lunarConverter: LunarConverter = KoreanLunarConverter(outside = AndroidLunarConverter())
    val settings: SettingsStore = AndroidSettingsStore(context)

    companion object {
        @Volatile
        private var instance: AndroidAppContainer? = null

        fun get(context: Context): AndroidAppContainer =
            instance ?: synchronized(this) {
                instance ?: AndroidAppContainer(context.applicationContext).also { instance = it }
            }
    }
}
