package com.vikasdubey.unplugg.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "session_configs")
data class SessionConfig(
    @PrimaryKey val packageName: String,
    val limitMinutes: Int?,
    val delayEnabled: Boolean
)
