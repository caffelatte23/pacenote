package io.github.caffelatte23.pacenote

import android.database.sqlite.SQLiteException
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.isValidRoutineName
import io.github.caffelatte23.pacenote.core.sortOrderBetween
import io.github.caffelatte23.pacenote.core.targetOn
import io.github.caffelatte23.pacenote.data.RoutineInput
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.PacenoteFonts
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

private fun Period.defaultCount(): Int =
    when (this) {
        Period.DAY -> 1
        Period.WEEK -> WEEKLY
        Period.MONTH -> 2
    }

private const val WEEKLY = 3
internal val Morning = LocalTime.of(8, 0)
private val Evening = LocalTime.of(19, 0)

@Composable
internal fun EditScreen(
    routineId: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onSaveComplete: () -> Unit = onClose,
) {
    val app = LocalContext.current.applicationContext as PacenoteApplication
    val repository = app.container.repository
    val requestPermission = rememberNotificationRequest()
    val today = remember { LocalDate.now() }
    val snapshot by remember(repository) { repository.observe(today..today) }.collectAsStateWithLifecycle(null)
    val data = snapshot ?: return
    val routine = data.routines.find { it.id.value.toString() == routineId }
    val target = routine?.targetOn(today, data.targets)
    if (routineId != null && target == null) {
        Column(modifier.padding(20.dp)) {
            ManageLabel(stringResource(R.string.edit_missing), 16.sp)
            Cancel(onClose)
        }
        return
    }
    val initial =
        RoutineInput(
            routine?.name.orEmpty(),
            routine?.colorSlot ?: 2,
            routine?.preferredDays.orEmpty(),
            routine?.reminder ?: Reminder.Late(Morning),
            routine?.sortOrder ?: sortOrderBetween(data.routines.lastOrNull()?.sortOrder, null),
            target?.period ?: Period.WEEK,
            target?.targetCount ?: 2,
        )
    EditForm(initial, routine == null, onClose, modifier, onSaveComplete = onSaveComplete, actions = {
        if (routine != null && routine.archivedAt == null) {
            RoutineActions(routine, data.pauses, repository, onArchive = onClose)
        }
    }) {
        val settings = repository.settings.values.first()
        repository.saveRoutine(it, settings.weekStart, routine?.id)
        val afterOnboarding = settings.onboarded || app.skipOnboarding
        if (afterOnboarding && it.reminder.enablesReminder(routine?.reminder)) requestPermission()
    }
}

@Composable
private fun EditForm(
    initial: RoutineInput,
    creating: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onSaveComplete: () -> Unit = onClose,
    actions: @Composable () -> Unit = {},
    save: suspend (RoutineInput) -> Unit,
) {
    val field = rememberTextFieldState(initial.name)
    val name = field.text.toString()
    var slot by rememberSaveable { mutableStateOf(initial.colorSlot) }
    var period by rememberSaveable { mutableStateOf(initial.period) }
    var count by rememberSaveable { mutableStateOf(initial.targetCount) }
    var days by rememberSaveable { mutableStateOf<Set<DayOfWeek>>(initial.preferredDays) }
    var mode by rememberSaveable { mutableStateOf(reminderMode(initial.reminder)) }
    var time by rememberSaveable { mutableStateOf((initial.reminder as? Reminder.Time)?.time ?: Evening) }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    Column(modifier) {
        EditHeader(creating, saving, onClose) {
            if (!isValidRoutineName(name)) {
                error = R.string.edit_invalid
                scope.launch { scroll.scrollTo(0) }
            } else {
                saving = true
                val reminder =
                    when (mode) {
                        ReminderMode.OFF -> Reminder.Off
                        ReminderMode.LATE -> Reminder.Late(Morning)
                        ReminderMode.TIME -> Reminder.Time(time)
                    }
                scope.launch {
                    try {
                        save(RoutineInput(name, slot, days, reminder, initial.sortOrder, period, count))
                        onSaveComplete()
                    } catch (_: SQLiteException) {
                        saving = false
                        error = R.string.edit_failed
                        scroll.scrollTo(0)
                    }
                }
            }
        }
        Column(
            Modifier.verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            NameField(field, error?.takeUnless { it == R.string.edit_invalid && isValidRoutineName(name) })
            ColorChoices(slot) { slot = it }
            Column(Modifier.animateContentSize(Motion.move()), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Frequency(period, count, mode == ReminderMode.LATE, {
                    period = it
                    count = it.defaultCount()
                }, { count = it })
                if (period != Period.DAY) {
                    PreferredDays(days) { days = if (it in days) days - it else days + it }
                }
            }
            Reminders(mode, time, { mode = it }, { time = it })
            if (!saving) actions()
        }
    }
}

private fun Reminder.enablesReminder(previous: Reminder?): Boolean =
    this != Reminder.Off && (previous == null || previous == Reminder.Off)

@Composable
private fun Cancel(onClose: () -> Unit) {
    Box(
        Modifier.clickable(role = Role.Button, onClick = onClose).heightIn(min = 48.dp).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        ManageLabel(stringResource(R.string.edit_cancel), 15.sp)
    }
}

@Composable
private fun EditHeader(
    creating: Boolean,
    saving: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val large = LocalDensity.current.largeText
    val title = stringResource(if (creating) R.string.edit_add else R.string.edit_edit)
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp).heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Cancel(onClose)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (!large) ManageLabel(title, 16.sp, bold = true)
            }
            Box(
                Modifier
                    .background(
                        colors.accentStrong,
                        CircleShape,
                    ).clickable(
                        enabled = !saving,
                        role = Role.Button,
                        onClick = onSave,
                    ).widthIn(min = 48.dp)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                ManageLabel(
                    stringResource(if (creating) R.string.edit_create else R.string.edit_save),
                    14.sp,
                    color = colors.surface,
                    bold = true,
                )
            }
        }
        if (large) ManageLabel(title, 16.sp, Modifier.padding(horizontal = 20.dp), bold = true)
    }
}

@Composable
private fun NameField(
    name: TextFieldState,
    error: Int?,
) {
    val colors = LocalPacenoteColors.current
    val label = stringResource(R.string.edit_name)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ManageLabel(label, 14.sp, bold = true)
        BasicTextField(
            name,
            Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = label
                }.background(colors.surface, RoundedCornerShape(18.dp))
                .heightIn(min = 52.dp)
                .padding(horizontal = 18.dp),
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = TextStyle(colors.ink, 16.sp, fontFamily = PacenoteFonts.zenMaruGothic),
            cursorBrush = SolidColor(colors.ink),
            decorator = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (name.text.isEmpty()) {
                        ManageLabel(
                            stringResource(R.string.edit_hint),
                            16.sp,
                            color = colors.muted,
                        )
                    }
                    field()
                }
            },
        )
        if (error != null) {
            ManageLabel(
                stringResource(error),
                14.sp,
                Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                },
                colors.accentStrong,
                true,
            )
        }
    }
}
