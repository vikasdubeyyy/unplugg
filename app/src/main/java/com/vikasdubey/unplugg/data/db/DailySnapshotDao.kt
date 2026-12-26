package com.vikasdubey.unplugg.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DailySnapshotDao {

    @Query("SELECT * FROM daily_snapshots ORDER BY date DESC")
    fun getAll(): Flow<List<DailySnapshot>>

    @Query("SELECT * FROM daily_snapshots ORDER BY date DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<DailySnapshot>

    @Query("SELECT * FROM daily_snapshots WHERE date = :date")
    suspend fun getByDate(date: String): DailySnapshot?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: DailySnapshot)
}
