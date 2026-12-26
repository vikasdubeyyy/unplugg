package com.vikasdubey.unplugg.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.domain.model.AppItem
import com.vikasdubey.unplugg.domain.model.FolderWithApps
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.BadgeTextStyle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary

/** How far a folder's contents are indented, so nesting reads without drawing a container. */
private val FOLDER_CONTENT_INDENT = 16.dp

private const val EXPAND_MS = 180

/**
 * One folder on the home screen: a tappable name that expands its contents in place.
 *
 * Expanding in place rather than opening a screen is what keeps folders feeling like part of the
 * home screen instead of a detour. It also means the whole feature costs no navigation — there is no
 * back stack entry to get wrong, which is a class of defect that has bitten Home before.
 *
 * Text-only, like everything else here: no container, no icon grid. Depth is indentation and a count,
 * because a box drawn around apps would be the first chrome on this screen.
 */
@Composable
fun FolderRow(
    folder: FolderWithApps,
    expanded: Boolean,
    onToggle: () -> Unit,
    onAppTap: (String) -> Unit,
    onAppLongPress: (AppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = folder.name, style = AppNameTextStyle, color = TextPrimary)
                Spacer(Modifier.width(10.dp))
                // A caret would be one more glyph on a screen that has none. The count already says
                // there is something inside, and it says how much.
                Text(
                    text = stringResource(R.string.folder_app_count, folder.apps.size),
                    style = BadgeTextStyle,
                    color = TextSecondary
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(EXPAND_MS)) + fadeIn(tween(EXPAND_MS)),
            exit = shrinkVertically(tween(EXPAND_MS)) + fadeOut(tween(EXPAND_MS))
        ) {
            Column {
                if (folder.isEmpty) {
                    Text(
                        text = stringResource(R.string.folder_empty),
                        style = BadgeTextStyle,
                        color = TextSecondary,
                        modifier = Modifier.padding(
                            start = 24.dp + FOLDER_CONTENT_INDENT,
                            end = 24.dp,
                            bottom = 14.dp
                        )
                    )
                } else {
                    folder.apps.forEach { app ->
                        AppNameRow(
                            app = app,
                            onTap = { onAppTap(app.packageName) },
                            onLongPress = { onAppLongPress(app) },
                            startPadding = 24.dp + FOLDER_CONTENT_INDENT
                        )
                    }
                }
            }
        }
    }
}
