package io.github.caffelatte23.pacenote.core

import java.time.LocalDate
import kotlin.math.roundToInt

data class PeriodSummary(
    val completed: Int,
    val gap: Int,
    val total: Int,
) {
    val completionRate: Double? get() = if (total == 0) null else completed.toDouble() / total
}

fun Iterable<Pace>.summary(period: Period): PeriodSummary {
    val paces = filter { it.target.period == period && it.routine.deletedAt == null }
    val completed = paces.sumOf { minOf(it.actual, it.adjustedTarget) }
    val gap = paces.sumOf { it.expected }.roundToInt() - completed
    val total = paces.sumOf { it.adjustedTarget }
    return PeriodSummary(completed, gap, total)
}

fun Routine.streakOn(
    today: LocalDate,
    weekStart: WeekStart,
    targets: List<Target>,
    logs: List<Log>,
    pauses: List<Pause> = emptyList(),
): Int {
    val period = targetOn(today, targets)?.period
    if (deletedAt != null || period == null || period == Period.DAY) return 0

    val records = logs.filter { it.routineId == id }.groupBy { period.rangeContaining(it.occurredOn, weekStart).start }
    var date = today
    var streak = 0
    while (date >= createdAt.toLocalDate() && targetOn(date, targets)?.period == period) {
        val start = period.rangeContaining(date, weekStart).start
        val pace = paceOn(date, weekStart, targets, records[start].orEmpty(), pauses)
        if (pace?.status == PaceStatus.DONE) {
            streak++
        } else if (date != today && pace != null) {
            break
        }
        date = start.minusDays(1)
    }
    return streak
}

fun Iterable<Pace>.morningReminders(
    today: LocalDate,
    lastNotified: Map<UuidV7, LocalDate>,
): List<Routine> {
    if (today in lastNotified.values) return emptyList()
    return filter { it.status == PaceStatus.LATE && it.urgency != null }
        .map { it.routine }
        .filter { it.reminder is Reminder.Late && it.deletedAt == null && it.archivedAt == null }
        .filter {
            if (it.preferredDays.isEmpty()) {
                lastNotified[it.id] != today.minusDays(1)
            } else {
                today.dayOfWeek in it.preferredDays
            }
        }
}
