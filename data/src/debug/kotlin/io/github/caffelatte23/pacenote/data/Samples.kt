package io.github.caffelatte23.pacenote.data

import android.content.res.Resources
import androidx.room.withTransaction
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.WeekStart
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import kotlin.random.Random

internal data class Sample(
    val name: Int,
    val slot: Int,
    val period: Period,
    val target: Int,
    val start: LocalDate,
    val dates: List<LocalDate> = emptyList(),
    val reminder: Reminder = Reminder.Off,
    val pauseEnd: LocalDate? = null,
)

internal class Samples(
    private val today: LocalDate,
    weekStart: WeekStart,
) {
    private val week = Period.WEEK.rangeContaining(today, weekStart)
    private val month = today.withDayOfMonth(1)
    private val history = listOf(3, 4, 1, 3, 2, 3, 3, 3)
    private val gymStart = week.start.minusWeeks(history.size.toLong())
    private val lastWeek = listOf(1, 3, 5)
    private val earlierWeeks = listOf(0, 2, 5, 6)
    private val gym =
        history.flatMapIndexed { index, count ->
            val start = gymStart.plusWeeks(index.toLong())
            val offsets = if (index == history.lastIndex) lastWeek else earlierWeeks
            offsets.take(count).map { start.plusDays(it.toLong()) }
        }

    private fun recent(
        start: LocalDate,
        count: Int,
    ) = List(count) { maxOf(start, today.minusDays(it.toLong())) }

    // 週初は自炊を未記録にし、週末は電話を今日から始めて月の残り日数で判定する。
    private val cooking = if (today == week.start) 0 else 2
    private val phoneStart = if (today == week.endInclusive) today else month
    private val stretchStart = today.minusDays(11)
    val rows =
        listOf(
            Sample(R.string.sample_stretch, 1, Period.DAY, 1, stretchStart, recent(stretchStart, 12)),
            Sample(R.string.sample_diary, 5, Period.DAY, 1, today, reminder = Reminder.Time(LocalTime.of(21, 0))),
            Sample(R.string.sample_gym, 0, Period.WEEK, 3, gymStart, gym),
            Sample(R.string.sample_run, 1, Period.WEEK, 2, week.start, recent(week.start, 1)),
            Sample(R.string.sample_read, 2, Period.WEEK, 4, week.start, recent(week.start, 3)),
            Sample(R.string.sample_cook, 3, Period.WEEK, 5, week.start, recent(week.start, cooking)),
            Sample(R.string.sample_clean, 4, Period.MONTH, 4, month, recent(month, 2)),
            Sample(R.string.sample_call, 5, Period.MONTH, 1, phoneStart),
            Sample(R.string.sample_budget, 6, Period.MONTH, 2, month, recent(month, 2)),
            Sample(R.string.sample_yoga, 4, Period.WEEK, 2, today, pauseEnd = month.plusMonths(1).minusDays(1)),
        )
}

suspend fun DataContainer.seedSamples(resources: Resources): Int =
    db.withTransaction {
        if (db.dao().routines().isNotEmpty()) return@withTransaction 0
        val now = OffsetDateTime.now()
        val today = now.toLocalDate()
        val weekStart = WeekStart.MONDAY
        val rows = Samples(today, weekStart).rows
        rows.forEachIndexed { index, row ->
            val created = row.start.atTime(now.toOffsetTime())
            val past = PacenoteRepository(db, { created }, Random.Default) {}
            val input =
                RoutineInput(
                    resources.getString(row.name),
                    row.slot,
                    emptySet(),
                    row.reminder,
                    index.toString(),
                    row.period,
                    row.target,
                )
            val id = past.saveRoutine(input, weekStart)
            row.dates.forEach { repository.addLog(id, it) }
            row.pauseEnd?.let { repository.pause(id, today, it) }
        }
        rows.size
    }
