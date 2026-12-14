package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class RoutineTest {
    private val id = UuidV7(UUID.fromString("018f1234-5678-7123-8123-0123456789ab"))
    private val routine =
        Routine(
            id = id,
            name = "a".repeat(40),
            colorSlot = 0,
            preferredDays = emptySet(),
            reminder = Reminder.Off,
            sortOrder = "a",
            createdAt = Instant.EPOCH.atOffset(java.time.ZoneOffset.UTC),
            updatedAt = Instant.EPOCH,
        )

    @Test
    fun validatesNameAndColor() {
        routine.copy(colorSlot = 6)
        assertThrows(IllegalArgumentException::class.java) { routine.copy(name = "") }
        assertThrows(IllegalArgumentException::class.java) { routine.copy(name = routine.name + "a") }
        assertThrows(IllegalArgumentException::class.java) { routine.copy(colorSlot = -1) }
        assertThrows(IllegalArgumentException::class.java) { routine.copy(colorSlot = 7) }
    }

    @Test
    fun pauseCanBeOpenOrEndOnItsFirstDay() {
        val start = LocalDate.parse("2024-02-29")
        val pause = Pause(id, routine.id, start, null, Instant.EPOCH)
        pause.copy(endOn = start)
        assertThrows(IllegalArgumentException::class.java) { pause.copy(endOn = start.minusDays(1)) }
    }
}
