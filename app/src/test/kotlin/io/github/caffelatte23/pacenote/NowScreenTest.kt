package io.github.caffelatte23.pacenote

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.WeekStart
import io.github.caffelatte23.pacenote.core.paceOn
import io.github.caffelatte23.pacenote.data.RoutineInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = PacenoteApplication::class)
class NowScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun add(
        period: Period,
        count: Int = 1,
    ) = runBlocking {
        val repository = (compose.activity.application as PacenoteApplication).container.repository
        repository.saveRoutine(
            RoutineInput("読書", 0, emptySet(), Reminder.Off, "a", period, count),
            WeekStart.MONDAY,
        )
    }

    private fun awaitText(text: String) {
        compose.waitUntil(5000L) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun emptyOpensAdd() {
        awaitText("ルーティーンを追加")
        compose.onNodeWithText("ルーティーンを追加").performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.add)).assertIsDisplayed()
    }

    @Test
    fun monthlyPaceMatchesCoreAndWeekIsEmpty() {
        add(Period.MONTH, 31)
        val today = java.time.LocalDate.now()
        val repository = (compose.activity.application as PacenoteApplication).container.repository
        val data = runBlocking { repository.observe(today..today).first() }
        val pace = requireNotNull(data.routines.single().paceOn(today, WeekStart.MONDAY, data.targets))
        awaitText("0/${pace.adjustedTarget}")
        compose.onNodeWithText("0/0").assertIsDisplayed()
        val description = compose.activity.getString(R.string.now_pace, pace.adjustedTarget, 0, pace.expected)
        compose.onNodeWithContentDescription(description).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun pausedRoutineDoesNotPromptForAdditionOrCompletion() {
        val id = add(Period.WEEK)
        val repository = (compose.activity.application as PacenoteApplication).container.repository
        runBlocking { repository.pause(id, java.time.LocalDate.now()) }
        compose.waitUntil(5000L) { compose.onAllNodes(hasText("0/0")).fetchSemanticsNodes().size == 2 }
        compose.onNodeWithText("ルーティーンを追加").assertDoesNotExist()
        compose.onNodeWithText("今週も今月も、全部できました").assertDoesNotExist()
        compose.onNodeWithText("読書").assertDoesNotExist()
    }

    @Test
    fun dailyToggles() {
        add(Period.DAY)
        awaitText("未完了")
        compose.onNodeWithText("未完了").performClick()
        awaitText("できた")
        compose.onNodeWithText("できた").performClick()
        awaitText("未完了")
    }

    @Test
    fun logCompletesAndUndoRestoresCard() {
        val id = add(Period.WEEK)
        val action = "読書を1回記録"
        compose.waitUntil(
            5000L,
        ) { compose.onAllNodes(hasContentDescription(action)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription(action).performScrollTo().performClick()
        awaitText("取り消す")
        compose.onNodeWithText("今週も今月も、全部できました").assertIsDisplayed()
        compose.onNodeWithText("取り消す").performClick()
        awaitText("読書")
        compose.onNodeWithText("読書").performScrollTo().performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.detail, id.value.toString())).assertIsDisplayed()
    }
}
