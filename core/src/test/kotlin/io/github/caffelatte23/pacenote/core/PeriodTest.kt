package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.LocalDate
import java.util.UUID

@RunWith(Parameterized::class)
class PeriodTest(
    private val period: Period,
    private val weekStart: WeekStart,
    private val date: String,
    private val first: String,
    private val last: String,
) {
    @Test
    fun inclusiveRange() {
        val expected = LocalDate.parse(first)..LocalDate.parse(last)
        assertEquals(expected, period.rangeContaining(LocalDate.parse(date), weekStart))
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}, {1}, {2}, {3}, {4}")
        fun cases() =
            listOf(
                arrayOf<Any>(Period.DAY, WeekStart.MONDAY, "2024-02-29", "2024-02-29", "2024-02-29"),
                arrayOf<Any>(Period.WEEK, WeekStart.MONDAY, "2023-12-31", "2023-12-25", "2023-12-31"),
                arrayOf<Any>(Period.WEEK, WeekStart.MONDAY, "2024-01-01", "2024-01-01", "2024-01-07"),
                arrayOf<Any>(Period.WEEK, WeekStart.MONDAY, "2025-01-01", "2024-12-30", "2025-01-05"),
                arrayOf<Any>(Period.WEEK, WeekStart.SUNDAY, "2023-12-30", "2023-12-24", "2023-12-30"),
                arrayOf<Any>(Period.WEEK, WeekStart.SUNDAY, "2023-12-31", "2023-12-31", "2024-01-06"),
                arrayOf<Any>(Period.WEEK, WeekStart.SUNDAY, "2024-01-06", "2023-12-31", "2024-01-06"),
                arrayOf<Any>(Period.MONTH, WeekStart.MONDAY, "2023-02-28", "2023-02-01", "2023-02-28"),
                arrayOf<Any>(Period.MONTH, WeekStart.SUNDAY, "2024-02-29", "2024-02-01", "2024-02-29"),
                arrayOf<Any>(Period.MONTH, WeekStart.MONDAY, "2024-03-01", "2024-03-01", "2024-03-31"),
                arrayOf<Any>(Period.MONTH, WeekStart.SUNDAY, "2024-04-30", "2024-04-01", "2024-04-30"),
            )
    }
}

@RunWith(Parameterized::class)
class TargetLimitTest(
    private val period: Period,
    private val count: Int,
) {
    @Test
    fun acceptsTargetLimits() {
        assertEquals(count, target(period, count).targetCount)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}, {1}")
        fun cases() =
            listOf(
                arrayOf<Any>(Period.DAY, 1),
                arrayOf<Any>(Period.WEEK, 1),
                arrayOf<Any>(Period.WEEK, 7),
                arrayOf<Any>(Period.MONTH, 1),
                arrayOf<Any>(Period.MONTH, 31),
            )
    }
}

@RunWith(Parameterized::class)
class InvalidCountTest(
    private val period: Period,
    private val count: Int,
) {
    @Test
    fun rejectsInvalidCounts() {
        assertThrows(IllegalArgumentException::class.java) { target(period, count) }
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}, {1}")
        fun cases() =
            listOf(
                arrayOf<Any>(Period.DAY, 0),
                arrayOf<Any>(Period.DAY, 2),
                arrayOf<Any>(Period.WEEK, 0),
                arrayOf<Any>(Period.WEEK, 8),
                arrayOf<Any>(Period.MONTH, 0),
                arrayOf<Any>(Period.MONTH, 32),
            )
    }
}

@RunWith(Parameterized::class)
class InvalidIdTest(
    private val value: String,
) {
    @Test
    fun rejectsInvalidIds() {
        assertThrows(IllegalArgumentException::class.java) { UuidV7(UUID.fromString(value)) }
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun cases() =
            listOf(
                "018f1234-5678-4123-8123-0123456789ab",
                "018f1234-5678-7123-0123-0123456789ab",
            )
    }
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
