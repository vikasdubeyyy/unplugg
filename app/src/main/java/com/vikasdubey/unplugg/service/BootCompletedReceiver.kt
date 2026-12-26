package com.vikasdubey.unplugg.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vikasdubey.unplugg.data.repository.BlockRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Restores Unplugg's background work after a reboot.
 *
 * Note on what is deliberately *not* here: re-enabling the accessibility service. An app cannot
 * enable its own accessibility service, and Android re-binds already-enabled ones itself after a
 * reboot, so there is nothing to restore. Unplugg does hold WRITE_SECURE_SETTINGS and could write
 * `enabled_accessibility_services` directly — but that setting is one list shared by every
 * accessibility service, and writing it unattended on every boot would risk
 * clobbering whatever else is in that list. Left to the OS.
 *
 * Active blocks need no restoring either: they live in Room with absolute `blockedUntil` timestamps
 * and `BlockRepository` repopulates its cache from the DAO on process start. What *is* worth doing
 * is clearing any that expired while the device was off.
 */
@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject lateinit var blockRepository: BlockRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        BlockCleanupScheduler.schedule(context)
        // Both are unique periodic work with a KEEP policy, so re-enqueueing is a no-op if
        // WorkManager already restored them itself.
        ScheduleCheckWorker.enqueuePeriodic(context)
        DailySnapshotWorker.enqueueDaily(context)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                blockRepository.cleanup()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
