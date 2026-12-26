package com.vikasdubey.unplugg.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FilteredNotificationDao {

    @Query("SELECT * FROM filtered_notifications ORDER BY timestamp DESC")
    fun getAll(): Flow<List<FilteredNotification>>

    @Query("SELECT COUNT(*) FROM filtered_notifications WHERE seen = 0")
    fun unseenCount(): Flow<Int>

    @Insert
    suspend fun insert(notification: FilteredNotification)

    @Query("UPDATE filtered_notifications SET seen = 1 WHERE seen = 0")
    suspend fun markAllSeen()

    @Query("DELETE FROM filtered_notifications WHERE id = :id")
    suspend fun delete(id: Long)
}
