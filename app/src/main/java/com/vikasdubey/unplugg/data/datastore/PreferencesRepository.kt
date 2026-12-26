package com.vikasdubey.unplugg.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vikasdubey.unplugg.domain.model.DailyCounters
import com.vikasdubey.unplugg.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

private val Context.dataStore by preferencesDataStore(name = Constants.PREFERENCES_NAME)

private const val RENAME_KEY_PREFIX = "rename_"

class PreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val favouritePackagesKey = stringSetPreferencesKey("favourite_packages")
    private val hiddenPackagesKey = stringSetPreferencesKey("hidden_packages")
    private val notificationFilteredPackagesKey = stringSetPreferencesKey("notification_filtered_packages")
    private val monochromePackagesKey = stringSetPreferencesKey("monochrome_packages")
    private val sessionLimitsEnabledKey = booleanPreferencesKey("session_limits_enabled")
    private val launchDelayEnabledKey = booleanPreferencesKey("launch_delay_enabled")
    private val notificationFilterEnabledKey = booleanPreferencesKey("notification_filter_enabled")
    private val tourCompletedKey = booleanPreferencesKey("tour_completed")
    private val swipeUpSearchEnabledKey = booleanPreferencesKey("swipe_up_search_enabled")
    private val countersDateKey = stringPreferencesKey("stats_counter_date")
    private val blockCountKey = intPreferencesKey("stats_block_count")
    private val sessionCountKey = intPreferencesKey("stats_session_count")
    private val delayCountKey = intPreferencesKey("stats_delay_count")

    val favouritePackages: Flow<Set<String>> = context.dataStore.data.map {
        it[favouritePackagesKey] ?: emptySet()
    }

    val hiddenPackages: Flow<Set<String>> = context.dataStore.data.map {
        it[hiddenPackagesKey] ?: emptySet()
    }

    /**
     * Packages the user has opted to filter. Notifications are allowed by default, so an app being
     * absent from this set means its notifications pass through untouched.
     */
    val notificationFilteredPackages: Flow<Set<String>> = context.dataStore.data.map {
        it[notificationFilteredPackagesKey] ?: emptySet()
    }

    /** Packages the user has opted to render in grayscale while they're in the foreground. */
    val monochromePackages: Flow<Set<String>> = context.dataStore.data.map {
        it[monochromePackagesKey] ?: emptySet()
    }

    /**
     * Global kill-switches from the Features screen. All default to true — an existing user who has
     * never seen these toggles should keep the behaviour they already had. Per-app configuration
     * stays untouched when a switch is off, so flipping it back on restores everything.
     */
    val sessionLimitsEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[sessionLimitsEnabledKey] ?: true
    }

    val launchDelayEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[launchDelayEnabledKey] ?: true
    }

    val notificationFilterEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[notificationFilterEnabledKey] ?: true
    }

    /**
     * Whether the coach-mark tour has been finished or skipped. Defaults to false so a fresh install
     * gets the tour once; skipping counts as completing, because a user who dismissed it asking to be
     * shown it again on the next launch would be the tour ignoring the only instruction it was given.
     *
     * DataStore rather than Room on purpose — a preference, and it needs no migration.
     */
    val tourCompleted: Flow<Boolean> = context.dataStore.data.map {
        it[tourCompletedKey] ?: false
    }

    /**
     * Whether swipe-up on the favourites page opens search. Defaults to true. It is a setting
     * because a gesture that cannot be turned off is a gesture that will
     * eventually annoy someone who keeps triggering it by accident.
     */
    val swipeUpSearchEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[swipeUpSearchEnabledKey] ?: true
    }

    /**
     * Today's event counters. Reads as zeroes once the stored date is stale, so a new day starts
     * clean without needing a scheduled reset — the actual reset happens on the next increment.
     */
    val todayCounters: Flow<DailyCounters> = context.dataStore.data.map { prefs ->
        countersOrZero(prefs, LocalDate.now().toString())
    }

    val renamedApps: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        prefs.asMap().mapNotNull { (key, value) ->
            val name = key.name
            if (name.startsWith(RENAME_KEY_PREFIX) && value is String) {
                name.removePrefix(RENAME_KEY_PREFIX) to value
            } else {
                null
            }
        }.toMap()
    }

    suspend fun toggleFavourite(packageName: String) = toggleInSet(favouritePackagesKey, packageName)

    suspend fun toggleHidden(packageName: String) = toggleInSet(hiddenPackagesKey, packageName)

    /** Allowing an app removes it from the filtered set; disallowing adds it. */
    suspend fun setNotificationAllowed(packageName: String, allowed: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[notificationFilteredPackagesKey] ?: emptySet()
            prefs[notificationFilteredPackagesKey] =
                if (allowed) current - packageName else current + packageName
        }
    }

    suspend fun setMonochrome(packageName: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[monochromePackagesKey] ?: emptySet()
            prefs[monochromePackagesKey] =
                if (enabled) current + packageName else current - packageName
        }
    }

    suspend fun setSessionLimitsEnabled(enabled: Boolean) =
        setBoolean(sessionLimitsEnabledKey, enabled)

    suspend fun setLaunchDelayEnabled(enabled: Boolean) =
        setBoolean(launchDelayEnabledKey, enabled)

    suspend fun setNotificationFilterEnabled(enabled: Boolean) =
        setBoolean(notificationFilterEnabledKey, enabled)

    suspend fun setTourCompleted(completed: Boolean) =
        setBoolean(tourCompletedKey, completed)

    suspend fun setSwipeUpSearchEnabled(enabled: Boolean) =
        setBoolean(swipeUpSearchEnabledKey, enabled)

    private suspend fun setBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        context.dataStore.edit { prefs -> prefs[key] = value }
    }

    suspend fun renameApp(packageName: String, newName: String) {
        context.dataStore.edit { prefs ->
            val key = stringPreferencesKey(RENAME_KEY_PREFIX + packageName)
            if (newName.isBlank()) {
                prefs.remove(key)
            } else {
                prefs[key] = newName
            }
        }
    }

    /**
     * Counters for a specific day, used by the midnight snapshot job — which runs *after* the date
     * has rolled over and so must read the previous day's values while they're still stored.
     */
    suspend fun getCountersForDate(date: String): DailyCounters =
        countersOrZero(context.dataStore.data.first(), date)

    suspend fun incrementBlockCount() = incrementCounter(blockCountKey)

    suspend fun incrementSessionCount() = incrementCounter(sessionCountKey)

    suspend fun incrementDelayCount() = incrementCounter(delayCountKey)

    private fun countersOrZero(prefs: Preferences, date: String): DailyCounters =
        if (prefs[countersDateKey] != date) {
            DailyCounters()
        } else {
            DailyCounters(
                blocks = prefs[blockCountKey] ?: 0,
                sessions = prefs[sessionCountKey] ?: 0,
                delays = prefs[delayCountKey] ?: 0
            )
        }

    private suspend fun incrementCounter(key: Preferences.Key<Int>) {
        context.dataStore.edit { prefs ->
            val today = LocalDate.now().toString()
            if (prefs[countersDateKey] != today) {
                prefs[countersDateKey] = today
                prefs[blockCountKey] = 0
                prefs[sessionCountKey] = 0
                prefs[delayCountKey] = 0
            }
            prefs[key] = (prefs[key] ?: 0) + 1
        }
    }

    private suspend fun toggleInSet(key: Preferences.Key<Set<String>>, packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[key] ?: emptySet()
            prefs[key] = if (packageName in current) current - packageName else current + packageName
        }
    }
}
