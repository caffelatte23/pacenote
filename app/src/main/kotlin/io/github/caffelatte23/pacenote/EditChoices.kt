package io.github.caffelatte23.pacenote

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.guideDays
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import java.time.DayOfWeek

@Composable
internal fun ColorChoices(
    slot: Int,
    select: (Int) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val labels = stringArrayResource(R.array.edit_colors)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ManageLabel(stringResource(R.string.edit_color), 14.sp, bold = true)
        FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
            colors.pairs.forEachIndexed { index, pair ->
                val active = slot == index
                Box(
                    Modifier
                        .size(48.dp)
                        .semantics { contentDescription = labels[index] }
                        .selectable(active, role = Role.RadioButton) { select(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (active) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .background(colors.surface, CircleShape)
                                .border(2.dp, colors.ink, CircleShape),
                        )
                    }
                    Box(
                        Modifier
                            .size(32.dp)
                            .background(pair.strong, CircleShape)
                            .border(6.dp, pair.soft, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
internal fun PreferredDays(
    days: Set<DayOfWeek>,
    toggle: (DayOfWeek) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val labels = stringArrayResource(R.array.edit_weekdays)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ManageLabel(stringResource(R.string.edit_days), 14.sp, bold = true)
        ManageLabel(stringResource(R.string.edit_explain), 12.sp)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            DayOfWeek.entries.forEach { day ->
                val active = day in days
                Box(
                    Modifier
                        .widthIn(min = 48.dp)
                        .heightIn(min = 48.dp)
                        .background(selectionColor(active, colors.accentStrong, colors.surface), CircleShape)
                        .toggleable(active, role = Role.Checkbox) { toggle(day) },
                    contentAlignment = Alignment.Center,
                ) {
                    val label = labels[day.ordinal]
                    ManageLabel(
                        if (active) stringResource(R.string.now_check) + label else label,
                        14.sp,
                        color = selectionColor(active, colors.surface, colors.ink),
                        bold = active,
                    )
                }
            }
        }
    }
}

@Composable
internal fun Frequency(
    period: Period,
    count: Int,
    late: Boolean,
    select: (Period) -> Unit,
    change: (Int) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ManageLabel(stringResource(R.string.edit_frequency), 14.sp, bold = true)
        PeriodChoices(period, select)
        Column(
            Modifier
                .fillMaxWidth()
                .background(colors.surface, RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                ManageLabel(stringArrayResource(R.array.edit_units)[period.ordinal], 17.sp, bold = true)
                if (period != Period.DAY) {
                    StepButton(false, stringResource(R.string.edit_less), count > 1) { change(count - 1) }
                }
                ManageLabel(count.toString(), 30.sp, bold = true)
                if (period != Period.DAY) {
                    StepButton(true, stringResource(R.string.edit_more), count < period.maxCount) { change(count + 1) }
                }
                ManageLabel(stringResource(R.string.edit_times), 17.sp, bold = true)
            }
            ManageLabel(
                guide(period, count, late),
                13.sp,
                Modifier
                    .fillMaxWidth()
                    .background(colors.bg, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            )
        }
    }
}

@Composable
private fun StepButton(
    plus: Boolean,
    label: String,
    enabled: Boolean,
    click: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Box(
        Modifier
            .semantics { contentDescription = label }
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .background(if (enabled) colors.accentSoft else colors.track, CircleShape)
            .clickable(enabled, role = Role.Button, onClick = click),
        contentAlignment = Alignment.Center,
    ) {
        val symbol = stringResource(if (plus) R.string.edit_plus else R.string.edit_minus)
        ManageLabel(symbol, 22.sp, Modifier.clearAndSetSemantics {}, bold = true)
    }
}

@Composable
private fun guide(
    period: Period,
    count: Int,
    late: Boolean,
): String {
    if (period == Period.DAY) return stringResource(R.string.edit_daily)
    val days = period.guideDays(count)
    val interval =
        when {
            days.last == 1 -> stringResource(R.string.edit_almost)
            days.first == days.last -> stringResource(R.string.edit_interval, days.first)
            else -> stringResource(R.string.edit_range, days.first, days.last)
        }
    return stringResource(R.string.edit_guide, interval) + if (late) stringResource(R.string.edit_note) else ""
}

@Composable
private fun PeriodChoices(
    period: Period,
    select: (Period) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val labels = listOf(R.string.manage_daily, R.string.manage_weekly, R.string.manage_monthly)
    Row(
        Modifier
            .fillMaxWidth()
            .selectableGroup()
            .background(colors.surface, CircleShape)
            .padding(4.dp),
    ) {
        Period.entries.forEach { option ->
            val active = option == period
            Box(
                Modifier
                    .weight(1f)
                    .background(selectionColor(active, colors.accentSoft, colors.surface), CircleShape)
                    .selectable(active, role = Role.RadioButton) { if (!active) select(option) }
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                ManageLabel(stringResource(labels[option.ordinal]), 14.sp, bold = active)
            }
        }
    }
}
