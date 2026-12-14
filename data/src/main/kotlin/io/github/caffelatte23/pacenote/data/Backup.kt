package io.github.caffelatte23.pacenote.data

import androidx.room.Insert
import androidx.room.Query
import androidx.room.withTransaction
import io.github.caffelatte23.pacenote.core.LateTolerance
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import java.time.Instant
import java.time.LocalTime

internal interface BackupDao {
    @Query("SELECT * FROM routine ORDER BY id")
    suspend fun backupRoutines(): List<RoutineEntity>

    @Query("SELECT * FROM routine_target ORDER BY id")
    suspend fun backupTargets(): List<TargetEntity>

    @Query("SELECT * FROM log ORDER BY id")
    suspend fun backupLogs(): List<LogEntity>

    @Query("SELECT * FROM pause ORDER BY id")
    suspend fun backupPauses(): List<PauseEntity>

    @Query("SELECT * FROM setting ORDER BY key")
    suspend fun backupSettings(): List<SettingEntity>

    @Query("DELETE FROM routine")
    suspend fun clearRoutines()

    @Query("DELETE FROM setting")
    suspend fun clearSettings()

    @Insert
    suspend fun restore(
        routines: List<RoutineEntity>,
        targets: List<TargetEntity>,
        logs: List<LogEntity>,
        pauses: List<PauseEntity>,
        settings: List<SettingEntity>,
    )
}

private const val VERSION = 1

@Serializable
private data class Snapshot(
    val version: Int,
    val routine: List<RoutineEntity>,
    @kotlinx.serialization.SerialName("routine_target") val targets: List<TargetEntity>,
    val log: List<LogEntity>,
    val pause: List<PauseEntity>,
    val setting: List<SettingEntity>,
) {
    fun validate() {
        require(version == VERSION)
        val ids = routine.map { it.id }.toSet()
        require(ids.size == routine.size)
        routine.forEach {
            require(it.sortOrder.isNotEmpty() && !it.sortOrder.endsWith('!') && it.sortOrder.all { c -> c in '!'..'~' })
            require(it.toCore().toEntity() == it)
        }
        targets.forEach { require(it.routineId in ids && it.toCore().toEntity() == it) }
        log.forEach { require(it.routineId in ids && it.toCore().toEntity() == it) }
        pause.forEach { require(it.routineId in ids && it.toCore().toEntity() == it) }
        setting.forEach { it.validate() }
    }
}

private fun SettingEntity.validate() {
    Instant.parse(updatedAt)
    require(
        when (key) {
            "week_start" -> value == "mon" || value == "sun"
            "late_tolerance" -> LateTolerance.entries.any { it.name.lowercase() == value }
            "theme" -> AppTheme.entries.any { it.name.lowercase() == value }
            "morning_time" -> LocalTime.parse(value).let { it.second == 0 && it.nano == 0 && it.toString() == value }
            "notifications_enabled", "theme_auto_night", "onboarded" -> value.toBooleanStrictOrNull() != null
            else -> false
        },
    )
}

class Backup internal constructor(
    private val db: PacenoteDatabase,
    private val afterWrite: () -> Unit,
) {
    private val dao = db.dao()

    suspend fun exportJson(): String {
        val snapshot =
            db.withTransaction {
                Snapshot(
                    VERSION,
                    dao.backupRoutines(),
                    dao.backupTargets(),
                    dao.backupLogs(),
                    dao.backupPauses(),
                    dao.backupSettings(),
                )
            }
        return Json.encodeToString(snapshot)
    }

    suspend fun restore(json: String) {
        val snapshot = Json.decodeFromString<Snapshot>(json)
        val tree = Json.parseToJsonElement(json)
        // 数値を引用符で囲んだ場合もデコーダーが受け入れるため、型を照合する。
        require(Json.encodeToJsonElement(snapshot) == tree)
        snapshot.validate()
        db.withTransaction {
            dao.clearRoutines()
            dao.clearSettings()
            with(snapshot) { dao.restore(routine, targets, log, pause, setting) }
        }
        afterWrite()
    }
}
