package io.github.caffelatte23.pacenote

import android.app.AlarmManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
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
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.WeekStart
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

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
    fun editsTimeAndDisablesNotifications() {
        open("設定")
        val alarms = shadowOf(requireNotNull(compose.activity.getSystemService(AlarmManager::class.java)))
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
        compose.waitUntil(5000L) { alarms.scheduledAlarms.isEmpty() }
        compose.onNodeWithText("ファイルに書き出す").assertIsNotEnabled()
        val toggle = compose.onNodeWithText("お知らせを使う")
        toggle.performClick()
        await(hasText("09:00") and !isNotEnabled())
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
    fun selectedPaletteAppearsInSettings() {
        open("きせかえ")
        compose.onNodeWithText("ミント").performClick()
        await(hasText("ミント") and isSelected())
        compose.onNodeWithText("ミント").assertIsSelected()
        compose.onNodeWithText("〈 ルーティーン").performClick()
        compose.onNodeWithContentDescription("設定").performClick()
        awaitText("ミント")
    }
}
