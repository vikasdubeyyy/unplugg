package com.vikasdubey.unplugg.ui.home

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikasdubey.unplugg.data.datastore.PreferencesRepository
import com.vikasdubey.unplugg.data.db.SessionConfig
import com.vikasdubey.unplugg.data.repository.AppRepository
import com.vikasdubey.unplugg.data.repository.BlockRepository
import com.vikasdubey.unplugg.data.repository.FolderRepository
import com.vikasdubey.unplugg.data.repository.NotificationRepository
import com.vikasdubey.unplugg.data.repository.SessionConfigRepository
import com.vikasdubey.unplugg.data.repository.buildFoldersWithApps
import com.vikasdubey.unplugg.domain.model.AppItem
import com.vikasdubey.unplugg.domain.model.FolderWithApps
import com.vikasdubey.unplugg.service.MonochromeController
import com.vikasdubey.unplugg.ui.blocked.BlockedScreenActivity
import com.vikasdubey.unplugg.ui.onboarding.nextStep
import com.vikasdubey.unplugg.util.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appRepository: AppRepository,
    private val preferencesRepository: PreferencesRepository,
    private val blockRepository: BlockRepository,
    private val sessionConfigRepository: SessionConfigRepository,
    private val folderRepository: FolderRepository,
    private val monochromeController: MonochromeController,
    notificationRepository: NotificationRepository
) : ViewModel() {

    val filteredCount: StateFlow<Int> = notificationRepository.unseenCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val monochromePackages: StateFlow<Set<String>> = preferencesRepository.monochromePackages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val clockFormatter: DateTimeFormatter =
        if (DateFormat.is24HourFormat(context)) {
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
        } else {
            DateTimeFormatter.ofPattern("h:mm", Locale.getDefault())
        }

    // Split either side of the day number so an ordinal suffix can be inserted -- "Sunday, 19th July".
    // DateTimeFormatter has no ordinal pattern, so the day is formatted separately.
    private val weekdayFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())

    private val monthFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMMM", Locale.getDefault())

    private fun formatDate(now: LocalDateTime): String {
        val day = now.dayOfMonth
        return "${now.format(weekdayFormatter)}, $day${ordinalSuffix(day)} ${now.format(monthFormatter)}"
    }

    private val _clock = MutableStateFlow(LocalDateTime.now().format(clockFormatter))
    val clock: StateFlow<String> = _clock.asStateFlow()

    private val _date = MutableStateFlow(formatDate(LocalDateTime.now()))
    val date: StateFlow<String> = _date.asStateFlow()

    /**
     * Battery charge as a 0..1 fraction for the clock arc, or null when unavailable.
     *
     * Read straight from `BATTERY_PROPERTY_CAPACITY` on the same minute tick as the clock. The
     * reference app's own review flags its battery indicator as inaccurate, so this deliberately
     * reads the property rather than inferring from a sticky `ACTION_BATTERY_CHANGED` broadcast.
     */
    private val _batteryFraction = MutableStateFlow(readBatteryFraction())
    val batteryFraction: StateFlow<Float?> = _batteryFraction.asStateFlow()

    private fun readBatteryFraction(): Float? {
        val manager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            ?: return null
        return batteryArcFraction(manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY))
    }

    val allApps: StateFlow<List<AppItem>> = combine(
        appRepository.installedApps,
        preferencesRepository.favouritePackages,
        preferencesRepository.hiddenPackages,
        blockRepository.blockedPackageNames(),
        preferencesRepository.renamedApps
    ) { installed, favourites, hidden, blocked, renamed ->
        installed
            .filterNot { it.packageName in hidden }
            .map { app ->
                app.copy(
                    displayName = renamed[app.packageName] ?: app.displayName,
                    isFavourite = app.packageName in favourites,
                    isBlocked = app.packageName in blocked
                )
            }
            .sortedBy { it.displayName.lowercase(Locale.getDefault()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favourites: StateFlow<List<AppItem>> = allApps
        .map { apps -> apps.filter { it.isFavourite } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** True until the installed-app query has completed at least once. */
    val isLoading: StateFlow<Boolean> = appRepository.isLoaded
        .map { loaded -> !loaded }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /** The drawer's list: every visible app, narrowed by the search box. */
    val drawerApps: StateFlow<List<AppItem>> = combine(allApps, _searchQuery) { apps, query ->
        if (query.isBlank()) {
            apps
        } else {
            apps.filter { it.displayName.contains(query.trim(), ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onClearSearch() {
        _searchQuery.value = ""
    }

    // --- Swipe-up search surface ---
    //
    // Deliberately separate state from the drawer's `searchQuery` above. The drawer's field filters
    // a list in place and stays put across page swipes; this one is a transient launch surface that
    // starts empty every time. Sharing one query would mean opening search showed leftover drawer
    // text, and closing it would silently re-filter the drawer.

    private val _searchVisible = MutableStateFlow(false)
    val searchVisible: StateFlow<Boolean> = _searchVisible.asStateFlow()

    private val _launchSearchQuery = MutableStateFlow("")
    val launchSearchQuery: StateFlow<String> = _launchSearchQuery.asStateFlow()

    val swipeUpSearchEnabled: StateFlow<Boolean> = preferencesRepository.swipeUpSearchEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** Ranked matches — best first, because Enter launches the head of this list. */
    val searchResults: StateFlow<List<AppItem>> =
        combine(allApps, _launchSearchQuery) { apps, query -> searchApps(apps, query) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onOpenSearch() {
        _launchSearchQuery.value = ""
        _searchVisible.value = true
    }

    fun onCloseSearch() {
        _searchVisible.value = false
        _launchSearchQuery.value = ""
    }

    fun onLaunchSearchQueryChange(query: String) {
        _launchSearchQuery.value = query
    }

    /**
     * Opens the best match for the current query, if there is one.
     *
     * A blocked app can legitimately be the top match; [onAppTap] already routes it to the blocked
     * screen, so Enter explains the block rather than silently doing nothing.
     */
    fun onLaunchTopMatch() {
        val match = selectTopMatch(allApps.value, _launchSearchQuery.value) ?: return
        onCloseSearch()
        onAppTap(match.packageName)
    }

    // --- Folders ---

    /**
     * Folders resolved against the visible app list, in user order.
     *
     * Joined in memory rather than by a Room `@Relation` because `allApps` has already had hidden
     * apps filtered out and renames applied — a relation would return raw memberships and lose both.
     */
    val folders: StateFlow<List<FolderWithApps>> = combine(
        folderRepository.folders,
        folderRepository.folderApps,
        allApps
    ) { folders, memberships, apps ->
        buildFoldersWithApps(folders, memberships, apps)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Which folder is open. Only one at a time — the home screen is not a file browser. */
    private val _expandedFolderId = MutableStateFlow<Long?>(null)
    val expandedFolderId: StateFlow<Long?> = _expandedFolderId.asStateFlow()

    fun onToggleFolder(folderId: Long) {
        _expandedFolderId.value = if (_expandedFolderId.value == folderId) null else folderId
    }

    /** The folder an app currently sits in, so the move sheet can show where it already is. */
    fun folderIdForApp(packageName: String): Long? =
        folders.value.firstOrNull { folder ->
            folder.apps.any { it.packageName == packageName }
        }?.id

    fun onMoveAppToFolder(packageName: String, folderId: Long) {
        viewModelScope.launch { folderRepository.moveAppToFolder(packageName, folderId) }
    }

    fun onRemoveAppFromFolders(packageName: String) {
        viewModelScope.launch { folderRepository.removeAppFromFolders(packageName) }
    }

    fun onCreateFolderWithApp(name: String, packageName: String) {
        viewModelScope.launch {
            val id = folderRepository.createFolder(name)
            folderRepository.moveAppToFolder(packageName, id)
        }
    }

    // --- Coach-mark tour ---

    val tourCompleted: StateFlow<Boolean> = preferencesRepository.tourCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private val _tourStep = MutableStateFlow(0)
    val tourStep: StateFlow<Int> = _tourStep.asStateFlow()

    fun onTourNext() {
        val next = nextStep(_tourStep.value)
        if (next == null) {
            finishTour()
        } else {
            _tourStep.value = next
        }
    }

    /** Skipping and finishing are the same commitment: do not show this again. */
    fun onTourSkip() = finishTour()

    private fun finishTour() {
        _tourStep.value = 0
        viewModelScope.launch { preferencesRepository.setTourCompleted(true) }
    }

    init {
        viewModelScope.launch {
            while (isActive) {
                val now = LocalDateTime.now()
                _clock.value = now.format(clockFormatter)
                _date.value = formatDate(now)
                _batteryFraction.value = readBatteryFraction()
                val msToNextMinute = Constants.MINUTE_IN_MILLIS -
                    (System.currentTimeMillis() % Constants.MINUTE_IN_MILLIS)
                delay(msToNextMinute)
            }
        }
    }

    fun onAppTap(packageName: String) {
        val app = allApps.value.find { it.packageName == packageName } ?: return
        if (app.isBlocked) {
            val intent = Intent(context, BlockedScreenActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(BlockedScreenActivity.EXTRA_PACKAGE_NAME, packageName)
            }
            context.startActivity(intent)
            return
        }
        val intent = appRepository.getLaunchIntent(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /**
     * Starts the system uninstall flow. The platform's own dialog does the confirming — this only
     * opens it, so there is no path where a long-press removes an app without the user agreeing.
     */
    fun onUninstall(packageName: String) {
        val intent = appRepository.getUninstallIntent(packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun onOpenAppInfo(packageName: String) {
        val intent = appRepository.getAppInfoIntent(packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun onToggleFavourite(packageName: String) {
        viewModelScope.launch { preferencesRepository.toggleFavourite(packageName) }
    }

    fun onToggleHidden(packageName: String) {
        viewModelScope.launch { preferencesRepository.toggleHidden(packageName) }
    }

    fun onBlockApp(packageName: String, durationMs: Long) {
        viewModelScope.launch { blockRepository.blockApp(packageName, durationMs) }
    }

    fun onUnblockApp(packageName: String) {
        viewModelScope.launch { blockRepository.unblockApp(packageName) }
    }

    fun onRenameApp(packageName: String, newName: String) {
        viewModelScope.launch { preferencesRepository.renameApp(packageName, newName) }
    }

    fun onSetMonochrome(packageName: String, enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setMonochrome(packageName, enabled) }
    }

    /** False until WRITE_SECURE_SETTINGS is granted, so the sheet can explain the setup step. */
    fun isMonochromeSupported(): Boolean = monochromeController.isGrayscaleSupported()

    fun getSessionConfig(packageName: String): SessionConfig? = sessionConfigRepository.getConfig(packageName)

    fun onSaveSessionConfig(packageName: String, delayEnabled: Boolean, limitMinutes: Int?) {
        viewModelScope.launch {
            sessionConfigRepository.setConfig(packageName, delayEnabled, limitMinutes)
        }
    }
}
