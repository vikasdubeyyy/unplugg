package com.vikasdubey.unplugg.ui.features

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.util.Constants

@Composable
fun BlockedAppsScreen(
    onBack: () -> Unit,
    viewModel: AppManagementViewModel = hiltViewModel()
) {
    val blocked by viewModel.blockedApps.collectAsState()

    FeatureDetailScaffold(
        title = stringResource(R.string.blocked_apps_title),
        description = stringResource(R.string.blocked_apps_description),
        onBack = onBack
    ) {
        if (blocked.isEmpty()) {
            EmptyState(stringResource(R.string.blocked_apps_empty))
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(blocked, key = { it.packageName }) { app ->
                    AppRow(
                        displayName = app.displayName,
                        subtitle = remainingLabel(app.blockedUntil)
                    ) {
                        TextButton(onClick = { viewModel.onUnblock(app.packageName) }) {
                            Text(stringResource(R.string.blocked_apps_unblock))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun remainingLabel(blockedUntil: Long): String {
    val remainingMs = (blockedUntil - System.currentTimeMillis()).coerceAtLeast(0)
    val hours = remainingMs / Constants.HOUR_IN_MILLIS
    val minutes = (remainingMs % Constants.HOUR_IN_MILLIS) / Constants.MINUTE_IN_MILLIS
    return if (hours > 0) {
        stringResource(R.string.blocked_screen_time_remaining_hours, hours.toInt(), minutes.toInt())
    } else {
        stringResource(R.string.blocked_screen_time_remaining_minutes, minutes.toInt())
    }
}
