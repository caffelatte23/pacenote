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

@Suppress("ComposeCompositionLocalUsage")
internal val LocalPacenoteColors =
    staticCompositionLocalOf<PacenoteColors> { error("PacenoteTheme is missing") }

// 日付の区切りと判定基準を全画面で共有する。
@Suppress("ComposeCompositionLocalUsage")
internal val LocalSettings = staticCompositionLocalOf<AppSettings> { AppSettings() }

@Composable
internal fun PacenoteTheme(
    colors: PacenoteColors = PacenotePalettes.peach,
    followSystemDarkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (followSystemDarkTheme && isSystemInDarkTheme()) PacenotePalettes.night else colors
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
