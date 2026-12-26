package com.vikasdubey.unplugg.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A notification that the filter suppressed from the shade and archived for the filtered inbox.
 * [seen] flips to true once the user has opened the inbox, which drives the home-screen count badge.
 */
@Entity(tableName = "filtered_notifications")
data class FilteredNotification(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val seen: Boolean = false
)
