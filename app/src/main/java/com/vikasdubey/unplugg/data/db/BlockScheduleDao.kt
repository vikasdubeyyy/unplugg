package com.vikasdubey.unplugg.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockScheduleDao {

    @Query("SELECT * FROM block_schedules ORDER BY name")
    fun getAll(): Flow<List<BlockSchedule>>

    @Query("SELECT * FROM block_schedules")
    suspend fun getAllOnce(): List<BlockSchedule>

    @Query("SELECT * FROM block_schedules WHERE id = :scheduleId")
    suspend fun getById(scheduleId: Long): BlockSchedule?

    @Insert
    suspend fun insert(schedule: BlockSchedule): Long

    @Update
    suspend fun update(schedule: BlockSchedule)

    @Delete
    suspend fun delete(schedule: BlockSchedule)
}
