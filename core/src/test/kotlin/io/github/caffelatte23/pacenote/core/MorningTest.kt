package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class MorningTest {
    @Test
    fun schedulesStrictlyAfterNow() {
        val morning = LocalTime.parse("07:15")
        val today = LocalDateTime.parse("2026-12-31T07:15")
        val tomorrow = LocalDateTime.parse("2027-01-01T07:15")
        assertEquals(today, nextMorning(today.minusSeconds(1), morning))
        assertEquals(tomorrow, nextMorning(today, morning))
        assertEquals(tomorrow, nextMorning(today.plusHours(1), morning))
    }
}
