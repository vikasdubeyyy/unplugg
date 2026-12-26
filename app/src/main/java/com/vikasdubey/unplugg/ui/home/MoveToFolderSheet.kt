package com.vikasdubey.unplugg.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.domain.model.AppItem
import com.vikasdubey.unplugg.domain.model.FolderWithApps
import com.vikasdubey.unplugg.ui.theme.AccentBlocked
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.BadgeTextStyle
import com.vikasdubey.unplugg.ui.theme.SectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel

/**
 * Picks the folder an app belongs to, from the long-press sheet.
 *
 * Reached from the same sheet on the favourites page, the drawer *and* the search surface, because
 * all three already share one `AppOptionsSheet` — so folder assignment works everywhere an app name
 * appears without any of those screens knowing folders exist.
 *
 * An app lives in at most one folder, so this is a single-choice list with the current folder marked
 * rather than a set of checkboxes. "Create new folder" is offered inline: needing to leave, make a
 * folder, come back and long-press again would be three steps for the most common first use.
 */
@Composable
fun MoveToFolderSheet(
    app: AppItem,
    folders: List<FolderWithApps>,
    currentFolderId: Long?,
    onSelect: (Long) -> Unit,
    onRemove: () -> Unit,
    onCreate: (String) -> Unit
) {
    var creating by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(bottom = 24.dp)) {
        Text(
            text = app.displayName,
            style = AppNameTextStyle,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )
        Text(
            text = stringResource(R.string.folder_move_label),
            style = SectionLabelTextStyle,
            color = TextSectionLabel,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(Modifier.height(8.dp))

        folders.forEach { folder ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(folder.id) }
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = folder.name, style = AppNameTextStyle, color = TextPrimary)
                if (folder.id == currentFolderId) {
                    // Naming the current folder rather than showing a tick -- a tick in a text-only
                    // UI reads as an unfamiliar control, and this row is also the way back out.
                    Text(
                        text = stringResource(R.string.folder_current),
                        style = BadgeTextStyle,
                        color = TextSecondary
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.folder_create_new),
            style = AppNameTextStyle,
            color = TextPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { creating = true }
                .padding(horizontal = 24.dp, vertical = 16.dp)
        )

        if (currentFolderId != null) {
            Text(
                text = stringResource(R.string.folder_remove_from),
                style = AppNameTextStyle,
                color = AccentBlocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRemove)
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            )
        }
    }

    if (creating) {
        NewFolderDialog(
            onConfirm = { name ->
                creating = false
                onCreate(name)
            },
            onDismiss = { creating = false }
        )
    }
}

@Composable
fun NewFolderDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.folder_new_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.folder_name_placeholder)) }
            )
        },
        confirmButton = {
            // Disabled rather than silently creating an unnamed folder the user cannot tell apart.
            TextButton(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank()
            ) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
