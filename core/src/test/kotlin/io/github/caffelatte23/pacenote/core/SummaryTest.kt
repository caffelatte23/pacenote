package io.github.caffelatte23.pacenote.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.UUID

class SummaryTest {
    private val id = UuidV7(UUID.fromString("018f1234-5678-7123-8123-0123456789ab"))
    private val other = UuidV7(UUID.fromString("018f1234-5678-7123-8123-0123456789ac"))
    private val first = LocalDate.parse("2024-01-01")
    private val created = first.atStartOfDay().atOffset(ZoneOffset.UTC)
    private val now = Instant.EPOCH
    private val routine = Routine(id, "walk", 0, emptySet(), Reminder.Late(LocalTime.of(8, 0)), "a", created, now)
    private val week = Target(id, id, Period.WEEK, 1, first, now)
    private val month = week.copy(period = Period.MONTH)
    private val log = Log(id, id, first, created, LogSource.APP, now)
    private val monday = WeekStart.MONDAY
    private val late = requireNotNull(routine.paceOn(first, monday, listOf(week.copy(targetCount = 7))))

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

    @ParameterizedTest
    @CsvSource(
        "WEEK, MONDAY, 2024-01-07",
        "WEEK, SUNDAY, 2024-01-13",
        "MONTH, MONDAY, 2024-01-31",
        "MONTH, MONDAY, 2024-02-29",
        "MONTH, MONDAY, 2024-04-30",
        "MONTH, MONDAY, 2025-02-28",
    )
    fun countsLogsOnEachSideOfPeriodEnd(
        period: Period,
        weekStart: WeekStart,
        last: LocalDate,
    ) {
        val next = last.plusDays(1)
        val targets = listOf(week.copy(period = period))
        val logs = listOf(log.copy(occurredOn = last), log.copy(occurredOn = next), log.copy(occurredOn = next))
        assertEquals(1, routine.paceOn(last, weekStart, targets, logs)?.actual)
        assertEquals(2, routine.paceOn(next, weekStart, targets, logs)?.actual)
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
