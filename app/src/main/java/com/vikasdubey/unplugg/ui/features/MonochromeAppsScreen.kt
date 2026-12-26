package com.vikasdubey.unplugg.ui.features

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R

@Composable
fun MonochromeAppsScreen(
    onBack: () -> Unit,
    viewModel: AppManagementViewModel = hiltViewModel()
) {
    val apps by viewModel.allApps.collectAsState()
    val monochrome by viewModel.monochromePackages.collectAsState()

    FeatureDetailScaffold(
        title = stringResource(R.string.monochrome_apps_title),
        description = stringResource(R.string.monochrome_apps_description),
        onBack = onBack
    ) {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(apps, key = { it.packageName }) { app ->
                AppRow(displayName = app.displayName) {
                    Switch(
                        checked = app.packageName in monochrome,
                        onCheckedChange = { enabled ->
                            viewModel.onSetMonochrome(app.packageName, enabled)
                        }
                    )
                }
            }
        }
    }
}
