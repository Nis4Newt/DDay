package com.wandoo.dday.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * 앱 테마. [palette]의 색을 쓰고, 휴대폰의 다크 모드 설정을 따라 밝은/어두운 색을 고른다.
 * 화면 코드는 MaterialTheme.colorScheme의 역할 이름(surface, onSurface 등)만 쓰므로 여기서 색만 바꾸면 된다.
 * 글꼴은 모든 글자 스타일에 Pretendard를 쓴다. 이모지처럼 폰트에 없는 글자는 휴대폰 글꼴로 나온다.
 * 홈 화면 위젯도 같은 팔레트로 색을 정한다(androidApp의 DDayWidget).
 */
@Composable
fun DDayTheme(
    palette: ThemePalette = ThemePalette.DEFAULT,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // 색 계산은 팔레트/모드가 바뀔 때만 한다.
    val scheme = remember(palette, darkTheme) { palette.colorScheme(darkTheme) }
    MaterialTheme(colorScheme = scheme, typography = pretendardTypography(), content = content)
}
