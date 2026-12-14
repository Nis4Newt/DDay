package com.wandoo.dday.data

import com.wandoo.dday.ui.ThemePalette
import kotlinx.coroutines.flow.StateFlow

/**
 * 앱 설정(현재는 색상 팔레트 하나). 일정 DB와 따로 기기 설정 파일에 저장한다.
 * 플랫폼마다 저장 방법이 달라서 공용 코드에는 인터페이스만 두고, Android 구현은 androidMain의 AndroidSettingsStore.
 */
interface SettingsStore {
    /** 지금 고른 팔레트. 바뀌면 새 값이 흘러나온다. */
    val palette: StateFlow<ThemePalette>

    fun setPalette(palette: ThemePalette)
}
