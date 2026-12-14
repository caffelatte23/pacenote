package io.github.caffelatte23.pacenote

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NavigationE2eTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun opensLinkedRoutineAfterSwitchingTabs() {
        val activity = compose.activity
        compose.onNode(hasText(activity.getString(R.string.now)) and hasClickAction()).assertIsSelected()
        val summary = hasText(activity.getString(R.string.summary))
        compose.onNode(summary and hasClickAction()).performClick().assertIsSelected()

        val id = "01912345-0000-7000-8000-000000000001"
        val detail = activity.getString(R.string.detail, id)
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val uri = "pacenote://app/detail/$id"
        device.executeShellCommand("am start -a android.intent.action.VIEW -d $uri ${activity.packageName}")
        assertTrue(device.wait(Until.hasObject(By.text(detail)), 5_000))
    }
}
