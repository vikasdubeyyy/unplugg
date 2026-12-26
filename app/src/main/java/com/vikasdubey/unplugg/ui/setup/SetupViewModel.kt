package com.vikasdubey.unplugg.ui.setup

import androidx.lifecycle.ViewModel
import com.vikasdubey.unplugg.service.DelayOverlayController
import com.vikasdubey.unplugg.service.SetupStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/** The six manual grants, in the order the setup screen lists them. */
enum class SetupStep {
    ACCESSIBILITY,
    NOTIFICATION_ACCESS,
    USAGE_ACCESS,
    OVERLAY,
    BATTERY,
    SECURE_SETTINGS
}

data class SetupUiState(
    val granted: Map<SetupStep, Boolean> = emptyMap(),
    val isDefaultLauncher: Boolean = false,
    val currentLauncherLabel: String? = null
) {
    val grantedCount: Int get() = granted.values.count { it }
    val totalCount: Int get() = SetupStep.entries.size

    /** Secure settings is ADB-only, so "complete" for in-app purposes excludes it. */
    val inAppComplete: Boolean
        get() = SetupStep.entries
            .filter { it != SetupStep.SECURE_SETTINGS }
            .all { granted[it] == true }
}

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val setupStatus: SetupStatus,
    private val delayOverlayController: DelayOverlayController
) : ViewModel() {

    private val _state = MutableStateFlow(SetupUiState())
    val state: StateFlow<SetupUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    /**
     * Re-read every grant. Called on each resume, since all of these are granted in system Settings
     * and the user comes back to this screen afterwards.
     */
    fun refresh() {
        _state.value = SetupUiState(
            granted = mapOf(
                SetupStep.ACCESSIBILITY to setupStatus.hasAccessibility(),
                SetupStep.NOTIFICATION_ACCESS to setupStatus.hasNotificationAccess(),
                SetupStep.USAGE_ACCESS to setupStatus.hasUsageAccess(),
                SetupStep.OVERLAY to setupStatus.hasOverlayPermission(),
                SetupStep.BATTERY to setupStatus.isBatteryUnrestricted(),
                SetupStep.SECURE_SETTINGS to setupStatus.hasSecureSettings()
            ),
            isDefaultLauncher = setupStatus.isDefaultLauncher(),
            currentLauncherLabel = setupStatus.currentLauncherLabel()
        )
    }

    /**
     * Call immediately before sending the user to a system settings screen.
     *
     * Android refuses to accept a confirmation on a permission dialog while another app is drawing
     * over the screen — it shows "Because an app is obscuring a permission request, Settings can't
     * verify your response". Unplugg draws exactly such a window for the launch delay, so a
     * lingering overlay would make these grants impossible to complete, from the very screen whose
     * job is to collect them.
     */
    fun onLeavingForSettings() {
        delayOverlayController.dismissIfShowing()
    }
}
