package io.github.caffelatte23.pacenote

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.WeekStart
import io.github.caffelatte23.pacenote.core.targetOn
import io.github.caffelatte23.pacenote.data.RoutineInput
import io.github.caffelatte23.pacenote.theme.PacenoteTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = PacenoteApplication::class)
class EditScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()
    private val repository get() = (compose.activity.application as PacenoteApplication).container.repository
    private var closed = false
    private val today = LocalDate.now()

    private fun show(id: String? = null) {
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent { PacenoteTheme { EditScreen(id, onClose = { closed = true }) } }
        }
        compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodesWithText("名前").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun click(label: String) = compose.onNodeWithText(label).performScrollTo().performClick()

    private fun saved() =
        runBlocking {
            compose.waitUntil(timeoutMillis = 5_000) { closed }
            repository.observe(today..today).first()
        }

    private fun awaitLabel(label: String) {
        compose.waitUntil(
            timeoutMillis = 5_000,
        ) { compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun createWalk() =
        runBlocking {
            repository.saveRoutine(
                RoutineInput("散歩", 0, emptySet(), Reminder.Off, "z", Period.DAY, 1),
                WeekStart.MONDAY,
            )
        }

    @Test
    fun pauseOptionsCancelOpenAndResume() {
        show(createWalk().value.toString())
        click("しばらくお休みする")
        compose.onNodeWithText("2週間").assertIsSelected()
        click("1週間")
        click("1か月")
        click("やめる")
        click("しばらくお休みする")
        click("再開するまで")
        click("お休みする")
        awaitLabel("再開する")
        assertEquals(
            null,
            runBlocking {
                repository
                    .observe(today..today)
                    .first()
                    .pauses
                    .single()
                    .endOn
            },
        )
        click("再開する")
        awaitLabel("しばらくお休みする")
        assertEquals(
            0,
            runBlocking {
                repository
                    .observe(today..today)
                    .first()
                    .pauses.size
            },
        )
    }

    @Test
    fun twoWeekPauseIncludesTodayAndEndsBeforeAutomaticResume() {
        show(createWalk().value.toString())
        click("しばらくお休みする")
        click("お休みする")
        awaitLabel("再開する")
        val pause =
            runBlocking {
                repository
                    .observe(today..today)
                    .first()
                    .pauses
                    .single()
            }
        assertEquals(today, pause.startOn)
        assertEquals(today.plusWeeks(2).minusDays(1), pause.endOn)
    }

    @Test
    fun archiveRestoreCancelThenConfirmDeletion() {
        val id = createWalk()
        show(id.value.toString())
        click("しまう（記録は残ります）")
        assertEquals(id, saved().routines.single { it.archivedAt != null }.id)
        val activity = compose.activity
        compose.runOnUiThread {
            activity.setContent { PacenoteTheme { ArchiveScreen(onClose = {}) } }
        }
        awaitLabel("戻す")
        compose.onNodeWithText("戻す").performClick()
        awaitLabel("しまったルーティーンはありません")
        assertEquals(null, saved().routines.single().archivedAt)
        runBlocking { repository.setArchived(id, true) }
        awaitLabel("完全に削除")
        compose.onNodeWithText("完全に削除").performClick()
        compose.onNodeWithText("元に戻せません", substring = true).assertExists()
        compose.onNodeWithText("やめる").performClick()
        compose.onNodeWithText("完全に削除").performClick()
        compose.onNodeWithText("削除する").performClick()
        awaitLabel("しまったルーティーンはありません")
        assertEquals(0, saved().routines.size)
    }

    @Test
    fun rejectsBlankAndLongNamesThenAppendsWithSelectedOptions() {
        createWalk()
        show()
        val name = compose.onNodeWithContentDescription("名前")
        for (invalid in listOf(" ", "あ".repeat(41))) {
            name.performTextReplacement(invalid)
            compose.onNodeWithText("追加").performClick()
            compose.onNodeWithText("名前を1〜40文字で入力してください").assertExists()
        }
        name.performTextReplacement("読書")
        compose.onNodeWithContentDescription("ミント").performScrollTo().performClick()
        click("月ごと")
        compose.onNodeWithContentDescription("回数を増やす").performScrollTo().performClick()
        compose.onNodeWithText("目安は10日に1回。", substring = true).assertExists()
        click("火")
        click("決まった時刻に")
        compose.onNodeWithText("20時").onParent().performScrollTo()
        click("20時")
        click("01分")
        compose.onNodeWithText("追加").performClick()
        val data = saved()
        assertEquals(listOf("散歩", "読書"), data.routines.map { it.name })
        val row = data.routines.last()
        assertEquals(1, row.colorSlot)
        assertEquals(setOf(DayOfWeek.TUESDAY), row.preferredDays)
        assertEquals(Reminder.Time(LocalTime.of(20, 1)), row.reminder)
        assertEquals(3, row.targetOn(today, data.targets)?.targetCount)
    }

    @Test
    fun editsSameRoutineAndKeepsHiddenDaysAndTime() {
        val reminder = Reminder.Time(LocalTime.of(17, 25))
        val days = setOf(DayOfWeek.MONDAY)
        val id =
            runBlocking {
                repository.saveRoutine(
                    RoutineInput("ジム", 2, days, reminder, "m", Period.WEEK, 7),
                    WeekStart.MONDAY,
                )
            }
        show(id.value.toString())
        compose.onNodeWithText("週ごと").assertIsSelected()
        compose.onNodeWithContentDescription("回数を増やす").assertIsNotEnabled()
        compose.onNodeWithText("やりやすい曜日の 17:25").assertExists()
        click("毎日")
        compose.onNodeWithContentDescription("回数を増やす").assertDoesNotExist()
        compose.onNodeWithText("保存").performClick()
        val data = saved()
        val row = data.routines.single()
        assertEquals(id, row.id)
        assertEquals("ジム", row.name)
        assertEquals("m", row.sortOrder)
        assertEquals(reminder, row.reminder)
        assertEquals(days, row.preferredDays)
        assertEquals(Period.DAY, row.targetOn(today, data.targets)?.period)
    }

    @Test
    fun cancelLeavesDatabaseEmpty() {
        show()
        compose.onNodeWithText("キャンセル").performClick()
        assertEquals(0, saved().routines.size)
    }
}
