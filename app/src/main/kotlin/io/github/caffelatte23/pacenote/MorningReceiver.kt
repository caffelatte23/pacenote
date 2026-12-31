package io.github.caffelatte23.pacenote

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.core.content.edit
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.ReminderSchedule
import io.github.caffelatte23.pacenote.core.deliverySlots
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import java.time.LocalDateTime
import java.time.ZoneId

private const val MORNING = "io.github.caffelatte23.pacenote.MORNING"
private const val SCHEDULED = "scheduled"
private const val TRIGGER = "triggerAtMillis"

class MorningReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (intent.action) {
            MORNING,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> Unit

            else -> return
        }
        val app = context.applicationContext as PacenoteApplication
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.receiveMorning(intent)
            } catch (error: SQLiteException) {
                Log.e("Pacenote", "Morning check failed", error)
            } finally {
                pending.finish()
            }
        }
    }
}

internal suspend fun PacenoteApplication.receiveMorning(
    intent: Intent,
    now: LocalDateTime = LocalDateTime.now(),
) = scheduleReminders(action = intent.action, now = now)

internal suspend fun PacenoteApplication.scheduleReminders(
    keepPending: Boolean = false,
    action: String? = null,
    now: LocalDateTime = LocalDateTime.now(),
) = reminderLock.withLock {
    val alarms = requireNotNull(getSystemService(AlarmManager::class.java))
    val intent = Intent(this, MorningReceiver::class.java).setAction(MORNING)
    val flags = PendingIntent.FLAG_IMMUTABLE
    val pending = PendingIntent.getBroadcast(this, 0, intent, flags or PendingIntent.FLAG_NO_CREATE)
    val zone = ZoneId.systemDefault()

    val prefs = getSharedPreferences("reminders", Context.MODE_PRIVATE)
    val scheduled = prefs.getString(SCHEDULED, null)?.let(LocalDateTime::parse)
    val current =
        scheduled?.takeIf {
            it.atZone(zone).toInstant().toEpochMilli() == prefs.getLong(TRIGGER, Long.MIN_VALUE)
        }
    if (keepPending && pending != null && current != null) return@withLock
    val repository = container.repository
    val settings = repository.settings.values.first()
    val today = now.toLocalDate()
    val slots = if (action == MORNING) deliverySlots(scheduled, now) else emptyList()
    val start =
        slots.firstOrNull()?.toLocalDate()?.let { date ->
            minOf(date.withDayOfMonth(1), Period.WEEK.rangeContaining(date, settings.weekStart).start)
        } ?: today
    val data = repository.observe(start..today).first()
    val history = NotificationHistory(prefs, data.routines)
    if (!settings.notifications) {
        pending?.let {
            alarms.cancel(it)
            it.cancel()
        }
        prefs.edit {
            remove(SCHEDULED)
            remove(TRIGGER)
        }
        return@withLock
    }
    val schedule = ReminderSchedule(settings.morning, data.routines, data.targets, data.pauses)
    val next = schedule.next(now, pending = scheduled.takeUnless { action == MORNING })
    if (action == null && pending != null && next == current) return@withLock
    val alarm = pending ?: PendingIntent.getBroadcast(this, 0, intent, flags)
    val trigger = next.atZone(zone).toInstant().toEpochMilli()
    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, alarm)
    prefs.edit {
        putString(SCHEDULED, next.toString())
        putLong(TRIGGER, trigger)
    }
    for (slot in slots) {
        val due = schedule.due(slot, now, data.logs, settings.weekStart)
        history.deliver(this, slot.toLocalDate(), due, data, settings)
    }
}
