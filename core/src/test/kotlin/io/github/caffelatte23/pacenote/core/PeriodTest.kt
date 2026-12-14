package io.github.caffelatte23.pacenote.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDate
import java.util.UUID

class PeriodTest {
    @ParameterizedTest
    @CsvSource(
        "DAY, MONDAY, 2024-02-29, 2024-02-29, 2024-02-29",
        "WEEK, MONDAY, 2023-12-31, 2023-12-25, 2023-12-31",
        "WEEK, MONDAY, 2024-01-01, 2024-01-01, 2024-01-07",
        "WEEK, MONDAY, 2025-01-01, 2024-12-30, 2025-01-05",
        "WEEK, SUNDAY, 2023-12-30, 2023-12-24, 2023-12-30",
        "WEEK, SUNDAY, 2023-12-31, 2023-12-31, 2024-01-06",
        "WEEK, SUNDAY, 2024-01-06, 2023-12-31, 2024-01-06",
        "MONTH, MONDAY, 2023-02-28, 2023-02-01, 2023-02-28",
        "MONTH, SUNDAY, 2024-02-29, 2024-02-01, 2024-02-29",
        "MONTH, MONDAY, 2024-03-01, 2024-03-01, 2024-03-31",
        "MONTH, SUNDAY, 2024-04-30, 2024-04-01, 2024-04-30",
    )
    fun inclusiveRange(
        period: Period,
        weekStart: WeekStart,
        date: LocalDate,
        first: LocalDate,
        last: LocalDate,
    ) {
        assertEquals(first..last, period.rangeContaining(date, weekStart))
    }

    @ParameterizedTest
    @CsvSource("DAY, 1", "WEEK, 1", "WEEK, 7", "MONTH, 1", "MONTH, 31")
    fun acceptsTargetLimits(
        period: Period,
        count: Int,
    ) {
        assertEquals(count, target(period, count).targetCount)
    }

    @ParameterizedTest
    @CsvSource("DAY, 0", "DAY, 2", "WEEK, 0", "WEEK, 8", "MONTH, 0", "MONTH, 32")
    fun rejectsInvalidCounts(
        period: Period,
        count: Int,
    ) {
        assertThrows<IllegalArgumentException> { target(period, count) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["018f1234-5678-4123-8123-0123456789ab", "018f1234-5678-7123-0123-0123456789ab"])
    fun rejectsInvalidIds(value: String) {
        assertThrows<IllegalArgumentException> { UuidV7(UUID.fromString(value)) }
    }

    private fun target(
        period: Period,
        count: Int,
    ) = Target(
        UuidV7(UUID.fromString("018f1234-5678-7123-8123-0123456789ab")),
        UuidV7(UUID.fromString("018f1234-5678-7123-8123-0123456789ac")),
        period,
        count,
        LocalDate.parse("2024-01-01"),
        java.time.Instant.EPOCH,
    )
}
