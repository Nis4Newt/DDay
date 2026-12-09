package com.nis4newt.dday.data

import android.content.Context
import androidx.room.Room

/** Android에서 DB 파일(`dday.db`)을 앱 전용 저장 공간에 만든다. 다른 앱은 접근할 수 없다. */
fun createAppDatabase(context: Context): AppDatabase {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath("dday.db")
    return buildAppDatabase(Room.databaseBuilder<AppDatabase>(context = appContext, name = dbFile.absolutePath))
}
