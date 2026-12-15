package io.github.caffelatte23.pacenote

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.os.Looper
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = PacenoteApplication::class)
class MorningReceiverTest {
    private val app = RuntimeEnvironment.getApplication() as PacenoteApplication
    private val alarms = shadowOf(requireNotNull(app.getSystemService(AlarmManager::class.java)))

    private fun assertMorning(time: String) {
        val alarm = alarms.scheduledAlarms.single()
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.getType())
        assertTrue(alarm.windowLengthMs != 0L)
        val scheduled = Instant.ofEpochMilli(alarm.triggerAtMs).atZone(ZoneId.systemDefault())
        assertEquals(LocalTime.parse(time), scheduled.toLocalTime())
    }

    @Test
    fun restoresCurrentSettingsAndRearmsAfterDelivery() =
        runBlocking {
            val manager = requireNotNull(app.getSystemService(NotificationManager::class.java))
            assertNotNull(manager.getNotificationChannel("reminders"))
            val settings = app.container.repository.settings
            app.receiveMorning(Intent(Intent.ACTION_BOOT_COMPLETED))
            assertMorning("08:00")
            settings.save("morning_time", "06:35")
            app.receiveMorning(Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
            assertMorning("06:35")
            assertTrue(ShadowLog.getLogsForTag("Pacenote").none { it.msg.startsWith("Morning reminders") })
            alarms.fireAlarm(alarms.scheduledAlarms.single())
            withTimeout(5000L) {
                while (ShadowLog.getLogsForTag("Pacenote").none { it.msg == "Morning reminders: 0" }) {
                    shadowOf(Looper.getMainLooper()).idle()
                    delay(10L)
                }
            }
            assertMorning("06:35")
            assertTrue(ShadowLog.getLogsForTag("Pacenote").any { it.msg == "Morning reminders: 0" })
            settings.save("notifications_enabled", "false")
            app.receiveMorning(Intent(Intent.ACTION_BOOT_COMPLETED))
            assertTrue(alarms.scheduledAlarms.isEmpty())
        }
}
