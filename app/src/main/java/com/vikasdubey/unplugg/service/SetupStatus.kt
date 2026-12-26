package com.vikasdubey.unplugg.service

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One place that answers "is Unplugg actually set up?".
 *
 * Every grant here is manual and lives in a different corner of system Settings, and each one
 * silently disables a feature rather than failing loudly — which is exactly why they need a single
 * surface. The individual checks already existed, scattered across [AccessibilityStatus],
 * [UsageStatsService] and [MonochromeController]; this aggregates rather than duplicates them.
 *
 * Note there are **six**, and overlay permission is easy to miss: [DelayOverlayController.show] *fails open* without it, so the
 * launch delay quietly does nothing.
 */
@Singleton
class SetupStatus @Inject constructor(
    @ApplicationContext private val context: Context,
    private val accessibilityStatus: AccessibilityStatus,
    private val usageStatsService: UsageStatsService,
    private val monochromeController: MonochromeController
) {

    /** Drives session limits, launch delay, block enforcement and monochrome switching. */
    fun hasAccessibility(): Boolean = accessibilityStatus.isEnabled()

    /** Without this the notification filter receives no events at all. */
    fun hasNotificationAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    /** Backs the whole Stats screen. */
    fun hasUsageAccess(): Boolean = usageStatsService.hasUsageAccess()

    /** The launch-delay overlay window. Missing this fails open — the delay is simply skipped. */
    fun hasOverlayPermission(): Boolean = Settings.canDrawOverlays(context)

    /**
     * Samsung's power management freezes the process while another app is foreground, which stalls
     * the delay overlay's countdown and its touch handling.
     */
    fun isBatteryUnrestricted(): Boolean {
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return power.isIgnoringBatteryOptimizations(context.packageName)
    }

    /** ADB-only. There is no in-app path to this one and there never can be. */
    fun hasSecureSettings(): Boolean = monochromeController.isGrayscaleSupported()

    /** Whether Unplugg is the device's home app. */
    fun isDefaultLauncher(): Boolean {
        val resolved = context.packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY
        )
        return resolved?.activityInfo?.packageName == context.packageName
    }

    /**
     * Label of the current home app, for the "switch back to…" affordance. Null when it is Unplugg
     * itself or cannot be resolved.
     */
    fun currentLauncherLabel(): String? {
        val pm = context.packageManager
        val resolved = pm.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY
        ) ?: return null
        if (resolved.activityInfo.packageName == context.packageName) return null
        return runCatching { resolved.loadLabel(pm).toString() }.getOrNull()
    }
}
