package com.vikasdubey.unplugg.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One persisted row per completed day, written just after midnight by `DailySnapshotWorker`.
 *
 * [totalMs] duplicates what [android.app.usage.UsageStatsManager] can report, but the Unplugg-specific
 * counters ([blockedCount], [sessionCount]) have no other source — the system knows nothing about
 * our blocks or sessions — so the day has to be recorded before its counters roll over.
 */
@Entity(tableName = "daily_snapshots")
data class DailySnapshot(
    @PrimaryKey val date: String, // yyyy-MM-dd
    val totalMs: Long,
    val blockedCount: Int,
    val sessionCount: Int,
    /**
     * Launch delays shown that day. Nullable on purpose: rows written before this column existed
     * (schema v5) have no delay data at all, which is not the same fact as "zero delays happened".
     * The Stats UI must not render a null as 0.
     */
    val delayCount: Int? = null
)
