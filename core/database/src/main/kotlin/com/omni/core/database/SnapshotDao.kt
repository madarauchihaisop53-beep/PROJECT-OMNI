package com.omni.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SnapshotDao {

    /** Inserts one snapshot and returns its generated row id. */
    @Insert
    suspend fun insert(entity: SnapshotEntity): Long

    @Query("SELECT * FROM snapshots ORDER BY timestampEpochMs DESC, id DESC LIMIT 1")
    fun observeLatest(): Flow<SnapshotEntity?>

    @Query("SELECT * FROM snapshots ORDER BY timestampEpochMs DESC, id DESC LIMIT :limit")
    suspend fun latest(limit: Int): List<SnapshotEntity>

    @Query("SELECT COUNT(*) FROM snapshots")
    suspend fun count(): Int

    /** Bounded retention, rule 1: drop snapshots older than [olderThanEpochMs]. */
    @Query("DELETE FROM snapshots WHERE timestampEpochMs < :olderThanEpochMs")
    suspend fun deleteOlderThan(olderThanEpochMs: Long)

    /** Bounded retention, rule 2: keep only the newest [keepLatest] rows. */
    @Query(
        "DELETE FROM snapshots WHERE id NOT IN " +
            "(SELECT id FROM snapshots ORDER BY timestampEpochMs DESC, id DESC LIMIT :keepLatest)"
    )
    suspend fun trimToLatest(keepLatest: Int)
}
