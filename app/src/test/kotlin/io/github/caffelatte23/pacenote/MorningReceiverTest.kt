package io.github.caffelatte23.pacenote

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.os.Looper
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.WeekStart
import io.github.caffelatte23.pacenote.core.nextMorning
import io.github.caffelatte23.pacenote.data.RoutineInput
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
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = PacenoteApplication::class)
class MorningReceiverTest {
    private val app = RuntimeEnvironment.getApplication() as PacenoteApplication
    private val alarms = shadowOf(requireNotNull(app.getSystemService(AlarmManager::class.java)))

    private suspend fun assertScheduled(time: String) {
        withTimeout(5000L) {
            while (alarms.scheduledAlarms.singleOrNull()?.let {
                    Instant.ofEpochMilli(it.triggerAtMs).atZone(ZoneId.systemDefault()).toLocalTime()
                } != LocalTime.parse(time)
            ) {
                delay(10L)
            }
        }
        val alarm = alarms.scheduledAlarms.single()
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.getType())
        assertTrue(alarm.windowLengthMs != 0L)
        val scheduled = Instant.ofEpochMilli(alarm.triggerAtMs).atZone(ZoneId.systemDefault())
        assertEquals(LocalTime.parse(time), scheduled.toLocalTime())
    }

    @Test
    fun restoresCurrentSettingsAndRearmsAfterDelivery() =
        runBlocking {
            assertNotNull(manager.getNotificationChannel("reminders"))
            val settings = app.container.repository.settings
            app.receiveMorning(Intent(Intent.ACTION_BOOT_COMPLETED))
            assertScheduled("08:00")
            settings.save("morning_time", "06:35")
            assertScheduled("06:35")
            app.receiveMorning(Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
            assertScheduled("06:35")
            assertTrue(manager.activeNotifications.isEmpty())
            alarms.fireAlarm(alarms.scheduledAlarms.single())
            withTimeout(5000L) {
                while (alarms.scheduledAlarms.isEmpty()) {
                    shadowOf(Looper.getMainLooper()).idle()
                    delay(10L)
                }
            }
            assertScheduled("06:35")
            assertTrue(manager.activeNotifications.isEmpty())
            settings.save("notifications_enabled", "false")
            app.receiveMorning(Intent(Intent.ACTION_BOOT_COMPLETED))
            assertTrue(alarms.scheduledAlarms.isEmpty())
        }

    private val repository = app.container.repository
    private val manager = requireNotNull(app.getSystemService(NotificationManager::class.java))
    private val morning = LocalTime.parse("08:00")
    private val check = nextMorning(LocalDateTime.now(), morning)
    private val alarm = Intent("io.github.caffelatte23.pacenote.MORNING")

    private suspend fun add(
        name: String,
        reminder: Reminder,
        order: String = name,
    ) = repository.saveRoutine(
        RoutineInput(name, 0, emptySet(), reminder, order, Period.WEEK, 7),
        WeekStart.MONDAY,
    )

    @Test
    fun reschedulesMorningAcrossZonesAndDates() =
        runBlocking {
            val original = TimeZone.getDefault()
            val change = Intent(Intent.ACTION_TIMEZONE_CHANGED)
            val instant = Instant.parse("2026-12-26T21:00:00Z")
            try {
                val cases =
                    listOf(
                        "Asia/Tokyo" to "2026-12-26T23:00:00Z",
                        "Australia/Brisbane" to "2026-12-26T22:00:00Z",
                        "Asia/Shanghai" to "2026-12-27T00:00:00Z",
                        "Pacific/Honolulu" to "2026-12-27T18:00:00Z",
                        "Pacific/Auckland" to "2026-12-26T19:00:00Z",
                    )
                for ((zone, expected) in cases) {
                    TimeZone.setDefault(TimeZone.getTimeZone(zone))
                    app.receiveMorning(change, LocalDateTime.ofInstant(instant, ZoneId.systemDefault()))
                    assertEquals(Instant.parse(expected).toEpochMilli(), alarms.scheduledAlarms.single().triggerAtMs)
                }
                repository.settings.save("notifications_enabled", "false")
                app.receiveMorning(change)
                assertTrue(alarms.scheduledAlarms.isEmpty())
            } finally {
                TimeZone.setDefault(original)
            }
        }

    @Test
    fun eastwardChangeDeliversOverdueMorning() =
        runBlocking {
            val original = TimeZone.getDefault()
            try {
                TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
                shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
                val gym = add("ジム", Reminder.Late(morning))
                assertScheduled("08:00")
                val date = nextMorning(LocalDateTime.now(), morning).toLocalDate()
                app.receiveMorning(Intent(Intent.ACTION_BOOT_COMPLETED), date.atTime(6, 0))
                val change = date.atTime(7, 30).atZone(ZoneId.systemDefault()).toInstant()
                TimeZone.setDefault(TimeZone.getTimeZone("Australia/Brisbane"))
                val now = LocalDateTime.ofInstant(change, ZoneId.systemDefault())
                app.receiveMorning(Intent(Intent.ACTION_TIMEZONE_CHANGED), now)
                assertTrue(alarms.scheduledAlarms.single().triggerAtMs <= change.toEpochMilli())
                assertTrue(messages().isEmpty())
                app.receiveMorning(alarm, now)
                assertEquals(mapOf("ジムが、すこしゆっくりめです" to "pacenote://app/detail/${gym.value}"), messages())
            } finally {
                TimeZone.setDefault(original)
            }
        }

    @Test
    fun startupAndWritesReplaceTimedAlarmAtSameLocalTime() =
        runBlocking {
            val original = TimeZone.getDefault()
            try {
                add("walk", Reminder.Time(LocalTime.parse("07:30")))
                withTimeout(5000L) {
                    while (alarms.scheduledAlarms.isEmpty()) delay(10L)
                }
                val now = LocalDateTime.now().plusDays(2).withHour(6)
                TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
                app.receiveMorning(alarm, now)
                for (zone in listOf("Australia/Brisbane", "Asia/Shanghai")) {
                    TimeZone.setDefault(TimeZone.getTimeZone(zone))
                    app.scheduleReminders(keepPending = zone == "Australia/Brisbane", now = now)
                    val expected =
                        now
                            .toLocalDate()
                            .atTime(7, 30)
                            .atZone(ZoneId.of(zone))
                            .toInstant()
                    assertEquals(expected.toEpochMilli(), alarms.scheduledAlarms.single().triggerAtMs)
                }
            } finally {
                TimeZone.setDefault(original)
            }
        }

    private suspend fun deliverAt(time: LocalDateTime) {
        app.receiveMorning(Intent(Intent.ACTION_BOOT_COMPLETED), time.minusHours(1))
        app.receiveMorning(alarm, time)
    }

    private fun messages() =
        manager.activeNotifications.associate {
            val notification = it.notification
            val intent = shadowOf(notification.contentIntent).savedIntent
            assertEquals(app.packageName, intent.component?.packageName)
            notification.extras.getString(Notification.EXTRA_TEXT) to intent.dataString
        }

    @Test
    fun bundlesLateAndKeepsTimedDestinationsDistinct() =
        runBlocking {
            shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
            add("ジム", Reminder.Late(morning), "a")
            add("自炊", Reminder.Late(morning), "b")
            val diary = add("日記", Reminder.Time(morning.plusMinutes(10)))
            val book = add("読書", Reminder.Time(morning))
            val receipt = check.plusMinutes(20)
            deliverAt(receipt)
            assertEquals(
                mapOf(
                    "ジムと自炊が、すこしゆっくりめです" to "pacenote://app/now",
                    "日記の時間です" to "pacenote://app/detail/${diary.value}",
                    "読書の時間です" to "pacenote://app/detail/${book.value}",
                ),
                messages(),
            )
            manager.cancelAll()
            deliverAt(receipt)
            assertTrue(messages().isEmpty())
        }

    @Test
    fun restoreReplacesScheduleAndForgetsRemovedRoutines() =
        runBlocking {
            shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
            val next =
                LocalTime
                    .now()
                    .withSecond(0)
                    .withNano(0)
                    .plusMinutes(5)
            repository.settings.save("morning_time", next.plusHours(1).toString())
            val saved = add("walk", Reminder.Time(next))
            val backup = repository.backup.exportJson()
            repository.setArchived(saved, true)
            repository.settings.save("morning_time", morning.toString())
            add("diary", Reminder.Time(morning))
            val diary = repository.backup.exportJson()
            deliverAt(check)
            assertTrue("diaryの時間です" in messages())
            manager.cancelAll()
            repository.backup.restore(backup)
            assertScheduled(next.toString())
            repository.backup.restore(diary)
            assertScheduled("08:00")
            deliverAt(check)
            assertTrue("diaryの時間です" in messages())
        }

    @Test
    fun blockedDeliveryDoesNotConsumeMorning() =
        runBlocking {
            val gym = add("ジム", Reminder.Late(morning), "a")
            shadowOf(manager).setNotificationsEnabled(false)
            deliverAt(check)
            assertTrue(messages().isEmpty())
            shadowOf(manager).setNotificationsEnabled(true)
            shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
            deliverAt(check)
            assertEquals(mapOf("ジムが、すこしゆっくりめです" to "pacenote://app/detail/${gym.value}"), messages())
            manager.cancelAll()
            deliverAt(check.plusDays(1))
            assertTrue(messages().isEmpty())
        }
}
