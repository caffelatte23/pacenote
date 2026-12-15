package io.github.caffelatte23.pacenote

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.util.Log
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.morningReminders
import io.github.caffelatte23.pacenote.core.nextMorning
import io.github.caffelatte23.pacenote.core.paceOn
import io.github.caffelatte23.pacenote.data.AppSettings
import io.github.caffelatte23.pacenote.data.PacenoteRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

private const val MORNING = "io.github.caffelatte23.pacenote.MORNING"

internal fun Context.scheduleMorning(
    settings: AppSettings,
    keepPending: Boolean = false,
) {
    val alarms = requireNotNull(getSystemService(AlarmManager::class.java))
    val intent = Intent(this, MorningReceiver::class.java).setAction(MORNING)
    val flags = PendingIntent.FLAG_IMMUTABLE
    val pending = PendingIntent.getBroadcast(this, 0, intent, flags or PendingIntent.FLAG_NO_CREATE)
    if (!settings.notifications) {
        pending?.let {
            alarms.cancel(it)
            it.cancel()
        }
        return
    }
    // 指定時刻を過ぎても、配信待ちのアラームが残っていることがある。
    if (keepPending && pending != null) return
    val alarm = pending ?: PendingIntent.getBroadcast(this, 0, intent, flags)
    val now = ZonedDateTime.now()
    val next = nextMorning(now.toLocalDateTime(), settings.morning).atZone(now.zone)
    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), alarm)
}

class MorningReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action !in setOf(MORNING, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)) return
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

internal suspend fun PacenoteApplication.receiveMorning(intent: Intent) {
    val repository = container.repository
    val settings = repository.settings.values.first()
    scheduleMorning(settings)
    if (intent.action == MORNING && settings.notifications) repository.checkMorning(settings)
}

private suspend fun PacenoteRepository.checkMorning(settings: AppSettings) {
    val today = LocalDate.now()
    val week = settings.weekStart
    val start = minOf(today.withDayOfMonth(1), Period.WEEK.rangeContaining(today, week).start)
    val data = observe(start..today).first()
    val paces =
        data.routines.mapNotNull {
            it.paceOn(today, week, data.targets, data.logs, data.pauses, settings.tolerance)
        }
    // shortcut: 対象件数のみ記録し、通知履歴の参照と配信は #20 で追加する
    Log.i("Pacenote", "Morning reminders: ${paces.morningReminders(today, emptyMap()).size}")
}
