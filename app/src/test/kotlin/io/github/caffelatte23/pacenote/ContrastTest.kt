package io.github.caffelatte23.pacenote

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.caffelatte23.pacenote.data.AppTheme
import io.github.caffelatte23.pacenote.theme.PacenotePalettes
import io.github.caffelatte23.pacenote.theme.palette
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    @Test
    fun followsSystemOnlyWhenEnabled() {
        with(PacenotePalettes) {
            val palettes =
                mapOf(
                    AppTheme.PEACH to (peach to peachNight),
                    AppTheme.MINT to (mint to mintNight),
                    AppTheme.LAVENDER to (lavender to lavenderNight),
                    AppTheme.SIMPLE to (simple to simpleNight),
                    AppTheme.NIGHT to (night to night),
                )
            for ((theme, colors) in palettes) {
                assertSame(colors.first, theme.palette(dark = false))
                assertSame(colors.second, theme.palette(dark = true))
                assertSame(colors.first, theme.palette(dark = true, autoNight = false))
            }
        }
    }

    @Test
    fun textMeetsContrastOnEachBackground() {
        for (theme in AppTheme.entries) {
            checkPalette(theme, dark = false)
            checkPalette(theme, dark = true)
        }
    }

    private fun checkPalette(
        theme: AppTheme,
        dark: Boolean,
    ) {
        with(theme.palette(dark)) {
            fun checkContrast(
                text: Color,
                backgrounds: List<Color>,
                minimum: Double = 4.5,
            ) {
                for (background in backgrounds) {
                    val a = text.luminance() + 0.05
                    val b = background.luminance() + 0.05
                    val ratio = maxOf(a, b) / minOf(a, b)
                    assertTrue("$theme dark=$dark $text / $background = $ratio", ratio >= minimum)
                }
            }
            val first = firstDecoration
            checkContrast(ink, listOf(bg, surface, track, accentSoft, first, decoration))
            pairs.forEach {
                checkContrast(ink, listOf(it.soft))
                if (dark) checkContrast(it.strong, listOf(it.soft, surface, bg), 3.0)
            }
            checkContrast(previewForeground, listOf(accentStrong))
            checkContrast(addForeground, listOf(accentStrong))
            checkContrast(muted, listOf(bg, surface, first, decoration))
            checkContrast(secondaryOnTrack, listOf(track))
            checkContrast(secondaryOnAccent, listOf(accentSoft))
            checkContrast(accentStrong, listOf(bg, surface))
            checkContrast(accentForeground, listOf(accentStrong))
            checkContrast(lateFg, listOf(lateBg, bg, surface))
            checkContrast(okFg, listOf(okBg))
            checkContrast(doneFg, listOf(doneBg))
        }
    }
}
