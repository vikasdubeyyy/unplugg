package com.vikasdubey.unplugg.service

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Wraps [UsageStatsManager] queries. Not an Android service component —
 * usage stats access is a permission-gated system API, not a bindable service.
 */
class UsageStatsService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    /**
     * PACKAGE_USAGE_STATS is a special-access permission, so it is *not* visible to
     * `checkSelfPermission` — it has to be read through AppOps.
     *
     * MODE_DEFAULT is handled explicitly, and it is not a theoretical case: granting the permission
     * with `adb shell pm grant … PACKAGE_USAGE_STATS` leaves the op in MODE_DEFAULT while the
     * permission itself reads as granted (seen on a real device). MODE_DEFAULT means
     * "defer to the permission check", so treating it as a refusal would report the permission as
     * missing while usage queries actually succeed — and the Stats screen would show its grant
     * prompt forever. The op is authoritative when it has an explicit answer; otherwise fall back.
     */
    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    /**
     * Foreground time per package over `[start, end)`, in milliseconds.
     *
     * Restricted to packages that have a launcher entry (and excluding Unplugg itself) so system
     * UI, the stock launcher and background services don't swamp the "top apps" list.
     */
    fun getUsage(start: Long, end: Long): Map<String, Long> {
        if (!hasUsageAccess()) return emptyMap()
        val packageManager = context.packageManager
        return usageStatsManager.queryAndAggregateUsageStats(start, end)
            .asSequence()
            .filter { (packageName, _) -> packageName != context.packageName }
            .filter { (packageName, _) -> packageManager.getLaunchIntentForPackage(packageName) != null }
            .map { (packageName, stats) -> packageName to stats.totalTimeInForeground }
            .filter { (_, totalMs) -> totalMs > 0 }
            .toMap()
    }

    fun getTotal(start: Long, end: Long): Long = getUsage(start, end).values.sum()
}
