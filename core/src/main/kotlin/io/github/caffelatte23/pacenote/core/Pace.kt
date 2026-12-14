package io.github.caffelatte23.pacenote.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import kotlin.math.roundToInt

private const val STRICTNESS = 0.3
private const val DEFAULT = 0.6

enum class LateTolerance(
    val threshold: Double,
) {
    STRICT(STRICTNESS),
    NORMAL(DEFAULT),
    LOOSE(1.0),
}

enum class PaceStatus { DONE, LATE, ON_TRACK }

data class Pace(
    val routine: Routine,
    val target: Target,
    val activeDays: Int,
    val elapsedDays: Int,
    val adjustedTarget: Int,
    val actual: Int,
    val status: PaceStatus,
    val urgency: Double?,
) {
    val expected: Double get() = adjustedTarget.toDouble() * elapsedDays / activeDays
}

fun Iterable<Pace>.sortedByUrgency(): List<Pace> =
    filter { it.urgency != null }.sortedWith(compareByDescending<Pace> { it.urgency }.thenBy { it.routine.sortOrder })

fun Routine.targetOn(
    date: LocalDate,
    targets: List<Target>,
): Target? =
    targets
        .filter { it.routineId == id && it.deletedAt == null && it.effectiveFrom <= date }
        .maxWithOrNull(compareBy(Target::effectiveFrom, Target::updatedAt))

fun Routine.paceOn(
    today: LocalDate,
    weekStart: WeekStart,
    targets: List<Target>,
    logs: List<Log> = emptyList(),
    pauses: List<Pause> = emptyList(),
    tolerance: LateTolerance = LateTolerance.NORMAL,
): Pace? {
    val target = targetOn(today, targets)
    if (target == null || target.period == Period.DAY) return null

    val range = target.period.rangeContaining(today, weekStart)
    val recordDays = maxOf(range.start, createdAt.toLocalDate())..range.endInclusive
    val days = DAYS.between(range.start, range.endInclusive).toInt() + 1
    val active =
        (0 until days)
            .map { range.start.plusDays(it.toLong()) }
            .filter { it in recordDays && pauses.none { pause -> pause.covers(id, it) } }
    val elapsed = active.count { it <= today }
    val adjusted = (target.targetCount.toDouble() * active.size / days).roundToInt().coerceAtLeast(1)
    val actual = logs.count { it.routineId == id && it.deletedAt == null && it.occurredOn in recordDays }
    return if (active.isEmpty()) {
        null
    } else {
        val status = tolerance.status(adjusted, elapsed, active.size, actual)
        val urgency =
            if (today in active && actual < adjusted) {
                (adjusted - actual).toDouble() / (active.size - elapsed + 1)
            } else {
                null
            }
        Pace(this, target, active.size, elapsed, adjusted, actual, status, urgency)
    }
}

private fun LateTolerance.status(
    adjusted: Int,
    elapsed: Int,
    activeDays: Int,
    actual: Int,
): PaceStatus {
    // Subtract before division to avoid rounding below the tolerance at equality.
    val deficit = (adjusted * elapsed - actual.toLong() * activeDays).toDouble() / activeDays
    return when {
        actual >= adjusted -> PaceStatus.DONE
        deficit >= threshold -> PaceStatus.LATE
        else -> PaceStatus.ON_TRACK
    }
}

fun Routine.isActiveOn(
    date: LocalDate,
    pauses: List<Pause>,
): Boolean =
    archivedAt == null && deletedAt == null && date >= createdAt.toLocalDate() && pauses.none { it.covers(id, date) }

internal fun Pause.covers(
    id: UuidV7,
    date: LocalDate,
) = routineId == id && deletedAt == null && startOn <= date && (endOn == null || date <= endOn)
