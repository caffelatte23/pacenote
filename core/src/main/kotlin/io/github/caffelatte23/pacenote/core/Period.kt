package io.github.caffelatte23.pacenote.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters.previousOrSame

enum class WeekStart(
    val day: DayOfWeek,
) {
    MONDAY(DayOfWeek.MONDAY),
    SUNDAY(DayOfWeek.SUNDAY),
}

private const val WEEKLY = 7
private const val MONTHLY = 31

enum class Period(
    val maxCount: Int,
) {
    DAY(1),
    WEEK(WEEKLY),
    MONTH(MONTHLY),
    ;

    fun rangeContaining(
        date: LocalDate,
        weekStart: WeekStart,
    ): ClosedRange<LocalDate> =
        when (this) {
            DAY -> {
                date..date
            }

            WEEK -> {
                val first = date.with(previousOrSame(weekStart.day))
                first..first.plusWeeks(1).minusDays(1)
            }

            MONTH -> {
                date.withDayOfMonth(1)..date.withDayOfMonth(date.lengthOfMonth())
            }
        }
}
