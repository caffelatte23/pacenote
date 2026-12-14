package io.github.caffelatte23.pacenote.data

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.WeekStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.OffsetDateTime
import kotlin.random.Random

class RepositoryDeviceTest {
    @Test
    fun backupFileRoundTrip() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val db = Room.inMemoryDatabaseBuilder(context, PacenoteDatabase::class.java).build()
            val file = java.io.File.createTempFile("pacenote", ".json", context.cacheDir)
            try {
                val repo = PacenoteRepository(db, OffsetDateTime::now, Random.Default) {}
                val input = RoutineInput("散歩", 0, emptySet(), Reminder.Off, "a", Period.WEEK, 2)
                val id = repo.saveRoutine(input, WeekStart.MONDAY)
                repo.cancelLog(repo.addLog(id))
                repo.pause(id, java.time.LocalDate.now())
                repo.settings.save("theme", "mint")
                val before = repo.backup.exportJson()
                file.writeText(before)
                repo.settings.save("theme", "night")
                repo.backup.restore(file.readText())
                assertEquals(before, repo.backup.exportJson())
            } finally {
                db.close()
                file.delete()
            }
        }

    @Test
    fun recordAndCancel() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val db = Room.inMemoryDatabaseBuilder(context, PacenoteDatabase::class.java).build()
            try {
                val now = OffsetDateTime.now()
                val today = now.toLocalDate()
                val repository = PacenoteRepository(db, { now }, Random.Default) {}
                val input = RoutineInput("test", 0, emptySet(), Reminder.Off, "a", Period.WEEK, 2)
                val id = repository.saveRoutine(input, WeekStart.MONDAY)
                val logId = repository.addLog(id)
                val flow = repository.observe(today..today)
                val log = flow.first().logs.single()
                assertEquals(logId, log.id)
                assertEquals(id, log.routineId)
                assertEquals(today, log.occurredOn)
                repository.cancelLog(logId)
                assertTrue(flow.first().logs.isEmpty())
            } finally {
                db.close()
            }
        }
}
