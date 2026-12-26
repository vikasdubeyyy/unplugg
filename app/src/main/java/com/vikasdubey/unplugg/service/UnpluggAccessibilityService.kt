package com.vikasdubey.unplugg.service

import android.accessibilityservice.AccessibilityService as BaseAccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.vikasdubey.unplugg.data.datastore.PreferencesRepository
import com.vikasdubey.unplugg.data.repository.BlockRepository
import com.vikasdubey.unplugg.ui.blocked.BlockedScreenActivity
import com.vikasdubey.unplugg.util.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class UnpluggAccessibilityService : BaseAccessibilityService() {

    @Inject lateinit var blockRepository: BlockRepository
    @Inject lateinit var sessionTracker: SessionTracker
    @Inject lateinit var monochromeController: MonochromeController
    @Inject lateinit var preferencesRepository: PreferencesRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return

        // Transient system windows (heads-up notifications, the shade, volume panel) fire this event
        // but aren't real app switches — ignore them so they don't reset an in-progress session or
        // tear down the grayscale while it briefly covers a monochrome app.
        if (packageName in Constants.TRANSIENT_SYSTEM_PACKAGES) return

        if (packageName == applicationContext.packageName) {
            sessionTracker.onForegroundChanged(packageName)
            monochromeController.onForegroundChanged(packageName)
            return
        }

        if (blockRepository.isBlocked(packageName)) {
            // Treat this as "back to Unplugg" for session-tracking purposes since
            // BlockedScreenActivity is about to take over — no point starting a
            // delay/session for an app that's getting redirected anyway.
            sessionTracker.onForegroundChanged(applicationContext.packageName)
            monochromeController.onForegroundChanged(applicationContext.packageName)
            serviceScope.launch { preferencesRepository.incrementBlockCount() }
            val intent = Intent(this, BlockedScreenActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(BlockedScreenActivity.EXTRA_PACKAGE_NAME, packageName)
            }
            startActivity(intent)
            return
        }

        sessionTracker.onForegroundChanged(packageName)
        monochromeController.onForegroundChanged(packageName)
    }

    override fun onInterrupt() {
        // No-op: nothing to tear down between events.
    }

    override fun onDestroy() {
        // Don't leave grayscale stuck on if the service is disabled while a monochrome app is foreground.
        monochromeController.reset()
        serviceScope.cancel()
        super.onDestroy()
    }
}
