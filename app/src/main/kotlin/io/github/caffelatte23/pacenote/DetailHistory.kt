package io.github.caffelatte23.pacenote

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.PeriodResult
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors

@Composable
internal fun DetailHistory(
    state: DetailState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    val history = state.history
    val period = state.target.period
    val unit =
        stringResource(
            when (period) {
                Period.DAY -> R.string.detail_day_unit
                Period.WEEK -> R.string.manage_week
                Period.MONTH -> R.string.detail_month_unit
            },
        )
    Column(modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading(R.string.detail_history)
        Row(
            Modifier
                .fillMaxWidth()
                .testTag("historyStats")
                .background(colors.surface, RoundedCornerShape(24.dp))
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Statistic(
                stringResource(R.string.detail_ratio, history.achieved, history.finished, unit),
                R.string.detail_achieved,
                Modifier.weight(1f),
            )
            if (period != Period.DAY) {
                Statistic(
                    stringResource(R.string.detail_number, history.streak, unit),
                    R.string.detail_streak,
                    Modifier.weight(1f),
                )
            }
            Statistic(
                stringResource(R.string.manage_times, history.total.toString()),
                R.string.detail_total,
                Modifier.weight(1f),
            )
        }
        Trend(state)
    }
}

@Composable
private fun Statistic(
    value: String,
    title: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Label(value, size = 18)
        Label(stringResource(title), size = 12, color = LocalPacenoteColors.current.muted)
    }
}

@Composable
private fun Trend(state: DetailState) {
    val colors = LocalPacenoteColors.current
    val pair = colors.pairs[state.routine.colorSlot]
    val recent = state.history.recent
    val period = state.target.period
    val peak = maxOf(state.target.targetCount, recent.maxOfOrNull { it.count } ?: 0)
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(24.dp))
            .padding(12.dp),
    ) {
        Label(stringResource(R.string.detail_target, state.target.targetCount), size = 12, color = colors.muted)
        val large = LocalDensity.current.largeText
        Row(
            if (large) Modifier.horizontalScroll(rememberScrollState()) else Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            recent.forEachIndexed { index, item ->
                val date = item.start
                val current = index == recent.lastIndex
                val previousMonth = recent.getOrNull(index - 1)?.start?.month
                val title = period.chartLabel(date, current, previousMonth)
                val description = item.description()
                val color =
                    when {
                        current -> colors.history
                        item.achieved -> pair.strong
                        else -> pair.soft
                    }
                Column(
                    (if (large) Modifier.widthIn(min = 64.dp) else Modifier.weight(1f))
                        .clearAndSetSemantics { contentDescription = description },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val value =
                        when {
                            item.goal == null -> stringResource(R.string.detail_excluded)
                            item.achieved -> stringResource(R.string.detail_checked, item.count)
                            else -> item.count.toString()
                        }
                    Label(value, size = 11)
                    Spacer(
                        Modifier
                            .padding(vertical = 4.dp)
                            .width(18.dp)
                            .height(maxOf(3.dp, 80.dp * item.count / peak))
                            .background(color, RoundedCornerShape(5.dp)),
                    )
                    Label(title, size = 10, color = colors.muted)
                }
            }
        }
    }
}

@Composable
private fun Period.chartLabel(
    date: java.time.LocalDate,
    current: Boolean,
    previousMonth: java.time.Month?,
): String =
    when {
        current -> {
            currentLabel()
        }

        this == Period.MONTH -> {
            stringResource(R.string.detail_short_month, date.monthValue)
        }

        previousMonth != date.month -> {
            stringResource(R.string.detail_short_date, date.monthValue, date.dayOfMonth)
        }

        else -> {
            date.dayOfMonth.toString()
        }
    }

@Composable
private fun PeriodResult.description(): String {
    val result =
        when {
            goal == null -> stringResource(R.string.detail_excluded)
            achieved -> stringResource(R.string.now_yes)
            else -> stringResource(R.string.now_no)
        }
    return stringResource(R.string.detail_bar, start.monthValue, start.dayOfMonth, count, result)
}
