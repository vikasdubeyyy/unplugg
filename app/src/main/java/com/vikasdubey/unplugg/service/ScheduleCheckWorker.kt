package com.vikasdubey.unplugg.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.vikasdubey.unplugg.data.db.BlockSchedule
import com.vikasdubey.unplugg.data.db.packageList
import com.vikasdubey.unplugg.data.repository.BlockRepository
import com.vikasdubey.unplugg.data.repository.ScheduleRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

@HiltWorker
class ScheduleCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val scheduleRepository: ScheduleRepository,
    private val blockRepository: BlockRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val now = LocalDateTime.now()
        val activeSchedules = scheduleRepository.getActiveSchedules(now)

        // When several active schedules cover the same app, the one ending latest wins — otherwise
        // whichever happened to come last in iteration order could cut a longer block short.
        val blockUntilByPackage = mutableMapOf<String, ScheduledBlock>()
        activeSchedules.forEach { schedule ->
            val endMillis = endMillisFor(schedule, now)
            schedule.packageList().forEach { pkg ->
                val existing = blockUntilByPackage[pkg]
                if (existing == null || endMillis > existing.endMillis) {
                    blockUntilByPackage[pkg] = ScheduledBlock(schedule.id, endMillis)
                }
            }
        }

        blockUntilByPackage.forEach { (pkg, block) ->
            val durationMs = (block.endMillis - System.currentTimeMillis()).coerceAtLeast(0)
            blockRepository.blockApp(pkg, durationMs, reason = scheduleReason(block.scheduleId))
        }

        blockRepository.getBlockedAppsOnce()
            .filter { it.reason?.startsWith(SCHEDULE_REASON_PREFIX) == true }
            .filter { it.packageName !in blockUntilByPackage }
            .forEach { blockRepository.unblockApp(it.packageName) }

        return Result.success()
    }

    /**
     * The next occurrence of the schedule's end time. If that time has already passed today the
     * window must be a wrap-around one currently in its evening portion, so it ends tomorrow.
     */
    private fun endMillisFor(schedule: BlockSchedule, now: LocalDateTime): Long {
        var endDateTime = now.toLocalDate().atTime(schedule.endHour, schedule.endMinute)
        if (!endDateTime.isAfter(now)) endDateTime = endDateTime.plusDays(1)
        return endDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private data class ScheduledBlock(val scheduleId: Long, val endMillis: Long)

    companion object {
        private const val SCHEDULE_REASON_PREFIX = "schedule:"
        private const val WORK_NAME = "schedule_check_worker"

        fun scheduleReason(scheduleId: Long) = "$SCHEDULE_REASON_PREFIX$scheduleId"

        fun enqueuePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<ScheduleCheckWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
