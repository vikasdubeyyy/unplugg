package com.vikasdubey.unplugg.data.repository

import com.vikasdubey.unplugg.data.datastore.PreferencesRepository
import com.vikasdubey.unplugg.data.db.FilteredNotification
import com.vikasdubey.unplugg.data.db.FilteredNotificationDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for the notification filter: which apps are suppressed (a DataStore set)
 * and the archive of notifications that were caught ([FilteredNotification] rows).
 *
 * Notifications are allowed by default, so the persisted set holds the packages the user has
 * explicitly opted to filter — "allowed" simply means "not in that set".
 */
@Singleton
class NotificationRepository @Inject constructor(
    private val dao: FilteredNotificationDao,
    private val preferencesRepository: PreferencesRepository
) {
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** In-memory cache so [isFiltered] can answer synchronously from the notification listener. */
    private val filteredPackagesSnapshot = MutableStateFlow<Set<String>>(emptySet())

    /** Global kill-switch from the Features screen; when off, everything passes through. */
    @Volatile private var filterEnabled = true

    init {
        repositoryScope.launch {
            preferencesRepository.notificationFilteredPackages.collect {
                filteredPackagesSnapshot.value = it
            }
        }
        repositoryScope.launch {
            preferencesRepository.notificationFilterEnabled.collect { filterEnabled = it }
        }
    }

    val filteredNotifications: Flow<List<FilteredNotification>> = dao.getAll()

    val unseenCount: Flow<Int> = dao.unseenCount()

    val filteredPackages: Flow<Set<String>> = preferencesRepository.notificationFilteredPackages

    /** True when notifications from [packageName] should be suppressed. Answers synchronously. */
    fun isFiltered(packageName: String): Boolean =
        filterEnabled && packageName in filteredPackagesSnapshot.value

    suspend fun record(notification: FilteredNotification) = dao.insert(notification)

    suspend fun markAllSeen() = dao.markAllSeen()

    suspend fun dismiss(id: Long) = dao.delete(id)

    suspend fun setAllowed(packageName: String, allowed: Boolean) =
        preferencesRepository.setNotificationAllowed(packageName, allowed)
}
