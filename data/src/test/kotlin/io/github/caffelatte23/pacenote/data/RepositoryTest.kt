package io.github.caffelatte23.pacenote.data

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.WeekStart
import io.github.caffelatte23.pacenote.core.paceOn
import io.github.caffelatte23.pacenote.core.targetOn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RepositoryTest {
    private val db =
        Room
            .inMemoryDatabaseBuilder(
                InstrumentationRegistry.getInstrumentation().targetContext,
                PacenoteDatabase::class.java,
            ).build()
    private var now = OffsetDateTime.parse("2026-12-15T01:00:00+09:00")
    private val today = now.toLocalDate()
    private val monday = WeekStart.MONDAY
    private var writes = 0
    private val repo =
        PacenoteRepository(db, { now }, Random(1)) {
            check(!db.inTransaction())
            writes++
        }
    private val walk = RoutineInput("Walk", 0, emptySet(), Reminder.Off, "a", Period.WEEK, 2)

    @Test
    fun backupReplacesAllTablesIncludingCancelledLogs() =
        runBlocking {
            val empty = repo.backup.exportJson()
            val id = repo.saveRoutine(walk, monday)
            repo.cancelLog(repo.addLog(id))
            repo.pause(id, today)
            repo.settings.save("theme", "mint")
            val json = repo.backup.exportJson()
            assertTrue(json.contains("Walk"))
            assertTrue(
                db
                    .dao()
                    .backupLogs()
                    .single()
                    .deletedAt != null,
            )
            repo.backup.restore(empty)
            assertEquals(empty, repo.backup.exportJson())
            repo.backup.restore(json)
            assertEquals(json, repo.backup.exportJson())
            assertTrue(
                db
                    .dao()
                    .backupLogs()
                    .single()
                    .deletedAt != null,
            )
        }

    @Test
    fun invalidBackupLeavesOriginalDataUntouched() =
        runBlocking {
            val id = repo.saveRoutine(walk, monday)
            repo.addLog(id)
            repo.settings.save("theme", "mint")
            val json = repo.backup.exportJson()
            val key = id.value.toString()
            for (bad in listOf(
                json.dropLast(1),
                json.replace("\"version\":1", "\"version\":2"),
                json.replace("\"name\":\"Walk\",", ""),
                json.replace("\"targetCount\":2", "\"targetCount\":\"2\""),
                json.replace(key, "invalid"),
                json.replace(today.toString(), "2026-02-30"),
                json.replaceFirst(key, uuidV7(now.toInstant(), Random(42)).value.toString()),
                json.replace("mint", "unknown"),
            )) {
                assertTrue(runCatching { repo.backup.restore(bad) }.isFailure)
                assertEquals(json, repo.backup.exportJson())
            }
        }

    @Test
    fun failedInsertRollsBackReplacement() =
        runBlocking {
            repo.saveRoutine(walk, monday)
            val json = repo.backup.exportJson()
            repo.settings.save("theme", "mint")
            val before = repo.backup.exportJson()
            db.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER fail BEFORE INSERT ON routine_target BEGIN SELECT RAISE(ABORT, 'error'); END",
            )
            assertTrue(runCatching { repo.backup.restore(json) }.isFailure)
            assertEquals(before, repo.backup.exportJson())
        }

    @After
    fun close() = db.close()

    @Test
    fun onboardingUsesSavedWeekAndKeepsSettings() =
        runBlocking {
            assertEquals(
                false,
                repo.settings.values
                    .first()
                    .onboarded,
            )
            repo.settings.save("week_start", "sun")
            repo.settings.completeOnboarding(listOf(walk))
            val saved = repo.settings.values.first()
            assertEquals(true, saved.onboarded)
            assertEquals(WeekStart.SUNDAY, saved.weekStart)
            val target =
                repo
                    .observe(today..today)
                    .first()
                    .targets
                    .single()
            assertEquals(Period.WEEK.rangeContaining(today, saved.weekStart).start, target.effectiveFrom)
        }

    @Test
    fun settingsKeepOtherKeysAndReplaceTheSameKey() =
        runBlocking {
            val defaults = repo.settings.values.first()
            assertEquals(monday, defaults.weekStart)
            assertEquals("08:00", defaults.morning.toString())
            assertEquals(true, defaults.autoNight)
            assertEquals(true, defaults.notifications)
            repo.settings.save("week_start", "sun")
            repo.settings.save("theme", "mint")
            repo.settings.save("theme", "simple")
            repo.settings.save("theme_auto_night", "false")
            repo.settings.save("morning_time", "25:00")
            assertEquals(
                defaults.morning,
                repo.settings.values
                    .first()
                    .morning,
            )
            repo.settings.save("morning_time", "07:05")
            val settings = repo.settings.values.first()
            assertEquals(WeekStart.SUNDAY, settings.weekStart)
            assertEquals(AppTheme.SIMPLE, settings.theme)
            assertEquals(false, settings.autoNight)
            assertEquals("07:05", settings.morning.toString())
        }

    @Test
    fun movingPastHiddenRowsOnlyChangesTheMovedRoutine() =
        runBlocking {
            val first = repo.saveRoutine(walk, monday)
            val second = repo.saveRoutine(walk.copy(sortOrder = "b", period = Period.MONTH), monday)
            val third = repo.saveRoutine(walk.copy(sortOrder = "c"), monday)
            val before = repo.observe(today..today).first()
            now = now.plusMinutes(1)
            repo.moveRoutine(third, first, after = true)
            val result = repo.observe(today..today).first()
            assertEquals(listOf(first, third, second), result.routines.map { it.id })
            assertEquals(before.routines.take(2), result.routines.filterNot { it.id == third })
            assertEquals(now.toInstant(), result.routines[1].updatedAt)
            assertEquals(before.targets.toSet(), result.targets.toSet())
        }

    @Test
    fun uuidUsesEpochMillisAndInjectedRandom() {
        val instant = now.toInstant()
        val id = uuidV7(instant, Random(1))
        assertEquals(instant.toEpochMilli(), id.value.mostSignificantBits ushr 16)
        assertEquals(id, uuidV7(instant, Random(1)))
    }

    @Test
    fun changingWeekToMonthPreservesNovember() =
        runBlocking {
            now = now.minusMonths(1)
            val id = repo.saveRoutine(walk, monday)
            val november = now.toLocalDate()
            now = now.plusMonths(1).minusDays(1)
            repo.saveRoutine(walk.copy(targetCount = 3), monday, id)
            val data = repo.observe(november..today)
            val before = data.first()
            assertEquals(LocalDate.parse("2026-12-14"), before.targets.maxOf { it.effectiveFrom })
            now = now.plusDays(1)
            val monthly = walk.copy(period = Period.MONTH)
            repo.saveRoutine(monthly, monday, id)
            repo.saveRoutine(monthly.copy(name = "Run"), monday, id)
            val after = data.first()
            val routine = after.routines.single()
            assertEquals("Run", routine.name)
            val current = requireNotNull(routine.targetOn(today, after.targets))
            assertEquals(Period.MONTH, current.period)
            assertEquals(LocalDate.parse("2026-12-01"), current.effectiveFrom)
            assertEquals(
                before.targets.minBy { it.effectiveFrom },
                routine.paceOn(november, monday, after.targets)!!.target,
            )
            assertEquals(2, after.targets.size)
            db.openHelper.readableDatabase
                .query(
                    "SELECT updated_at, deleted_at FROM routine_target WHERE effective_from='2026-12-14'",
                ).use {
                    assertTrue(it.moveToFirst())
                    assertEquals(now.toInstant().toString(), it.getString(0))
                    assertEquals(it.getString(0), it.getString(1))
                }
            assertEquals(4, writes)
        }

    @Test
    fun observingSameWeekEditEmitsOnlyTheReplacement() =
        runBlocking {
            val sunday = WeekStart.SUNDAY
            val id = repo.saveRoutine(walk, sunday)
            val replacement =
                withTimeout(10.seconds) {
                    repo
                        .observe(today..today)
                        .onEach {
                            if (it.targets.single().targetCount == 2) {
                                repo.saveRoutine(walk.copy(targetCount = 3), sunday, id)
                            }
                        }.first { it.targets.single().targetCount == 3 }
                }
            assertEquals(LocalDate.parse("2026-12-13"), replacement.targets.single().effectiveFrom)
            assertEquals(2, writes)
        }

    @Test
    fun failedTargetInsertRollsBackEditAndRetirement() =
        runBlocking {
            val id = repo.saveRoutine(walk, monday)
            val data = repo.observe(today..today)
            val before = data.first()
            db.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER fail BEFORE INSERT ON routine_target BEGIN SELECT RAISE(ABORT, 'failed'); END",
            )
            val result = runCatching { repo.saveRoutine(walk.copy(name = "Run", targetCount = 3), monday, id) }
            assertTrue(result.isFailure)
            assertEquals(before, data.first())
            assertEquals(1, writes)
        }

    @Test
    fun addLogAcceptsTodayAndYesterdayButRejectsTomorrow() =
        runBlocking {
            val id = repo.saveRoutine(walk, monday)
            val yesterday = today.minusDays(1)
            val tomorrow = today.plusDays(1)
            val data = repo.observe(yesterday..tomorrow)
            val result = runCatching { repo.addLog(id, tomorrow) }
            assertTrue(result.exceptionOrNull() is IllegalArgumentException)
            assertTrue(data.first().logs.isEmpty())
            assertEquals(1, writes)

            repo.addLog(id, today)
            repo.addLog(id, yesterday)
            val logs = data.first().logs
            assertEquals(listOf(yesterday, today), logs.map { it.occurredOn }.sorted())
            assertEquals(3, writes)
        }

    @Test
    fun rangeIncludesMultipleRoutinesAndCancellationLeavesTombstone() =
        runBlocking {
            val id = repo.saveRoutine(walk, monday)
            val other = repo.saveRoutine(walk, monday)
            val log = repo.addLog(id)
            repo.addLog(other)
            repo.addLog(id, today.minusDays(1))
            val data = repo.observe(today..today)
            assertEquals(
                setOf(id, other),
                data
                    .first()
                    .logs
                    .map { it.routineId }
                    .toSet(),
            )
            now = now.plusMinutes(1)
            repo.cancelLog(log)
            assertEquals(
                other,
                data
                    .first()
                    .logs
                    .single()
                    .routineId,
            )
            db.openHelper.readableDatabase
                .query(
                    "SELECT updated_at, deleted_at FROM log WHERE deleted_at IS NOT NULL",
                ).use {
                    assertTrue(it.moveToFirst())
                    assertEquals(now.toInstant().toString(), it.getString(0))
                    assertEquals(it.getString(0), it.getString(1))
                }
            assertEquals(6, writes)
        }

    @Test
    fun permanentDeletionRequiresArchiveAndCascades() =
        runBlocking {
            val id = repo.saveRoutine(walk, monday)
            repo.pause(id, today)
            repo.addLog(id, today.minusDays(1))
            repo.cancelLog(repo.addLog(id))
            assertTrue(runCatching { repo.archive.delete(id) }.exceptionOrNull() is IllegalStateException)
            repo.setArchived(id, true)
            assertEquals(
                1,
                repo
                    .archive.rows
                    .first()
                    .single()
                    .total,
            )
            repo.archive.delete(id)
            for (table in listOf("routine", "routine_target", "log", "pause")) {
                db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table").use {
                    assertTrue(it.moveToFirst())
                    assertEquals(0, it.getInt(0))
                }
            }
        }

    @Test
    fun resumeAndRestoreKeepHistory() =
        runBlocking {
            val id = repo.saveRoutine(walk, monday)
            val pause = repo.pause(id, today)
            repo.setArchived(id, true)
            val data = repo.observe(today..today)
            assertEquals(
                now.toInstant(),
                data
                    .first()
                    .routines
                    .single()
                    .archivedAt,
            )
            now = now.plusDays(1)
            repo.resume(pause)
            repo.setArchived(id, false)
            val restored = data.first()
            assertEquals(null, restored.routines.single().archivedAt)
            assertEquals(today, restored.pauses.single().endOn)
            assertEquals(5, writes)
        }
}
