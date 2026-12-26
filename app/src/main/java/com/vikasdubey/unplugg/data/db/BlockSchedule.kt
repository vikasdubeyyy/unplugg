package com.vikasdubey.unplugg.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "block_schedules")
data class BlockSchedule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysOfWeek: Int,
    val packageNames: String
)

fun BlockSchedule.packageList(): List<String> =
    packageNames.split(",").map { it.trim() }.filter { it.isNotEmpty() }

fun List<String>.toPackageNamesCsv(): String = joinToString(",")
