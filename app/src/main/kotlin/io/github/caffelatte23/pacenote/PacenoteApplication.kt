package io.github.caffelatte23.pacenote

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import io.github.caffelatte23.pacenote.data.DataContainer

open class PacenoteApplication : Application() {
    open val skipOnboarding = false
    val container by lazy { DataContainer(this) }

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
