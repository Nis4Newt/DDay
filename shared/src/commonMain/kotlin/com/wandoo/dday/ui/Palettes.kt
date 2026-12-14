package com.wandoo.dday.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.pow

/**
 * 앱 전체 색 톤(팔레트). 설정에 항목 이름으로 저장되므로 출시 후 이름을 바꾸거나 지우지 말 것(추가는 괜찮음).
 * [hue]는 색상각(0~360), [chroma]는 대표색 채도(0~1). [DEFAULT]는 계산하지 않고 Material 3 기본 색을 쓴다.
 */
enum class ThemePalette(val label: String, internal val hue: Float, internal val chroma: Float) {
    DEFAULT("기본", 0f, 0f),
    OCEAN("바다", 208f, 0.6f),
    FOREST("숲", 145f, 0.6f),
    SUNSET("노을", 22f, 0.6f),
    BLOSSOM("벚꽃", 340f, 0.6f),
    MONO("모노", 0f, 0f),
    ;

    fun colorScheme(dark: Boolean): ColorScheme = when (this) {
        DEFAULT -> if (dark) darkColorScheme() else lightColorScheme()
        else -> buildScheme(this, dark)
    }

    companion object {
        /** 저장된 이름으로 찾는다. 모르는 이름이면 [DEFAULT]. */
        fun fromName(name: String?): ThemePalette = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/** 홈 화면 위젯 색 한 벌(밝은 또는 어두운 모드). */
class WidgetPalette(
    val background: Color,
    val text: Color,
    val subText: Color,
    /** D-숫자 색 (팔레트 대표색) */
    val accent: Color,
    /** 오늘(D-Day) 일정의 D-숫자 색 (빨강) */
    val today: Color,
)

/**
 * 위젯 색. 배경은 앱의 포커스된 줄과 같은 secondaryContainer라 팔레트 색이 은은하게 드러난다
 * (밝은 모드는 옅은 색, 어두운 모드는 짙은 색). D-숫자는 대표색(primary), D-Day는 빨강(error).
 * androidApp 모듈은 Material 3 라이브러리를 직접 쓰지 않으므로 ColorScheme 대신 색만 꺼내 준다.
 */
fun ThemePalette.widgetColors(dark: Boolean): WidgetPalette {
    val c = colorScheme(dark)
    return WidgetPalette(
        background = c.secondaryContainer,
        text = c.onSecondaryContainer,
        subText = c.onSurfaceVariant,
        accent = c.primary,
        // 어두운 모드의 기본 error(F2B8B5)는 연분홍에 가까워서, 대비 4.5:1을 지키는 선에서 더 진한 빨강을 쓴다.
        today = if (dark) WIDGET_TODAY_RED_DARK else c.error,
    )
}

private val WIDGET_TODAY_RED_DARK = Color(0xFFFF9C94)

// 계열별 채도. 대표색은 팔레트의 chroma를 쓰고, 나머지는 그 비율로 낮춘다(모노는 모두 0).
private const val SECONDARY_SAT = 0.18f
private const val TERTIARY_SAT = 0.35f
private const val NEUTRAL_SAT = 0.06f
private const val NEUTRAL_VARIANT_SAT = 0.12f
private const val TERTIARY_HUE_SHIFT = 60f

/** 색상각과 채도가 같고 밝기만 다른 색 묶음. tone(40)처럼 0~100 밝기로 꺼내 쓴다. */
private class TonalPalette(private val hue: Float, private val saturation: Float) {
    operator fun invoke(tone: Int): Color = toneColor(hue, saturation, tone.toFloat())
}

/** Material 3 규칙대로 색 역할마다 톤을 배정한다. 표는 planning/09-color-palette.md 참고. */
private fun buildScheme(palette: ThemePalette, dark: Boolean): ColorScheme {
    val k = if (palette.chroma == 0f) 0f else 1f // 모노면 모든 채도 0
    val p = TonalPalette(palette.hue, palette.chroma)
    val s = TonalPalette(palette.hue, SECONDARY_SAT * k)
    val t = TonalPalette((palette.hue + TERTIARY_HUE_SHIFT) % 360f, TERTIARY_SAT * k)
    val n = TonalPalette(palette.hue, NEUTRAL_SAT * k)
    val nv = TonalPalette(palette.hue, NEUTRAL_VARIANT_SAT * k)

    return if (!dark) lightColorScheme(
        primary = p(40), onPrimary = p(100), primaryContainer = p(90), onPrimaryContainer = p(10),
        inversePrimary = p(80), surfaceTint = p(40),
        secondary = s(40), onSecondary = s(100), secondaryContainer = s(90), onSecondaryContainer = s(10),
        tertiary = t(40), onTertiary = t(100), tertiaryContainer = t(90), onTertiaryContainer = t(10),
        background = n(98), onBackground = n(10), surface = n(98), onSurface = n(10),
        surfaceVariant = nv(90), onSurfaceVariant = nv(30),
        inverseSurface = n(20), inverseOnSurface = n(95),
        outline = nv(50), outlineVariant = nv(80),
        surfaceBright = n(98), surfaceDim = n(87),
        surfaceContainerLowest = n(100), surfaceContainerLow = n(96), surfaceContainer = n(94),
        surfaceContainerHigh = n(92), surfaceContainerHighest = n(90),
    ) else darkColorScheme(
        primary = p(80), onPrimary = p(20), primaryContainer = p(30), onPrimaryContainer = p(90),
        inversePrimary = p(40), surfaceTint = p(80),
        secondary = s(80), onSecondary = s(20), secondaryContainer = s(30), onSecondaryContainer = s(90),
        tertiary = t(80), onTertiary = t(20), tertiaryContainer = t(30), onTertiaryContainer = t(90),
        background = n(6), onBackground = n(90), surface = n(6), onSurface = n(90),
        surfaceVariant = nv(30), onSurfaceVariant = nv(80),
        inverseSurface = n(90), inverseOnSurface = n(20),
        outline = nv(60), outlineVariant = nv(30),
        surfaceBright = n(24), surfaceDim = n(6),
        surfaceContainerLowest = n(4), surfaceContainerLow = n(10), surfaceContainer = n(12),
        surfaceContainerHigh = n(17), surfaceContainerHighest = n(22),
    )
}

// ── 색 계산 ──

/**
 * 색상각/채도가 주어졌을 때, 사람 눈에 느껴지는 밝기(CIE L*)가 [tone]인 색.
 * HSL 밝기만 바꾸면 초록·노랑이 실제보다 밝게 보이므로, 목표 밝기에 맞을 때까지 HSL 밝기를 이분 탐색한다.
 */
internal fun toneColor(hue: Float, saturation: Float, tone: Float): Color {
    if (tone >= 100f) return Color.White
    if (tone <= 0f) return Color.Black
    val target = toneToLuminance(tone)
    var lo = 0f
    var hi = 1f
    repeat(30) {
        val mid = (lo + hi) / 2
        if (relativeLuminance(hsl(hue, saturation, mid)) < target) lo = mid else hi = mid
    }
    return hsl(hue, saturation, (lo + hi) / 2)
}

/** CIE L*(0~100) → 상대 휘도 Y(0~1). */
internal fun toneToLuminance(tone: Float): Float {
    val ft = (tone + 16f) / 116f
    return if (tone > 8f) ft * ft * ft else tone / 903.2963f
}

/** WCAG 상대 휘도. */
internal fun relativeLuminance(c: Color): Float {
    fun lin(v: Float) = if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * lin(c.red) + 0.7152f * lin(c.green) + 0.0722f * lin(c.blue)
}

/** WCAG 대비율 (1~21). 글자는 보통 4.5 이상이어야 잘 읽힌다. */
internal fun contrastRatio(a: Color, b: Color): Float {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

/** HSL → 색. hue 0~360, saturation/lightness 0~1. */
private fun hsl(hue: Float, saturation: Float, lightness: Float): Color {
    val c = (1f - abs(2f * lightness - 1f)) * saturation
    val h = hue / 60f
    val x = c * (1f - abs(h % 2f - 1f))
    val (r, g, b) = when {
        h < 1f -> Triple(c, x, 0f)
        h < 2f -> Triple(x, c, 0f)
        h < 3f -> Triple(0f, c, x)
        h < 4f -> Triple(0f, x, c)
        h < 5f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val m = lightness - c / 2f
    return Color((r + m).coerceIn(0f, 1f), (g + m).coerceIn(0f, 1f), (b + m).coerceIn(0f, 1f))
}
