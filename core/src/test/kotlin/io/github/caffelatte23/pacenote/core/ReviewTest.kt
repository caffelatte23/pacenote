package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneOffset

class ReviewTest : SummaryFixture() {
    private val next = first.plusWeeks(1)
    private val window = ReviewWindow(Period.WEEK, next.plusDays(3), monday, ZoneOffset.UTC)

    @Test
    fun strictToleranceMarksMidweekShortfallLate() {
        val strict = ReviewWindow(Period.WEEK, first.plusDays(2), monday, ZoneOffset.UTC, LateTolerance.STRICT)
        val review = strict.reviews(listOf(routine), listOf(week), emptyList(), emptyList()).last()
        assertEquals(PaceStatus.LATE, review.paces.single().status)
    }

    @Test
    fun changedGoalUsesPeriodEndAndAverageSkipsEmptyAndOngoingWeeks() {
        val targets = listOf(week, week.copy(effectiveFrom = next, targetCount = 2))
        val logs = listOf(log, log.copy(occurredOn = next))
        val reviews = window.reviews(listOf(routine), targets, logs, emptyList())
        assertEquals(12, reviews.size)
        assertEquals(window.recent.start, reviews.first().range.start)
        assertNull(reviews.first().summary.completionRate)
        assertEquals(1.0, reviews[10].summary.completionRate)
        assertEquals(0.5, reviews.last().summary.completionRate)
        assertEquals(1.0, reviews.pastAverage())
    }

    @Test
    fun archiveAtStartOfLocalMonthExcludesThatMonthAndLater() {
        val february = first.plusMonths(1)
        val zone = ZoneOffset.ofHours(9)
        val archived = routine.copy(archivedAt = february.atStartOfDay(zone).toInstant())
        val months = ReviewWindow(Period.MONTH, first.plusMonths(2), monday, zone)
        val reviews = months.reviews(listOf(archived), listOf(month), emptyList(), emptyList())
        assertEquals(6, reviews.size)
        assertEquals(listOf(0.0, null, null), reviews.takeLast(3).map { it.summary.completionRate })
        assertEquals(1, reviews[3].summary.gap)
        assertNull(reviews.takeLast(2).pastAverage())
    }
}
