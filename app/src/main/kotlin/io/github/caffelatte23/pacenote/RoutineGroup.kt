package io.github.caffelatte23.pacenote

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.caffelatte23.pacenote.core.PaceStatus
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.Routine
import io.github.caffelatte23.pacenote.core.UuidV7
import io.github.caffelatte23.pacenote.core.WeekStart
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun RoutineGroup(
    items: List<ManageItem>,
    week: WeekStart,
    scroll: ScrollState,
    onNavigate: (Any) -> Unit,
    onMove: (UuidV7, UuidV7, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    val heights = remember(items.size) { IntArray(items.size) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GroupHeading(items, week)
        Column(Modifier.background(colors.surface, RoundedCornerShape(24.dp)).padding(vertical = 4.dp)) {
            items.forEachIndexed { index, item ->
                key(item.routine.id) {
                    val move = { to: Int ->
                        if (index != to) onMove(item.routine.id, items[to].routine.id, to > index)
                    }
                    val id =
                        item.routine.id.value
                            .toString()
                    var offset by remember(items, index) { mutableFloatStateOf(0f) }
                    val background = if (offset == 0f) colors.surface else colors.accentSoft
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .onSizeChanged { heights[index] = it.height }
                            .rowPosition(offset)
                            .background(background, RoundedCornerShape(20.dp))
                            .moveActions(index, items.lastIndex, move)
                            .clickable(role = Role.Button) {
                                onNavigate(Edit(id))
                            }.heightIn(min = 68.dp)
                            .padding(start = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ItemName(
                            item.routine,
                            item.progress(),
                            Modifier.weight(1f),
                            noteColor = if (offset == 0f) colors.muted else colors.secondaryOnAccent,
                        )
                        ManageLabel(
                            item.frequency(),
                            12.sp,
                            Modifier
                                .background(colors.bg, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            bold = true,
                        )
                        item.DragHandle(index, heights, scroll, { offset = it }, move)
                    }
                }
                if (index < items.lastIndex) {
                    Divider()
                }
            }
        }
    }
}

@Composable
private fun Modifier.moveActions(
    index: Int,
    last: Int,
    move: (Int) -> Unit,
): Modifier {
    val up = stringResource(R.string.manage_up)
    val down = stringResource(R.string.manage_down)
    return semantics {
        customActions =
            buildList {
                if (index > 0) {
                    add(
                        CustomAccessibilityAction(up) {
                            move(index - 1)
                            true
                        },
                    )
                }
                if (index < last) {
                    add(
                        CustomAccessibilityAction(down) {
                            move(index + 1)
                            true
                        },
                    )
                }
            }
    }
}

@Composable
private fun ManageItem.DragHandle(
    index: Int,
    heights: IntArray,
    scroll: ScrollState,
    offset: (Float) -> Unit,
    move: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    Image(
        painterResource(R.drawable.ic_drag),
        stringResource(R.string.manage_drag, routine.name),
        Modifier
            .size(48.dp)
            .pointerInput(this@DragHandle, heights, index, move) {
                var distance = 0f
                var start = 0
                var destination = index
                detectDragGestures(
                    onDragStart = {
                        distance = 0f
                        start = scroll.value
                        destination = index
                    },
                    onDragCancel = { offset(0f) },
                    onDragEnd = {
                        move(destination)
                        offset(0f)
                    },
                ) { change, delta ->
                    change.consume()
                    distance += delta.y
                    val displacement = distance + scroll.value - start
                    val center = heights.take(index).sum() + heights[index] / 2f
                    var bottom = 0
                    destination = heights
                        .indexOfFirst {
                            bottom += it
                            bottom > center + displacement
                        }.takeIf { it >= 0 } ?: heights.lastIndex
                    offset(
                        displacement.coerceIn(
                            heights[index] / 2f - center,
                            heights.sum() - center - heights[index] / 2f,
                        ),
                    )
                    if (change.position.y !in 0f..size.height.toFloat()) scope.launch { scroll.scrollBy(delta.y) }
                }
            }.padding(14.dp),
        colorFilter = ColorFilter.tint(LocalPacenoteColors.current.muted),
    )
}

@Composable
private fun GroupHeading(
    items: List<ManageItem>,
    week: WeekStart,
) {
    val (title, note) =
        when (items.first().period) {
            Period.DAY -> {
                R.string.manage_daily to
                    stringResource(R.string.manage_today, items.count { it.logged }, items.size)
            }

            Period.WEEK -> {
                R.string.manage_weekly to
                    stringResource(if (week == WeekStart.MONDAY) R.string.manage_monday else R.string.manage_sunday)
            }

            Period.MONTH -> {
                R.string.manage_monthly to stringResource(R.string.manage_first)
            }
        }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        ManageLabel(stringResource(title), 15.sp, bold = true)
        ManageLabel(note, 12.sp, color = LocalPacenoteColors.current.muted)
    }
}

@Composable
private fun ManageItem.frequency() =
    when (period) {
        Period.DAY -> stringResource(R.string.manage_daily)
        Period.WEEK -> stringResource(R.string.manage_week_count, count)
        Period.MONTH -> stringResource(R.string.manage_month_count, count)
    }

@Composable
private fun ManageItem.progress(): String {
    val reminder = routine.reminder
    if (pace == null) {
        return if (reminder is Reminder.Time) {
            stringResource(
                R.string.manage_time,
                reminder.time.format(DateTimeFormatter.ofPattern("H:mm", Locale.JAPAN)),
            )
        } else {
            stringResource(if (logged) R.string.manage_done else R.string.manage_pending)
        }
    }
    val format = if (period == Period.WEEK) R.string.manage_week_progress else R.string.manage_month_progress
    val text = stringResource(format, pace.actual, pace.adjustedTarget)
    return if (pace.status == PaceStatus.DONE) stringResource(R.string.manage_complete, text) else text
}

@Composable
internal fun PausedGroup(
    items: List<ManageItem>,
    onNavigate: (Any) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ManageLabel(stringResource(R.string.manage_paused), 15.sp, bold = true)
        for (item in items) {
            val freq =
                if (item.period ==
                    Period.DAY
                ) {
                    item.frequency()
                } else {
                    stringResource(R.string.manage_times, item.frequency())
                }
            val note = item.resume?.let { stringResource(R.string.manage_resume, freq, it.monthValue, it.dayOfMonth) }
            ItemName(
                item.routine,
                note ?: freq,
                Modifier
                    .fillMaxWidth()
                    .background(colors.track, RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button) {
                        onNavigate(
                            Edit(
                                item.routine.id.value
                                    .toString(),
                            ),
                        )
                    }.heightIn(min = 68.dp)
                    .padding(horizontal = 16.dp),
                paused = true,
            )
        }
    }
}

@Composable
internal fun ItemName(
    routine: Routine,
    note: String,
    modifier: Modifier = Modifier,
    paused: Boolean = false,
    noteColor: androidx.compose.ui.graphics.Color = LocalPacenoteColors.current.muted,
) {
    val colors = LocalPacenoteColors.current
    val pair = colors.pairs[routine.colorSlot]
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .sizeIn(40.dp, 40.dp)
                .clearAndSetSemantics {
                }.background(if (paused) colors.surface else pair.soft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (paused) {
                Image(painterResource(R.drawable.ic_pause), null, colorFilter = ColorFilter.tint(colors.muted))
            } else {
                val name = routine.name
                ManageLabel(name.substring(0, name.offsetByCodePoints(0, 1)), 15.sp, bold = true)
            }
        }
        Column {
            ManageLabel(routine.name, 15.sp, bold = true)
            ManageLabel(note, 12.sp, color = if (paused) colors.secondaryOnTrack else noteColor)
        }
    }
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .heightIn(min = 1.dp)
            .background(LocalPacenoteColors.current.track),
    )
}

@Composable
private fun Modifier.rowPosition(offset: Float): Modifier {
    var top by remember { mutableStateOf<Float?>(null) }
    val position = top?.let { animateFloatAsState(it + offset, if (offset == 0f) Motion.move() else snap()) }
    return zIndex(if (offset == 0f) 0f else 1f)
        .onPlaced { top = it.positionInParent().y }
        .graphicsLayer {
            translationY = if (offset != 0f) offset else (position?.value ?: 0f) - (top ?: 0f)
        }
}
