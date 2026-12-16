package io.github.caffelatte23.pacenote

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.WeekStart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = ReturningApplication::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun awaitText(text: String) = await(hasText(text))

    private fun await(matcher: SemanticsMatcher) {
        compose.waitUntil(5000L) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun open(label: String) {
        awaitText("ルーティーン")
        compose.onNodeWithText("ルーティーン").performClick()
        compose.onNodeWithContentDescription(label).performClick()
    }

    @Test
    fun sundayStartChangesSummaryRange() {
        open("設定")
        compose.onNodeWithText("日曜").performClick()
        await(hasText("日曜") and isSelected())
        compose.onNodeWithText("〈 ルーティーン").performClick()
        compose.onNodeWithText("ふりかえり").performClick()
        val range = Period.WEEK.rangeContaining(LocalDate.now(), WeekStart.SUNDAY)
        val start = range.start
        val end = range.endInclusive
        val month = if (start.month == end.month) "" else "${end.monthValue}月"
        awaitText("${start.monthValue}月${start.dayOfMonth}日 – $month${end.dayOfMonth}日")
    }

    @Test
    fun launchSchedulesOnceAndPreservesOverdueDelivery() {
        awaitText("ルーティーン")
        val app = compose.activity.application
        val manager = requireNotNull(app.getSystemService(AlarmManager::class.java))
        val alarms = shadowOf(manager)
        compose.waitUntil(5000L) { alarms.scheduledAlarms.size == 1 }
        compose.activityRule.scenario.close()
        val intent = Intent(app, MorningReceiver::class.java).setAction("io.github.caffelatte23.pacenote.MORNING")
        val alarm = PendingIntent.getBroadcast(app, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val overdue =
            ZonedDateTime
                .now()
                .minusMinutes(2)
                .toInstant()
                .toEpochMilli()
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, overdue, alarm)
        ActivityScenario.launch(MainActivity::class.java).use {
            awaitText("ルーティーン")
            assertEquals(overdue, alarms.scheduledAlarms.single().triggerAtMs)
        }
    }

    @Test
    fun editsTimeAndDisablesNotifications() {
        open("設定")
        val alarms = shadowOf(requireNotNull(compose.activity.getSystemService(AlarmManager::class.java)))
        compose.waitUntil(5000L) { alarms.scheduledAlarms.size == 1 }
        val initial = alarms.scheduledAlarms.single().triggerAtMs
        compose.onNodeWithText("きびしめ").performClick()
        awaitText("目安より0.3回以上遅れたら「すこし遅れ」にします")
        compose.onNodeWithText("08:00").performScrollTo().performClick()
        compose.onNodeWithText("09時").performSemanticsAction(SemanticsActions.OnClick)
        awaitText("09:00")
        compose.waitUntil(5000L) { alarms.scheduledAlarms.singleOrNull()?.let { it.triggerAtMs != initial } == true }
        compose.onNodeWithText("お知らせを使う").performScrollTo().performClick()
        await(hasText("09:00") and isNotEnabled())
        compose.onNodeWithText("お知らせを使う").assertIsOff()
        compose.onNodeWithText("ファイルに書き出す").assertIsEnabled()
        compose.onNodeWithText("ファイルから読み込む").assertIsEnabled()
        compose.waitUntil(5000L) { alarms.scheduledAlarms.isEmpty() }
        val toggle = compose.onNodeWithText("お知らせを使う")
        toggle.performClick()
        await(hasText("09:00") and !isNotEnabled())
        compose.waitUntil(5000L) { alarms.scheduledAlarms.size == 1 }
        val activity = shadowOf(compose.activity)
        val request = activity.lastRequestedPermission
        assertNotNull(request)
        toggle.performClick()
        await(hasText("09:00") and isNotEnabled())
        toggle.performClick()
        await(hasText("09:00") and !isNotEnabled())
        assertSame(request, activity.lastRequestedPermission)
    }

    @Test
    fun importRequiresConfirmationAndReportsInvalidJson() {
        open("設定")
        val activity = compose.activity
        val shadow = shadowOf(activity)
        val uri = Uri.parse("content://backup/invalid.json")
        shadowOf(activity.contentResolver).registerInputStream(uri, "{}".byteInputStream())
        repeat(2) { index ->
            compose.onNodeWithText("ファイルから読み込む").performScrollTo().performClick()
            compose.runOnIdle {
                val request = shadow.nextStartedActivityForResult.intent
                assertEquals(Intent.ACTION_OPEN_DOCUMENT, request.action)
                shadow.receiveResult(request, Activity.RESULT_OK, Intent().setData(uri))
            }
            awaitText("置き換える")
            compose.onNodeWithText(if (index == 0) "やめる" else "置き換える").performClick()
        }
        awaitText("読み込めませんでした。バックアップファイルを確認してください。")
    }

    @Test
    fun warnsWhenOnlyReminderChannelIsBlocked() {
        val app = compose.activity.application
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val manager = requireNotNull(app.getSystemService(NotificationManager::class.java))
        manager.createNotificationChannel(NotificationChannel("reminders", "お知らせ", NotificationManager.IMPORTANCE_NONE))
        assertEquals(true, manager.areNotificationsEnabled())
        assertEquals(NotificationManager.IMPORTANCE_NONE, manager.getNotificationChannel("reminders").importance)
        open("設定")
        awaitText("端末の設定で通知がオフです")
    }

    @Test
    fun opensDeviceNotificationsAndRefreshesOnResume() {
        val manager = requireNotNull(compose.activity.getSystemService(NotificationManager::class.java))
        shadowOf(manager).setNotificationsEnabled(false)
        open("設定")
        val warning = compose.onNodeWithText("端末の設定で通知がオフです")
        warning.performScrollTo().performClick()
        val intent = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, intent.action)
        assertEquals(compose.activity.packageName, intent.getStringExtra(Settings.EXTRA_APP_PACKAGE))
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        shadowOf(manager).setNotificationsEnabled(true)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        warning.assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun selectedPaletteAppearsInSettings() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        open("きせかえ")
        compose.onNodeWithContentDescription("3回中1回、目安1.7回").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("ミント").performScrollTo().performClick()
        await(hasText("ミント") and isSelected())
        compose.onNodeWithText("ミント").assertIsSelected()
        compose.onNodeWithText("〈 ルーティーン").performScrollTo().performClick()
        compose.onNodeWithContentDescription("設定").performClick()
        awaitText("ミント")
    }
}
