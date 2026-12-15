package io.github.caffelatte23.pacenote.core

import java.time.LocalDateTime
import java.time.LocalTime

fun nextMorning(
    now: LocalDateTime,
    morning: LocalTime,
): LocalDateTime {
    val today = now.toLocalDate().atTime(morning)
    return if (today > now) today else today.plusDays(1)
}
