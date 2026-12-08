package com.nexusremote.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PairedComputerDao {
    @Query("SELECT * FROM paired_computers ORDER BY lastConnectedAt DESC, createdAt DESC")
    fun observeAll(): Flow<List<PairedComputerEntity>>

    @Query("SELECT * FROM paired_computers ORDER BY lastConnectedAt DESC, createdAt DESC")
    suspend fun getAll(): List<PairedComputerEntity>

    @Query("SELECT * FROM paired_computers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PairedComputerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PairedComputerEntity)

    @Query("UPDATE paired_computers SET displayName = :newName WHERE id = :id")
    suspend fun rename(id: String, newName: String)

    @Query("UPDATE paired_computers SET host = :host, port = :port WHERE id = :id")
    suspend fun updateEndpoint(id: String, host: String, port: Int)

    @Query("UPDATE paired_computers SET lastConnectedAt = :timestampMs, connectionType = :type, host = :host, port = :port, permissionsCsv = :permissionsCsv WHERE id = :id")
    suspend fun updateConnectionMeta(
        id: String,
        timestampMs: Long,
        type: String,
        host: String,
        port: Int,
        permissionsCsv: String,
    )

    @Query("DELETE FROM paired_computers WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ActivityLogDao {
    @Query("SELECT * FROM activity_logs ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 250): Flow<List<ActivityLogEntity>>

    @Insert
    suspend fun insert(log: ActivityLogEntity)

    @Query("DELETE FROM activity_logs")
    suspend fun clearAll()
}
