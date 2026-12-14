package io.github.caffelatte23.pacenote

import android.database.sqlite.SQLiteException
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.data.ArchivedRoutine
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZoneId

private object ArchiveTiming {
    const val MESSAGE_MILLIS = 3000L
}

@Composable
internal fun ArchiveScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val repository = (LocalContext.current.applicationContext as PacenoteApplication).container.repository
    val snapshot by repository.archive.rows.collectAsStateWithLifecycle(null)
    val rows = snapshot ?: return
    var confirm by rememberSaveable { mutableStateOf<java.util.UUID?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun change(
        row: ArchivedRoutine,
        delete: Boolean,
    ) {
        if (busy) return
        busy = true
        confirm = null
        scope.launch {
            val routine = row.routine
            message =
                try {
                    if (delete) {
                        repository.archive.delete(routine.id)
                        resources.getString(R.string.archive_deleted, routine.name)
                    } else {
                        repository.setArchived(routine.id, false)
                        resources.getString(R.string.archive_restored, routine.name)
                    }
                } catch (_: SQLiteException) {
                    resources.getString(R.string.edit_failed)
                } finally {
                    busy = false
                }
        }
    }
    Column(modifier.padding(horizontal = 20.dp)) {
        ArchiveList(
            rows,
            onClose,
            { change(it, false) },
            {
                confirm = it.routine.id.value
            },
            Modifier.weight(1f),
        )
        message?.let {
            ManageLabel(it, 15.sp, Modifier.semantics { liveRegion = LiveRegionMode.Polite }.padding(16.dp))
            val timeout =
                LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
                    ArchiveTiming.MESSAGE_MILLIS,
                    containsText = true,
                )
            LaunchedEffect(it) {
                delay(timeout ?: ArchiveTiming.MESSAGE_MILLIS)
                message = null
            }
        }
    }
    rows
        .find {
            it.routine.id.value == confirm
        }?.let {
            DeleteConfirmation(it.routine.name, { confirm = null }, { change(it, true) })
        }
}

@Composable
private fun ArchiveList(
    rows: List<ArchivedRoutine>,
    onClose: () -> Unit,
    restore: (ArchivedRoutine) -> Unit,
    remove: (ArchivedRoutine) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Box(
                Modifier.clickable(role = Role.Button, onClick = onClose).heightIn(min = 48.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                ManageLabel(stringResource(R.string.routines), 15.sp, bold = true)
            }
            ManageLabel(stringResource(R.string.archive), 24.sp, bold = true)
            ManageLabel(stringResource(R.string.archive_help), 14.sp, Modifier.padding(vertical = 10.dp), colors.muted)
        }
        if (rows.isEmpty()) {
            item {
                ManageLabel(stringResource(R.string.archive_empty), 16.sp, bold = true)
                ManageLabel(stringResource(R.string.archive_hint), 14.sp, color = colors.muted)
            }
        }
        items(rows, key = {
            it.routine.id.value
                .toString()
        }) { row ->
            Column(Modifier.background(colors.surface, RoundedCornerShape(22.dp)).padding(16.dp)) {
                ItemName(row.routine, archiveDescription(row))
                Row(Modifier.padding(top = 12.dp)) {
                    RoutineAction(R.string.archive_restore, Modifier.weight(1f), highlighted = true) { restore(row) }
                    RoutineAction(R.string.archive_delete, Modifier.weight(1f)) { remove(row) }
                }
            }
        }
    }
}

@Composable
private fun archiveDescription(row: ArchivedRoutine): String {
    val date = requireNotNull(row.routine.archivedAt).atZone(ZoneId.systemDefault())
    val detail = stringResource(R.string.archive_date, date.monthValue, date.dayOfMonth, row.total)
    val target = row.target ?: return detail
    return when (target.period) {
        Period.DAY -> stringResource(R.string.archive_day, detail)
        Period.WEEK -> stringResource(R.string.archive_week, target.targetCount, detail)
        Period.MONTH -> stringResource(R.string.archive_month, target.targetCount, detail)
    }
}

@Composable
private fun DeleteConfirmation(
    name: String,
    dismiss: () -> Unit,
    delete: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Dialog(dismiss) {
        Column(
            Modifier
                .background(
                    colors.surface,
                    RoundedCornerShape(24.dp),
                ).verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ManageLabel(stringResource(R.string.archive_confirm, name), 20.sp, bold = true)
            ManageLabel(stringResource(R.string.archive_warning), 15.sp, color = colors.muted)
            Row {
                RoutineAction(R.string.dismiss_action, Modifier.weight(1f), action = dismiss)
                RoutineAction(R.string.archive_remove, Modifier.weight(1f), highlighted = true, action = delete)
            }
        }
    }
}
