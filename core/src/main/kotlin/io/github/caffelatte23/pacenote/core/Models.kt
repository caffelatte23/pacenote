package io.github.caffelatte23.pacenote.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.util.UUID

private const val VERSION = 7
private const val VARIANT = 2
private val NameLengths = 1..40
private val ColorSlots = 0..6

@JvmInline
value class UuidV7(
    val value: UUID,
) {
    init {
        require(value.version() == VERSION && value.variant() == VARIANT)
    }
}

sealed interface Reminder {
    data object Off : Reminder

    data class Late(
        val time: LocalTime,
    ) : Reminder

    data class Time(
        val time: LocalTime,
    ) : Reminder
}

fun isValidRoutineName(name: String): Boolean = name.isNotBlank() && name.codePointCount(0, name.length) in NameLengths

data class Routine(
    val id: UuidV7,
    val name: String,
    val colorSlot: Int,
    val preferredDays: Set<DayOfWeek>,
    val reminder: Reminder,
    val sortOrder: String,
    val createdAt: OffsetDateTime,
    val updatedAt: Instant,
    val archivedAt: Instant? = null,
    val deletedAt: Instant? = null,
) {
    init {
        require(isValidRoutineName(name))
        require(colorSlot in ColorSlots)
    }
}

data class Target(
    val id: UuidV7,
    val routineId: UuidV7,
    val period: Period,
    val targetCount: Int,
    val effectiveFrom: LocalDate,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
) {
    init {
        require(targetCount in 1..period.maxCount)
    }
}

enum class LogSource { APP, WIDGET, WATCH, HEALTH }

data class Log(
    val id: UuidV7,
    val routineId: UuidV7,
    val occurredOn: LocalDate,
    val recordedAt: OffsetDateTime,
    val source: LogSource,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
)

data class Pause(
    val id: UuidV7,
    val routineId: UuidV7,
    val startOn: LocalDate,
    val endOn: LocalDate?,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
) {
    init {
        require(endOn == null || endOn >= startOn)
    }
}
