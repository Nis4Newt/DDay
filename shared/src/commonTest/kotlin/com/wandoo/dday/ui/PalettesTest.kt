package com.wandoo.dday.ui

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PalettesTest {

    @Test
    fun toneMatchesPerceivedLightness() {
        // 초록처럼 HSL로는 밝게 보이는 색도 목표 밝기에 맞아야 한다.
        listOf(22f, 145f, 208f, 340f).forEach { hue ->
            listOf(10f, 40f, 80f, 98f).forEach { tone ->
                val y = relativeLuminance(toneColor(hue, 0.6f, tone))
                assertTrue(abs(y - toneToLuminance(tone)) < 0.01f, "hue=$hue tone=$tone y=$y")
            }
        }
    }

    @Test
    fun toneEnds() {
        assertEquals(Color.White, toneColor(208f, 0.6f, 100f))
        assertEquals(Color.Black, toneColor(208f, 0.6f, 0f))
    }

    @Test
    fun textIsReadableInEveryPalette() {
        ThemePalette.entries.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val c = palette.colorScheme(dark)
                val where = "${palette.name} dark=$dark"
                assertReadable(c.primary, c.onPrimary, "$where primary")
                assertReadable(c.primaryContainer, c.onPrimaryContainer, "$where primaryContainer")
                assertReadable(c.secondaryContainer, c.onSecondaryContainer, "$where secondaryContainer")
                assertReadable(c.surface, c.onSurface, "$where surface")
                assertReadable(c.surfaceVariant, c.onSurfaceVariant, "$where surfaceVariant")
                assertReadable(c.surfaceContainerHigh, c.onSurface, "$where surfaceContainerHigh")
            }
        }
    }

    @Test
    fun widgetTextIsReadable() {
        ThemePalette.entries.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val w = palette.widgetColors(dark)
                assertReadable(w.background, w.text, "${palette.name} dark=$dark widget")
                assertReadable(w.background, w.subText, "${palette.name} dark=$dark widget sub")
                assertReadable(w.background, w.accent, "${palette.name} dark=$dark widget accent")
                assertReadable(w.background, w.today, "${palette.name} dark=$dark widget today")
            }
        }
    }

    @Test
    fun widgetBackgroundFollowsPalette() {
        // 위젯 배경은 앱의 포커스 줄과 같은 색이고, 다크 모드에서는 어두운 색이다.
        ThemePalette.entries.forEach { palette ->
            assertEquals(palette.colorScheme(false).secondaryContainer, palette.widgetColors(dark = false).background)
            assertEquals(palette.colorScheme(true).secondaryContainer, palette.widgetColors(dark = true).background)
        }
        assertEquals(Color(0xFFE8DEF8), ThemePalette.DEFAULT.widgetColors(dark = false).background)
        assertEquals(Color(0xFF4A4458), ThemePalette.DEFAULT.widgetColors(dark = true).background)
    }

    @Test
    fun unknownSavedNameFallsBackToDefault() {
        assertEquals(ThemePalette.OCEAN, ThemePalette.fromName("OCEAN"))
        assertEquals(ThemePalette.DEFAULT, ThemePalette.fromName("NO_SUCH"))
        assertEquals(ThemePalette.DEFAULT, ThemePalette.fromName(null))
    }

    private fun assertReadable(bg: Color, fg: Color, where: String) {
        val ratio = contrastRatio(bg, fg)
        assertTrue(ratio >= 4.5f, "$where contrast=$ratio")
    }
}
