package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityLogDao {

    @Query("SELECT * FROM activity_logs ORDER BY timestampMillis DESC, id DESC LIMIT 1000")
    fun observeRecentLogs(): Flow<List<ActivityLogEntity>>

    @Query("SELECT COUNT(*) FROM activity_logs WHERE timestampMillis >= :startOfDayMillis")
    fun observeCountSince(startOfDayMillis: Long): Flow<Int>

    @Query("SELECT COUNT(DISTINCT packageName) FROM activity_logs WHERE timestampMillis >= :startOfDayMillis")
    fun observeUniqueAppsSince(startOfDayMillis: Long): Flow<Int>

    @Query(
        "SELECT packageName, appLabel, COUNT(*) as count FROM activity_logs " +
            "WHERE timestampMillis >= :startOfDayMillis " +
            "GROUP BY packageName ORDER BY count DESC"
    )
    fun observeAppCountsSince(startOfDayMillis: Long): Flow<List<AppEventCount>>

    @Query("SELECT * FROM activity_logs ORDER BY timestampMillis DESC, id DESC LIMIT 1")
    fun observeLatestEvent(): Flow<ActivityLogEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ActivityLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ActivityLogEntity>)

    @Query("DELETE FROM activity_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM activity_logs")
    suspend fun clearAll()
}
