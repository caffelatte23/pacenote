package io.github.caffelatte23.pacenote

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Review
import io.github.caffelatte23.pacenote.core.ReviewWindow
import io.github.caffelatte23.pacenote.core.pastAverage
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import kotlin.math.roundToInt

private const val PERCENT = 100
private const val STRIDE = 4

@Composable
private fun Period.tone(): Color {
    val colors = LocalPacenoteColors.current
    return if (this == Period.WEEK) colors.ringWeek else colors.ringMonth
}

@Composable
private fun Review.title(period: Period): String {
    val start = range.start
    val end = range.endInclusive
    return when {
        period == Period.MONTH -> {
            stringResource(R.string.detail_title, start.year, start.monthValue)
        }

        start.month == end.month -> {
            stringResource(
                R.string.summary_week,
                start.monthValue,
                start.dayOfMonth,
                end.dayOfMonth,
            )
        }

        else -> {
            stringResource(
                R.string.summary_cross,
                start.monthValue,
                start.dayOfMonth,
                end.monthValue,
                end.dayOfMonth,
            )
        }
    }
}

@Composable
internal fun SummaryCard(
    window: ReviewWindow,
    review: Review,
    current: Boolean,
    onMove: (Int) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val summary = review.summary
    Column(
        Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(28.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Arrow(true, true) { onMove(1) }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Label(
                    review.title(window.period),
                    Modifier.background(colors.bg, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
                    size = 12,
                    color = colors.muted,
                )
            }
            Arrow(false, !current) { onMove(-1) }
        }
        if (summary.total == 0) {
            Label(stringResource(R.string.summary_empty))
        } else {
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                SummaryRing(review, window.period)
                Column(Modifier.weight(1f).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val behind = summary.gap > 0
                    Label(
                        if (behind) {
                            stringResource(
                                R.string.summary_gap,
                                summary.gap,
                            )
                        } else {
                            stringResource(R.string.summary_ok)
                        },
                        size = 17,
                    )
                    if (current) {
                        val message =
                            if (behind) {
                                stringResource(R.string.summary_catch, window.period.remaining(window.today))
                            } else {
                                stringResource(R.string.summary_keep)
                            }
                        Label(message, size = 13, color = colors.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun Arrow(
    previous: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val description = stringResource(if (previous) R.string.summary_previous else R.string.summary_next)
    Box(
        Modifier.size(48.dp).clickable(enabled, role = Role.Button, onClick = onClick).semantics {
            contentDescription =
                description
        },
        contentAlignment = Alignment.Center,
    ) {
        Label(
            stringResource(
                if (previous) R.string.summary_left else R.string.summary_right,
            ),
            Modifier.clearAndSetSemantics {
            },
            size = 18,
            color = if (enabled) colors.ink else colors.muted,
        )
    }
}

@Composable
internal fun SummaryTrend(
    period: Period,
    recent: List<Review>,
) {
    val colors = LocalPacenoteColors.current
    val week = period == Period.WEEK
    Column {
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Label(stringResource(if (week) R.string.summary_weeks else R.string.summary_months), size = 15)
            recent.pastAverage()?.let {
                Label(
                    stringResource(R.string.summary_average, (it * PERCENT).roundToInt()),
                    size = 12,
                    color = colors.muted,
                )
            }
        }
        Column(Modifier.padding(bottom = 20.dp).background(colors.surface, RoundedCornerShape(24.dp)).padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth().height(110.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                recent.forEachIndexed { index, review ->
                    TrendBar(review, period, index == recent.lastIndex, Modifier.weight(1f))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                recent.forEachIndexed { index, review ->
                    val start = review.range.start
                    val label =
                        when {
                            index == recent.lastIndex -> {
                                period.currentLabel()
                            }

                            !week -> {
                                stringResource(R.string.detail_short_month, start.monthValue)
                            }

                            index % STRIDE == 0 -> {
                                stringResource(
                                    R.string.detail_short_date,
                                    start.monthValue,
                                    start.dayOfMonth,
                                )
                            }

                            else -> {
                                null
                            }
                        }
                    val cell = Modifier.weight(1f, fill = false).clearAndSetSemantics {}
                    if (label != null) Label(label, cell, size = 11, color = colors.muted)
                }
            }
        }
    }
}

@Composable
private fun SummaryRing(
    review: Review,
    period: Period,
) {
    val colors = LocalPacenoteColors.current
    val summary = review.summary
    val description = stringResource(R.string.summary_count, summary.total, summary.completed)
    Box(
        Modifier.sizeIn(minWidth = 112.dp, minHeight = 112.dp).clearAndSetSemantics {
            contentDescription =
                description
        },
        contentAlignment = Alignment.Center,
    ) {
        ProgressCircle(
            requireNotNull(summary.completionRate).toFloat(),
            period.tone(),
            Modifier.matchParentSize().padding(8.dp),
        )
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label(summary.completed.toString(), size = 28)
            Label(stringResource(R.string.detail_goal, summary.total), size = 11, color = colors.muted)
        }
    }
}

@Composable
private fun TrendBar(
    review: Review,
    period: Period,
    current: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    val rate = review.summary.completionRate
    val result =
        if (rate == null) {
            stringResource(R.string.detail_excluded)
        } else {
            stringResource(R.string.summary_rate, (rate * PERCENT).roundToInt())
        }
    val text = stringResource(R.string.summary_bar, review.title(period), result)
    val description = if (current) stringResource(R.string.summary_current, text) else text
    val tone = if (current) colors.extras?.histCurrent ?: colors.accentSoft else period.tone()
    Box(
        modifier.clearAndSetSemantics {
            contentDescription = description
        },
        contentAlignment = Alignment.Center,
    ) {
        if (rate == null) {
            Label(stringResource(R.string.summary_missing), size = 11, color = colors.muted)
        } else {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .height(
                        maxOf(6.dp, 110.dp * rate.toFloat()),
                    ).background(tone, RoundedCornerShape(8.dp)),
            )
        }
    }
}
