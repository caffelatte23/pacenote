package io.github.caffelatte23.pacenote

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.WeekStart
import io.github.caffelatte23.pacenote.data.RoutineInput
import io.github.caffelatte23.pacenote.theme.PacenoteTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = PacenoteApplication::class)
class RoutinesScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val destinations = mutableListOf<Any>()
    private lateinit var weeklyId: String

    @Before
    fun showRoutines() {
        val activity = compose.activity
        val repository = (activity.application as PacenoteApplication).container.repository
        runBlocking {
            suspend fun save(
                name: String,
                period: Period,
            ) = repository.saveRoutine(
                RoutineInput(name, 0, emptySet(), Reminder.Off, name, period, 1),
                WeekStart.MONDAY,
            )

            save("Walk", Period.DAY)
            weeklyId = save("Swim", Period.WEEK).value.toString()
            save("Hike", Period.MONTH)
            val today = LocalDate.now()
            repository.pause(save("Yoga", Period.WEEK), today)
            repository.pause(save("Camp", Period.MONTH), today)
        }
        compose.runOnUiThread {
            activity.setContent { PacenoteTheme { RoutinesScreen(onNavigate = { destinations.add(it) }) } }
        }
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText("Swim").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun showsFrequencyHeadingsAndRows() {
        val headings =
            listOf(R.string.manage_daily, R.string.manage_weekly, R.string.manage_monthly, R.string.manage_paused)
        for (title in headings) {
            val heading = hasText(compose.activity.getString(title)) and !hasClickAction()
            compose.onNode(heading).performScrollTo().assertIsDisplayed()
        }
        for (name in listOf("Walk", "Swim", "Hike", "Yoga", "Camp")) {
            compose.onNodeWithText(name).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun weeklyFilterAlsoFiltersPausedRows() {
        compose.onNodeWithText(compose.activity.getString(R.string.manage_week)).performClick().assertIsSelected()
        compose.onNodeWithText("Swim").assertExists()
        compose.onNodeWithText("Yoga").assertExists()
        compose.onNodeWithText("Walk").assertDoesNotExist()
        compose.onNodeWithText("Hike").assertDoesNotExist()
        compose.onNodeWithText("Camp").assertDoesNotExist()
    }

    @Test
    fun onlyActiveRowsHaveDragHandles() {
        val activity = compose.activity
        compose.onNodeWithText("Yoga").assertExists()
        compose.onNodeWithContentDescription(activity.getString(R.string.manage_drag, "Swim")).assertExists()
        compose.onNodeWithContentDescription(activity.getString(R.string.manage_drag, "Yoga")).assertDoesNotExist()
    }

    @Test
    fun rowsExposeStatusAsText() {
        val activity = compose.activity
        compose.onNode(hasText("Walk") and hasText(activity.getString(R.string.manage_pending))).assertExists()
        val progress = activity.getString(R.string.manage_week_progress, 0, 1)
        compose.onNode(hasText("Swim") and hasText(progress)).assertExists()
    }

    @Test
    fun tapsNavigateToMatchingDestinations() {
        val activity = compose.activity
        compose.onNodeWithText("Swim").performScrollTo().performClick()
        compose.onNodeWithText(activity.getString(R.string.manage_add)).performScrollTo().performClick()
        compose.onNodeWithContentDescription(activity.getString(R.string.settings)).performClick()
        compose.onNodeWithContentDescription(activity.getString(R.string.theme_picker)).performClick()
        compose.onNodeWithText(activity.getString(R.string.manage_archive, 0)).performScrollTo().performClick()
        assertEquals(listOf(Edit(weeklyId), Add, Settings, ThemePicker, Archive), destinations)
    }
}
