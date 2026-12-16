package io.github.caffelatte23.pacenote

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = ReturningApplication::class)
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
    @Config(qualifiers = "w360dp-h640dp")
    fun largeTextKeepsPaceAndEditActionsReachable() {
        RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        add(Period.MONTH, 31)
        awaitText("今週")
        val week = compose.onNodeWithText("今週").fetchSemanticsNode().boundsInRoot
        val month = compose.onNodeWithText("今月").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(month.top >= week.bottom)
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasContentDescription("読書を1回記録"))
        compose.onNodeWithText("読書").performScrollTo().performClick()
        awaitText("日付をタップで記録・取消")
        compose.onNodeWithText("翌月").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("編集").performClick()
        awaitText("ルーティーンを編集")
        compose.onNodeWithText("保存").assertIsDisplayed()
        compose.onNodeWithText("キャンセル").assertIsDisplayed()
    }

    @Test
    fun emptyOpensAdd() {
        awaitText("ルーティーンを追加")
        compose.onNodeWithText("ルーティーンを追加").performClick()
        awaitText(compose.activity.getString(R.string.edit_add))
    }

    @Test
    fun monthlyPaceMatchesCoreAndWeekIsEmpty() {
        add(Period.MONTH, 31)
        val today = java.time.LocalDate.now()
        val repository = (compose.activity.application as PacenoteApplication).container.repository
        val data = runBlocking { repository.observe(today..today).first() }
        val pace = requireNotNull(data.routines.single().paceOn(today, WeekStart.MONDAY, data.targets))
        awaitText("0/${pace.adjustedTarget}")
        compose.onNodeWithText("月31回", substring = true).performScrollTo().assertIsDisplayed()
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
    fun completedChipOpensMonthlyDetailAndCreationLimitsCalendar() {
        val id = add(Period.MONTH)
        val repository = (compose.activity.application as PacenoteApplication).container.repository
        runBlocking { repository.addLog(id) }
        awaitText("今週も今月も、全部できました")
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("読書 1/1"))
        compose.onNodeWithText("読書 1/1").performScrollTo().performClick()
        awaitText("今日の記録を取り消す")
        compose.onNodeWithText("前月").assertIsNotEnabled()
        val today = java.time.LocalDate.now()
        if (today.dayOfMonth > 1) {
            val before = "${today.monthValue}月1日、作成前"
            compose.onNodeWithContentDescription(before).assertIsNotEnabled()
        }
        compose.onNodeWithText("今日の記録を取り消す").performScrollTo().performClick()
        awaitText("＋ 今日の分を記録")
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
    fun rapidLogsAreSavedEvenBeforeRecomposition() {
        add(Period.MONTH, 31)
        val action = "読書を1回記録"
        compose.waitUntil(
            5000L,
        ) { compose.onAllNodes(hasContentDescription(action)).fetchSemanticsNodes().isNotEmpty() }
        compose
            .onNodeWithContentDescription(action)
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick) { click ->
                repeat(3) { check(click()) }
            }
        val today = java.time.LocalDate.now()
        val repository = (compose.activity.application as PacenoteApplication).container.repository
        compose.waitUntil(5000L) {
            runBlocking {
                repository
                    .observe(today..today)
                    .first()
                    .logs.size == 3
            }
        }
    }

    @Test
    fun logCompletesAndUndoRestoresCard() {
        add(Period.WEEK)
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
        awaitText("＋ 今日の分を記録")
        compose.onNodeWithText("編集").assertIsDisplayed()
    }
}
