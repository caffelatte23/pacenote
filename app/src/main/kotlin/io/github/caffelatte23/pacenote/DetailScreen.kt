package io.github.caffelatte23.pacenote

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.caffelatte23.pacenote.core.Pace
import io.github.caffelatte23.pacenote.core.Pause
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Routine
import io.github.caffelatte23.pacenote.core.RoutineHistory
import io.github.caffelatte23.pacenote.core.Target
import io.github.caffelatte23.pacenote.core.historyOn
import io.github.caffelatte23.pacenote.core.paceOn
import io.github.caffelatte23.pacenote.core.targetOn
import io.github.caffelatte23.pacenote.data.AppSettings
import io.github.caffelatte23.pacenote.data.PacenoteRepository
import io.github.caffelatte23.pacenote.data.RoutineData
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private const val REFRESH = 30000L

internal data class DetailState(
    val today: LocalDate,
    val routine: Routine,
    val target: Target,
    val pace: Pace?,
    val history: RoutineHistory,
    val pauses: List<Pause>,
) {
    val created = routine.createdAt.toLocalDate()
}

private fun RoutineData.detail(
    today: LocalDate,
    settings: AppSettings,
): DetailState? {
    val routine = routines.singleOrNull()
    val target = routine?.targetOn(today, targets) ?: return null
    return DetailState(
        today,
        routine,
        target,
        routine.paceOn(today, settings.weekStart, targets, logs, pauses, settings.tolerance),
        routine.historyOn(today, settings.weekStart, targets, logs, pauses),
        pauses,
    )
}

@Composable
internal fun DetailScreen(
    id: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val repository = (LocalContext.current.applicationContext as PacenoteApplication).container.repository
    val today by produceState(LocalDate.now()) {
        while (true) {
            delay(REFRESH)
            value = LocalDate.now()
        }
    }
    val settings = LocalSettings.current
    val data by remember(id, today, settings) {
        repository
            .observe(LocalDate.MIN..today, id)
            .map { Result.success(it.detail(today, settings)) }
            .flowOn(Dispatchers.Default)
    }.collectAsStateWithLifecycle(null)
    val state = data?.getOrNull()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val colors = LocalPacenoteColors.current
    Column(modifier.fillMaxSize()) {
        DetailHeader(onBack, if (state != null) onEdit else null)
        if (error) Label(stringResource(R.string.now_error), Modifier.padding(12.dp), color = colors.lateFg)
        if (state != null) {
            DetailContent(state, repository) { date ->
                if (!busy && today == LocalDate.now() && date in state.created..today) {
                    busy = true
                    error = false
                    scope.launch {
                        try {
                            val log = state.history.latestOn(date)
                            if (log == null) {
                                repository.addLog(state.routine.id, date)
                            } else {
                                repository.cancelLog(log.id)
                            }
                            snapshotFlow { data?.getOrNull() }.first { updated ->
                                updated == null || updated.history.latestOn(date) != log
                            }
                        } catch (_: android.database.sqlite.SQLiteException) {
                            error = true
                        } catch (cancel: kotlinx.coroutines.CancellationException) {
                            throw cancel
                        } catch (_: IllegalStateException) {
                            error = true
                        } finally {
                            busy = false
                        }
                    }
                }
            }
        } else if (data != null) {
            Label(stringResource(R.string.detail_missing), Modifier.padding(20.dp))
        }
    }
}

internal fun DayOfWeek.shortName() = getDisplayName(TextStyle.SHORT, Locale.JAPANESE)

@Composable
private fun DetailContent(
    state: DetailState,
    repository: PacenoteRepository,
    toggle: (LocalDate) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val routine = state.routine
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .sizeIn(52.dp, 52.dp)
                    .clearAndSetSemantics {}
                    .background(colors.pairs[routine.colorSlot].soft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Label(routine.name.substring(0, routine.name.offsetByCodePoints(0, 1)), size = 22)
            }
            Column {
                Label(routine.name, size = 24)
                val frequency =
                    when (state.target.period) {
                        Period.DAY -> stringResource(R.string.manage_daily)
                        Period.WEEK -> stringResource(R.string.detail_week, state.target.targetCount)
                        Period.MONTH -> stringResource(R.string.detail_month, state.target.targetCount)
                    }
                val separator = stringResource(R.string.detail_separator)
                val days = routine.preferredDays.sorted().joinToString(separator) { it.shortName() }
                val subtitle = if (days.isEmpty()) frequency else stringResource(R.string.detail_days, frequency, days)
                Label(subtitle, size = 13, color = colors.muted)
            }
        }
        DetailProgress(state, toggle)
        DetailCalendar(state, toggle)
        DetailHistory(state)
        if (routine.archivedAt == null) {
            RoutineActions(routine, state.pauses, repository, modifier = Modifier.padding(horizontal = 20.dp))
        }
    }
}

@Composable
private fun DetailHeader(
    onBack: () -> Unit,
    onEdit: (() -> Unit)?,
) {
    val colors = LocalPacenoteColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Label(
            stringResource(R.string.detail_back),
            Modifier
                .clickable(role = Role.Button, onClick = onBack)
                .padding(14.dp),
            size = 15,
        )
        if (onEdit != null) {
            Label(
                stringResource(R.string.detail_edit),
                Modifier
                    .clickable(role = Role.Button, onClick = onEdit)
                    .padding(14.dp),
                size = 15,
                color = colors.accentStrong,
            )
        }
    }
}
