package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

class PaceTest {
    private val id = UuidV7(UUID.fromString("018f1234-5678-7123-8123-0123456789ab"))
    private val first = LocalDate.parse("2026-06-01")
    private val created = first.atStartOfDay().atOffset(ZoneOffset.UTC)
    private val now = Instant.EPOCH
    private val routine = Routine(id, "walk", 0, emptySet(), Reminder.Off, "a", created, now)
    private val week = Target(id, id, Period.WEEK, 7, first, now)
    private val month = week.copy(period = Period.MONTH, targetCount = 3)
    private val log = Log(id, id, first, created, LogSource.APP, now)
    private val pause = Pause(id, id, first, null, now)
    private val monday = WeekStart.MONDAY

    @Test
    fun activeTodayExcludesPausedArchivedAndFutureRoutines() {
        assertEquals(true, routine.isActiveOn(first, emptyList()))
        assertEquals(false, routine.isActiveOn(first, listOf(pause)))
        assertEquals(false, routine.copy(archivedAt = now).isActiveOn(first, emptyList()))
        assertEquals(false, routine.isActiveOn(first.minusDays(1), emptyList()))
    }

    @Test
    fun startsMidMonthAndRoundsTwoPointFiveUp() {
        val late = routine.copy(createdAt = created.plusDays(15))
        val today = first.plusDays(15)
        val pace = requireNotNull(late.paceOn(today, monday, listOf(month.copy(targetCount = 5))))
        assertEquals(15, pace.activeDays)
        assertEquals(1, pace.elapsedDays)
        assertEquals(3, pace.adjustedTarget)
        assertEquals(0.2, pace.expected, 0.0)
        assertEquals(0, late.paceOn(today, monday, listOf(month), listOf(log))?.actual)
        assertEquals(1, late.paceOn(today, monday, listOf(month.copy(targetCount = 1)))?.adjustedTarget)
    }

    @Test
    fun overlappingPausesReduceDaysButKeepLogs() {
        val today = first.plusDays(3)
        val pauses =
            listOf(
                pause.copy(endOn = first.plusDays(1)),
                pause.copy(startOn = first.plusDays(1), endOn = first.plusDays(2)),
            )
        val done = log.copy(occurredOn = today)
        val logs = listOf(log, done, done.copy(deletedAt = now), done.copy(occurredOn = first.plusWeeks(1)))
        val pace = requireNotNull(routine.paceOn(today, monday, listOf(week), logs, pauses))
        assertEquals(4, pace.activeDays)
        assertEquals(1, pace.elapsedDays)
        assertEquals(4, pace.adjustedTarget)
        assertEquals(2, pace.actual)
        assertEquals(PaceStatus.ON_TRACK, pace.status)
    }

    @Test
    fun excludesDailyAndFullyPausedPeriods() {
        assertNull(routine.paceOn(first, monday, listOf(week), pauses = listOf(pause)))
        assertNull(routine.paceOn(first, monday, listOf(week.copy(period = Period.DAY, targetCount = 1))))
    }

    @Test
    fun latestEditAppliesFromStartOfWeek() {
        val next = first.plusWeeks(1)
        val change = week.copy(effectiveFrom = next, targetCount = 2, updatedAt = now.plusSeconds(1))
        val deleted = change.copy(targetCount = 3, updatedAt = now.plusSeconds(2), deletedAt = now.plusSeconds(3))
        val history = listOf(change, deleted, week.copy(effectiveFrom = next), week)
        assertEquals(7, routine.paceOn(next.minusDays(1), monday, history)?.adjustedTarget)
        val logs = listOf(log.copy(occurredOn = next), log.copy(occurredOn = next))
        assertEquals(PaceStatus.DONE, routine.paceOn(next, monday, history, logs)?.status)
    }

    @Test
    fun toleranceIncludesEqualityAfterOneLog() {
        for ((day, tolerance) in listOf(
            13 to LateTolerance.STRICT,
            16 to LateTolerance.NORMAL,
            20 to LateTolerance.LOOSE,
        )) {
            fun status(date: Int) =
                routine
                    .paceOn(
                        first.withDayOfMonth(date),
                        monday,
                        listOf(month),
                        listOf(log),
                        tolerance = tolerance,
                    )?.status
            assertEquals(PaceStatus.ON_TRACK, status(day - 1))
            assertEquals(PaceStatus.LATE, status(day))
        }
    }

    @Test
    fun ordersByRemainingCountPerActiveDayThenSortOrder() {
        fun pace(
            order: String,
            count: Int,
            period: Period,
        ) = requireNotNull(
            routine
                .copy(
                    sortOrder = order,
                ).paceOn(first, monday, listOf(week.copy(period = period, targetCount = count))),
        )
        val a = pace("a", 1, Period.WEEK)
        val b = pace("b", 1, Period.WEEK)
        val c = pace("c", 4, Period.MONTH)
        assertEquals(listOf(a, b, c), listOf(c, b, a).sortedByUrgency())
    }

    @Test
    fun remainingDaysIncludeTodayButSkipFuturePause() {
        val pauses = listOf(pause.copy(startOn = first.plusDays(5)))
        val pace = requireNotNull(routine.paceOn(first.plusDays(4), monday, listOf(week), pauses = pauses))
        assertEquals(5.0, pace.urgency)
        assertEquals(5, pace.adjustedTarget)
    }

    @Test
    fun pausedTodayKeepsPeriodResultsWithoutRanking() {
        val today = first.plusDays(2)
        val active = requireNotNull(routine.paceOn(today, monday, listOf(week)))
        for (end in listOf(today, null)) {
            val pauses = listOf(pause.copy(startOn = today, endOn = end))
            val paused = requireNotNull(routine.paceOn(today, monday, listOf(week), pauses = pauses))
            assertNull(paused.urgency)
            assertEquals(listOf(active), listOf(paused, active).sortedByUrgency())
        }
    }
}
