package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineEditTest {
    @Test
    fun nameCountsUnicodeCodePoints() {
        assertFalse(isValidRoutineName(""))
        assertFalse(isValidRoutineName("　 "))
        assertTrue(isValidRoutineName("歩"))
        assertTrue(isValidRoutineName("🏃".repeat(40)))
        assertFalse(isValidRoutineName("歩".repeat(41)))
    }

    @Test
    fun guideUsesTypicalDaysAndRoundsNearWholeIntervals() {
        assertEquals(1..1, Period.DAY.guideDays(1))
        assertEquals(3..4, Period.WEEK.guideDays(2))
        assertEquals(2..3, Period.WEEK.guideDays(3))
        assertEquals(1..2, Period.WEEK.guideDays(6))
        assertEquals(1..1, Period.WEEK.guideDays(7))
        assertEquals(15..15, Period.MONTH.guideDays(2))
        assertEquals(2..2, Period.MONTH.guideDays(14))
        assertEquals(1..1, Period.MONTH.guideDays(31))
    }
}
