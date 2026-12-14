package io.github.caffelatte23.pacenote

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import io.github.caffelatte23.pacenote.core.Period
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = PacenoteApplication::class)
class OnboardingScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun awaitText(text: String) {
        compose.waitUntil(5000L) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun firstLaunchSavesOnlyFinalSelectionAndOpensNow() {
        val repository = (compose.activity.application as PacenoteApplication).container.repository
        awaitText("はじめる")
        compose.onNodeWithText("はじめる").performClick()
        compose.onNodeWithText("ランニング").performScrollTo().performClick()
        compose.onNodeWithText("読書").performScrollTo().performClick()
        compose.onNodeWithText("1つ以上選んでください").assertIsNotEnabled()
        compose.onNodeWithText("部屋の掃除").performScrollTo().performClick()
        compose.onNodeWithText("1つで始める").performClick()
        compose.onNodeWithText("〈 戻る").performClick()
        compose.onNodeWithText("ジム").performScrollTo().performClick()
        compose.onNodeWithText("2つで始める").performClick()
        compose.onNodeWithText("あとで").performClick()
        awaitText("いま")
        compose.onNodeWithText("いま").assertIsSelected()
        runBlocking {
            assertEquals(
                true,
                repository.settings.values
                    .first()
                    .onboarded,
            )
            val today = LocalDate.now()
            val data = repository.observe(today..today).first()
            assertEquals(listOf("ジム", "部屋の掃除"), data.routines.map { it.name })
            assertEquals(setOf(Period.WEEK, Period.MONTH), data.targets.map { it.period }.toSet())
            assertEquals(2, data.routines.distinctBy { it.sortOrder }.size)
        }
    }

    @Test
    fun creatingMyOwnRoutineDoesNotAddDefaultExamples() {
        awaitText("はじめる")
        compose.onNodeWithText("はじめる").performClick()
        compose.onNodeWithText("＋ 自分で作る").performScrollTo().performClick()
        awaitText("新しいルーティーン")
        compose.onNodeWithContentDescription("名前").performTextReplacement("散歩")
        compose.onNodeWithText("追加").performClick()
        awaitText("あとで")
        assertNull(shadowOf(compose.activity).lastRequestedPermission)
        compose.onNodeWithText("あとで").performClick()
        awaitText("いま")
        assertNull(shadowOf(compose.activity).lastRequestedPermission)
        val repository = (compose.activity.application as PacenoteApplication).container.repository
        val today = LocalDate.now()
        val data = runBlocking { repository.observe(today..today).first() }
        assertEquals(listOf("散歩"), data.routines.map { it.name })
    }

    @Test
    fun completedLaunchSkipsWelcome() {
        awaitText("はじめる")
        val repository = (compose.activity.application as PacenoteApplication).container.repository
        runBlocking { repository.settings.save("onboarded", "true") }
        compose.activityRule.scenario.close()
        androidx.test.core.app.ActivityScenario.launch(MainActivity::class.java).use {
            awaitText("いま")
            compose.onNodeWithText("いま").assertIsSelected()
        }
    }
}
