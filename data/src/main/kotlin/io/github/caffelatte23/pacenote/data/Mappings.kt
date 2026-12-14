package io.github.caffelatte23.pacenote.data

import io.github.caffelatte23.pacenote.core.Log
import io.github.caffelatte23.pacenote.core.LogSource
import io.github.caffelatte23.pacenote.core.Pause
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.Routine
import io.github.caffelatte23.pacenote.core.Target
import io.github.caffelatte23.pacenote.core.UuidV7
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.util.UUID

private fun String.uuid() = UuidV7(UUID.fromString(this))

private val DayOfWeek.bit get() = 1 shl (value - 1)

internal fun Routine.toEntity(): RoutineEntity {
    val (mode, time) =
        when (val r = reminder) {
            Reminder.Off -> "off" to null
            is Reminder.Late -> "late" to r.time
            is Reminder.Time -> "time" to r.time
        }
    require(time == null || (time.second == 0 && time.nano == 0))
    return RoutineEntity(
        id.value.toString(),
        name,
        colorSlot,
        preferredDays.sumOf { it.bit },
        mode,
        time?.toString(),
        sortOrder,
        archivedAt?.toString(),
        createdAt.toString(),
        updatedAt.toString(),
        deletedAt?.toString(),
    )
}

internal fun RoutineEntity.toCore() =
    Routine(
        id.uuid(),
        name,
        colorSlot,
        DayOfWeek.entries.filterTo(mutableSetOf()) { preferredDays and it.bit != 0 },
        when (reminderMode) {
            "off" -> Reminder.Off
            "late" -> Reminder.Late(LocalTime.parse(requireNotNull(reminderTime)))
            "time" -> Reminder.Time(LocalTime.parse(requireNotNull(reminderTime)))
            else -> error("Unknown reminder mode $reminderMode")
        },
        sortOrder,
        OffsetDateTime.parse(createdAt),
        Instant.parse(updatedAt),
        archivedAt?.let(Instant::parse),
        deletedAt?.let(Instant::parse),
    )

internal fun Target.toEntity() =
    TargetEntity(
        id.value.toString(),
        routineId.value.toString(),
        period.name.lowercase(),
        targetCount,
        effectiveFrom.toString(),
        updatedAt.toString(),
        deletedAt?.toString(),
    )

internal fun TargetEntity.toCore() =
    Target(
        id.uuid(),
        routineId.uuid(),
        Period.valueOf(period.uppercase()),
        targetCount,
        LocalDate.parse(effectiveFrom),
        Instant.parse(updatedAt),
        deletedAt?.let(Instant::parse),
    )

internal fun Log.toEntity() =
    LogEntity(
        id.value.toString(),
        routineId.value.toString(),
        occurredOn.toString(),
        recordedAt.toString(),
        source.name.lowercase(),
        updatedAt.toString(),
        deletedAt?.toString(),
    )

internal fun LogEntity.toCore() =
    Log(
        id.uuid(),
        routineId.uuid(),
        LocalDate.parse(occurredOn),
        OffsetDateTime.parse(recordedAt),
        LogSource.valueOf(source.uppercase()),
        Instant.parse(updatedAt),
        deletedAt?.let(Instant::parse),
    )

internal fun Pause.toEntity() =
    PauseEntity(
        id.value.toString(),
        routineId.value.toString(),
        startOn.toString(),
        endOn?.toString(),
        updatedAt.toString(),
        deletedAt?.toString(),
    )

internal fun PauseEntity.toCore() =
    Pause(
        id.uuid(),
        routineId.uuid(),
        LocalDate.parse(startOn),
        endOn?.let(LocalDate::parse),
        Instant.parse(updatedAt),
        deletedAt?.let(Instant::parse),
    )
