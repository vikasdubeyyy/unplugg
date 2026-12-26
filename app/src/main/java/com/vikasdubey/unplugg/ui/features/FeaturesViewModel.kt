package com.vikasdubey.unplugg.ui.features

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikasdubey.unplugg.data.datastore.PreferencesRepository
import com.vikasdubey.unplugg.data.repository.BlockRepository
import com.vikasdubey.unplugg.data.repository.FolderRepository
import com.vikasdubey.unplugg.service.AccessibilityStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Everything the Features list needs: the global switches plus the counts shown as badges. */
data class FeaturesUiState(
    val sessionLimitsEnabled: Boolean = true,
    val launchDelayEnabled: Boolean = true,
    val notificationFilterEnabled: Boolean = true,
    val swipeUpSearchEnabled: Boolean = true,
    val blockedCount: Int = 0,
    val favouritesCount: Int = 0,
    val hiddenCount: Int = 0,
    val monochromeCount: Int = 0,
    val notificationFilteredCount: Int = 0,
    val folderCount: Int = 0
)

@HiltViewModel
class FeaturesViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val accessibilityStatus: AccessibilityStatus,
    blockRepository: BlockRepository,
    folderRepository: FolderRepository
) : ViewModel() {

    private val _accessibilityEnabled = MutableStateFlow(true)
    val accessibilityEnabled: StateFlow<Boolean> = _accessibilityEnabled.asStateFlow()

    /** Called on every resume — the user grants this in system Settings and comes back. */
    fun refreshAccessibilityStatus() {
        _accessibilityEnabled.value = accessibilityStatus.isEnabled()
    }

    private val toggles = combine(
        preferencesRepository.sessionLimitsEnabled,
        preferencesRepository.launchDelayEnabled,
        preferencesRepository.notificationFilterEnabled,
        preferencesRepository.swipeUpSearchEnabled
    ) { limits, delay, filter, swipeUp -> listOf(limits, delay, filter, swipeUp) }

    private val counts = combine(
        blockRepository.blockedPackageNames(),
        preferencesRepository.favouritePackages,
        preferencesRepository.hiddenPackages,
        preferencesRepository.monochromePackages,
        preferencesRepository.notificationFilteredPackages
    ) { blocked, favourites, hidden, monochrome, filtered ->
        listOf(blocked.size, favourites.size, hidden.size, monochrome.size, filtered.size)
    }

    private val folderCount = folderRepository.folders.map { it.size }

    val state: StateFlow<FeaturesUiState> = combine(
        toggles,
        counts,
        folderCount
    ) { flags, sizes, folders ->
        FeaturesUiState(
            sessionLimitsEnabled = flags[0],
            launchDelayEnabled = flags[1],
            notificationFilterEnabled = flags[2],
            swipeUpSearchEnabled = flags[3],
            blockedCount = sizes[0],
            favouritesCount = sizes[1],
            hiddenCount = sizes[2],
            monochromeCount = sizes[3],
            notificationFilteredCount = sizes[4],
            folderCount = folders
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FeaturesUiState())

    fun onSetSessionLimitsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSessionLimitsEnabled(enabled) }
    }

    fun onSetLaunchDelayEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setLaunchDelayEnabled(enabled) }
    }

    fun onSetNotificationFilterEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotificationFilterEnabled(enabled) }
    }

    fun onSetSwipeUpSearchEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSwipeUpSearchEnabled(enabled) }
    }

    /** Clears the completion flag so the tour runs once more the next time Home is shown. */
    fun onReplayTour() {
        viewModelScope.launch { preferencesRepository.setTourCompleted(false) }
    }
}
