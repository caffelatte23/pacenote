package io.github.caffelatte23.pacenote.data

import io.github.caffelatte23.pacenote.core.LateTolerance
import io.github.caffelatte23.pacenote.core.WeekStart
import java.time.LocalTime
import java.time.format.DateTimeParseException

enum class AppTheme { PEACH, MINT, LAVENDER, NIGHT, SIMPLE }

class AppSettings(
    values: Map<String, String> = emptyMap(),
) {
    val onboarded = values["onboarded"] == "true"
    val weekStart = if (values["week_start"] == "sun") WeekStart.SUNDAY else WeekStart.MONDAY
    val tolerance =
        LateTolerance.entries.find { it.name.lowercase() == values["late_tolerance"] } ?: LateTolerance.NORMAL
    val notifications = values["notifications_enabled"] != "false"
    val morning =
        try {
            LocalTime.parse(values["morning_time"] ?: "08:00")
        } catch (_: DateTimeParseException) {
            LocalTime.parse("08:00")
        }
    val theme = AppTheme.entries.find { it.name.lowercase() == values["theme"] } ?: AppTheme.PEACH
    val autoNight = values["theme_auto_night"] != "false"
}
