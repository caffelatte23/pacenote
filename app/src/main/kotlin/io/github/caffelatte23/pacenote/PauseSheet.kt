package io.github.caffelatte23.pacenote

import android.database.sqlite.SQLiteException
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.caffelatte23.pacenote.core.Pause
import io.github.caffelatte23.pacenote.core.PauseLength
import io.github.caffelatte23.pacenote.core.Routine
import io.github.caffelatte23.pacenote.core.covers
import io.github.caffelatte23.pacenote.data.PacenoteRepository
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun RoutineAction(
    label: Int,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    action: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (highlighted) colors.accentStrong else colors.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = action)
            .heightIn(min = 48.dp)
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        ManageLabel(stringResource(label), 15.sp, color = if (highlighted) colors.surface else colors.ink, bold = true)
    }
}

@Composable
internal fun RoutineActions(
    routine: Routine,
    pauses: List<Pause>,
    repository: PacenoteRepository,
    modifier: Modifier = Modifier,
    onArchive: (() -> Unit)? = null,
) {
    val today = LocalDate.now()
    val active = pauses.filter { it.covers(routine.id, today) }
    var open by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun write(action: suspend () -> Unit) {
        busy = true
        scope.launch {
            try {
                action()
                failed = false
            } catch (_: SQLiteException) {
                failed = true
            } finally {
                busy = false
                open = false
            }
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (failed) ManageLabel(stringResource(R.string.edit_failed), 14.sp)
        if (active.isEmpty()) {
            RoutineAction(R.string.detail_pause, enabled = !busy) { open = true }
        } else {
            ManageLabel(stringResource(R.string.manage_paused), 15.sp)
            RoutineAction(R.string.pause_resume, enabled = !busy) {
                write { active.forEach { repository.resume(it.id) } }
            }
        }
        if (onArchive != null) {
            RoutineAction(R.string.archive_action, enabled = !busy) {
                write {
                    repository.setArchived(routine.id, true)
                    onArchive()
                }
            }
        }
    }
    if (open) {
        PauseSheet(routine.name, today, busy, { open = false }) { end ->
            write { repository.pause(routine.id, today, end) }
        }
    }
}

@Composable
private fun PauseSheet(
    name: String,
    today: LocalDate,
    busy: Boolean,
    dismiss: () -> Unit,
    start: (LocalDate?) -> Unit,
) {
    var length by rememberSaveable { mutableStateOf(PauseLength.TWO_WEEKS) }
    val colors = LocalPacenoteColors.current
    val resume = length.resumeOn(today)
    val end = resume?.minusDays(1)
    val format = DateTimeFormatter.ofPattern(stringResource(R.string.pause_date), Locale.JAPAN)
    Dialog(dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(
                Modifier.matchParentSize().clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.dismiss_action),
                    onClick = dismiss,
                ),
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(colors.surface, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ManageLabel(stringResource(R.string.pause_title, name), 22.sp, bold = true)
                ManageLabel(stringResource(R.string.pause_help), 14.sp, color = colors.muted)
                LengthChoices(length) { length = it }
                Column(Modifier.fillMaxWidth().background(colors.bg, RoundedCornerShape(16.dp)).padding(16.dp)) {
                    if (resume == null || end == null) {
                        ManageLabel(stringResource(R.string.pause_from, today.format(format)), 16.sp, bold = true)
                        ManageLabel(stringResource(R.string.pause_manual), 14.sp)
                    } else {
                        ManageLabel(
                            stringResource(R.string.pause_range, today.format(format), end.format(format)),
                            16.sp,
                            bold = true,
                        )
                        ManageLabel(stringResource(R.string.pause_auto, resume.format(format)), 14.sp)
                    }
                }
                RoutineAction(R.string.pause_start, highlighted = true, enabled = !busy) { start(end) }
                RoutineAction(R.string.dismiss_action, enabled = !busy, action = dismiss)
            }
        }
    }
}

@Composable
private fun LengthChoices(
    selected: PauseLength,
    select: (PauseLength) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PauseLength.entries.chunked(2).forEach { options ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { option ->
                    val label =
                        when (option) {
                            PauseLength.WEEK -> R.string.pause_week
                            PauseLength.TWO_WEEKS -> R.string.pause_two
                            PauseLength.MONTH -> R.string.pause_month
                            PauseLength.OPEN -> R.string.pause_open
                        }
                    val chosen = selected == option
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (chosen) colors.accentSoft else colors.bg)
                            .selectable(chosen, role = Role.RadioButton) { select(option) }
                            .heightIn(min = 48.dp)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ManageLabel(stringResource(label), 15.sp, bold = chosen)
                    }
                }
            }
        }
    }
}
