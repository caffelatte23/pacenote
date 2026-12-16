package io.github.caffelatte23.pacenote

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.caffelatte23.pacenote.core.Pace
import io.github.caffelatte23.pacenote.core.PaceStatus
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.summary
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
internal fun DetailProgress(
    state: DetailState,
    toggle: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    val today = state.today
    val logged = today in state.history.byDay
    val pace = state.pace
    Column(
        modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(26.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (pace != null) {
            ProgressSummary(pace, today)
        } else {
            Label(
                stringResource(
                    when {
                        state.target.period != Period.DAY -> R.string.manage_paused
                        logged -> R.string.manage_done
                        else -> R.string.manage_pending
                    },
                ),
                size = 18,
            )
        }
        WeekDots(state)
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .logButton { toggle(today) }
                .background(colors.accentStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Label(
                stringResource(if (logged) R.string.detail_cancel else R.string.detail_log),
                color = colors.accentForeground,
            )
        }
    }
}

@Composable
internal fun Period.currentLabel() =
    stringResource(
        when (this) {
            Period.DAY -> R.string.detail_today
            Period.WEEK -> R.string.now_week
            Period.MONTH -> R.string.now_month
        },
    )

@Composable
private fun ProgressSummary(
    pace: Pace,
    today: LocalDate,
) {
    val colors = LocalPacenoteColors.current
    val period = pace.target.period
    val description = stringResource(R.string.now_pace, pace.adjustedTarget, pace.actual, pace.expected)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier
                .sizeIn(minWidth = 92.dp, minHeight = 92.dp)
                .clearAndSetSemantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            ProgressCircle(
                (listOf(pace).summary(period).completionRate ?: 0.0).toFloat(),
                colors.pairs[pace.routine.colorSlot].strong,
                Modifier
                    .matchParentSize()
                    .padding(4.dp),
            )
            Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Label(pace.actual.toString(), size = 24)
                Label(stringResource(R.string.detail_goal, pace.adjustedTarget), size = 11, color = colors.muted)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Label(
                stringResource(R.string.detail_remaining, period.currentLabel(), period.remaining(today)),
                size = 12,
                color = colors.muted,
            )
            PaceBadge(pace.status)
            Label(
                when (pace.status) {
                    PaceStatus.DONE -> stringResource(R.string.detail_done, period.currentLabel())
                    PaceStatus.LATE -> stringResource(R.string.now_late_lead)
                    PaceStatus.ON_TRACK -> stringResource(R.string.now_ok_lead)
                },
                size = 13,
            )
        }
    }
}

@Composable
private fun WeekDots(state: DetailState) {
    val today = state.today
    val colors = LocalPacenoteColors.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val start = Period.WEEK.rangeContaining(today, LocalSettings.current.weekStart).start
        repeat(DayOfWeek.entries.size) { index ->
            val date = start.plusDays(index.toLong())
            val count =
                state.history.byDay[date]
                    .orEmpty()
                    .size
            val status =
                if (date > today) {
                    stringResource(R.string.detail_future)
                } else {
                    stringResource(R.string.manage_times, count.toString())
                }
            val description = stringResource(R.string.detail_dot, date.dayOfWeek.shortName(), status)
            Column(
                Modifier.clearAndSetSemantics {
                    contentDescription = description
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Label(date.dayOfWeek.shortName(), size = 11, color = colors.muted)
                val background =
                    when {
                        count > 0 -> colors.pairs[state.routine.colorSlot].soft
                        date >= today -> colors.surface
                        else -> colors.track
                    }
                val outline =
                    when {
                        date == today -> Modifier.border(2.dp, colors.ink, CircleShape)
                        date > today -> Modifier.border(1.dp, colors.track, CircleShape)
                        else -> Modifier
                    }
                Box(
                    Modifier
                        .sizeIn(minWidth = 28.dp, minHeight = 28.dp)
                        .background(background, CircleShape)
                        .then(outline),
                    contentAlignment = Alignment.Center,
                ) {
                    if (count > 0) Label(count.toString(), size = 12)
                }
            }
        }
    }
}

@Composable
internal fun PaceBadge(status: PaceStatus) {
    val colors = LocalPacenoteColors.current
    val (text, bg, fg) =
        when (status) {
            PaceStatus.DONE -> Triple(R.string.now_yes, colors.doneBg, colors.doneFg)
            PaceStatus.LATE -> Triple(R.string.now_slow, colors.lateBg, colors.lateFg)
            PaceStatus.ON_TRACK -> Triple(R.string.now_ok, colors.okBg, colors.okFg)
        }
    Label(
        stringResource(text),
        Modifier
            .background(animateColorAsState(bg, Motion.change()).value, CircleShape)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        size = 11,
        color = animateColorAsState(fg, Motion.change()).value,
    )
}
