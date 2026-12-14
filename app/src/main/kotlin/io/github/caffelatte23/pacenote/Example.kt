package io.github.caffelatte23.pacenote

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.data.RoutineInput

private const val READING = 3
private const val COOKING = 4

internal enum class Example(
    val title: Int,
    val period: Period,
    val count: Int,
) {
    GYM(R.string.example_gym, Period.WEEK, 2),
    RUN(R.string.example_run, Period.WEEK, 2),
    READ(R.string.example_read, Period.WEEK, READING),
    COOK(R.string.example_cook, Period.WEEK, COOKING),
    CLEAN(R.string.example_clean, Period.MONTH, 2),
    CALL(R.string.example_call, Period.MONTH, 1),
    STRETCH(R.string.example_stretch, Period.DAY, 1),
    ;

    fun input(name: String) = RoutineInput(name, ordinal, emptySet(), Reminder.Late(Morning), "", period, count)

    @Composable
    fun frequency(): String =
        when (period) {
            Period.WEEK -> stringResource(R.string.detail_week, count)
            Period.MONTH -> stringResource(R.string.detail_month, count)
            Period.DAY -> stringResource(R.string.manage_daily)
        }
}
