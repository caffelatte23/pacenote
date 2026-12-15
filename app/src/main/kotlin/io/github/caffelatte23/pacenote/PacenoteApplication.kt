package io.github.caffelatte23.pacenote

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.database.sqlite.SQLiteException
import android.util.Log
import io.github.caffelatte23.pacenote.data.DataContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

open class PacenoteApplication : Application() {
    open val skipOnboarding = false
    internal val reminderLock = Mutex()
    val container: DataContainer by lazy {
        DataContainer(this) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    scheduleReminders()
                } catch (error: SQLiteException) {
                    Log.e("Pacenote", "Reminder scheduling failed", error)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val channel =
            NotificationChannel(
                "reminders",
                getString(R.string.settings_notifications),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        requireNotNull(getSystemService(NotificationManager::class.java)).createNotificationChannel(channel)
    }
}
