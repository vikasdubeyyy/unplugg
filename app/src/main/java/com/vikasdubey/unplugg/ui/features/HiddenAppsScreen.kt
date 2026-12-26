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

@Composable
fun HiddenAppsScreen(
    onBack: () -> Unit,
    viewModel: AppManagementViewModel = hiltViewModel()
) {
    val hidden by viewModel.hiddenApps.collectAsState()

    FeatureDetailScaffold(
        title = stringResource(R.string.hidden_apps_title),
        description = stringResource(R.string.hidden_apps_description),
        onBack = onBack
    ) {
        if (hidden.isEmpty()) {
            EmptyState(stringResource(R.string.hidden_apps_empty))
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(hidden, key = { it.packageName }) { app ->
                    AppRow(displayName = app.displayName) {
                        TextButton(onClick = { viewModel.onToggleHidden(app.packageName) }) {
                            Text(stringResource(R.string.hidden_apps_unhide))
                        }
                    }
                }
            }
        }
    }
}
