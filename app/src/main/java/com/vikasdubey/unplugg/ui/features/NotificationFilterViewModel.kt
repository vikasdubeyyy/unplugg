package com.vikasdubey.unplugg.ui.features

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikasdubey.unplugg.data.datastore.PreferencesRepository
import com.vikasdubey.unplugg.data.repository.AppRepository
import com.vikasdubey.unplugg.data.repository.NotificationRepository
import com.vikasdubey.unplugg.domain.model.AppItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * A row in the filter list: an app plus whether Unplugg silences it.
 *
 * `silenced` is deliberately the inverse of what DataStore stores as "allowed". The storage keeps
 * the *filtered* set so an empty default correctly means "everything passes", but the
 * screen now reads in the same direction as the feature's own name — switch on, app silenced. The
 * previous phrasing ran the other way from the global toggle, and a user reasonably read all-on with
 * the feature off as a contradiction.
 */
data class NotificationFilterAppUi(
    val packageName: String,
    val displayName: String,
    val silenced: Boolean
)

@HiltViewModel
class NotificationFilterViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val notificationRepository: NotificationRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    /**
     * Whether the feature is switched on at all. When false, every row on this screen does nothing:
     * `isFiltered()` short-circuits on this flag before it ever looks at the package. The screen has
     * to say so, or the user configures a feature that is disarmed and nothing explains why.
     */
    val filterEnabled: StateFlow<Boolean> = preferencesRepository.notificationFilterEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private val installedApps = MutableStateFlow<List<AppItem>>(emptyList())

    val apps: StateFlow<List<NotificationFilterAppUi>> = combine(
        installedApps,
        notificationRepository.filteredPackages
    ) { apps, filtered ->
        apps.map { app ->
            NotificationFilterAppUi(
                packageName = app.packageName,
                displayName = app.displayName,
                silenced = app.packageName in filtered
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            installedApps.value = appRepository.getInstalledApps()
        }
    }

    /** [silenced] is inverted back to the repository's "allowed" vocabulary at the boundary. */
    fun onToggleSilenced(packageName: String, silenced: Boolean) {
        viewModelScope.launch { notificationRepository.setAllowed(packageName, !silenced) }
    }
}
