package com.vikasdubey.unplugg.data.repository

import com.vikasdubey.unplugg.data.datastore.PreferencesRepository
import com.vikasdubey.unplugg.data.db.DailySnapshot
import com.vikasdubey.unplugg.data.db.DailySnapshotDao
import com.vikasdubey.unplugg.domain.model.DailyCounters
import com.vikasdubey.unplugg.service.UsageStatsService
import com.vikasdubey.unplugg.util.Constants
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Screen-time figures. Live numbers come from [UsageStatsService]; [DailySnapshot] rows are the
 * persisted per-day record (including Unplugg's own counters, which the system can't report).
 */
@Singleton
class StatsRepository @Inject constructor(
    private val usageStatsService: UsageStatsService,
    private val dailySnapshotDao: DailySnapshotDao,
    private val preferencesRepository: PreferencesRepository
) {
    fun hasUsageAccess(): Boolean = usageStatsService.hasUsageAccess()

    fun getTodayUsage(): Map<String, Long> =
        usageStatsService.getUsage(startOfDay(0), System.currentTimeMillis())

    fun getUsageForRange(start: Long, end: Long): Map<String, Long> =
        usageStatsService.getUsage(start, end)

    fun getTotalToday(): Long = getTodayUsage().values.sum()

    /** Total foreground time for a whole past day. `daysAgo = 1` is yesterday. */
    fun getTotalForDaysAgo(daysAgo: Int): Long =
        usageStatsService.getTotal(startOfDay(daysAgo), startOfDay(daysAgo - 1))

    /**
     * Consecutive completed days, counting back from yesterday, that stayed under [goalMs].
     *
     * Today is deliberately excluded — it's still in progress, and counting it would let the streak
     * tick down as the day is used. A day reporting zero usage is treated as "no data" rather than
     * a perfect day, so a device with no history doesn't report an inflated streak.
     */
    fun getFocusStreakDays(goalMs: Long = Constants.DAILY_GOAL_MS): Int {
        var streak = 0
        for (daysAgo in 1..Constants.STATS_STREAK_LOOKBACK_DAYS) {
            val total = getTotalForDaysAgo(daysAgo)
            if (total == 0L || total > goalMs) break
            streak++
        }
        return streak
    }

    val todayCounters: Flow<DailyCounters> = preferencesRepository.todayCounters

    fun recentSnapshots(): Flow<List<DailySnapshot>> = dailySnapshotDao.getAll()

    /**
     * Records the day that just ended. Called from the post-midnight job, so it reads that day's
     * counters explicitly rather than "today's" — which by then are already a fresh day's.
     */
    suspend fun writeSnapshotForPreviousDay() {
        val yesterday = LocalDate.now().minusDays(1)
        val counters = preferencesRepository.getCountersForDate(yesterday.toString())
        dailySnapshotDao.upsert(
            DailySnapshot(
                date = yesterday.toString(),
                totalMs = getTotalForDaysAgo(1),
                blockedCount = counters.blocks,
                sessionCount = counters.sessions,
                delayCount = counters.delays
            )
        )
    }

    /** Epoch millis at midnight [daysAgo] days back; `daysAgo = 0` is this morning. */
    private fun startOfDay(daysAgo: Int): Long = LocalDate.now()
        .minusDays(daysAgo.toLong())
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}
