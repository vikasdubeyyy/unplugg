package com.vikasdubey.unplugg.data.repository

import com.vikasdubey.unplugg.data.db.SessionConfig
import com.vikasdubey.unplugg.data.db.SessionConfigDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionConfigRepository @Inject constructor(
    private val dao: SessionConfigDao
) {
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** In-memory cache so [getConfig] can answer synchronously from [com.vikasdubey.unplugg.service.SessionTracker]. */
    private val configs = MutableStateFlow<Map<String, SessionConfig>>(emptyMap())

    init {
        repositoryScope.launch {
            dao.getAll().collect { list ->
                configs.value = list.associateBy { it.packageName }
            }
        }
    }

    fun getConfig(packageName: String): SessionConfig? = configs.value[packageName]

    suspend fun setConfig(packageName: String, delayEnabled: Boolean, limitMinutes: Int?) {
        dao.upsert(SessionConfig(packageName, limitMinutes, delayEnabled))
    }
}
