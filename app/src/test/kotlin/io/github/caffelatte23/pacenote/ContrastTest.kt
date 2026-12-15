package io.github.caffelatte23.pacenote

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.caffelatte23.pacenote.data.AppTheme
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    @Test
    fun textMeetsContrastOnEachBackground() {
        for (theme in AppTheme.entries) {
            with(theme.palette) {
                fun checkText(
                    text: Color,
                    backgrounds: List<Color>,
                ) {
                    for (background in backgrounds) {
                        val a = text.luminance() + 0.05
                        val b = background.luminance() + 0.05
                        val ratio = maxOf(a, b) / minOf(a, b)
                        assertTrue("$theme $text / $background = $ratio", ratio >= 4.5)
                    }
                }
                val first = extras?.deco1 ?: doneBg
                checkText(ink, listOf(bg, surface, track, accentSoft, first, decoration))
                pairs.forEach { checkText(ink, listOf(it.soft)) }
                checkText(muted, listOf(bg, surface, first, decoration))
                checkText(secondaryOnTrack, listOf(track))
                checkText(secondaryOnAccent, listOf(accentSoft))
                checkText(accentStrong, listOf(bg, surface))
                checkText(extras?.accentOn ?: surface, listOf(accentStrong))
                checkText(lateFg, listOf(lateBg, bg, surface))
                checkText(okFg, listOf(okBg))
                checkText(doneFg, listOf(doneBg))
            }
        }
    }
}
