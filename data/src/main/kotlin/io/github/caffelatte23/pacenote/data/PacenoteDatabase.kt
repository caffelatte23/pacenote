package io.github.caffelatte23.pacenote.data

import androidx.room.Dao
import androidx.room.Database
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

@Dao
internal interface PacenoteDao {
    @Query("SELECT * FROM routine WHERE deleted_at IS NULL ORDER BY sort_order, id")
    fun routines(): Flow<List<RoutineEntity>>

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

    @Upsert
    suspend fun save(row: RoutineEntity)

    @Upsert
    suspend fun save(row: TargetEntity)

    @Upsert
    suspend fun save(row: LogEntity)

    @Upsert
    suspend fun save(row: PauseEntity)

    @Upsert
    suspend fun save(row: SettingEntity)
}
