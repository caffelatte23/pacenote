package io.github.caffelatte23.pacenote

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.caffelatte23.pacenote.core.Log
import io.github.caffelatte23.pacenote.core.LogSource
import io.github.caffelatte23.pacenote.core.Pace
import io.github.caffelatte23.pacenote.core.PaceStatus
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Routine
import io.github.caffelatte23.pacenote.core.UuidV7
import io.github.caffelatte23.pacenote.core.isActiveOn
import io.github.caffelatte23.pacenote.core.paceOn
import io.github.caffelatte23.pacenote.core.sortedByUrgency
import io.github.caffelatte23.pacenote.core.targetOn
import io.github.caffelatte23.pacenote.data.RoutineData
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun RoutineData.withPending(extra: Log?) =
    if (extra == null || logs.any { it.id == extra.id }) logs else logs + extra

internal val androidx.compose.ui.unit.Density.largeText get() = fontScale > TextScale.LARGE

private object TextScale {
    const val LARGE = 1.3f
}

private data class Notice(
    val message: String,
    val logId: UuidV7? = null,
)

private object NowTiming {
    const val UNDO_MILLIS = 5000L
    const val DATE_REFRESH_MILLIS = 30000L
}

@androidx.compose.runtime.Composable
internal fun NowScreen(
    onDetail: (UuidV7) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val errorMessage = stringResource(R.string.now_error)
    val repository = (LocalContext.current.applicationContext as PacenoteApplication).container.repository
    val today by produceState(LocalDate.now()) {
        while (true) {
            delay(NowTiming.DATE_REFRESH_MILLIS)
            value = LocalDate.now()
        }
    }
    val settings = LocalSettings.current
    val data by remember(today, settings.weekStart) {
        val week = Period.WEEK.rangeContaining(today, settings.weekStart)
        repository.observe(minOf(today.withDayOfMonth(1), week.start)..today)
    }.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Log?>(null) }
    val writes = remember { Mutex() }
    var notice by remember { mutableStateOf<Notice?>(null) }
    val timeout =
        LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
            NowTiming.UNDO_MILLIS,
            containsText = true,
            containsControls = true,
        )
    LaunchedEffect(notice) {
        delay(timeout ?: NowTiming.UNDO_MILLIS)
        notice = null
    }

    fun update(
        id: UuidV7,
        cancel: UuidV7?,
        message: String?,
    ) {
        if (message == null && writes.isLocked) return
        notice = null
        scope.launch {
            writes.withLock {
                if (today != LocalDate.now()) return@withLock
                try {
                    if (cancel != null) {
                        repository.cancelLog(cancel)
                        snapshotFlow { data }.first { it?.logs?.none { log -> log.id == cancel } == true }
                    } else {
                        val time = OffsetDateTime.now()
                        pending = Log(id, id, today, time, LogSource.APP, time.toInstant())
                        val key = repository.addLog(id, today)
                        pending = pending?.copy(id = key)
                        snapshotFlow { data }.first { it?.logs?.any { log -> log.id == key } == true }
                        if (message != null) notice = Notice(message, key)
                    }
                } catch (_: android.database.sqlite.SQLiteException) {
                    notice = Notice(errorMessage)
                } finally {
                    pending = null
                }
            }
        }
    }

    val palette = LocalPacenoteColors.current
    Column(
        modifier.fillMaxSize().drawBehind {
            drawCircle(
                palette.firstDecoration,
                110.dp.toPx(),
                Offset(size.width - 50.dp.toPx(), 40.dp.toPx()),
            )
            drawCircle(
                palette.decoration,
                35.dp.toPx(),
                Offset(size.width - 75.dp.toPx(), 75.dp.toPx()),
            )
        },
    ) {
        data?.let { current ->
            val logs = current.withPending(pending)
            NowList(current.copy(logs = logs), today, onDetail, onAdd, ::update, Modifier.weight(1f))
        }
        AnimatedContent(notice, transitionSpec = {
            (fadeIn(Motion.change()) togetherWith fadeOut(Motion.change())).using(null)
        }) { bar ->
            if (bar != null) UndoBar(bar, bar == notice) { update(it, it, null) }
        }
    }
}

@androidx.compose.runtime.Composable
private fun NowList(
    data: RoutineData,
    today: LocalDate,
    onDetail: (UuidV7) -> Unit,
    onAdd: () -> Unit,
    update: (UuidV7, UuidV7?, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = LocalSettings.current
    val routines = data.routines.filter { it.archivedAt == null }
    val active = routines.filter { it.isActiveOn(today, data.pauses) }
    val daily = active.filter { it.targetOn(today, data.targets)?.period == Period.DAY }
    val completed = data.logs.filter { it.occurredOn == today }.associateBy { it.routineId }
    val paces =
        remember(data, today, settings) {
            val grouped = data.logs.groupBy { it.routineId }
            routines.mapNotNull {
                it.paceOn(
                    today,
                    settings.weekStart,
                    data.targets,
                    grouped[it.id].orEmpty(),
                    data.pauses,
                    settings.tolerance,
                )
            }
        }
    val ordered = paces.sortedByUrgency()
    val done = paces.filter { it.status == PaceStatus.DONE && it.routine in active }
    val colors = LocalPacenoteColors.current
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "greeting") {
            val format = DateTimeFormatter.ofPattern(stringResource(R.string.now_date), Locale.JAPAN)
            val move = Modifier.moveWithList(this)
            Label(today.format(format), move.padding(top = 20.dp), size = 13, color = colors.muted)
            Label(stringResource(R.string.now_hello), move, size = 28)
        }
        if (routines.isEmpty()) {
            item(key = "empty") { EmptyNow(onAdd, Modifier.moveWithList(this)) }
            return@LazyColumn
        }
        if (done.isNotEmpty() && ordered.isEmpty() && daily.all { it.id in completed }) {
            allDoneItem()
        }
        item(key = "rings") {
            FlowRow(
                Modifier
                    .moveWithList(this)
                    .fillMaxWidth()
                    .background(colors.surface, RoundedCornerShape(26.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = if (LocalDensity.current.largeText) 1 else 2,
            ) {
                Ring(Period.WEEK, paces, today, Modifier.weight(1f))
                Ring(Period.MONTH, paces, today, Modifier.weight(1f))
            }
        }
        dailyItems(daily, completed, update)
        paceItems(ordered, today, onDetail, update)
        doneItems(done, onDetail)
        item(key = "footer") { Spacer(Modifier.moveWithList(this).height(12.dp)) }
    }
}

@androidx.compose.runtime.Composable
private fun Daily(
    routine: Routine,
    done: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    Row(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .toggleable(done, role = Role.Checkbox) { onToggle() }
            .heightIn(min = 64.dp)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .sizeIn(30.dp, 30.dp)
                .clearAndSetSemantics {}
                .background(selectionColor(done, colors.doneBg, colors.track), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                done,
                enter = fadeIn(Motion.change()),
                exit = fadeOut(Motion.change()),
            ) {
                Label(stringResource(R.string.now_check), color = colors.doneFg)
            }
        }
        Column {
            Label(routine.name)
            Label(stringResource(if (done) R.string.now_yes else R.string.now_no), size = 12, color = colors.muted)
        }
    }
}

@androidx.compose.runtime.Composable
private fun EmptyNow(
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(24.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Heading(R.string.now_empty)
        Label(stringResource(R.string.now_intro), color = colors.muted)
        Label(
            stringResource(R.string.now_add),
            Modifier
                .clip(CircleShape)
                .background(colors.accentStrong)
                .clickable(role = Role.Button, onClick = onAdd)
                .padding(16.dp),
            color = colors.accentForeground,
        )
        Heading(R.string.now_examples)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val shared =
                listOf(Example.GYM, Example.READ, Example.STRETCH, Example.CLEAN).map {
                    stringResource(R.string.example_label, stringResource(it.title), it.frequency())
                }
            (shared + stringResource(R.string.example_budget)).forEachIndexed { index, example ->
                Label(
                    example,
                    Modifier
                        .clip(
                            RoundedCornerShape(24.dp),
                        ).background(colors.pairs[index].soft)
                        .clickable(role = Role.Button, onClick = onAdd)
                        .heightIn(min = 48.dp)
                        .padding(14.dp),
                )
            }
        }
    }
}

private fun LazyListScope.dailyItems(
    daily: List<Routine>,
    completed: Map<UuidV7, Log>,
    update: (UuidV7, UuidV7?, String?) -> Unit,
) {
    if (daily.isNotEmpty()) {
        item(key = "heading:daily") { Heading(R.string.now_daily, Modifier.moveWithList(this)) }
        items(daily.chunked(2), key = { "daily:${it.first().id.value}" }) { pair ->
            Row(Modifier.moveWithList(this), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (routine in pair) {
                    val key = completed[routine.id]?.id
                    Daily(routine, key != null, { update(routine.id, key, null) }, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun LazyListScope.doneItems(
    done: List<Pace>,
    onDetail: (UuidV7) -> Unit,
) {
    if (done.isNotEmpty()) {
        item(key = "heading:done") { Heading(R.string.now_done, Modifier.moveWithList(this)) }
        item(key = "done") {
            val colors = LocalPacenoteColors.current
            FlowRow(Modifier.moveWithList(this), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (pace in done) {
                    val routine = pace.routine
                    Label(
                        routine.name + " " + stringResource(R.string.now_count, pace.actual, pace.adjustedTarget),
                        Modifier
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(colors.pairs[routine.colorSlot].soft)
                            .clickable(role = Role.Button) { onDetail(routine.id) }
                            .heightIn(min = 48.dp)
                            .padding(14.dp),
                    )
                }
            }
        }
    }
}

private fun LazyListScope.paceItems(
    ordered: List<Pace>,
    today: LocalDate,
    onDetail: (UuidV7) -> Unit,
    update: (UuidV7, UuidV7?, String?) -> Unit,
) {
    for ((status, section) in ordered.groupBy { it.status }.toSortedMap()) {
        val late = status == PaceStatus.LATE
        item(key = "heading:$status") {
            FlowRow(
                Modifier.moveWithList(this),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Heading(if (late) R.string.now_late else R.string.now_ok)
                val lead = if (late) R.string.now_late_lead else R.string.now_ok_lead
                Label(stringResource(lead), size = 12, color = LocalPacenoteColors.current.muted)
            }
        }
        items(section, key = {
            it.routine.id.value
                .toString()
        }) { pace ->
            val routine = pace.routine
            val message = stringResource(R.string.now_logged, routine.name, pace.actual + 1, pace.adjustedTarget)
            PaceCard(pace, today, {
                onDetail(routine.id)
            }, { update(routine.id, null, message) }, Modifier.moveWithList(this))
        }
    }
}

@androidx.compose.runtime.Composable
private fun UndoBar(
    bar: Notice,
    current: Boolean,
    onUndo: (UuidV7) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Row(
        Modifier
            .padding(12.dp)
            .fillMaxWidth()
            .background(colors.ink, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp)
            .heightIn(min = 48.dp)
            .then(
                if (current) {
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                } else {
                    Modifier
                        .clearAndSetSemantics {}
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Label(bar.message, Modifier.weight(1f), color = colors.bg)
        bar.logId?.let { key ->
            Label(
                stringResource(R.string.now_undo),
                Modifier
                    .clickable(enabled = current, role = Role.Button) { onUndo(key) }
                    .heightIn(min = 48.dp)
                    .padding(14.dp),
                color = colors.bg,
            )
        }
    }
}

private fun LazyListScope.allDoneItem() {
    item(key = "all") {
        val colors = LocalPacenoteColors.current
        Column(
            Modifier
                .animateItem(
                    Motion.change(),
                    Motion.move(),
                    Motion.change(),
                ).fillMaxWidth()
                .background(colors.doneBg, RoundedCornerShape(22.dp))
                .padding(16.dp),
        ) {
            Label(stringResource(R.string.now_all), color = colors.doneFg)
            Label(stringResource(R.string.now_bonus), size = 12, color = colors.doneFg)
        }
    }
}
