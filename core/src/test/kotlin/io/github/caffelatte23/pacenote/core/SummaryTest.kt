package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.UUID

abstract class SummaryFixture {
    protected val id = UuidV7(UUID.fromString("018f1234-5678-7123-8123-0123456789ab"))
    protected val other = UuidV7(UUID.fromString("018f1234-5678-7123-8123-0123456789ac"))
    protected val first = LocalDate.parse("2024-01-01")
    protected val created = first.atStartOfDay().atOffset(ZoneOffset.UTC)
    protected val now = Instant.EPOCH
    protected val routine = Routine(id, "walk", 0, emptySet(), Reminder.Late(LocalTime.of(8, 0)), "a", created, now)
    protected val week = Target(id, id, Period.WEEK, 1, first, now)
    protected val month = week.copy(period = Period.MONTH)
    protected val log = Log(id, id, first, created, LogSource.APP, now)
    protected val monday = WeekStart.MONDAY
    protected val late = requireNotNull(routine.paceOn(first, monday, listOf(week.copy(targetCount = 7))))
}

class SummaryTest : SummaryFixture() {
    @Test
    fun capsEachRoutineAndRoundsOnlyTheSum() {
        val today = first.plusDays(1)
        val a = routine.paceOn(today, monday, listOf(week), listOf(log, log))
        val b = routine.copy(id = other).paceOn(today, monday, listOf(week.copy(routineId = other)))
        val paces = listOfNotNull(a, b, routine.paceOn(today, monday, listOf(month)))
        assertEquals(PeriodSummary(1, 0, 0.5), paces.summary(Period.WEEK))
        assertEquals(PeriodSummary(1, -1, 1.0), listOfNotNull(a).summary(Period.WEEK))
    }

    @Test
    fun partialPauseKeepsProgressButSuppressesNotification() {
        val today = first.plusDays(2)
        val pause = Pause(id, id, today, today, now)
        val target = week.copy(targetCount = 7)
        val pace = routine.paceOn(today, monday, listOf(target), listOf(log), listOf(pause))
        val removed = routine.copy(deletedAt = now).paceOn(today, monday, listOf(target))
        assertEquals(PeriodSummary(1, 1, 1.0 / 6), listOfNotNull(removed, pace).summary(Period.WEEK))
        assertEquals(emptyList<Routine>(), listOfNotNull(pace).morningReminders(today, emptyMap()))
    }

    @Test
    fun previousLeapMonthUsesItsOwnTargetAndLastDay() {
        val march = first.plusMonths(2)
        val history = listOf(month, month.copy(effectiveFrom = march, targetCount = 3))
        val logs = listOf(log.copy(occurredOn = march))
        val previous = routine.paceOn(march.minusDays(1), monday, history, logs)
        assertEquals(PeriodSummary(0, 1, 0.0), listOfNotNull(previous).summary(Period.MONTH))
        assertEquals(PeriodSummary(0, 0, null), listOfNotNull(previous).summary(Period.WEEK))
    }

    @Test
    fun midweekIncreasePreservesPreviousCompletionAndStreak() {
        val next = first.plusWeeks(1)
        val today = next.plusDays(3)
        val edit = today.atStartOfDay(ZoneOffset.UTC).toInstant()
        val history = listOf(week, week.copy(effectiveFrom = next, targetCount = 2, updatedAt = edit))
        val logs = listOf(log, log.copy(occurredOn = next))
        val previous = routine.paceOn(next.minusDays(1), monday, history, logs)
        val current = routine.paceOn(next, monday, history, logs)
        assertEquals(PeriodSummary(1, 0, 1.0), listOfNotNull(previous).summary(Period.WEEK))
        assertEquals(PeriodSummary(1, -1, 0.5), listOfNotNull(current).summary(Period.WEEK))
        assertEquals(1, routine.streakOn(next, monday, history, logs))
        assertEquals(2, routine.streakOn(today, monday, history, logs + log.copy(occurredOn = today)))
    }

    @Test
    fun streakSkipsPausedWeekAndCountsOnlyCompletedCurrentWeek() {
        val today = first.plusWeeks(3)
        val pauses = listOf(Pause(id, id, first.plusWeeks(2), today.minusDays(1), now))
        val logs = listOf(log.copy(occurredOn = first.plusWeeks(1)))
        val done = logs + log.copy(occurredOn = today)
        assertEquals(1, routine.streakOn(today, monday, listOf(week), logs, pauses))
        assertEquals(2, routine.streakOn(today, monday, listOf(week), done, pauses))
        assertEquals(1, routine.streakOn(today, monday, listOf(week), done))
    }

    @Test
    fun streakStopsAtPeriodChangeAndExcludesDaily() {
        val next = first.plusMonths(1)
        val logs = listOf(log.copy(occurredOn = next.minusDays(1)), log.copy(occurredOn = next))
        val change = month.copy(effectiveFrom = next)
        assertEquals(1, routine.streakOn(next, monday, listOf(week, change), logs))
        assertEquals(0, routine.streakOn(next, monday, listOf(change.copy(period = Period.DAY)), logs))
        assertEquals(2, routine.streakOn(next, monday, listOf(month), logs))
    }

    @Test
    fun cooldownIsPerRoutineButDeliveryIsOncePerDay() {
        val second = routine.copy(id = other)
        val paces = listOf(late, late.copy(routine = second))
        assertEquals(listOf(second), paces.morningReminders(first, mapOf(id to first.minusDays(1))))
        assertEquals(listOf(routine, second), paces.morningReminders(first, mapOf(id to first.minusDays(2))))
        assertEquals(emptyList<Routine>(), paces.morningReminders(first, mapOf(other to first)))
    }

    @Test
    fun preferredWeekdayOverridesYesterdayOnlyForEligibleLateRoutines() {
        val preferred = routine.copy(preferredDays = setOf(first.dayOfWeek))
        val paces = listOf(late.copy(routine = preferred))
        assertEquals(listOf(preferred), paces.morningReminders(first, mapOf(id to first.minusDays(1))))
        assertEquals(emptyList<Routine>(), paces.morningReminders(first.plusDays(1), emptyMap()))
        val excluded =
            listOf(
                late.copy(routine = routine.copy(reminder = Reminder.Off)),
                late.copy(routine = routine.copy(archivedAt = now)),
                late.copy(routine = routine.copy(deletedAt = now)),
                late.copy(status = PaceStatus.ON_TRACK),
                late.copy(urgency = null),
            )
        assertEquals(emptyList<Routine>(), excluded.morningReminders(first, emptyMap()))
    }
}

@RunWith(Parameterized::class)
class PeriodEndTest(
    private val period: Period,
    private val weekStart: WeekStart,
    private val last: LocalDate,
) : SummaryFixture() {
    @Test
    fun countsLogsOnEachSideOfPeriodEnd() {
        val next = last.plusDays(1)
        val targets = listOf(week.copy(period = period))
        val logs = listOf(log.copy(occurredOn = last), log.copy(occurredOn = next), log.copy(occurredOn = next))
        assertEquals(1, routine.paceOn(last, weekStart, targets, logs)?.actual)
        assertEquals(2, routine.paceOn(next, weekStart, targets, logs)?.actual)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}, {1}, {2}")
        fun cases() =
            listOf(
                arrayOf<Any>(Period.WEEK, WeekStart.MONDAY, LocalDate.parse("2024-01-07")),
                arrayOf<Any>(Period.WEEK, WeekStart.SUNDAY, LocalDate.parse("2024-01-13")),
                arrayOf<Any>(Period.MONTH, WeekStart.MONDAY, LocalDate.parse("2024-01-31")),
                arrayOf<Any>(Period.MONTH, WeekStart.MONDAY, LocalDate.parse("2024-02-29")),
                arrayOf<Any>(Period.MONTH, WeekStart.MONDAY, LocalDate.parse("2024-04-30")),
                arrayOf<Any>(Period.MONTH, WeekStart.MONDAY, LocalDate.parse("2025-02-28")),
            )
    }
}
