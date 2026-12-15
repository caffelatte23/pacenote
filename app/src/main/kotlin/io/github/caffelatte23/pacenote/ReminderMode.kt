package io.github.caffelatte23.pacenote

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import java.time.LocalTime

internal enum class ReminderMode(
    val title: Int,
) {
    OFF(R.string.edit_off),
    LATE(R.string.edit_late),
    TIME(R.string.edit_time),
}

internal fun reminderMode(reminder: Reminder): ReminderMode =
    when (reminder) {
        Reminder.Off -> ReminderMode.OFF
        is Reminder.Late -> ReminderMode.LATE
        is Reminder.Time -> ReminderMode.TIME
    }

@Composable
internal fun Reminders(
    mode: ReminderMode,
    time: LocalTime,
    select: (ReminderMode) -> Unit,
    change: (LocalTime) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ManageLabel(stringResource(R.string.edit_remind), 14.sp, bold = true)
        Column(Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(24.dp)).padding(16.dp)) {
            Column(Modifier.selectableGroup()) {
                ReminderMode.entries.forEach { option ->
                    val active = option == mode
                    val note =
                        when (option) {
                            ReminderMode.OFF -> stringResource(R.string.edit_off_note)
                            ReminderMode.LATE -> stringResource(R.string.edit_late_note)
                            ReminderMode.TIME -> stringResource(R.string.edit_time_note, time.toString())
                        }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(active, role = Role.RadioButton) {
                                select(option)
                            }.heightIn(
                                min = 64.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement =
                            Arrangement.spacedBy(
                                12.dp,
                            ),
                    ) {
                        Box(
                            Modifier
                                .size(
                                    22.dp,
                                ).border(2.dp, selectionColor(active, colors.accentStrong, colors.muted), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) Box(Modifier.size(10.dp).background(colors.accentStrong, CircleShape))
                        }
                        Column {
                            ManageLabel(stringResource(option.title), 15.sp, bold = true)
                            ManageLabel(note, 12.sp, color = colors.muted)
                        }
                    }
                }
            }
            if (mode == ReminderMode.TIME) {
                TimePicker(time, change)
            }
        }
    }
}

@Composable
private fun TimeValues(
    value: Int,
    max: Int,
    label: Int,
    modifier: Modifier = Modifier,
    select: (Int) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    LazyColumn(modifier.height(144.dp).selectableGroup(), state = rememberLazyListState((value - 1).coerceAtLeast(0))) {
        items(max + 1) { number ->
            val active = number == value
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        selectionColor(active, colors.accentSoft, colors.surface),
                        CircleShape,
                    ).selectable(active, role = Role.RadioButton) {
                        select(number)
                    }.heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                ManageLabel(stringResource(label, number), 16.sp, bold = active)
            }
        }
    }
}

@Composable
internal fun TimePicker(
    time: LocalTime,
    change: (LocalTime) -> Unit,
) {
    Row {
        TimeValues(
            time.hour,
            LocalTime.MAX.hour,
            R.string.edit_hour,
            Modifier.weight(1f),
        ) { change(time.withHour(it)) }
        TimeValues(
            time.minute,
            LocalTime.MAX.minute,
            R.string.edit_minute,
            Modifier.weight(1f),
        ) { change(time.withMinute(it)) }
    }
}
