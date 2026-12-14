package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PauseLengthTest {
    @Test
    fun resumeDatesFromMonthEnd() {
        val start = LocalDate.parse("2024-01-31")
        assertEquals(
            listOf("2024-02-07", "2024-02-14", "2024-02-29", null),
            PauseLength.entries.map { it.resumeOn(start)?.toString() },
        )
    }
}
