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
    val remainingDays: Int,
) {
    val expected: Double get() = adjustedTarget.toDouble() * elapsedDays / activeDays

    companion object {
        val byUrgency =
            compareByDescending<Pace> { (it.adjustedTarget - it.actual).toDouble() / it.remainingDays }
                .thenBy { it.routine.sortOrder }
    }
}

fun Routine.paceOn(
    today: LocalDate,
    weekStart: WeekStart,
    targets: List<Target>,
    logs: List<Log> = emptyList(),
    pauses: List<Pause> = emptyList(),
    tolerance: LateTolerance = LateTolerance.NORMAL,
): Pace? {
    val target =
        targets
            .filter { it.routineId == id && it.deletedAt == null && it.effectiveFrom <= today }
            .maxWithOrNull(compareBy(Target::effectiveFrom, Target::updatedAt))
    if (target == null || target.period == Period.DAY) return null

    val range = target.period.rangeContaining(today, weekStart)
    val days = DAYS.between(range.start, range.endInclusive).toInt() + 1
    val active =
        (0 until days)
            .map { range.start.plusDays(it.toLong()) }
            .filter { it >= createdAt.toLocalDate() && pauses.none { pause -> pause.covers(id, it) } }
    val elapsed = active.count { it <= today }
    val adjusted = (target.targetCount.toDouble() * active.size / days).roundToInt().coerceAtLeast(1)
    val actual = logs.count { it.routineId == id && it.deletedAt == null && it.occurredOn in active }
    val remaining = DAYS.between(today, range.endInclusive).toInt() + 1
    return if (active.isEmpty()) {
        null
    } else {
        val status = tolerance.status(adjusted, elapsed, active.size, actual)
        Pace(this, target, active.size, elapsed, adjusted, actual, status, remaining)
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

private fun Pause.covers(
    id: UuidV7,
    date: LocalDate,
) = routineId == id && deletedAt == null && startOn <= date && (endOn == null || date <= endOn)
