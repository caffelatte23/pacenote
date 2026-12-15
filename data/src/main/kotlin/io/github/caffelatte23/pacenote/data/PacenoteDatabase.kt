package io.github.caffelatte23.pacenote.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Database(
    entities = [RoutineEntity::class, TargetEntity::class, LogEntity::class, PauseEntity::class, SettingEntity::class],
    version = 1,
)
internal abstract class PacenoteDatabase : RoomDatabase() {
    abstract fun dao(): PacenoteDao
}

internal data class ArchivedRow(
    @androidx.room.Embedded val routine: RoutineEntity,
    val total: Int,
)

internal interface ArchiveDao {
    @Query(
        """
        SELECT routine.*, COUNT(log.id) AS total FROM routine
        LEFT JOIN log ON log.routine_id = routine.id AND log.deleted_at IS NULL
        WHERE routine.archived_at IS NOT NULL AND routine.deleted_at IS NULL
        GROUP BY routine.id
        """,
    )
    suspend fun archived(): List<ArchivedRow>

    @Query("DELETE FROM routine WHERE id = :id AND archived_at IS NOT NULL AND deleted_at IS NULL")
    suspend fun deleteArchived(id: String): Int
}

@Dao
internal interface PacenoteDao :
    PacenoteWrites,
    BackupDao,
    ArchiveDao {
    @Query("SELECT * FROM routine WHERE id = :id AND deleted_at IS NULL")
    suspend fun routine(id: String): RoutineEntity?

    @Query("SELECT * FROM routine WHERE deleted_at IS NULL ORDER BY sort_order, id")
    suspend fun routines(): List<RoutineEntity>

    @Query(
        """
        SELECT * FROM routine_target WHERE deleted_at IS NULL
        AND routine_id IN (SELECT id FROM routine WHERE deleted_at IS NULL)
        """,
    )
    suspend fun allTargets(): List<TargetEntity>

    @Query(
        """
        SELECT * FROM pause WHERE deleted_at IS NULL
        AND routine_id IN (SELECT id FROM routine WHERE deleted_at IS NULL)
        """,
    )
    suspend fun allPauses(): List<PauseEntity>

    @Query(
        """
        SELECT * FROM log WHERE routine_id IN (SELECT id FROM routine WHERE deleted_at IS NULL)
        AND occurred_on BETWEEN :start AND :end AND deleted_at IS NULL
        """,
    )
    suspend fun rangeLogs(
        start: String,
        end: String,
    ): List<LogEntity>

    @Query("SELECT * FROM pause WHERE id = :id AND deleted_at IS NULL")
    suspend fun pause(id: String): PauseEntity?

    @Query(
        """
        SELECT * FROM routine_target
        WHERE routine_id = :routineId AND deleted_at IS NULL
        ORDER BY effective_from, id
        """,
    )
    fun targets(routineId: String): Flow<List<TargetEntity>>

    @Query("SELECT * FROM pause WHERE routine_id = :routineId AND deleted_at IS NULL ORDER BY start_on, id")
    fun pauses(routineId: String): Flow<List<PauseEntity>>

    @Query(
        """
        SELECT * FROM log
        WHERE routine_id = :routineId AND occurred_on BETWEEN :start AND :end AND deleted_at IS NULL
        ORDER BY occurred_on, id
        """,
    )
    fun logs(
        routineId: String,
        start: String,
        end: String,
    ): Flow<List<LogEntity>>

    @Query("SELECT * FROM setting")
    fun settings(): Flow<List<SettingEntity>>
}

internal interface PacenoteWrites {
    @Query(
        """
        UPDATE routine_target SET deleted_at = :now, updated_at = :now
        WHERE routine_id = :id AND effective_from >= :start AND deleted_at IS NULL
        """,
    )
    suspend fun retireTargets(
        id: String,
        start: String,
        now: String,
    )

    @Query("UPDATE log SET deleted_at = :now, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
    suspend fun cancelLog(
        id: String,
        now: String,
    ): Int

    @Insert
    suspend fun insert(row: RoutineEntity)

    @Insert
    suspend fun insert(row: LogEntity)

    @Insert
    suspend fun insert(row: PauseEntity)

    @Upsert
    suspend fun save(row: RoutineEntity)

    @Insert
    suspend fun save(row: TargetEntity)

    @Upsert
    suspend fun save(row: LogEntity)

    @Upsert
    suspend fun save(row: PauseEntity)

    @Upsert
    suspend fun save(row: SettingEntity)
}
