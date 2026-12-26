package com.vikasdubey.unplugg.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import com.vikasdubey.unplugg.data.datastore.PreferencesRepository
import com.vikasdubey.unplugg.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Applies grayscale while a user-selected app is in the foreground, driven by
 * [UnpluggAccessibilityService.onAccessibilityEvent].
 *
 * Works by toggling the system "colour correction" daltonizer to monochromacy, which requires
 * WRITE_SECURE_SETTINGS — granted once over ADB:
 *
 *     adb shell pm grant com.vikasdubey.unplugg android.permission.WRITE_SECURE_SETTINGS
 *
 * An earlier version also shipped a `TYPE_ACCESSIBILITY_OVERLAY` fallback for when that grant is
 * missing. Device testing killed it: an overlay's paint can only recolour what the overlay itself
 * draws, so it never desaturated the app beneath it, and its own window events (attributed to our
 * package) made the service clear-then-reapply it in an add/remove loop every ~150–300 ms. Without
 * the grant, monochrome is simply unavailable — surfaced in the UI via [isGrayscaleSupported].
 */
@Singleton
class MonochromeController @Inject constructor(
    @ApplicationContext private val context: Context,
    preferencesRepository: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** In-memory snapshot so [onForegroundChanged] can decide synchronously on the a11y callback. */
    @Volatile private var monochromePackages: Set<String> = emptySet()

    private var active = false

    init {
        scope.launch {
            preferencesRepository.monochromePackages.collect { monochromePackages = it }
        }
    }

    /** False until WRITE_SECURE_SETTINGS is granted; the UI uses this to explain the setup step. */
    fun isGrayscaleSupported(): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    fun onForegroundChanged(packageName: String) {
        if (packageName in monochromePackages) apply() else clear()
    }

    /** Safety net: drop grayscale when the service tears down so it can't stay stuck on. */
    fun reset() = clear()

    private fun apply() {
        if (active || !isGrayscaleSupported()) return
        setSecureGrayscale(true)
        active = true
    }

    private fun clear() {
        if (!active) return
        setSecureGrayscale(false)
        active = false
    }

    private fun setSecureGrayscale(enabled: Boolean) {
        val resolver = context.contentResolver
        runCatching {
            if (enabled) {
                Settings.Secure.putInt(
                    resolver,
                    Constants.SETTING_DALTONIZER,
                    Constants.DALTONIZER_MODE_MONOCHROMACY
                )
                Settings.Secure.putInt(resolver, Constants.SETTING_DALTONIZER_ENABLED, 1)
            } else {
                Settings.Secure.putInt(resolver, Constants.SETTING_DALTONIZER_ENABLED, 0)
            }
        }
    }
}
