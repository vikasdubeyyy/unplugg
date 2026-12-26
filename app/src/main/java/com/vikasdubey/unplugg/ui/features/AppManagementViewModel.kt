package com.vikasdubey.unplugg.ui.features

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikasdubey.unplugg.data.datastore.PreferencesRepository
import com.vikasdubey.unplugg.data.db.SessionConfig
import com.vikasdubey.unplugg.data.repository.AppRepository
import com.vikasdubey.unplugg.data.repository.BlockRepository
import com.vikasdubey.unplugg.data.repository.SessionConfigRepository
import com.vikasdubey.unplugg.domain.model.AppItem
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
import java.util.Locale
import javax.inject.Inject

/** A currently-blocked app plus when the block lifts. */
data class BlockedAppUi(
    val packageName: String,
    val displayName: String,
    val blockedUntil: Long
)

/**
 * Shared by the five "manage a list of apps" screens (favourites, hidden, rename, monochrome,
 * blocked). They're all thin views over the same installed-app list plus one persisted collection,
 * so one ViewModel avoids five near-identical copies.
 */
@HiltViewModel
class AppManagementViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val preferencesRepository: PreferencesRepository,
    private val blockRepository: BlockRepository,
    private val sessionConfigRepository: SessionConfigRepository,
    private val accessibilityStatus: AccessibilityStatus
) : ViewModel() {

    private val _accessibilityEnabled = MutableStateFlow(true)
    val accessibilityEnabled: StateFlow<Boolean> = _accessibilityEnabled.asStateFlow()

    fun refreshAccessibilityStatus() {
        _accessibilityEnabled.value = accessibilityStatus.isEnabled()
    }

    /** Every installed app with the user's renames applied — hidden ones included, unlike Home. */
    val allApps: StateFlow<List<AppItem>> = combine(
        appRepository.installedApps,
        preferencesRepository.renamedApps,
        preferencesRepository.favouritePackages
    ) { installed, renamed, favourites ->
        installed
            .map { app ->
                app.copy(
                    displayName = renamed[app.packageName] ?: app.displayName,
                    isFavourite = app.packageName in favourites
                )
            }
            .sortedBy { it.displayName.lowercase(Locale.getDefault()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favourites: StateFlow<List<AppItem>> = allApps
        .map { apps -> apps.filter { it.isFavourite } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hiddenApps: StateFlow<List<AppItem>> = combine(
        allApps,
        preferencesRepository.hiddenPackages
    ) { apps, hidden ->
        apps.filter { it.packageName in hidden }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val monochromePackages: StateFlow<Set<String>> = preferencesRepository.monochromePackages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val blockedApps: StateFlow<List<BlockedAppUi>> = combine(
        allApps,
        blockRepository.getBlockedApps()
    ) { apps, blocked ->
        val now = System.currentTimeMillis()
        val labels = apps.associate { it.packageName to it.displayName }
        blocked
            .filter { it.blockedUntil > now }
            .map { entry ->
                BlockedAppUi(
                    packageName = entry.packageName,
                    displayName = labels[entry.packageName] ?: entry.packageName,
                    blockedUntil = entry.blockedUntil
                )
            }
            .sortedBy { it.displayName.lowercase(Locale.getDefault()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onToggleFavourite(packageName: String) {
        viewModelScope.launch { preferencesRepository.toggleFavourite(packageName) }
    }

    fun onToggleHidden(packageName: String) {
        viewModelScope.launch { preferencesRepository.toggleHidden(packageName) }
    }

    fun onRename(packageName: String, newName: String) {
        viewModelScope.launch { preferencesRepository.renameApp(packageName, newName) }
    }

    fun onSetMonochrome(packageName: String, enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setMonochrome(packageName, enabled) }
    }

    fun onUnblock(packageName: String) {
        viewModelScope.launch { blockRepository.unblockApp(packageName) }
    }

    /** Answers from [SessionConfigRepository]'s in-memory cache, so it's safe to read in composition. */
    fun getSessionConfig(packageName: String): SessionConfig? =
        sessionConfigRepository.getConfig(packageName)

    fun onSaveSessionConfig(packageName: String, delayEnabled: Boolean, limitMinutes: Int?) {
        viewModelScope.launch {
            sessionConfigRepository.setConfig(packageName, delayEnabled, limitMinutes)
        }
    }
}
