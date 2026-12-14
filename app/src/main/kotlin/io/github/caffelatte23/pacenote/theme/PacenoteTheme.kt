// 画面はアプリ共通の配色を CompositionLocal から受け取る（基本設計 7章）。
@file:Suppress("ktlint:compose:compositionlocal-allowlist")

package io.github.caffelatte23.pacenote.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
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
    CompositionLocalProvider(LocalPacenoteColors provides palette, content = content)
}
