package io.github.caffelatte23.pacenote

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun DetailCalendar(
    state: DetailState,
    toggle: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    val current = YearMonth.from(state.today)
    var month by remember(current) { mutableStateOf(current) }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val previous = month > YearMonth.from(state.created)
            val next = month < current
            Label(
                stringResource(R.string.detail_previous),
                Modifier
                    .clickable(role = Role.Button, enabled = previous) { month = month.minusMonths(1) }
                    .padding(14.dp),
                color = if (previous) colors.accentStrong else colors.muted,
            )
            Label(
                stringResource(R.string.detail_title, month.year, month.monthValue),
                Modifier.weight(1f, fill = false),
                size = 16,
            )
            Label(
                stringResource(R.string.detail_next),
                Modifier
                    .clickable(role = Role.Button, enabled = next) { month = month.plusMonths(1) }
                    .padding(14.dp),
                color = if (next) colors.accentStrong else colors.muted,
            )
        }
        Label(
            stringResource(R.string.detail_calendar),
            Modifier.padding(bottom = 8.dp),
            size = 12,
            color = colors.muted,
        )
        CalendarGrid(state, month, toggle)
    }
}

@Composable
private fun CalendarGrid(
    state: DetailState,
    month: YearMonth,
    toggle: (LocalDate) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val first = LocalSettings.current.weekStart.day
    val days = DayOfWeek.entries.map { first.plus(it.ordinal.toLong()) }
    val offset = days.indexOf(month.atDay(1).dayOfWeek)
    Column(
        Modifier
            .horizontalScroll(rememberScrollState())
            .background(colors.surface, RoundedCornerShape(24.dp))
            .padding(vertical = 14.dp, horizontal = 4.dp),
    ) {
        Row {
            days.forEach {
                Box(
                    Modifier.width(48.dp),
                    contentAlignment = Alignment.Center,
                ) { Label(it.shortName(), size = 12, color = colors.muted) }
            }
        }
        for (start in 1 - offset..month.lengthOfMonth() step days.size) {
            Row {
                repeat(days.size) { index ->
                    val number = start + index
                    if (month.isValidDay(number)) {
                        CalendarDay(state, month.atDay(number), toggle)
                    } else {
                        Spacer(
                            Modifier.width(48.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(
    state: DetailState,
    date: LocalDate,
    toggle: (LocalDate) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val count =
        state.history.byDay[date]
            .orEmpty()
            .size
    val enabled = date in state.created..state.today
    val status =
        when {
            date > state.today -> stringResource(R.string.detail_future)
            date < state.created -> stringResource(R.string.detail_before)
            count > 0 -> stringResource(R.string.detail_recorded, count)
            else -> stringResource(R.string.detail_add)
        }
    val description = stringResource(R.string.detail_date, date.monthValue, date.dayOfMonth, status)
    val outline = if (date == state.today) Modifier.border(2.dp, colors.ink, CircleShape) else Modifier
    val fill = if (count > 0) colors.pairs[state.routine.colorSlot].soft else colors.surface
    Box(
        Modifier
            .width(48.dp)
            .heightIn(min = 48.dp)
            .then(outline)
            .background(fill, CircleShape)
            .clickable(role = Role.Button, enabled = enabled) { toggle(date) }
            .clearAndSetSemantics {
                contentDescription = description
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Label(date.dayOfMonth.toString(), color = if (enabled) colors.ink else colors.muted)
            if (count > 0) Label(stringResource(R.string.now_check), size = 10)
        }
    }
}
