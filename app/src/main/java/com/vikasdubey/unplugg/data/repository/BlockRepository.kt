package com.vikasdubey.unplugg.data.repository

import com.vikasdubey.unplugg.data.db.BlockedApp
import com.vikasdubey.unplugg.data.db.BlockedAppDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BlockRepository @Inject constructor(
    private val dao: BlockedAppDao
) {
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** In-memory cache so [isBlocked] can answer synchronously from [UnpluggAccessibilityService]. */
    private val currentlyBlocked = MutableStateFlow<Map<String, BlockedApp>>(emptyMap())

    init {
        repositoryScope.launch {
            dao.getAll().collect { apps ->
                val now = System.currentTimeMillis()
                currentlyBlocked.value = apps.filter { it.blockedUntil > now }.associateBy { it.packageName }
            }
        }
    }

    fun getBlockedApps(): Flow<List<BlockedApp>> = dao.getAll()

    suspend fun getBlockedAppsOnce(): List<BlockedApp> = dao.getAllOnce()

    fun blockedPackageNames(): Flow<Set<String>> = dao.getAll().map { apps ->
        val now = System.currentTimeMillis()
        apps.filter { it.blockedUntil > now }.map { it.packageName }.toSet()
    }

    suspend fun blockApp(packageName: String, durationMs: Long, reason: String? = null) {
        dao.upsert(
            BlockedApp(
                packageName = packageName,
                blockedUntil = System.currentTimeMillis() + durationMs,
                reason = reason
            )
        )
    }

    suspend fun unblockApp(packageName: String) {
        dao.delete(packageName)
    }

    fun isBlocked(packageName: String): Boolean = currentlyBlocked.value.containsKey(packageName)

    fun getBlockedUntil(packageName: String): Long? = currentlyBlocked.value[packageName]?.blockedUntil

    suspend fun cleanup() {
        dao.deleteExpired(System.currentTimeMillis())
    }
}
