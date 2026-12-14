package io.github.caffelatte23.pacenote.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek

class MappingTest {
    private val id = "01912345-0000-7000-8000-000000000001"
    private val now = "2026-02-28T16:00:00Z"
    private val local = "2026-03-01T01:00+09:00"
    private val date = "2026-03-01"

    @Test
    fun preservesOffsetsDaysAndReminderModes() {
        val routine = RoutineEntity(id, "Walk", 0, 65, "off", null, "a", now, local, now, null)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY), routine.toCore().preferredDays)
        for (row in listOf(
            routine,
            routine.copy(reminderMode = "late", reminderTime = "07:00"),
            routine.copy(reminderMode = "time", reminderTime = "23:15"),
        )) {
            assertEquals(row, row.toCore().toEntity())
        }
        val log = LogEntity(id, id, date, local, "widget", now, now)
        assertEquals(log, log.toCore().toEntity())
        val target = TargetEntity(id, id, "month", 1, date, now, null)
        assertEquals(target, target.toCore().toEntity())
        val pause = PauseEntity(id, id, date, null, now, null)
        assertEquals(pause, pause.toCore().toEntity())
    }
}
