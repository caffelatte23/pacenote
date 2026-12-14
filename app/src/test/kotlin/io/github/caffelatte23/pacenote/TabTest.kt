package io.github.caffelatte23.pacenote

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class ReturningApplication : PacenoteApplication() {
    override val skipOnboarding = true
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = ReturningApplication::class)
class TabTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun switchesFromNowToSummary() {
        val activity = compose.activity
        compose.onNode(hasText(activity.getString(R.string.now)) and hasClickAction()).assertIsSelected()
        val summary = hasText(activity.getString(R.string.summary))
        compose.onNode(summary and hasClickAction()).performClick().assertIsSelected()
        compose.onNode(summary and !hasClickAction()).assertIsDisplayed()
    }
}
