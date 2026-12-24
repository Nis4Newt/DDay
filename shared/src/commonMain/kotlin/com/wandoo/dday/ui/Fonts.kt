package com.wandoo.dday.ui

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.wandoo.dday.resources.Res
import com.wandoo.dday.resources.pretendard_bold
import com.wandoo.dday.resources.pretendard_medium
import com.wandoo.dday.resources.pretendard_regular
import org.jetbrains.compose.resources.Font

/**
 * Pretendard 글꼴. 용량을 줄이려고 앱이 쓰는 굵기 세 가지만 넣었다. 다른 굵기를 쓰면 가장 가까운 것으로 나온다.
 * 라이선스(OFL)에 따라 라이선스 문서를 composeResources/files에 함께 넣어 앱에 포함한다. 지우지 말 것.
 */
@Composable
private fun pretendard() = FontFamily(
    Font(Res.font.pretendard_regular, FontWeight.Normal),
    Font(Res.font.pretendard_medium, FontWeight.Medium),
    Font(Res.font.pretendard_bold, FontWeight.Bold),
)

/** Material 3 기본 글자 스타일(크기, 굵기, 줄 간격)에 글꼴만 바꾼 것. */
@Composable
internal fun pretendardTypography(): Typography {
    val family = pretendard()
    return remember(family) {
        fun TextStyle.pretendard() = copy(fontFamily = family)
        Typography().run {
            copy(
                displayLarge = displayLarge.pretendard(),
                displayMedium = displayMedium.pretendard(),
                displaySmall = displaySmall.pretendard(),
                headlineLarge = headlineLarge.pretendard(),
                headlineMedium = headlineMedium.pretendard(),
                headlineSmall = headlineSmall.pretendard(),
                titleLarge = titleLarge.pretendard(),
                titleMedium = titleMedium.pretendard(),
                titleSmall = titleSmall.pretendard(),
                bodyLarge = bodyLarge.pretendard(),
                bodyMedium = bodyMedium.pretendard(),
                bodySmall = bodySmall.pretendard(),
                labelLarge = labelLarge.pretendard(),
                labelMedium = labelMedium.pretendard(),
                labelSmall = labelSmall.pretendard(),
            )
        }
    }
}
