package com.vikasdubey.unplugg.ui.stats

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.data.repository.AppRepository
import com.vikasdubey.unplugg.data.repository.StatsRepository
import com.vikasdubey.unplugg.domain.model.AppUsage
import com.vikasdubey.unplugg.util.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class StatsUiState(
    val loading: Boolean = true,
    val hasUsageAccess: Boolean = false,
    val totalTodayFormatted: String = "",
    val goalFormatted: String = "",
    val goalProgress: Float = 0f,
    val savedVsYesterday: String? = null,
    val topApps: List<AppUsage> = emptyList(),
    val blockedCount: Int = 0,
    val sessionCount: Int = 0,
    val delaysTriggered: Int = 0,
    val focusStreakDays: Int = 0
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val statsRepository: StatsRepository,
    private val appRepository: AppRepository
) : ViewModel() {

    private val _state = MutableStateFlow(StatsUiState())
    val state: StateFlow<StatsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** Also called when returning from the system usage-access screen, to re-check the grant. */
    fun refresh() {
        viewModelScope.launch {
            if (!statsRepository.hasUsageAccess()) {
                _state.value = StatsUiState(loading = false, hasUsageAccess = false)
                return@launch
            }

            val counters = statsRepository.todayCounters.first()
            _state.value = withContext(Dispatchers.IO) { buildState(counters.blocks, counters.sessions, counters.delays) }
        }
    }

    private fun buildState(blocks: Int, sessions: Int, delays: Int): StatsUiState {
        val usage = statsRepository.getTodayUsage()
        val totalToday = usage.values.sum()
        val yesterdayTotal = statsRepository.getTotalForDaysAgo(1)

        val labels = appRepository.getInstalledApps().associate { it.packageName to it.displayName }
        val ranked = usage.entries.sortedByDescending { it.value }.take(Constants.STATS_TOP_APPS)
        val heaviest = ranked.firstOrNull()?.value ?: 0L

        return StatsUiState(
            loading = false,
            hasUsageAccess = true,
            totalTodayFormatted = formatDuration(context, totalToday),
            goalFormatted = formatDuration(context, Constants.DAILY_GOAL_MS),
            goalProgress = (totalToday.toFloat() / Constants.DAILY_GOAL_MS).coerceIn(0f, 1f),
            savedVsYesterday = describeVsYesterday(totalToday, yesterdayTotal),
            topApps = ranked.map { (packageName, totalMs) ->
                AppUsage(
                    packageName = packageName,
                    displayName = labels[packageName] ?: packageName,
                    totalMs = totalMs,
                    fractionOfTop = if (heaviest > 0) totalMs.toFloat() / heaviest else 0f
                )
            },
            blockedCount = blocks,
            sessionCount = sessions,
            delaysTriggered = delays,
            focusStreakDays = statsRepository.getFocusStreakDays()
        )
    }

    /** Null when there's no yesterday data to compare against, so the UI can omit the line entirely. */
    private fun describeVsYesterday(totalToday: Long, yesterdayTotal: Long): String? {
        if (yesterdayTotal == 0L) return null
        val delta = totalToday - yesterdayTotal
        val formatted = formatDuration(context, kotlin.math.abs(delta))
        return when {
            delta < 0 -> context.getString(R.string.stats_vs_yesterday_less, formatted)
            delta > 0 -> context.getString(R.string.stats_vs_yesterday_more, formatted)
            else -> context.getString(R.string.stats_vs_yesterday_same)
        }
    }
}
