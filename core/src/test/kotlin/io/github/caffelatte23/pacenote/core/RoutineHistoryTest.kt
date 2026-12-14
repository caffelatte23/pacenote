package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertEquals
import org.junit.Test

class RoutineHistoryTest : SummaryFixture() {
    @Test fun countsFinishedWeeksOnlyAndKeepsAllLiveLogs() {
        val today = first.plusWeeks(10)
        val logs =
            listOf(
                log,
                log.copy(recordedAt = created.plusHours(1)),
                log.copy(occurredOn = today),
                log.copy(deletedAt = now),
                log.copy(routineId = other),
            )
        val pause = Pause(id, id, first.plusWeeks(1), first.plusDays(13), now)
        val history = routine.historyOn(today, monday, listOf(week), logs, listOf(pause))
        assertEquals(9, history.recent.size)
        assertEquals(1, history.achieved)
        assertEquals(9, history.finished)
        assertEquals(1, history.streak)
        assertEquals(3, history.total)
        assertEquals(logs[1], history.latestOn(first))
    }

    @Test fun skipsOtherFrequenciesAndPausedDays() {
        val daily = week.copy(period = Period.DAY, effectiveFrom = first.plusDays(1))
        val pause = Pause(id, id, first.plusDays(2), first.plusDays(2), now)
        val history =
            routine.historyOn(
                first.plusDays(3),
                monday,
                listOf(week, daily),
                listOf(log.copy(occurredOn = first.plusDays(1))),
                listOf(pause),
            )
        assertEquals(1, history.achieved)
        assertEquals(1, history.finished)
        assertEquals(0, history.streak)
    }

    @Test fun monthlyChartUsesSixMonthsAndHistoricalGoals() {
        val today = first.plusMonths(7)
        val history =
            routine.historyOn(
                today,
                monday,
                listOf(month, month.copy(targetCount = 3, effectiveFrom = today)),
                emptyList(),
            )
        assertEquals(listOf(1, 1, 1, 1, 1, 3), history.recent.map { it.goal })
        assertEquals(7, history.finished)
    }
}
