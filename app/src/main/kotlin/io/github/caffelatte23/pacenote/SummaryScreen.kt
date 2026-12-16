package io.github.caffelatte23.pacenote

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.caffelatte23.pacenote.core.Pace
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Review
import io.github.caffelatte23.pacenote.core.ReviewWindow
import io.github.caffelatte23.pacenote.core.UuidV7
import io.github.caffelatte23.pacenote.data.PacenoteRepository
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId

private const val REFRESH = 30000L

@Composable
internal fun SummaryScreen(
    onDetail: (UuidV7) -> Unit,
    modifier: Modifier = Modifier,
) {
    val repository = (LocalContext.current.applicationContext as PacenoteApplication).container.repository
    SummaryContent(repository::observeReviews, onDetail, modifier)
}

@Composable
internal fun SummaryContent(
    load: (ReviewWindow, IntProgression) -> Flow<List<Review>>,
    onDetail: (UuidV7) -> Unit,
    modifier: Modifier = Modifier,
) {
    var period by rememberSaveable { mutableStateOf(Period.WEEK) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val clock by produceState(LocalDate.now() to ZoneId.systemDefault()) {
        while (true) {
            delay(REFRESH)
            value = LocalDate.now() to ZoneId.systemDefault()
        }
    }
    val settings = LocalSettings.current
    val window =
        remember(period, clock, settings) {
            ReviewWindow(period, clock.first, settings.weekStart, clock.second, settings.tolerance)
        }
    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        SummaryHeader(period) {
            period = it
            offset = 0
        }
        val page =
            key(window) {
                val history by remember { load(window, window.offsets) }.collectAsStateWithLifecycle(null)
                history?.let { recent ->
                    val selected = offset
                    val review =
                        recent.getOrNull(recent.lastIndex - selected) ?: key(selected) {
                            val older by remember { load(window, selected..selected) }.collectAsStateWithLifecycle(null)
                            older?.single()
                        }
                    review?.let { SummaryPage(window, selected, it, recent) }
                }
            }
        SummaryPages(page, onDetail) { offset = (offset + it).coerceAtLeast(0) }
    }
}

private data class SummaryPage(
    val window: ReviewWindow,
    val offset: Int,
    val review: Review,
    val recent: List<Review>,
)

@Composable
private fun SummaryPages(
    page: SummaryPage?,
    onDetail: (UuidV7) -> Unit,
    onMove: (Int) -> Unit,
) {
    var last by remember { mutableStateOf<SummaryPage?>(null) }
    if (page != null) SideEffect { last = page }
    val visible = page ?: last ?: return
    AnimatedContent(
        targetState = visible,
        contentKey = { it.window.period to it.offset },
        transitionSpec = {
            val samePeriod = initialState.window.period == targetState.window.period
            val enter = if (samePeriod) fadeIn(Motion.change()) else Motion.enter()
            (enter togetherWith Motion.exit()).using(null)
        },
    ) { shown ->
        SummaryList(shown, shown == page, onDetail, onMove)
    }
}

private fun PacenoteRepository.observeReviews(
    window: ReviewWindow,
    periods: IntProgression,
) = observe(if (periods == window.offsets) window.recent else window.range(periods.first))
    .map { window.reviews(it.routines, it.targets, it.logs, it.pauses, periods) }
    .flowOn(Dispatchers.Default)

@Composable
private fun SummaryHeader(
    period: Period,
    onSelect: (Period) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Label(stringResource(R.string.summary), Modifier.padding(top = 6.dp), size = 26)
        PeriodSelector(
            listOf(Period.WEEK, Period.MONTH),
            period,
            Role.Tab,
            onSelect,
            Modifier.width(IntrinsicSize.Max),
        ) { item, chosen ->
            Label(
                stringResource(if (item == Period.WEEK) R.string.manage_week else R.string.manage_month),
                color = selectionColor(chosen, colors.ink, colors.muted),
            )
        }
    }
}

@Composable
private fun SummaryList(
    page: SummaryPage,
    active: Boolean,
    onDetail: (UuidV7) -> Unit,
    onMove: (Int) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val window = page.window
    val review = page.review
    val current = window.today in review.range
    val modifier = if (active) Modifier else Modifier.clearAndSetSemantics {}
    LazyColumn(modifier, userScrollEnabled = active) {
        item {
            SummaryCard(window, review, current, active, onMove)
            if (review.paces.isNotEmpty()) {
                Label(
                    stringResource(R.string.summary_each),
                    Modifier.padding(top = 22.dp, bottom = 10.dp),
                    size = 15,
                )
            }
        }
        itemsIndexed(review.paces) { index, pace ->
            val top = if (index == 0) 24.dp else 0.dp
            val bottom = if (index == review.paces.lastIndex) 24.dp else 0.dp
            Column(
                Modifier
                    .background(colors.surface, RoundedCornerShape(top, top, bottom, bottom))
                    .clickable(enabled = active, role = Role.Button) { onDetail(pace.routine.id) }
                    .padding(horizontal = 18.dp),
            ) {
                if (index > 0) Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.track))
                ReviewRow(pace)
            }
        }
        item {
            if (review.paces.isNotEmpty()) {
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.size(3.dp, 12.dp).background(colors.ink))
                    Label(
                        stringResource(if (current) R.string.summary_marker else R.string.summary_final),
                        Modifier.padding(start = 6.dp),
                        size = 11,
                        color = colors.muted,
                    )
                }
            }
            SummaryTrend(window.period, page.recent)
        }
    }
}

@Composable
private fun ReviewRow(pace: Pace) {
    val colors = LocalPacenoteColors.current
    Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.Center,
            maxItemsInEachRow = if (LocalDensity.current.largeText) 1 else 3,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(10.dp).background(colors.pairs[pace.routine.colorSlot].strong, CircleShape))
                Label(pace.routine.name, Modifier.padding(start = 10.dp), size = 15)
            }
            PaceBadge(pace.status)
            Label(
                stringResource(R.string.now_count, pace.actual, pace.adjustedTarget),
                Modifier.clearAndSetSemantics {},
                size = 15,
            )
        }
        PaceBar(pace)
    }
}
