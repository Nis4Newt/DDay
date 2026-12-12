package com.wandoo.dday.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * 앱 테마. 휴대폰의 다크 모드 설정을 따라 밝은/어두운 색을 고른다.
 * 화면 코드는 MaterialTheme.colorScheme의 역할 이름(surface, onSurface 등)만 쓰므로 여기서 색만 바꾸면 된다.
 * 색은 Material 3 기본값이라 홈 화면 위젯 색(androidApp의 widget_colors.xml)과 어울린다.
 */
@Composable
fun DDayTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme(),
        content = content,
    )
}
