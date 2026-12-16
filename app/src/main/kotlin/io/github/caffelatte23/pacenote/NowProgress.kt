package io.github.caffelatte23.pacenote

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.caffelatte23.pacenote.core.Pace
import io.github.caffelatte23.pacenote.core.PaceStatus
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.summary
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import io.github.caffelatte23.pacenote.theme.PacenoteFonts
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private object RingAngles {
    const val FULL_CIRCLE = 360f
    const val TOP_ANGLE = -90f
}

@androidx.compose.runtime.Composable
internal fun Heading(
    title: Int,
    modifier: Modifier = Modifier,
) {
    Label(stringResource(title), modifier.padding(top = 8.dp), size = 18)
}

@androidx.compose.runtime.Composable
internal fun Label(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 14,
    color: Color = LocalPacenoteColors.current.ink,
) {
    BasicText(
        text,
        modifier,
        style = TextStyle(color, size.sp, FontWeight.Bold, fontFamily = PacenoteFonts.zenMaruGothic),
    )
}

@androidx.compose.runtime.Composable
internal fun Period.remaining(today: LocalDate) =
    ChronoUnit.DAYS.between(today, rangeContaining(today, LocalSettings.current.weekStart).endInclusive) + 1

@androidx.compose.runtime.Composable
internal fun Ring(
    period: Period,
    paces: List<Pace>,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    val week = period == Period.WEEK
    val summary = paces.summary(period)
    Row(
        modifier
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ProgressCircle(
            (summary.completionRate ?: 0.0).toFloat(),
            if (week) colors.ringWeek else colors.ringMonth,
            Modifier.size(60.dp),
        )
        Column {
            Label(stringResource(if (week) R.string.now_week else R.string.now_month), size = 12)
            BasicText(
                stringResource(R.string.now_count, summary.completed, summary.total),
                style = TextStyle(colors.ink, 18.sp, FontWeight.ExtraBold, fontFamily = PacenoteFonts.nunito),
            )
            Label(stringResource(R.string.now_remaining, period.remaining(today)), size = 12, color = colors.muted)
        }
    }
}

@androidx.compose.runtime.Composable
internal fun PaceCard(
    pace: Pace,
    today: LocalDate,
    onDetail: () -> Unit,
    onLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    val pair = colors.pairs[pace.routine.colorSlot]
    val period = pace.target.period
    val days = period.remaining(today)
    val name = pace.routine.name
    val description = stringResource(R.string.now_log, name)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onDetail)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
            maxItemsInEachRow = if (LocalDensity.current.largeText) 2 else 4,
        ) {
            Box(Modifier.sizeIn(40.dp, 40.dp).background(pair.soft, CircleShape), contentAlignment = Alignment.Center) {
                Label(name.substring(0, name.offsetByCodePoints(0, 1)), Modifier.clearAndSetSemantics {}, size = 18)
            }
            Column(Modifier.weight(1f)) {
                Label(name, size = 17)
                val meta = if (period == Period.WEEK) R.string.now_weekly else R.string.now_monthly
                Label(stringResource(meta, pace.target.targetCount, days), size = 12, color = colors.muted)
            }
            Crossfade(pace.actual, Modifier.clearAndSetSemantics {}, Motion.change()) { count ->
                Label(
                    stringResource(R.string.now_count, count, pace.adjustedTarget),
                    size = 17,
                )
            }
            Box(
                Modifier
                    .logButton(onLog)
                    .background(pair.soft, CircleShape)
                    .clearAndSetSemantics { contentDescription = description }
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Label(stringResource(R.string.now_plus), size = 16)
            }
        }
        PaceBar(pace)
        PaceHint(pace, days)
    }
}

@androidx.compose.runtime.Composable
internal fun PaceBar(
    pace: Pace,
    modifier: Modifier = Modifier,
) {
    PaceBar(pace.adjustedTarget, pace.actual, pace.expected, pace.routine.colorSlot, modifier)
}

@androidx.compose.runtime.Composable
internal fun PaceBar(
    target: Int,
    actual: Int,
    expected: Double,
    slot: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    val description = stringResource(R.string.now_pace, target, actual, expected)
    val progress = animateFloatAsState(minOf(actual, target).toFloat() / target, Motion.move())
    Canvas(modifier.fillMaxWidth().height(16.dp).semantics { contentDescription = description }) {
        val marker = size.width * expected.toFloat() / target
        val width = 8.dp.toPx()
        val start = Offset(width / 2, center.y)
        drawLine(colors.track, start, Offset(size.width - start.x, center.y), width, StrokeCap.Round)
        if (progress.value > 0f) {
            val end = start.x + (size.width - width) * progress.value
            drawLine(colors.pairs[slot].strong, start, Offset(end, center.y), width, StrokeCap.Round)
        }
        drawLine(colors.ink, Offset(marker, 0f), Offset(marker, size.height), 2.dp.toPx())
    }
}

@androidx.compose.runtime.Composable
private fun PaceHint(
    pace: Pace,
    days: Long,
) {
    val colors = LocalPacenoteColors.current
    val late = pace.status == PaceStatus.LATE
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.Center) {
        Label(
            stringResource(if (late) R.string.now_slow else R.string.now_ok),
            Modifier
                .background(selectionColor(late, colors.lateBg, colors.okBg), CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            size = 12,
            color = selectionColor(late, colors.lateFg, colors.okFg),
        )
        Label(
            stringResource(R.string.now_hint, pace.adjustedTarget - pace.actual, days),
            Modifier
                .padding(vertical = 4.dp),
            size = 12,
            color = colors.muted,
        )
    }
}

@androidx.compose.runtime.Composable
internal fun ProgressCircle(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    track: Color = LocalPacenoteColors.current.track,
    strokeWidth: androidx.compose.ui.unit.Dp = 8.dp,
) {
    val sweep = animateFloatAsState(progress, Motion.move())
    Canvas(modifier) {
        val stroke = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round)
        drawCircle(track, style = stroke)
        drawArc(
            color,
            RingAngles.TOP_ANGLE,
            RingAngles.FULL_CIRCLE * sweep.value,
            false,
            style = stroke,
        )
    }
}
