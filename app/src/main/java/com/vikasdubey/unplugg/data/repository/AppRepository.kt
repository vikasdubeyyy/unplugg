package com.vikasdubey.unplugg.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import com.vikasdubey.unplugg.domain.model.AppItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Source of truth for the launchable-app list.
 *
 * The list is cached rather than re-queried per caller, and refreshed when a package is installed
 * or removed (see the receiver registered in `UnpluggApplication`) — previously every ViewModel
 * queried `PackageManager` once at construction and then went stale until the process restarted.
 */
@Singleton
class AppRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val packageManager: PackageManager
        get() = context.packageManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _installedApps = MutableStateFlow<List<AppItem>>(emptyList())
    val installedApps: StateFlow<List<AppItem>> = _installedApps.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)

    /**
     * False until the first query completes. Needed because an empty [installedApps] is ambiguous
     * on its own — "still loading" and "genuinely nothing" look identical, which is what made the
     * home screen render a misleading empty list for the first couple of seconds after launch.
     */
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        refresh()
    }

    /** Re-queries `PackageManager` off the main thread and republishes [installedApps]. */
    fun refresh() {
        scope.launch {
            _installedApps.value = queryInstalledApps()
            _isLoaded.value = true
        }
    }

    /** One-shot read for callers that just need a snapshot (e.g. building a label map). */
    fun getInstalledApps(): List<AppItem> = queryInstalledApps()

    fun getLaunchIntent(packageName: String): Intent? =
        packageManager.getLaunchIntentForPackage(packageName)

    /**
     * The system uninstall confirmation for [packageName].
     *
     * `ACTION_DELETE` rather than `ACTION_UNINSTALL_PACKAGE`: it needs no permission, and it hands
     * the decision to the platform's own confirmation dialog. A launcher should be able to *start*
     * an uninstall, but it has no business being the thing that confirms one.
     */
    fun getUninstallIntent(packageName: String): Intent =
        Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))

    /** The system's app-details page — the honest home for everything a launcher shouldn't own. */
    fun getAppInfoIntent(packageName: String): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        )

    private fun queryInstalledApps(): List<AppItem> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        @Suppress("DEPRECATION")
        val resolveInfos = packageManager.queryIntentActivities(launcherIntent, 0)

        return resolveInfos
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { (packageName, _) -> packageName != context.packageName }
            .distinctBy { (packageName, _) -> packageName }
            .map { (packageName, displayName) ->
                AppItem(packageName = packageName, displayName = displayName)
            }
            .sortedBy { it.displayName.lowercase(Locale.getDefault()) }
    }
}
