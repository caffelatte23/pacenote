package io.github.caffelatte23.pacenote

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.caffelatte23.pacenote.core.Pace
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Routine
import io.github.caffelatte23.pacenote.core.paceOn
import io.github.caffelatte23.pacenote.core.targetOn
import io.github.caffelatte23.pacenote.data.AppSettings
import io.github.caffelatte23.pacenote.data.RoutineData
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import io.github.caffelatte23.pacenote.theme.PacenoteFonts
import io.github.caffelatte23.pacenote.theme.PacenotePalettes
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
internal fun RoutinesScreen(
    onNavigate: (Any) -> Unit,
    modifier: Modifier = Modifier,
) {
    val repository = (LocalContext.current.applicationContext as PacenoteApplication).container.repository
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(Unit) {
        today = LocalDate.now()
        onPauseOrDispose {}
    }
    val settings = LocalSettings.current
    val week = settings.weekStart
    val flow =
        remember(today, week) {
            val start = minOf(today.withDayOfMonth(1), Period.WEEK.rangeContaining(today, week).start)
            repository.observe(start..today)
        }
    val data by flow.collectAsStateWithLifecycle(null)
    val rows = remember(data, today, settings) { data?.items(today, settings).orEmpty() }
    var filter by rememberSaveable { mutableStateOf<Period?>(null) }
    val visible = rows.filter { filter == null || it.period == filter }
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    Column(
        modifier.verticalScroll(scroll).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ManageHeader(rows.count { !it.paused }, onNavigate)
        Filters(filter, onSelect = { filter = it })
        for (period in Period.entries) {
            val group = visible.filter { it.period == period && !it.paused }
            if (group.isNotEmpty()) {
                RoutineGroup(group, week, scroll, onNavigate, onMove = { id, anchor, after ->
                    scope.launch { repository.moveRoutine(id, anchor, after) }
                })
            }
        }
        val paused = visible.filter { it.paused }
        if (paused.isNotEmpty()) PausedGroup(paused, onNavigate)
        val archived = data?.routines.orEmpty().count { it.archivedAt != null }
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .clickable(role = Role.Button) {
                    onNavigate(Archive)
                }.heightIn(min = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            ManageLabel(
                stringResource(R.string.manage_archive, archived),
                13.sp,
                color = LocalPacenoteColors.current.muted,
            )
        }
    }
}

internal data class ManageItem(
    val routine: Routine,
    val period: Period,
    val count: Int,
    val paused: Boolean,
    val resume: LocalDate?,
    val pace: Pace?,
    val logged: Boolean,
)

private fun RoutineData.items(
    today: LocalDate,
    settings: AppSettings,
) = routines.filter { it.archivedAt == null }.mapNotNull { routine ->
    val target = routine.targetOn(today, targets) ?: return@mapNotNull null
    val resting =
        pauses.filter {
            it.routineId == routine.id && it.startOn <= today && (it.endOn ?: today) >= today
        }
    ManageItem(
        routine,
        target.period,
        target.targetCount,
        resting.isNotEmpty(),
        resting.maxOfOrNull { it.endOn ?: LocalDate.MAX }?.takeUnless { it == LocalDate.MAX }?.plusDays(1),
        routine.paceOn(today, settings.weekStart, targets, logs, pauses, settings.tolerance),
        logs.any { it.routineId == routine.id && it.occurredOn == today },
    )
}

@Composable
private fun ManageHeader(
    count: Int,
    onNavigate: (Any) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            ManageLabel(stringResource(R.string.manage_count, count), 13.sp, color = colors.muted)
            ManageLabel(stringResource(R.string.routines), 26.sp, bold = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            HeaderIcon(R.drawable.ic_palette, R.string.theme_picker) { onNavigate(ThemePicker) }
            HeaderIcon(R.drawable.ic_settings, R.string.settings) { onNavigate(Settings) }
            Box(
                Modifier
                    .background(colors.accentStrong, CircleShape)
                    .clickable(role = Role.Button) { onNavigate(Add) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                val onAccent = colors.addForeground
                ManageLabel(stringResource(R.string.manage_add), 14.sp, color = onAccent, bold = true)
            }
        }
    }
}

@Composable
private fun HeaderIcon(
    icon: Int,
    description: Int,
    onClick: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Image(
        painterResource(icon),
        stringResource(description),
        Modifier
            .size(48.dp)
            .background(colors.surface, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(13.dp),
        colorFilter = ColorFilter.tint(colors.ink),
    )
}

@Composable
private fun Filters(
    filter: Period?,
    onSelect: (Period?) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val options =
        listOf(
            null to R.string.manage_all,
            Period.DAY to R.string.manage_daily,
            Period.WEEK to R.string.manage_week,
            Period.MONTH to R.string.manage_month,
        )
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((period, title) in options) {
            val active = period == filter
            Box(
                Modifier
                    .background(
                        selectionColor(active, colors.ink, colors.surface),
                        CircleShape,
                    ).selectable(active, role = Role.RadioButton) {
                        onSelect(period)
                    }.widthIn(min = 48.dp)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                ManageLabel(
                    stringResource(title),
                    13.sp,
                    color = selectionColor(active, colors.bg, colors.ink),
                    bold = active,
                )
            }
        }
    }
}

@Composable
internal fun ManageLabel(
    text: String,
    size: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
    color: Color = LocalPacenoteColors.current.ink,
    bold: Boolean = false,
) {
    BasicText(
        text,
        modifier,
        style =
            TextStyle(
                color,
                size,
                if (bold) FontWeight.Bold else FontWeight.Medium,
                fontFamily = PacenoteFonts.zenMaruGothic,
            ),
    )
}
