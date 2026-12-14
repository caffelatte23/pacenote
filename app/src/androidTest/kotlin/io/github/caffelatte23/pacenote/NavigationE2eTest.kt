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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class NavigationE2eTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun opensLinkedRoutineAfterSwitchingTabs() {
        val activity = compose.activity
        compose.onNode(hasText(activity.getString(R.string.now)) and hasClickAction()).assertIsSelected()
        val summary = hasText(activity.getString(R.string.summary))
        compose.onNode(summary and hasClickAction()).performClick().assertIsSelected()

        val repository = (activity.application as PacenoteApplication).container.repository
        val today = LocalDate.now()
        val routine =
            runBlocking {
                repository
                    .observe(today..today)
                    .first()
                    .routines
                    .first()
            }
        val id = routine.id.value
        val detail = routine.name
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val uri = "pacenote://app/detail/$id"
        device.executeShellCommand("am start -a android.intent.action.VIEW -d $uri ${activity.packageName}")
        assertTrue(device.wait(Until.hasObject(By.text(detail)), 5_000))
    }
}
