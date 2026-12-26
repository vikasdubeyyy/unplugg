package com.vikasdubey.unplugg.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blocked_apps")
data class BlockedApp(
    @PrimaryKey val packageName: String,
    val blockedUntil: Long,
    val reason: String? = null
)
