package com.vikasdubey.unplugg.ui.blocked

import android.content.Context
import androidx.lifecycle.ViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.data.repository.BlockRepository
import com.vikasdubey.unplugg.util.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class BlockedScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val blockRepository: BlockRepository
) : ViewModel() {

    private val _appName = MutableStateFlow("")
    val appName: StateFlow<String> = _appName.asStateFlow()

    private val _timeRemainingText = MutableStateFlow("")
    val timeRemainingText: StateFlow<String> = _timeRemainingText.asStateFlow()

    fun load(packageName: String) {
        _appName.value = runCatching {
            context.packageManager
                .getApplicationInfo(packageName, 0)
                .loadLabel(context.packageManager)
                .toString()
        }.getOrDefault(packageName)

        val blockedUntil = blockRepository.getBlockedUntil(packageName)
        _timeRemainingText.value = blockedUntil?.let { formatRemaining(it - System.currentTimeMillis()) }.orEmpty()
    }

    private fun formatRemaining(remainingMs: Long): String {
        if (remainingMs <= 0) return ""
        val totalMinutes = remainingMs / Constants.MINUTE_IN_MILLIS
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) {
            context.getString(R.string.blocked_screen_time_remaining_hours, hours, minutes)
        } else {
            context.getString(R.string.blocked_screen_time_remaining_minutes, minutes)
        }
    }
}
