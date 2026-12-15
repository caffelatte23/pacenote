package io.github.caffelatte23.pacenote.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

fun deliverySlots(
    scheduled: LocalDateTime?,
    received: LocalDateTime,
): List<LocalDateTime> {
    if (scheduled == null || scheduled > received) return emptyList()
    val midnight = received.toLocalDate().atStartOfDay()
    return when {
        scheduled >= midnight -> listOf(scheduled)
        scheduled >= midnight.minusDays(1) -> listOf(scheduled, midnight)
        else -> listOf(midnight)
    }
}

data class DueReminders(
    val morning: Boolean,
    val timed: List<Routine>,
)

class ReminderSchedule(
    private val morning: LocalTime,
    private val routines: List<Routine>,
    private val targets: List<Target>,
    private val pauses: List<Pause>,
) {
    private fun slots(date: LocalDate) =
        routines.mapNotNull { routine ->
            val time = (routine.reminder as? Reminder.Time)?.time ?: return@mapNotNull null
            val period = routine.targetOn(date, targets)?.period ?: return@mapNotNull null
            val preferred = routine.preferredDays
            val eligible = period == Period.DAY || preferred.isEmpty() || date.dayOfWeek in preferred
            if (eligible && routine.isActiveOn(date, pauses)) {
                date.atTime(time) to routine
            } else {
                null
            }
        }

    fun next(
        now: LocalDateTime,
        pending: LocalDateTime? = null,
    ): LocalDateTime {
        if (pending != null && pending <= now) return pending
        val check = nextMorning(now, morning)
        val today = now.toLocalDate()
        return setOf(today, check.toLocalDate())
            .flatMap(::slots)
            .map { it.first }
            .filter { it > now }
            .minOrNull()
            ?.coerceAtMost(check) ?: check
    }

    fun due(
        scheduled: LocalDateTime,
        received: LocalDateTime,
        logs: List<Log>,
        weekStart: WeekStart,
    ): DueReminders {
        val date = scheduled.toLocalDate()
        val window = scheduled..received
        val timed =
            slots(date).filter { it.first in window }.map { it.second }.filter { routine ->
                if (routine.targetOn(date, targets)?.period == Period.DAY) {
                    logs.none { it.routineId == routine.id && it.occurredOn == date && it.deletedAt == null }
                } else {
                    routine.paceOn(date, weekStart, targets, logs, pauses)?.status != PaceStatus.DONE
                }
            }
        return DueReminders(date.atTime(morning) in window, timed)
    }
}
