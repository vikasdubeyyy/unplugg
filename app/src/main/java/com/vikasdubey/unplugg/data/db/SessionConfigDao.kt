package com.vikasdubey.unplugg.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionConfigDao {

    @Query("SELECT * FROM session_configs")
    fun getAll(): Flow<List<SessionConfig>>

    @Query("SELECT * FROM session_configs WHERE packageName = :packageName LIMIT 1")
    suspend fun get(packageName: String): SessionConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: SessionConfig)

    @Query("DELETE FROM session_configs WHERE packageName = :packageName")
    suspend fun delete(packageName: String)
}
