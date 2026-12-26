package com.vikasdubey.unplugg.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.vikasdubey.unplugg.data.repository.StatsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** Writes one [com.vikasdubey.unplugg.data.db.DailySnapshot] row per day, just after midnight. */
@HiltWorker
class DailySnapshotWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val statsRepository: StatsRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        statsRepository.writeSnapshotForPreviousDay()
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "daily_snapshot_worker"

        /** Small cushion past midnight so the date has definitely rolled before we read it. */
        private const val PAST_MIDNIGHT_BUFFER_MINUTES = 5L

        fun enqueueDaily(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailySnapshotWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(millisUntilNextRun(), TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        private fun millisUntilNextRun(): Long {
            val nextRun = LocalDate.now()
                .plusDays(1)
                .atStartOfDay(ZoneId.systemDefault())
                .plusMinutes(PAST_MIDNIGHT_BUFFER_MINUTES)
            return (nextRun.toInstant().toEpochMilli() - System.currentTimeMillis()).coerceAtLeast(0)
        }
    }
}
