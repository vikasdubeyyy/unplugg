package com.vikasdubey.unplugg.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.domain.model.AppItem
import com.vikasdubey.unplugg.domain.model.FolderWithApps
import com.vikasdubey.unplugg.util.Constants
import com.vikasdubey.unplugg.ui.theme.DateTextStyle
import com.vikasdubey.unplugg.ui.theme.DividerColor
import com.vikasdubey.unplugg.ui.theme.SectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel
import kotlinx.coroutines.launch

/**
 * The second home page: every visible app, searchable. Reached by swiping left from favourites.
 *
 * Hidden apps and renames are already applied upstream in `HomeViewModel.allApps`, so this list
 * matches what the rest of the app considers visible.
 */
@Composable
fun AppDrawerPage(
    apps: List<AppItem>,
    folders: List<FolderWithApps>,
    expandedFolderId: Long?,
    onToggleFolder: (Long) -> Unit,
    searchQuery: String,
    isLoading: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onTap: (String) -> Unit,
    onLongPress: (AppItem) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Spacer(Modifier.height(16.dp))

        SearchField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = stringResource(R.string.drawer_search_placeholder),
            clearContentDescription = stringResource(R.string.drawer_clear_search),
            onClear = onClearSearch,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.drawer_all_apps_label),
            style = SectionLabelTextStyle,
            color = TextSectionLabel,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        when {
            // Nothing is rendered while loading — an empty list here would read as "no apps".
            isLoading -> Spacer(Modifier.weight(1f))

            apps.isEmpty() -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isBlank()) {
                        stringResource(R.string.drawer_empty)
                    } else {
                        stringResource(R.string.drawer_no_results)
                    },
                    style = DateTextStyle,
                    color = TextSecondary
                )
            }

            else -> {
                val listState = rememberLazyListState()
                val scope = rememberCoroutineScope()

                // The rail earns its space only on a long list, and while searching the results are
                // few and no longer alphabetically representative — so it is hidden in both cases.
                val showIndex = searchQuery.isBlank() && apps.size >= Constants.DRAWER_INDEX_MIN_APPS
                val letterIndex = remember(apps) { buildLetterIndex(apps.map { it.displayName }) }

                Row(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f)
                    ) {
                        // Folders sit above the alphabetical apps, matching the reference app, and
                        // are hidden while searching -- a search is a query over apps, and a folder
                        // whose name does not match would just be in the way.
                        if (searchQuery.isBlank()) {
                            items(folders, key = { "folder_${it.id}" }) { folder ->
                                FolderRow(
                                    folder = folder,
                                    expanded = folder.id == expandedFolderId,
                                    onToggle = { onToggleFolder(folder.id) },
                                    onAppTap = onTap,
                                    onAppLongPress = onLongPress
                                )
                            }
                        }

                        items(apps, key = { it.packageName }) { app ->
                            AppNameRow(
                                app = app,
                                onTap = { onTap(app.packageName) },
                                onLongPress = { onLongPress(app) }
                            )
                        }
                    }

                    if (showIndex) {
                        AlphabetIndexRail(
                            letters = INDEX_LETTERS,
                            activeLetters = letterIndex.keys,
                            onLetterSelected = { letter ->
                                letterIndex[letter]?.let { position ->
                                    // scrollToItem, not animateScrollToItem: while dragging the
                                    // rail, queued animations would lag behind the finger.
                                    scope.launch { listState.scrollToItem(position) }
                                }
                            },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
