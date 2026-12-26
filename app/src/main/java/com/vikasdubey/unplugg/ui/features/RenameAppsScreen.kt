package com.vikasdubey.unplugg.ui.features

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.domain.model.AppItem

@Composable
fun RenameAppsScreen(
    onBack: () -> Unit,
    viewModel: AppManagementViewModel = hiltViewModel()
) {
    val apps by viewModel.allApps.collectAsState()
    var renameTarget by remember { mutableStateOf<AppItem?>(null) }

    FeatureDetailScaffold(
        title = stringResource(R.string.rename_apps_title),
        description = stringResource(R.string.rename_apps_description),
        onBack = onBack
    ) {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(apps, key = { it.packageName }) { app ->
                AppRow(
                    displayName = app.displayName,
                    modifier = Modifier.clickable { renameTarget = app }
                )
            }
        }
    }

    renameTarget?.let { app ->
        var text by remember(app.packageName) { mutableStateOf(app.displayName) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.rename_apps_dialog_title)) },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onRename(app.packageName, text)
                    renameTarget = null
                }) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}
