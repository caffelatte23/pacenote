package io.github.caffelatte23.pacenote

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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
import io.github.caffelatte23.pacenote.data.RoutineInput
import io.github.caffelatte23.pacenote.theme.PacenoteTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = ReturningApplication::class)
class SummaryScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun awaitText(text: String) {
        compose.waitUntil(5000L) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun keepsPreviousSummaryUntilLastSelectionIsReady() {
        val ready = CompletableDeferred<Unit>()
        val older = CompletableDeferred<Unit>()
        compose.runOnUiThread {
            compose.activity.setContent {
                PacenoteTheme {
                    SummaryContent(
                        load = { window, periods ->
                            flow {
                                if (window.period == Period.MONTH) ready.await()
                                if (periods != window.offsets) older.await()
                                emit(window.reviews(emptyList(), emptyList(), emptyList(), emptyList(), periods))
                            }
                        },
                        onDetail = {},
                    )
                }
            }
        }
        val weeks = "これまでの12週"
        awaitText(weeks)
        compose.onNodeWithText("月").performClick()
        compose.onNodeWithText(weeks, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(weeks).assertDoesNotExist()
        compose.onNodeWithContentDescription("前の期間").assertDoesNotExist()
        compose.onNodeWithText("週").performClick()
        compose.onNodeWithText("月").performClick()
        ready.complete(Unit)
        awaitText("これまでの6か月")
        compose.onNodeWithText(weeks).assertDoesNotExist()
        val previous = compose.onNodeWithContentDescription("前の期間")
        previous.assertIsDisplayed()
        repeat(6) { previous.performClick() }
        val month = java.time.YearMonth.now()

        fun title(offset: Long): String {
            val date = month.minusMonths(offset)
            return compose.activity.getString(R.string.detail_title, date.year, date.monthValue)
        }
        compose.onNodeWithText(title(5), useUnmergedTree = true).assertIsDisplayed()
        previous.assertDoesNotExist()
        older.complete(Unit)
        awaitText(title(6))
        previous.assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun switchesPeriodMovesBackAndOpensDetail() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        val repository = (compose.activity.application as PacenoteApplication).container.repository
        runBlocking {
            repository.saveRoutine(
                RoutineInput("読書", 0, emptySet(), Reminder.Off, "a", Period.MONTH, 1),
                WeekStart.MONDAY,
            )
        }
        awaitText("ふりかえり")
        compose.onNodeWithText("ふりかえり").performClick()
        awaitText("対象のルーティーンがありません")
        compose.onNodeWithText("これまでの12週").performScrollTo()
        compose.onAllNodes(hasContentDescription("対象外", substring = true)).assertCountEquals(12)
        compose.onNodeWithText("月").performClick()
        awaitText("読書")
        compose.onNodeWithContentDescription("次の期間").assertIsNotEnabled()
        compose.onNodeWithContentDescription("1回中0回").assertIsDisplayed()
        compose.onNodeWithContentDescription("前の期間").performClick()
        awaitText("対象のルーティーンがありません")
        compose.onNodeWithText("これまでの6か月").performScrollTo()
        compose.onAllNodes(hasContentDescription("対象外", substring = true)).assertCountEquals(5)
        compose.onNodeWithContentDescription("達成率0%（進行中）", substring = true).assertExists()
        compose.onNodeWithContentDescription("次の期間").performScrollTo().performClick()
        compose.onNodeWithContentDescription("1回中0回、目安", substring = true).performScrollTo().performClick()
        awaitText("編集")
    }
}
