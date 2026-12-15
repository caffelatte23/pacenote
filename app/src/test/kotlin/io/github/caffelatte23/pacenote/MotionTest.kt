package io.github.caffelatte23.pacenote

import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import io.github.caffelatte23.pacenote.theme.PacenotePalettes
import io.github.caffelatte23.pacenote.theme.PacenoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = ReturningApplication::class)
class MotionTest {
    private val scale =
        object : MotionDurationScale {
            override var scaleFactor = 1f
        }

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(effectContext = scale))

    @Test
    fun paceAnnouncesActualCountDuringAnimation() {
        val actual = mutableIntStateOf(0)
        compose.runOnUiThread { compose.activity.setContent { PacenoteTheme { PaceBar(5, actual.intValue, 2.0, 0) } } }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { actual.intValue = 3 }
        Snapshot.sendApplyNotifications()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val description = RuntimeEnvironment.getApplication().getString(R.string.now_pace, 5, 3, 2.0)
        compose.onNodeWithContentDescription(description).assertExists()
    }

    @Test
    fun disabledMotionSettlesWithoutWaitingForTween() {
        scale.scaleFactor = 0f
        val selected = mutableIntStateOf(0)
        val colors = PacenotePalettes.mint
        var color = Color.Unspecified
        compose.runOnUiThread {
            compose.activity.setContent {
                color =
                    selectionColor(selected.intValue == 1, colors.ink, colors.muted)
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { selected.intValue = 1 }
        Snapshot.sendApplyNotifications()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(colors.ink, color)
    }
}
