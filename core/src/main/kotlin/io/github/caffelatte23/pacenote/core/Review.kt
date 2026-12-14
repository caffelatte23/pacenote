package io.github.caffelatte23.pacenote.core

import java.time.LocalDate
import java.time.ZoneId

private const val WEEKS = 12
private const val MONTHS = 6

data class Review(
    val range: ClosedRange<LocalDate>,
    val paces: List<Pace>,
    val summary: PeriodSummary,
)

fun List<Review>.pastAverage(): Double? =
    dropLast(1).mapNotNull { it.summary.completionRate }.takeIf { it.isNotEmpty() }?.average()

class ReviewWindow(
    val period: Period,
    val today: LocalDate,
    private val weekStart: WeekStart,
    private val zone: ZoneId,
    private val tolerance: LateTolerance = LateTolerance.NORMAL,
) {
    init {
        require(period != Period.DAY)
    }

    fun range(offset: Int): ClosedRange<LocalDate> {
        val date = if (period == Period.WEEK) today.minusWeeks(offset.toLong()) else today.minusMonths(offset.toLong())
        return period.rangeContaining(date, weekStart)
    }

    val offsets = (if (period == Period.WEEK) WEEKS else MONTHS) - 1 downTo 0
    val recent = range(offsets.first).start..today

    fun reviews(
        routines: List<Routine>,
        targets: List<Target>,
        logs: List<Log>,
        pauses: List<Pause>,
        periods: IntProgression = offsets,
    ): List<Review> {
        val records = logs.groupBy { it.routineId }
        val goals = targets.groupBy { it.routineId }
        val breaks = pauses.groupBy { it.routineId }
        val visible = routines.filter { it.deletedAt == null }
        return periods.map { offset ->
            val range = range(offset)
            val date = minOf(range.endInclusive, today)
            val paces =
                visible.mapNotNull { routine ->
                    val archive = routine.archivedAt?.atZone(zone)?.toLocalDate()
                    if (archive != null && archive <= range.endInclusive) return@mapNotNull null
                    routine
                        .paceOn(
                            date,
                            weekStart,
                            goals[routine.id].orEmpty(),
                            records[routine.id].orEmpty(),
                            breaks[routine.id].orEmpty(),
                            tolerance,
                        )?.takeIf { it.target.period == period }
                }
            Review(range, paces, paces.summary(period))
        }
    }
}
