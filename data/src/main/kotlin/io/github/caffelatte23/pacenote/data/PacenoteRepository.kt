package io.github.caffelatte23.pacenote.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import io.github.caffelatte23.pacenote.core.Log
import io.github.caffelatte23.pacenote.core.LogSource
import io.github.caffelatte23.pacenote.core.Pause
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.core.Reminder
import io.github.caffelatte23.pacenote.core.Routine
import io.github.caffelatte23.pacenote.core.Target
import io.github.caffelatte23.pacenote.core.UuidV7
import io.github.caffelatte23.pacenote.core.WeekStart
import io.github.caffelatte23.pacenote.core.sortOrderBetween
import io.github.caffelatte23.pacenote.core.targetOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random

class DataContainer(
    context: Context,
    afterWrite: () -> Unit = {},
) {
    internal val db =
        Room
            .databaseBuilder(
                context.applicationContext,
                PacenoteDatabase::class.java,
                "pacenote.db",
            ).build()
    val repository = PacenoteRepository(db, OffsetDateTime::now, Random.Default, afterWrite)
}

private const val SHIFT = 16
private const val VERSION = 0x7000L
private const val RANDA = 0xfffL
private const val RANDB = 0x3fff_ffff_ffff_ffffL

internal fun uuidV7(
    time: Instant,
    random: Random,
): UuidV7 {
    val high = (time.toEpochMilli() shl SHIFT) or VERSION or (random.nextLong() and RANDA)
    val low = Long.MIN_VALUE or (random.nextLong() and RANDB)
    return UuidV7(UUID(high, low))
}

data class RoutineInput(
    val name: String,
    val colorSlot: Int,
    val preferredDays: Set<DayOfWeek>,
    val reminder: Reminder,
    val sortOrder: String,
    val period: Period,
    val targetCount: Int,
)

data class RoutineData(
    val routines: List<Routine>,
    val targets: List<Target>,
    val pauses: List<Pause>,
    val logs: List<Log>,
)

data class ArchivedRoutine(
    val routine: Routine,
    val target: Target?,
    val total: Int,
)

class PacenoteRepository internal constructor(
    private val db: PacenoteDatabase,
    private val now: () -> OffsetDateTime,
    private val random: Random,
    private val afterWrite: () -> Unit,
) {
    private val dao = db.dao()

    val settings = Settings()

    inner class Settings internal constructor() {
        fun setting(key: String): Flow<String?> = dao.settings().map { rows -> rows.find { it.key == key }?.value }

        suspend fun saveSetting(
            key: String,
            value: String,
        ) = write { time -> dao.save(SettingEntity(key, value, time.toInstant().toString())) }

        suspend fun completeOnboarding(examples: List<RoutineInput>) =
            write { time ->
                val start = weekStart.first()
                var previous = dao.routines().lastOrNull()?.sortOrder
                for (example in examples) {
                    val order = sortOrderBetween(previous, null)
                    saveRoutine(example.copy(sortOrder = order), start, null, time)
                    previous = order
                }
                dao.save(SettingEntity("onboarded", "true", time.toInstant().toString()))
            }
    }

    fun observe(
        range: ClosedRange<LocalDate>,
        id: String? = null,
    ): Flow<RoutineData> =
        db.invalidationTracker
            .createFlow("routine", "routine_target", "pause", "log")
            .map {
                db.withTransaction {
                    val start = range.start.toString()
                    val end = range.endInclusive.toString()
                    if (id != null) {
                        RoutineData(
                            listOfNotNull(dao.routine(id)?.toCore()),
                            dao.targets(id).first().map { it.toCore() },
                            dao.pauses(id).first().map { it.toCore() },
                            dao.logs(id, start, end).first().map { it.toCore() },
                        )
                    } else {
                        RoutineData(
                            dao.routines().map { it.toCore() },
                            dao.allTargets().map { it.toCore() },
                            dao.allPauses().map { it.toCore() },
                            dao.rangeLogs(start, end).map { it.toCore() },
                        )
                    }
                }
            }.flowOn(Dispatchers.IO)

    private suspend fun <T> write(block: suspend (OffsetDateTime) -> T): T =
        db.withTransaction { block(now()) }.also { afterWrite() }

    suspend fun saveRoutine(
        input: RoutineInput,
        weekStart: WeekStart,
        id: UuidV7? = null,
    ): UuidV7 = write { time -> saveRoutine(input, weekStart, id, time) }

    private suspend fun saveRoutine(
        input: RoutineInput,
        weekStart: WeekStart,
        id: UuidV7?,
        time: OffsetDateTime,
    ): UuidV7 {
        val old = id?.let { dao.requireRoutine(it) }
        val stamp = time.toInstant()
        val key = id ?: uuidV7(stamp, random)
        val row =
            Routine(
                key,
                input.name,
                input.colorSlot,
                input.preferredDays,
                input.reminder,
                input.sortOrder,
                old?.createdAt ?: time,
                stamp,
                old?.archivedAt,
            ).toEntity()
        if (old == null) dao.insert(row) else dao.save(row)
        val today = time.toLocalDate()
        val current = old?.targetOn(today, dao.targets(row.id).first().map { it.toCore() })
        if (current?.period != input.period || current.targetCount != input.targetCount) {
            val start = input.period.rangeContaining(today, weekStart).start
            val target = Target(uuidV7(stamp, random), key, input.period, input.targetCount, start, stamp)
            dao.retireTargets(row.id, start.toString(), stamp.toString())
            dao.save(target.toEntity())
        }
        return key
    }

    suspend fun addLog(
        id: UuidV7,
        date: LocalDate? = null,
        source: LogSource = LogSource.APP,
    ): UuidV7 =
        write { time ->
            val today = time.toLocalDate()
            require(date == null || date <= today)
            dao.requireRoutine(id)
            val stamp = time.toInstant()
            val key = uuidV7(stamp, random)
            dao.insert(Log(key, id, date ?: today, time, source, stamp).toEntity())
            key
        }

    suspend fun cancelLog(id: UuidV7) =
        write { time ->
            check(dao.cancelLog(id.value.toString(), time.toInstant().toString()) == 1)
        }

    suspend fun pause(
        id: UuidV7,
        start: LocalDate,
        end: LocalDate? = null,
    ): UuidV7 =
        write { time ->
            dao.requireRoutine(id)
            val stamp = time.toInstant()
            val key = uuidV7(stamp, random)
            dao.insert(Pause(key, id, start, end, stamp).toEntity())
            key
        }

    suspend fun resume(pauseId: UuidV7) =
        write { time ->
            val pause = requireNotNull(dao.pause(pauseId.value.toString())).toCore()
            val today = time.toLocalDate()
            require(pause.endOn?.isBefore(today) != true)
            val stamp = time.toInstant()
            val updated =
                if (pause.startOn >= today) {
                    pause.copy(deletedAt = stamp)
                } else {
                    pause.copy(endOn = today.minusDays(1))
                }
            dao.save(updated.copy(updatedAt = stamp).toEntity())
        }

    val weekStart: Flow<WeekStart> =
        dao.settings().map { settings ->
            if (settings.any { it.key == "week_start" && it.value == "sun" }) WeekStart.SUNDAY else WeekStart.MONDAY
        }

    suspend fun moveRoutine(
        id: UuidV7,
        anchor: UuidV7,
        after: Boolean,
    ) = write { time ->
        val rows = dao.routines().filterNot { it.id == id.value.toString() }
        val index = rows.indexOfFirst { it.id == anchor.value.toString() }
        if (index >= 0) {
            // Include hidden groups so the new key stays unique when a routine changes frequency.
            val slot = if (after) index + 1 else index
            val key = sortOrderBetween(rows.getOrNull(slot - 1)?.sortOrder, rows.getOrNull(slot)?.sortOrder)
            dao.save(dao.requireRoutine(id).copy(sortOrder = key, updatedAt = time.toInstant()).toEntity())
        }
    }

    val archive = Archive()

    inner class Archive internal constructor() {
        val rows: Flow<List<ArchivedRoutine>> =
            db.invalidationTracker
                .createFlow("routine", "routine_target", "log")
                .map {
                    db.withTransaction {
                        val targets = dao.allTargets().map { it.toCore() }
                        val today = now().toLocalDate()
                        dao
                            .archived()
                            .map {
                                val routine = it.routine.toCore()
                                ArchivedRoutine(routine, routine.targetOn(today, targets), it.total)
                            }.sortedByDescending { it.routine.archivedAt }
                    }
                }.flowOn(Dispatchers.IO)

        suspend fun delete(id: UuidV7) = write { check(dao.deleteArchived(id.value.toString()) == 1) }
    }

    suspend fun setArchived(
        id: UuidV7,
        archived: Boolean,
    ) = write { time ->
        val stamp = time.toInstant()
        dao.save(dao.requireRoutine(id).copy(archivedAt = if (archived) stamp else null, updatedAt = stamp).toEntity())
    }
}

private suspend fun PacenoteDao.requireRoutine(id: UuidV7) = requireNotNull(routine(id.value.toString())).toCore()
