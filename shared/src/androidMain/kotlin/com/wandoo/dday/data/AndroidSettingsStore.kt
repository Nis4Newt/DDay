package com.wandoo.dday.data

import android.content.Context
import com.wandoo.dday.ui.ThemePalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android 설정 저장: SharedPreferences(앱 전용 작은 키-값 설정 파일).
 * 팔레트는 항목 이름(예: "OCEAN")으로 저장하고, 모르는 이름이면 기본 팔레트로 본다.
 */
class AndroidSettingsStore(context: Context) : SettingsStore {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _palette = MutableStateFlow(ThemePalette.fromName(prefs.getString(KEY_PALETTE, null)))
    override val palette: StateFlow<ThemePalette> = _palette.asStateFlow()

    override fun setPalette(palette: ThemePalette) {
        prefs.edit().putString(KEY_PALETTE, palette.name).apply()
        _palette.value = palette
    }

    private companion object {
        const val KEY_PALETTE = "palette"
    }
}
