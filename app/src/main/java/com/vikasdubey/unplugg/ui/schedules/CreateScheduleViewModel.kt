package com.vikasdubey.unplugg.ui.schedules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vikasdubey.unplugg.data.db.BlockSchedule
import com.vikasdubey.unplugg.data.db.toPackageNamesCsv
import com.vikasdubey.unplugg.data.repository.AppRepository
import com.vikasdubey.unplugg.data.repository.ScheduleRepository
import com.vikasdubey.unplugg.data.repository.StatsRepository
import com.vikasdubey.unplugg.domain.model.AppItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * An app in the schedule picker, decorated with how long it was used over the last 7 days.
 *
 * [usageMs] is null when usage access hasn't been granted — the picker then falls back to a plain
 * alphabetical list rather than showing a column of "0m" that would falsely imply nothing was used.
 */
data class PickerApp(
    val app: AppItem,
    val usageMs: Long?
)

@HiltViewModel
class CreateScheduleViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val appRepository: AppRepository,
    private val statsRepository: StatsRepository
) : ViewModel() {

    private val _pickerApps = MutableStateFlow<List<PickerApp>>(emptyList())
    val pickerApps: StateFlow<List<PickerApp>> = _pickerApps.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = appRepository.getInstalledApps()

            // One usage query for the whole 7-day window, then a map lookup per app — not a query
            // per app. Repeated UsageStatsManager calls are a real cost
            // (getFocusStreakDays makes up to 30), so this deliberately makes exactly one.
            val usage: Map<String, Long> = if (statsRepository.hasUsageAccess()) {
                val end = System.currentTimeMillis()
                val start = LocalDate.now()
                    .minusDays(USAGE_WINDOW_DAYS)
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
                statsRepository.getUsageForRange(start, end)
            } else {
                emptyMap()
            }

            _pickerApps.value = if (usage.isEmpty()) {
                // No usage access (or genuinely no recorded usage): plain A–Z, no annotation.
                apps.map { PickerApp(it, usageMs = null) }
            } else {
                // Most-used first: the apps the user most likely wants to block sit at the top,
                // turning "which apps eat my time?" from recall into recognition. Ties and
                // never-used apps fall back to alphabetical so ordering stays stable.
                apps
                    .map { PickerApp(it, usageMs = usage[it.packageName] ?: 0L) }
                    .sortedWith(
                        compareByDescending<PickerApp> { it.usageMs ?: 0L }
                            .thenBy { it.app.displayName.lowercase() }
                    )
            }
        }
    }

    /**
     * The schedule being edited, or null when creating a new one.
     *
     * Null is what the screen distinguishes on: it seeds its fields from this once it arrives, and
     * everything downstream — the title, the save verb, insert versus update — follows from whether
     * an id is present.
     */
    private val _editing = MutableStateFlow<BlockSchedule?>(null)
    val editing: StateFlow<BlockSchedule?> = _editing.asStateFlow()

    fun loadForEdit(scheduleId: Long) {
        viewModelScope.launch { _editing.value = scheduleRepository.getSchedule(scheduleId) }
    }

    /**
     * Inserts, or updates when [loadForEdit] supplied an existing schedule.
     *
     * `updateSchedule` exists so that correcting a typo in a name does not mean rebuilding the whole
     * schedule and re-picking every app.
     */
    fun saveSchedule(
        name: String,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        daysOfWeek: Int,
        selectedPackages: Set<String>,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val schedule = BlockSchedule(
                // Zero lets Room autogenerate on insert; a real id makes the update target this row.
                id = _editing.value?.id ?: 0,
                name = name,
                startHour = startHour,
                startMinute = startMinute,
                endHour = endHour,
                endMinute = endMinute,
                daysOfWeek = daysOfWeek,
                packageNames = selectedPackages.toList().toPackageNamesCsv()
            )
            if (_editing.value == null) {
                scheduleRepository.insertSchedule(schedule)
            } else {
                scheduleRepository.updateSchedule(schedule)
            }
            onSaved()
        }
    }

    private companion object {
        /** Matches the "screen time in the last 7 days" label on each chip. */
        const val USAGE_WINDOW_DAYS = 7L
    }
}
