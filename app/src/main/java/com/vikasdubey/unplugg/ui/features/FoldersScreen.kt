package com.vikasdubey.unplugg.ui.features

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.domain.model.FolderWithApps
import com.vikasdubey.unplugg.ui.theme.AccentBlocked
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.BadgeTextStyle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary

/**
 * Manage folders: create, rename, delete.
 *
 * Assignment deliberately does **not** live here. Apps are put into folders from the long-press
 * sheet, which already works from the favourites page, the drawer and the search surface — building a
 * second assignment UI here would be a parallel path to maintain that answers the same question in a
 * worse place. This screen exists for the operations the long-press sheet cannot express.
 */
@Composable
fun FoldersScreen(
    onBack: () -> Unit,
    viewModel: FoldersViewModel = hiltViewModel()
) {
    val folders by viewModel.folders.collectAsState()

    var creating by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FolderWithApps?>(null) }
    var deleteTarget by remember { mutableStateOf<FolderWithApps?>(null) }

    FeatureDetailScaffold(
        title = stringResource(R.string.folders_title),
        description = stringResource(R.string.folders_description),
        onBack = onBack
    ) {
        Text(
            text = stringResource(R.string.folders_add),
            style = AppNameTextStyle,
            color = TextPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { creating = true }
                .padding(horizontal = 24.dp, vertical = 16.dp)
        )

        if (folders.isEmpty()) {
            EmptyState(message = stringResource(R.string.folders_empty))
        } else {
            folders.forEach { folder ->
                FolderManageRow(
                    folder = folder,
                    onRename = { renameTarget = folder },
                    onDelete = { deleteTarget = folder }
                )
            }
        }
    }

    if (creating) {
        FolderNameDialog(
            title = stringResource(R.string.folder_new_title),
            initialName = "",
            onConfirm = { name ->
                creating = false
                viewModel.onCreateFolder(name)
            },
            onDismiss = { creating = false }
        )
    }

    renameTarget?.let { folder ->
        FolderNameDialog(
            title = stringResource(R.string.folders_rename_title),
            initialName = folder.name,
            onConfirm = { name ->
                viewModel.onRenameFolder(folder.id, name)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }

    deleteTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.folders_delete_title)) },
            // Says what survives, not just what goes. Deleting a folder full of apps should not feel
            // like it might uninstall them.
            text = { Text(stringResource(R.string.folders_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onDeleteFolder(folder.id)
                    deleteTarget = null
                }) {
                    Text(stringResource(R.string.folders_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
private fun FolderManageRow(
    folder: FolderWithApps,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = folder.name, style = AppNameTextStyle, color = TextPrimary)
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.folder_app_count, folder.apps.size),
                style = BadgeTextStyle,
                color = TextSecondary
            )
        }
        Text(
            text = stringResource(R.string.folders_rename),
            style = BadgeTextStyle,
            color = TextSecondary,
            modifier = Modifier
                .clickable(onClick = onRename)
                .padding(8.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.folders_delete),
            style = BadgeTextStyle,
            color = AccentBlocked,
            modifier = Modifier
                .clickable(onClick = onDelete)
                .padding(8.dp)
        )
    }
}

@Composable
private fun FolderNameDialog(
    title: String,
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.folder_name_placeholder)) }
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
