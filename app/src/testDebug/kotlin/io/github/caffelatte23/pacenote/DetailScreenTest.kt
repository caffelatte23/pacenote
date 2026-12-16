package io.github.caffelatte23.pacenote

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import io.github.caffelatte23.pacenote.core.WeekStart
import io.github.caffelatte23.pacenote.core.paceOn
import io.github.caffelatte23.pacenote.data.seedSamples
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h844dp", sdk = [35], application = ReturningApplication::class)
class DetailScreenTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val timeout = 5000L

    private fun awaitText(text: String) {
        compose.waitUntil(timeout) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun pausesAndResumesDirectlyFromDetail() {
        val container = (compose.activity.application as PacenoteApplication).container
        runBlocking { container.seedSamples(compose.activity.resources) }
        awaitText("今日のこと")
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("ジム"))
        compose.onNodeWithText("ジム").performScrollTo().performClick()
        awaitText("しばらくお休みする")
        val pause = compose.onNodeWithText("しばらくお休みする").performScrollTo()
        val bounds = pause.fetchSemanticsNode().boundsInRoot
        val stats = compose.onNodeWithTag("historyStats").fetchSemanticsNode().boundsInRoot
        assertEquals(stats.left, bounds.left)
        assertEquals(stats.right, bounds.right)
        pause.performClick()
        compose.onNodeWithText("ジムをしばらくお休み").assertExists()
        compose.onNodeWithText("お休みする").performScrollTo().performClick()
        awaitText("再開する")
        compose.onNodeWithText("再開する").performScrollTo().performClick()
        awaitText("しばらくお休みする")
        compose.onNodeWithText("これまで").assertExists()
    }

    @Test fun sampleHistoryTracksPastLogAndCancellation() {
        val container = (compose.activity.application as PacenoteApplication).container
        val today = LocalDate.now()
        val data =
            runBlocking {
                container.seedSamples(compose.activity.resources)
                container.repository.observe(LocalDate.MIN..today).first()
            }
        val gym = data.routines.single { it.name == "ジム" }
        val pace = requireNotNull(gym.paceOn(today, WeekStart.MONDAY, data.targets, data.logs))
        awaitText("今日のこと")
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("ジム"))
        compose.onNodeWithText("ジム").performScrollTo().performClick()
        awaitText("6/8週")
        compose.onNodeWithText("3週").assertExists()
        val description = compose.activity.getString(R.string.now_pace, pace.adjustedTarget, 0, pace.expected)
        compose.onNodeWithContentDescription(description).assertExists()
        if (today.dayOfMonth < today.lengthOfMonth()) {
            val future = "${today.monthValue}月${today.dayOfMonth + 1}日、これから"
            compose.onNodeWithContentDescription(future).assertIsNotEnabled()
        }
        compose.onNodeWithText("これまで").performScrollTo()
        val past = today.with(java.time.DayOfWeek.MONDAY).minusDays(1)
        if (past.month != today.month) {
            compose.onNodeWithText("前月").performScrollTo().performClick()
            compose.onNodeWithText("これまで").performScrollTo()
        }
        val date = "${past.monthValue}月${past.dayOfMonth}日、"
        val add = date + "記録なし、タップで記録"
        compose
            .onNodeWithContentDescription(add)
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        awaitText("23回")
        val cancel = date + "1回記録、最新の1件を取消"
        compose.onNodeWithContentDescription(cancel).performScrollTo().performClick()
        awaitText("22回")
        compose.onNodeWithContentDescription(add).assertExists()
    }
}
