package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ReminderScheduleTest : SummaryFixture() {
    private val morning = LocalTime.parse("08:00")
    private val at = first.atTime(morning)
    private val timed = routine.copy(reminder = Reminder.Time(morning.minusMinutes(10)))
    private val day = week.copy(period = Period.DAY)
    private val later = timed.copy(id = other, reminder = Reminder.Time(morning.plusMinutes(15)))
    private val pair =
        ReminderSchedule(morning, listOf(timed, later), listOf(day, week.copy(routineId = other)), emptyList())

    @Test
    fun schedulesOneNextSlotAndCatchesUpThroughReceipt() {
        val start = at.minusMinutes(10)
        assertEquals(start, pair.next(at.minusHours(1)))
        assertEquals(at, pair.next(start))
        assertEquals(start, pair.next(at, pending = start))
        assertEquals(start, pair.next(at.minusHours(1), pending = at))
        assertEquals(at.plusMinutes(15), pair.next(at))
        assertEquals(start.plusDays(1), pair.next(at.plusMinutes(15)))
        val due = pair.due(start, at.plusMinutes(15), emptyList(), monday)
        assertTrue(due.morning)
        assertEquals(listOf(timed, later), due.timed)
        assertEquals(listOf(later), pair.due(at, at.plusMinutes(15), emptyList(), monday).timed)
    }

    @Test
    fun usesScheduledDateAcrossMidnight() {
        val evening = timed.copy(reminder = Reminder.Time(LocalTime.parse("23:55")))
        val schedule = ReminderSchedule(morning, listOf(evening), listOf(day), emptyList())
        val start = first.atTime(23, 55)
        val midnight = first.plusDays(1).atStartOfDay()
        assertEquals(listOf(start, midnight), deliverySlots(start, start.plusMinutes(20)))
        assertEquals(listOf(start), deliverySlots(start, start))
        assertEquals(listOf(midnight), deliverySlots(start.minusDays(1), midnight))
        assertTrue(deliverySlots(null, midnight).isEmpty())
        assertTrue(deliverySlots(midnight, start).isEmpty())
        val due = schedule.due(start, start.plusMinutes(20), listOf(log.copy(occurredOn = first.plusDays(1))), monday)
        assertEquals(listOf(evening), due.timed)
        assertEquals(false, due.morning)
    }

    @Test
    fun respectsDaysAndCompletion() {
        val wrongDay = timed.copy(preferredDays = setOf(first.plusDays(1).dayOfWeek))

        fun due(
            target: Target,
            item: Routine,
            logs: List<Log>,
        ) = ReminderSchedule(morning, listOf(item), listOf(target), emptyList())
            .due(at.minusHours(1), at, logs, monday)
            .timed
        assertEquals(listOf(wrongDay), due(day, wrongDay, listOf(log.copy(deletedAt = now))))
        for (target in listOf(day, week, month)) {
            assertEquals(listOf(timed), due(target, timed, emptyList()))
            assertTrue(due(target, timed, listOf(log)).isEmpty())
        }
        assertTrue(due(week, wrongDay, emptyList()).isEmpty())
        assertTrue(due(month, wrongDay, emptyList()).isEmpty())
        assertEquals(listOf(timed), due(week.copy(targetCount = 2), timed, listOf(log)))
    }

    @Test
    fun excludesUnavailableRoutines() {
        val items = listOf(routine, timed.copy(archivedAt = now), timed.copy(deletedAt = now), later)
        val schedule = ReminderSchedule(morning, items, listOf(day), emptyList())
        assertEquals(at, schedule.next(at.minusHours(1)))
        val paused = ReminderSchedule(morning, listOf(timed), listOf(day), listOf(Pause(id, id, first, first, now)))
        assertEquals(at, paused.next(at.minusHours(1)))
    }
}
