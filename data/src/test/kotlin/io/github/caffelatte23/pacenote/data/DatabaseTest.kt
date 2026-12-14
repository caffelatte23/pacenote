package io.github.caffelatte23.pacenote.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val id = "01912345-0000-7000-8000-000000000001"
    private val other = "01912345-0000-7000-8000-000000000002"
    private val now = "2026-03-01T00:00:00Z"
    private val date = LocalDate.parse("2026-03-01")

    @get:Rule
    val helper =
        MigrationTestHelper(
            instrumentation,
            instrumentation.targetContext.getDatabasePath("migration"),
            AndroidSQLiteDriver(),
            PacenoteDatabase::class,
        )

    @Test
    fun exportedSchemaOpensWithExistingData() {
        helper.createDatabase(1).use {
            it.execSQL("INSERT INTO setting VALUES ('theme', 'mint', '$now')")
        }
        helper.runMigrationsAndValidate(1).use {
            it.prepare("SELECT value FROM setting").use { statement ->
                check(statement.step())
                assertEquals("mint", statement.getText(0))
            }
        }
    }

    private fun withDao(test: suspend PacenoteDatabase.(PacenoteDao) -> Unit) =
        runBlocking {
            val db = Room.inMemoryDatabaseBuilder(instrumentation.targetContext, PacenoteDatabase::class.java).build()
            try {
                db.test(db.dao())
            } finally {
                db.close()
            }
        }

    @Test
    fun deletingRoutineCascadesToTargetsLogsAndPauses() =
        withDao { dao ->
            val sql = openHelper.writableDatabase
            sql.query("PRAGMA foreign_keys").use {
                check(it.moveToFirst())
                assertEquals(1, it.getInt(0))
            }
            dao.save(RoutineEntity(id, "Walk", 0, 0, "off", null, "a", null, now, now, null))
            dao.save(TargetEntity(id, id, "month", 1, date.toString(), now, null))
            dao.save(LogEntity(id, id, date.toString(), now, "app", now, null))
            dao.save(PauseEntity(id, id, date.toString(), null, now, null))

            sql.execSQL("DELETE FROM routine WHERE id = ?", arrayOf(id))

            for (table in listOf("routine_target", "log", "pause")) {
                sql.query("SELECT COUNT(*) FROM $table").use {
                    check(it.moveToFirst())
                    assertEquals(table, 0, it.getInt(0))
                }
            }
        }

    @Test
    fun queriesFilterTombstonesAndRespectLocalDates() =
        withDao { dao ->
            val routine = RoutineEntity(id, "Walk", 0, 0, "off", null, "b", null, now, now, null)
            dao.save(routine)
            dao.save(routine.copy(id = other, sortOrder = "a"))
            assertEquals(listOf(other, id), dao.routines().first().map { it.id })
            val target = TargetEntity(id, id, "month", 1, date.toString(), now, null)
            val pause = PauseEntity(id, id, date.toString(), null, now, null)
            dao.save(target)
            dao.save(pause)
            dao.save(target.copy(id = other, deletedAt = now))
            dao.save(pause.copy(id = other, deletedAt = now))
            assertEquals(listOf(target), dao.targets(id).first())
            assertEquals(listOf(pause), dao.pauses(id).first())
            val log = LogEntity(id, id, date.toString(), now, "app", now, null)
            dao.save(log)
            dao.save(log.copy(id = other, occurredOn = date.plusDays(1).toString()))
            assertEquals(listOf(log), dao.logs(id, date.toString(), date.toString()).first())
            assertEquals(emptyList<LogEntity>(), dao.logs(other, date.toString(), date.toString()).first())
            dao.save(log.copy(deletedAt = now))
            dao.save(routine.copy(deletedAt = now))
            assertEquals(emptyList<LogEntity>(), dao.logs(id, date.toString(), date.toString()).first())
            assertEquals(listOf(other), dao.routines().first().map { it.id })
        }

    @Test
    fun settingFlowEmitsReplacementForSameKey() =
        withDao { dao ->
            val mint = SettingEntity("theme", "mint", now)
            val night = mint.copy(value = "night")
            dao.save(mint)
            val changes =
                withTimeout(10.seconds) {
                    dao
                        .settings()
                        .onEach { if (it == listOf(mint)) dao.save(night) }
                        .take(2)
                        .toList()
                }
            assertEquals(listOf(listOf(mint), listOf(night)), changes)
        }
}
