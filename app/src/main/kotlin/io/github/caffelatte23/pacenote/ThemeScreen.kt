package io.github.caffelatte23.pacenote

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.caffelatte23.pacenote.core.PaceStatus
import io.github.caffelatte23.pacenote.data.AppTheme
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import io.github.caffelatte23.pacenote.theme.PacenotePalettes

private const val PROGRESS = 0.64f
private const val SWATCHES = 4
private const val GOAL = 3
private const val DAYS = 4
private const val EXPECTED = 1.7

internal val AppTheme.palette get() =
    when (this) {
        AppTheme.PEACH -> PacenotePalettes.peach
        AppTheme.MINT -> PacenotePalettes.mint
        AppTheme.LAVENDER -> PacenotePalettes.lavender
        AppTheme.NIGHT -> PacenotePalettes.night
        AppTheme.SIMPLE -> PacenotePalettes.simple
    }

internal val AppTheme.title get() =
    when (this) {
        AppTheme.PEACH -> R.string.theme_peach
        AppTheme.MINT -> R.string.theme_mint
        AppTheme.LAVENDER -> R.string.theme_lavender
        AppTheme.NIGHT -> R.string.theme_night
        AppTheme.SIMPLE -> R.string.theme_simple
    }

@Composable
internal fun ThemeScreen(onBack: () -> Unit) {
    val colors = LocalPacenoteColors.current
    val settings = LocalSettings.current
    PreferencePage(R.string.theme_picker, onBack) { save ->
        ManageLabel(stringResource(R.string.theme_subtitle), 13.sp, color = colors.muted)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTheme.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { theme ->
                        ThemeCard(
                            theme,
                            settings.theme == theme,
                            Modifier.weight(1f),
                        ) { save("theme", theme.name.lowercase()) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        ThemePreview()
        PreferenceSwitch(R.string.theme_auto, R.string.theme_auto_note, settings.autoNight) {
            save("theme_auto_night", it.toString())
        }
        ManageLabel(stringResource(R.string.theme_footer), 12.sp, color = colors.muted)
    }
}

@Composable
private fun ThemeCard(
    theme: AppTheme,
    active: Boolean,
    modifier: Modifier = Modifier,
    choose: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val palette = theme.palette
    val shape = RoundedCornerShape(22.dp)
    val border = Modifier.border(3.dp, selectionColor(active, colors.accentStrong, colors.surface), shape)
    Column(
        modifier
            .background(
                colors.surface,
                shape,
            ).then(border)
            .selectable(active, role = Role.RadioButton, onClick = choose)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(76.dp).background(palette.bg, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier.background(palette.surface, RoundedCornerShape(12.dp)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ProgressCircle(
                    PROGRESS,
                    palette.ringWeek,
                    Modifier.padding(4.dp).size(22.dp),
                    palette.track,
                    4.dp,
                )
                palette.pairs
                    .take(
                        SWATCHES,
                    ).forEach { Spacer(Modifier.size(10.dp).background(it.strong, CircleShape)) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label(stringResource(theme.title), size = 15)
                ManageLabel(stringArrayResource(R.array.theme_notes)[theme.ordinal], 11.sp, color = colors.muted)
            }
            Label(
                stringResource(if (active) R.string.theme_selected else R.string.theme_empty),
                Modifier.clearAndSetSemantics {},
                color = colors.accentStrong,
            )
        }
    }
}

@Composable
private fun ThemePreview() {
    val colors = LocalPacenoteColors.current
    val gym = stringResource(R.string.theme_gym)
    Column(
        Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Label(stringResource(R.string.theme_preview), size = 15)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .sizeIn(
                        42.dp,
                        42.dp,
                    ).clearAndSetSemantics {}
                    .background(colors.pairs.first().soft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Label(gym.take(1))
            }
            Column(Modifier.weight(1f)) {
                Label(gym, size = 16)
                ManageLabel(stringResource(R.string.now_weekly, GOAL, DAYS), 12.sp, color = colors.muted)
            }
            Label(stringResource(R.string.now_count, 1, GOAL), Modifier.clearAndSetSemantics {}, size = 18)
        }
        PaceBar(GOAL, 1, EXPECTED, 0)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PaceBadge(PaceStatus.LATE)
            PaceBadge(PaceStatus.ON_TRACK)
            PaceBadge(PaceStatus.DONE)
        }
        Label(
            stringResource(R.string.theme_button),
            Modifier.background(colors.accentStrong, CircleShape).padding(horizontal = 16.dp, vertical = 10.dp),
            size = 13,
            color = colors.previewForeground,
        )
    }
}
