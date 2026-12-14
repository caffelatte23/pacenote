package io.github.caffelatte23.pacenote.core

import java.time.LocalDate

private const val MONTHS = 6
private const val INTERVALS = 9

data class PeriodResult(
    val start: LocalDate,
    val count: Int,
    val goal: Int?,
) {
    val achieved: Boolean get() = goal != null && count >= goal
}

data class RoutineHistory(
    val recent: List<PeriodResult>,
    val achieved: Int,
    val finished: Int,
    val streak: Int,
    val byDay: Map<LocalDate, List<Log>>,
) {
    val total: Int get() = byDay.values.sumOf { it.size }

    fun latestOn(date: LocalDate) = byDay[date]?.maxByOrNull { it.recordedAt.toInstant() }
}

fun Routine.historyOn(
    today: LocalDate,
    weekStart: WeekStart,
    targets: List<Target>,
    logs: List<Log>,
    pauses: List<Pause> = emptyList(),
): RoutineHistory {
    val period = requireNotNull(targetOn(today, targets)).period
    val records = logs.filter { it.routineId == id && it.deletedAt == null }
    val grouped = records.groupBy { period.rangeContaining(it.occurredOn, weekStart).start }
    val results =
        generateSequence(today) { period.rangeContaining(it, weekStart).start.minusDays(1) }
            .takeWhile { it >= createdAt.toLocalDate() }
            .map { date ->
                val start = period.rangeContaining(date, weekStart).start
                val entries = grouped[start].orEmpty()
                val goal =
                    when {
                        targetOn(date, targets)?.period != period -> null
                        period != Period.DAY -> paceOn(date, weekStart, targets, entries, pauses)?.adjustedTarget
                        pauses.any { it.covers(id, date) } -> null
                        else -> 1
                    }
                PeriodResult(start, entries.size, goal)
            }.toList()
    val finished = results.drop(1).filter { it.goal != null }
    return RoutineHistory(
        results.take(if (period == Period.MONTH) MONTHS else INTERVALS).reversed(),
        finished.count { it.achieved },
        finished.size,
        streakOn(today, weekStart, targets, records, pauses),
        records.groupBy { it.occurredOn },
    )
}
