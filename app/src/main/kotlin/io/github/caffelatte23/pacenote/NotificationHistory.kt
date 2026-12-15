package io.github.caffelatte23.pacenote

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.core.content.edit
import androidx.core.net.toUri
import io.github.caffelatte23.pacenote.core.DueReminders
import io.github.caffelatte23.pacenote.core.Routine
import io.github.caffelatte23.pacenote.core.morningReminders
import io.github.caffelatte23.pacenote.core.paceOn
import io.github.caffelatte23.pacenote.data.AppSettings
import io.github.caffelatte23.pacenote.data.RoutineData
import java.time.LocalDate

private const val LATE = "late"
private const val TIME = "time:"

internal class NotificationHistory(
    private val prefs: SharedPreferences,
    routines: List<Routine>,
) {
    init {
        val ids = routines.map { it.id.value.toString() }.toSet()
        prefs.edit {
            for (key in prefs.all.keys) {
                if (key.startsWith(TIME) && key.removePrefix(TIME) !in ids) remove(key)
            }
            val last = prefs.getStringSet("members", emptySet()).orEmpty()
            if (!ids.containsAll(last)) putStringSet("members", last.intersect(ids))
        }
    }

    fun deliver(
        context: Context,
        date: LocalDate,
        due: DueReminders,
        data: RoutineData,
        settings: AppSettings,
    ) {
        if (due.morning && prefs.getString(LATE, null) != date.toString()) {
            val late = lateRoutines(date, data, settings)
            if (late.isNotEmpty() && context.post(late, LATE, R.string.notification_late)) {
                prefs.edit {
                    putString(LATE, date.toString())
                    putStringSet("members", late.map { it.id.value.toString() }.toSet())
                }
            }
        }
        for (routine in due.timed) {
            val key = TIME + routine.id.value
            if (prefs.getString(key, null) != date.toString() &&
                context.post(listOf(routine), key, R.string.notification_time)
            ) {
                prefs.edit { putString(key, date.toString()) }
            }
        }
    }

    private fun lateRoutines(
        date: LocalDate,
        data: RoutineData,
        settings: AppSettings,
    ): List<Routine> {
        val members = prefs.getStringSet("members", emptySet()).orEmpty()
        val last = prefs.getString(LATE, null)?.let(LocalDate::parse)
        val history =
            data.routines
                .filter { it.id.value.toString() in members }
                .associate { it.id to requireNotNull(last) }
        val paces =
            data.routines.mapNotNull {
                it.paceOn(date, settings.weekStart, data.targets, data.logs, data.pauses, settings.tolerance)
            }
        return paces.morningReminders(date, history)
    }
}

internal fun NotificationManager.remindersEnabled() =
    areNotificationsEnabled() && getNotificationChannel("reminders").importance != NotificationManager.IMPORTANCE_NONE

private fun Context.post(
    routines: List<Routine>,
    tag: String,
    template: Int,
): Boolean {
    val manager = requireNotNull(getSystemService(NotificationManager::class.java))
    if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ||
        !manager.remindersEnabled()
    ) {
        return false
    }
    val path = routines.singleOrNull()?.let { "detail/${it.id.value}" } ?: "now"
    val intent = Intent(Intent.ACTION_VIEW, "pacenote://app/$path".toUri(), this, MainActivity::class.java)
    val tap = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    val names = routines.joinToString(getString(R.string.notification_join)) { it.name }
    val text = getString(template, names)
    val notification =
        Notification
            .Builder(this, "reminders")
            .setSmallIcon(R.drawable.ic_now)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
    manager.notify(tag, 0, notification)
    return true
}
