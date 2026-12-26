package com.vikasdubey.unplugg.service

import android.content.Context
import android.content.Intent
import com.vikasdubey.unplugg.MainActivity
import com.vikasdubey.unplugg.data.datastore.PreferencesRepository
import com.vikasdubey.unplugg.data.repository.SessionConfigRepository
import com.vikasdubey.unplugg.ui.session.SessionEndedActivity
import com.vikasdubey.unplugg.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionTracker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionConfigRepository: SessionConfigRepository,
    private val delayOverlayController: DelayOverlayController,
    private val preferencesRepository: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Snapshots of the Features-screen kill-switches. Held in memory because [onForegroundChanged]
     * runs on the accessibility callback and can't suspend to read DataStore.
     */
    @Volatile private var limitsEnabled = true
    @Volatile private var delayEnabled = true

    init {
        scope.launch { preferencesRepository.sessionLimitsEnabled.collect { limitsEnabled = it } }
        scope.launch { preferencesRepository.launchDelayEnabled.collect { delayEnabled = it } }
    }

    private var currentPackage: String? = null
    private var sessionStartMillis: Long? = null
    private var effectiveLimitMs: Long? = null
    private var extensionUsed: Boolean = false
    private var tickingJob: Job? = null

    /**
     * When the user grants "5 more minutes", the extended app is relaunched — which fires a fresh
     * foreground-change event for it. This holds that package so [onForegroundChanged] can recognise
     * the relaunch as a continuation of the just-extended session rather than a new launch that would
     * re-run the delay gate. Also absorbs transient churn (our own activity finishing, launcher)
     * between granting the extension and the app actually returning to the front.
     */
    private var pendingExtensionPackage: String? = null

    /** Called by [UnpluggAccessibilityService] on every foreground-app change. */
    fun onForegroundChanged(newPackage: String) {
        // The overlay's own add/remove can generate a spurious window-changed event around
        // our own package — ignore all foreground-change signals while it's up so they can't
        // be mistaken for a genuine app switch and re-trigger the gate right after dismissal.
        if (delayOverlayController.isShowing) return

        val pendingExtension = pendingExtensionPackage
        if (pendingExtension != null) {
            when (newPackage) {
                pendingExtension -> {
                    // The just-extended app is back on top — its session is already running, don't re-gate.
                    pendingExtensionPackage = null
                    currentPackage = newPackage
                    return
                }
                context.packageName -> return // our own activity tearing down; keep waiting for the app
                else -> pendingExtensionPackage = null // user went elsewhere; abandon the extension guard
            }
        }

        if (newPackage == currentPackage) return

        tickingJob?.cancel()
        tickingJob = null
        currentPackage = newPackage
        sessionStartMillis = null
        effectiveLimitMs = null
        extensionUsed = false

        if (newPackage == context.packageName) return

        val config = sessionConfigRepository.getConfig(newPackage) ?: return

        // A global switch being off suppresses the behaviour without touching per-app config,
        // so flipping it back on restores exactly what the user had set up.
        val limitMinutes = config.limitMinutes.takeIf { limitsEnabled }

        if (config.delayEnabled && delayEnabled) {
            scope.launch { preferencesRepository.incrementDelayCount() }
            delayOverlayController.show(
                packageName = newPackage,
                onCancel = { launchUnplugg() },
                onProceed = { beginSession(newPackage, limitMinutes) }
            )
        } else {
            beginSession(newPackage, limitMinutes)
        }
    }

    /**
     * Called by [SessionEndedActivity] when the user taps "5 more minutes". The package is passed
     * explicitly (rather than read from [currentPackage]) because system UI churn while the
     * session-ended screen is up can leave [currentPackage] pointing at some transient app.
     */
    fun onSessionExtended(packageName: String) {
        pendingExtensionPackage = packageName
        currentPackage = packageName
        extensionUsed = true
        sessionStartMillis = System.currentTimeMillis()
        effectiveLimitMs = Constants.SESSION_EXTENSION_MINUTES * Constants.MINUTE_IN_MILLIS
        startTicking(packageName)
    }

    private fun beginSession(packageName: String, limitMinutes: Int?) {
        scope.launch { preferencesRepository.incrementSessionCount() }
        sessionStartMillis = System.currentTimeMillis()
        if (limitMinutes == null) return
        effectiveLimitMs = limitMinutes * Constants.MINUTE_IN_MILLIS
        startTicking(packageName)
    }

    private fun startTicking(packageName: String) {
        tickingJob?.cancel()
        tickingJob = scope.launch {
            while (isActive) {
                delay(1_000)
                val start = sessionStartMillis ?: break
                val limit = effectiveLimitMs ?: break
                if (System.currentTimeMillis() - start >= limit) {
                    launchSessionEndedScreen(packageName, canExtend = !extensionUsed)
                    break
                }
            }
        }
    }

    private fun launchSessionEndedScreen(packageName: String, canExtend: Boolean) {
        val intent = Intent(context, SessionEndedActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(SessionEndedActivity.EXTRA_PACKAGE_NAME, packageName)
            putExtra(SessionEndedActivity.EXTRA_CAN_EXTEND, canExtend)
        }
        context.startActivity(intent)
    }

    private fun launchUnplugg() {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
