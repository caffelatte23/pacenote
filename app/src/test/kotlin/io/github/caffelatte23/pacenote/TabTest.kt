package io.github.caffelatte23.pacenote

import androidx.activity.BackEventCompat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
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
    fun acceptsAnotherTabAndBackBeforeTransitionsFinish() {
        val routines = hasText("ルーティーン") and hasClickAction()
        compose.waitUntil(5000L) { compose.onAllNodes(routines).fetchSemanticsNodes().isNotEmpty() }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("ふりかえり").performClick()
        compose.mainClock.advanceTimeBy(96)
        compose.onNode(routines).performClick()
        compose.mainClock.autoAdvance = true
        compose.onNode(routines).assertIsSelected()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("＋ 追加").performClick()
        compose.mainClock.advanceTimeBy(96)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.mainClock.autoAdvance = true
        compose.onNode(routines).assertIsSelected()
        compose.onNodeWithText("＋ 追加").assertIsDisplayed()
    }

    @Test
    fun cancellingPredictiveBackKeepsChildScreenOpen() {
        val add = compose.activity.getString(R.string.now_add)
        val title = compose.activity.getString(R.string.edit_add)
        compose.waitUntil(5000L) { compose.onAllNodes(hasText(add)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(add).performClick()
        compose.waitUntil(5000L) { compose.onAllNodes(hasText(title)).fetchSemanticsNodes().isNotEmpty() }
        val back = compose.activity.onBackPressedDispatcher
        compose.runOnIdle { back.dispatchOnBackStarted(BackEventCompat(0f, 0f, 0f, BackEventCompat.EDGE_LEFT)) }
        compose.runOnIdle { back.dispatchOnBackProgressed(BackEventCompat(100f, 0f, 0.5f, BackEventCompat.EDGE_LEFT)) }
        compose.runOnIdle { back.dispatchOnBackCancelled() }
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText("いま").assertDoesNotExist()
        compose.runOnIdle { back.onBackPressed() }
        compose.onNodeWithText("いま").assertIsSelected()
    }

    @Test
    fun switchesFromNowToSummary() {
        val activity = compose.activity
        val now = hasText(activity.getString(R.string.now)) and hasClickAction()
        compose.waitUntil(5000L) { compose.onAllNodes(now).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(now).assertIsSelected()
        val summary = hasText(activity.getString(R.string.summary))
        compose.onNode(summary and hasClickAction()).performClick().assertIsSelected()
        compose.onNode(summary and !hasClickAction()).assertIsDisplayed()
    }
}
