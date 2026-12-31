// 画面はアプリ共通の配色を CompositionLocal から受け取る（基本設計 7章）。
@file:Suppress("ktlint:compose:compositionlocal-allowlist")

package io.github.caffelatte23.pacenote.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.caffelatte23.pacenote.Motion
import io.github.caffelatte23.pacenote.data.AppSettings
import io.github.caffelatte23.pacenote.data.AppTheme

@Suppress("ComposeCompositionLocalUsage")
internal val LocalPacenoteColors =
    staticCompositionLocalOf<PacenoteColors> { error("PacenoteTheme is missing") }

// 日付の区切りと判定基準を全画面で共有する。
@Suppress("ComposeCompositionLocalUsage")
internal val LocalSettings = staticCompositionLocalOf<AppSettings> { AppSettings() }

internal fun AppTheme.palette(
    dark: Boolean,
    autoNight: Boolean = true,
): PacenoteColors =
    when (this) {
        AppTheme.PEACH -> if (dark && autoNight) PacenotePalettes.peachNight else PacenotePalettes.peach
        AppTheme.MINT -> if (dark && autoNight) PacenotePalettes.mintNight else PacenotePalettes.mint
        AppTheme.LAVENDER -> if (dark && autoNight) PacenotePalettes.lavenderNight else PacenotePalettes.lavender
        AppTheme.NIGHT -> PacenotePalettes.night
        AppTheme.SIMPLE -> if (dark && autoNight) PacenotePalettes.simpleNight else PacenotePalettes.simple
    }

@Composable
internal fun PacenoteTheme(
    theme: AppTheme = AppTheme.PEACH,
    followSystemDarkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = theme.palette(isSystemInDarkTheme(), followSystemDarkTheme)
    CompositionLocalProvider(LocalPacenoteColors provides palette.animated(), content = content)
}

@Composable
private fun PacenoteColors.animated() =
    copy(
        bg = animatedColor(bg),
        surface = animatedColor(surface),
        ink = animatedColor(ink),
        muted = animatedColor(muted),
        track = animatedColor(track),
        accentSoft = animatedColor(accentSoft),
        accentStrong = animatedColor(accentStrong),
        ringWeek = animatedColor(ringWeek),
        ringMonth = animatedColor(ringMonth),
        lateBg = animatedColor(lateBg),
        lateFg = animatedColor(lateFg),
        okBg = animatedColor(okBg),
        okFg = animatedColor(okFg),
        doneBg = animatedColor(doneBg),
        doneFg = animatedColor(doneFg),
        secondaryOnTrack = animatedColor(secondaryOnTrack),
        secondaryOnAccent = animatedColor(secondaryOnAccent),
        decoration = animatedColor(decoration),
        addForeground = animatedColor(addForeground),
        firstDecoration = animatedColor(firstDecoration),
        history = animatedColor(history),
        previewForeground = animatedColor(previewForeground),
        accentForeground = animatedColor(accentForeground),
        pairs = pairs.map { RoutineColors(animatedColor(it.soft), animatedColor(it.strong)) },
    )

@Composable
private fun animatedColor(color: Color) = animateColorAsState(color, Motion.change()).value
