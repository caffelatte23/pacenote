package io.github.caffelatte23.pacenote.data

import io.github.caffelatte23.pacenote.core.Log
import io.github.caffelatte23.pacenote.core.LogSource
import io.github.caffelatte23.pacenote.core.PaceStatus
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Routine
import io.github.caffelatte23.pacenote.core.Target
import io.github.caffelatte23.pacenote.core.WeekStart
import io.github.caffelatte23.pacenote.core.paceOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random

class SamplesTest {
    @Test
    fun statusesThroughoutYear() {
        val first = LocalDate.parse("2026-01-01")
        for (week in WeekStart.entries) {
            first.datesUntil(first.plusYears(1)).forEach { today ->
                val rows = Samples(today, week).rows
                val statuses = rows.filter { it.pauseEnd == null }.mapNotNull { it.status(today, week) }.toSet()
                val last = today == Period.WEEK.rangeContaining(today, week).endInclusive
                val expected =
                    if (last && today.dayOfMonth == today.lengthOfMonth()) {
                        setOf(PaceStatus.LATE, PaceStatus.DONE)
                    } else {
                        PaceStatus.entries.toSet()
                    }
                assertEquals("$today $week", expected, statuses)
            }
        }
    }

    private fun Sample.status(
        today: LocalDate,
        week: WeekStart,
    ): PaceStatus? {
        val created = start.atStartOfDay().atOffset(ZoneOffset.UTC)
        val stamp = created.toInstant()
        val id = uuidV7(stamp, Random.Default)
        val routine = Routine(id, "test", slot, emptySet(), reminder, "a", created, stamp)
        val goal = Target(id, id, period, target, period.rangeContaining(start, week).start, stamp)
        val logs =
            dates.map {
                assertTrue(it in start..today)
                Log(id, id, it, created, LogSource.APP, stamp)
            }
        return routine.paceOn(today, week, listOf(goal), logs)?.status
    }
}
