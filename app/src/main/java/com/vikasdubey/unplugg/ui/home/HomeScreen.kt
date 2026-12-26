package com.vikasdubey.unplugg.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.domain.model.AppItem
import com.vikasdubey.unplugg.domain.model.FolderWithApps
import com.vikasdubey.unplugg.ui.onboarding.CoachMarkTour
import com.vikasdubey.unplugg.ui.theme.AccentBlocked
import com.vikasdubey.unplugg.ui.theme.AccentTimer
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.Background
import com.vikasdubey.unplugg.ui.theme.BadgeTextStyle
import com.vikasdubey.unplugg.ui.theme.ClockTextStyle
import com.vikasdubey.unplugg.ui.theme.DateTextStyle
import com.vikasdubey.unplugg.ui.theme.DividerColor
import com.vikasdubey.unplugg.ui.theme.HomeFavouriteTextStyle
import com.vikasdubey.unplugg.ui.theme.SectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.Surface
import com.vikasdubey.unplugg.ui.theme.TextDate
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel
import com.vikasdubey.unplugg.util.Constants
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Per-item delay for the home list's staggered fade-in. */
private const val STAGGER_STEP_MS = 30L

/** Cap on how many items are staggered, so long lists don't crawl in for seconds. */
private const val MAX_STAGGERED_ITEMS = 12

private const val HOME_PAGE_COUNT = 2
private const val PAGE_FAVOURITES = 0

/** Clock sits high, but not jammed under the status bar. */
private val CLOCK_TOP_SPACE = 72.dp

/**
 * The deliberate void between the clock and the app names.
 *
 * This is the whole minimalist gesture: a launcher that does not fill the screen because it can.
 * Tuning it down turns the page back into an ordinary list with a header.
 */
private val CLOCK_TO_FAVOURITES_SPACE = 140.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onNavigateToInbox: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val clock by viewModel.clock.collectAsState()
    val date by viewModel.date.collectAsState()
    val favourites by viewModel.favourites.collectAsState()
    val drawerApps by viewModel.drawerApps.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val filteredCount by viewModel.filteredCount.collectAsState()
    val monochromePackages by viewModel.monochromePackages.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val expandedFolderId by viewModel.expandedFolderId.collectAsState()
    val batteryFraction by viewModel.batteryFraction.collectAsState()

    val searchVisible by viewModel.searchVisible.collectAsState()
    val launchSearchQuery by viewModel.launchSearchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val swipeUpSearchEnabled by viewModel.swipeUpSearchEnabled.collectAsState()
    val tourCompleted by viewModel.tourCompleted.collectAsState()
    val tourStep by viewModel.tourStep.collectAsState()

    val pagerState = rememberPagerState(pageCount = { HOME_PAGE_COUNT })
    val scope = rememberCoroutineScope()

    // One source of truth for whether the tour is up. Rendering and Back handling both read this, so
    // they cannot drift apart -- a Back that thinks the tour is closed while it is still on screen
    // would swallow the press and do nothing visible.
    val tourVisible = !tourCompleted && !searchVisible && !isLoading

    // Home's transient state -- the tour, the search surface, the drawer filter, the current page --
    // is not on the NavHost back stack, so Back has to unwind it explicitly.
    //
    // Always enabled, including on the last case where there is nothing left to unwind. Letting the
    // press through instead does NOT quietly do nothing: it reaches ComponentActivity, which
    // finishes the activity, and because this is the home app with launchMode="singleTask" the
    // system immediately relaunches it -- so Home visibly drops away and springs back. A launcher's
    // home screen is the root of everything and has nowhere to go back to, so it swallows Back, the
    // same as every other launcher does.
    val backAction = resolveHomeBack(
        tourVisible = tourVisible,
        searchVisible = searchVisible,
        onDrawerPage = pagerState.currentPage != PAGE_FAVOURITES,
        drawerQueryBlank = searchQuery.isBlank()
    )
    BackHandler {
        when (backAction) {
            HomeBackAction.DismissTour -> viewModel.onTourSkip()
            HomeBackAction.CloseSearch -> viewModel.onCloseSearch()
            HomeBackAction.ClearDrawerQuery -> viewModel.onClearSearch()
            HomeBackAction.GoToFavourites -> scope.launch {
                pagerState.animateScrollToPage(PAGE_FAVOURITES)
            }
            HomeBackAction.LeaveHome -> Unit
        }
    }

    var selectedApp by remember { mutableStateOf<AppItem?>(null) }
    var renameTarget by remember { mutableStateOf<AppItem?>(null) }
    var blockTarget by remember { mutableStateOf<AppItem?>(null) }
    var sessionConfigTarget by remember { mutableStateOf<AppItem?>(null) }
    var monochromeTarget by remember { mutableStateOf<AppItem?>(null) }
    var folderTarget by remember { mutableStateOf<AppItem?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (page) {
                    PAGE_FAVOURITES -> FavouritesPage(
                        clock = clock,
                        date = date,
                        favourites = favourites,
                        batteryFraction = batteryFraction,
                        isLoading = isLoading,
                        // Page 1 only. Page 2's LazyColumn is a long scrolling list where a vertical
                        // drag unambiguously means "scroll", and taking it would break the drawer
                        // and the A–Z rail added in 15b. Page 1 has at most a handful of pinned
                        // apps, so an upward drag there has somewhere to go.
                        swipeUpEnabled = swipeUpSearchEnabled && !searchVisible,
                        onSwipeUp = viewModel::onOpenSearch,
                        onTap = { viewModel.onAppTap(it) },
                        onLongPress = { selectedApp = it }
                    )

                    else -> AppDrawerPage(
                        apps = drawerApps,
                        folders = folders,
                        expandedFolderId = expandedFolderId,
                        onToggleFolder = viewModel::onToggleFolder,
                        searchQuery = searchQuery,
                        isLoading = isLoading,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        onClearSearch = viewModel::onClearSearch,
                        onTap = { viewModel.onAppTap(it) },
                        onLongPress = { selectedApp = it }
                    )
                }
            }

            PageIndicator(currentPage = pagerState.currentPage)
            Spacer(Modifier.height(8.dp))
        }

        // Kept to the favourites page — on the drawer it would collide with the search field.
        if (filteredCount > 0 && pagerState.currentPage == PAGE_FAVOURITES) {
            FilteredCountBadge(
                count = filteredCount,
                onClick = onNavigateToInbox,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 8.dp, end = 16.dp)
            )
        }

        if (searchVisible) {
            AppSearchSurface(
                query = launchSearchQuery,
                results = searchResults,
                onQueryChange = viewModel::onLaunchSearchQueryChange,
                onLaunchTopMatch = viewModel::onLaunchTopMatch,
                onTap = { packageName ->
                    viewModel.onCloseSearch()
                    viewModel.onAppTap(packageName)
                },
                onLongPress = { selectedApp = it },
                onDismiss = viewModel::onCloseSearch
            )
        }

        // Drawn inside the Compose tree, not an overlay window (see CoachMarkTour's KDoc). It sits
        // inside the Scaffold's content padding, so the bottom bar stays lit below the scrim —
        // which spotlights it for free on the step that talks about it.
        if (tourVisible) {
            CoachMarkTour(
                stepIndex = tourStep,
                onNext = viewModel::onTourNext,
                onSkip = viewModel::onTourSkip
            )
        }
    }

    selectedApp?.let { app ->
        ModalBottomSheet(
            onDismissRequest = { selectedApp = null },
            sheetState = rememberModalBottomSheetState(),
            containerColor = Surface
        ) {
            AppOptionsSheet(
                app = app,
                onToggleFavourite = {
                    viewModel.onToggleFavourite(app.packageName)
                    selectedApp = null
                },
                onRename = {
                    renameTarget = app
                    selectedApp = null
                },
                onHide = {
                    viewModel.onToggleHidden(app.packageName)
                    selectedApp = null
                },
                onUnblock = {
                    viewModel.onUnblockApp(app.packageName)
                    selectedApp = null
                },
                onRequestBlock = {
                    blockTarget = app
                    selectedApp = null
                },
                onConfigure = {
                    sessionConfigTarget = app
                    selectedApp = null
                },
                onMonochrome = {
                    monochromeTarget = app
                    selectedApp = null
                },
                onMoveToFolder = {
                    folderTarget = app
                    selectedApp = null
                },
                onAppInfo = {
                    viewModel.onOpenAppInfo(app.packageName)
                    selectedApp = null
                },
                onUninstall = {
                    viewModel.onUninstall(app.packageName)
                    selectedApp = null
                }
            )
        }
    }

    renameTarget?.let { app ->
        RenameDialog(
            initialName = app.displayName,
            onConfirm = { newName ->
                viewModel.onRenameApp(app.packageName, newName)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }

    blockTarget?.let { app ->
        ModalBottomSheet(
            onDismissRequest = { blockTarget = null },
            sheetState = rememberModalBottomSheetState(),
            containerColor = Surface
        ) {
            BlockAppSheet(
                app = app,
                onConfirm = { durationMs ->
                    viewModel.onBlockApp(app.packageName, durationMs)
                    blockTarget = null
                }
            )
        }
    }

    sessionConfigTarget?.let { app ->
        ModalBottomSheet(
            onDismissRequest = { sessionConfigTarget = null },
            sheetState = rememberModalBottomSheetState(),
            containerColor = Surface
        ) {
            SessionLimitSheet(
                app = app,
                initialConfig = viewModel.getSessionConfig(app.packageName),
                onSave = { delayEnabled, limitMinutes ->
                    viewModel.onSaveSessionConfig(app.packageName, delayEnabled, limitMinutes)
                    sessionConfigTarget = null
                }
            )
        }
    }

    folderTarget?.let { app ->
        ModalBottomSheet(
            onDismissRequest = { folderTarget = null },
            sheetState = rememberModalBottomSheetState(),
            containerColor = Surface
        ) {
            MoveToFolderSheet(
                app = app,
                folders = folders,
                currentFolderId = viewModel.folderIdForApp(app.packageName),
                onSelect = { folderId ->
                    viewModel.onMoveAppToFolder(app.packageName, folderId)
                    folderTarget = null
                },
                onRemove = {
                    viewModel.onRemoveAppFromFolders(app.packageName)
                    folderTarget = null
                },
                onCreate = { name ->
                    viewModel.onCreateFolderWithApp(name, app.packageName)
                    folderTarget = null
                }
            )
        }
    }

    monochromeTarget?.let { app ->
        ModalBottomSheet(
            onDismissRequest = { monochromeTarget = null },
            sheetState = rememberModalBottomSheetState(),
            containerColor = Surface
        ) {
            MonochromeSheet(
                app = app,
                isMonochrome = app.packageName in monochromePackages,
                isSupported = viewModel.isMonochromeSupported(),
                onToggle = { enabled -> viewModel.onSetMonochrome(app.packageName, enabled) }
            )
        }
    }
}

/** Page one: clock, date, and the pinned favourites. */
@Composable
private fun FavouritesPage(
    clock: String,
    date: String,
    favourites: List<AppItem>,
    batteryFraction: Float?,
    isLoading: Boolean,
    swipeUpEnabled: Boolean,
    onSwipeUp: () -> Unit,
    onTap: (String) -> Unit,
    onLongPress: (AppItem) -> Unit
) {
    val density = LocalDensity.current
    val thresholdPx = remember(density) {
        with(density) { Constants.SEARCH_SWIPE_THRESHOLD_DP.dp.toPx() }
    }
    val gesture = remember(thresholdPx) { SwipeUpGesture(thresholdPx) }
    val currentOnSwipeUp by rememberUpdatedState(onSwipeUp)
    val currentEnabled by rememberUpdatedState(swipeUpEnabled)

    // Post-scroll, not pre-scroll: the favourites list gets first refusal on every drag, so a list
    // long enough to scroll keeps scrolling and only the leftover reaches here. That is what keeps
    // this from stealing the list's gesture. The HorizontalPager is unaffected either way — it
    // drags on the other axis.
    val nestedScrollConnection = remember(gesture) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (currentEnabled && source == NestedScrollSource.Drag &&
                    gesture.onUnconsumedDrag(available.y)
                ) {
                    currentOnSwipeUp()
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                gesture.reset()
                return Velocity.Zero
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Spacer(Modifier.height(CLOCK_TOP_SPACE))

        ClockWithBatteryArc(clock = clock, date = date, batteryFraction = batteryFraction)

        // The void between the clock and the app names is the point, not an oversight. It is what
        // makes the screen read as calm rather than as a list with a header, and it is the single
        // biggest difference between this and an ordinary launcher. No section label, no divider --
        // both were removed deliberately; a label above two app names explains nothing.
        Spacer(Modifier.height(CLOCK_TO_FAVOURITES_SPACE))

        when {
            // Render nothing rather than an empty list while the app query is still in flight.
            isLoading -> Spacer(Modifier.weight(1f))

            // A LazyColumn rather than a plain Box, even when there is nothing to scroll: an
            // empty favourites page is the first thing a new user sees, and it is exactly where
            // swipe-up needs to work. Nested scroll only receives deltas from a scrollable, so a
            // static Box here would silently make the gesture dead on a fresh install.
            else -> LazyColumn(modifier = Modifier.weight(1f)) {
                if (favourites.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillParentMaxSize()
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.home_favourites_empty),
                                style = DateTextStyle,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Favourites only. Folders moved to the drawer, where the reference app keeps them
                // and where they do not compete with the emptiness this page is going for.
                itemsIndexed(favourites, key = { _, app -> "fav_${app.packageName}" }) { index, app ->
                    AppNameRow(
                        app = app,
                        staggerIndex = index,
                        textStyle = HomeFavouriteTextStyle,
                        onTap = { onTap(app.packageName) },
                        onLongPress = { onLongPress(app) }
                    )
                }
            }
        }
    }
}

/** Two muted dots — the only hint that a second page exists. */
@Composable
private fun PageIndicator(currentPage: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        repeat(HOME_PAGE_COUNT) { page ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(5.dp)
                    .background(
                        color = if (page == currentPage) TextSecondary else DividerColor,
                        shape = RoundedCornerShape(percent = 50)
                    )
            )
        }
    }
}

/**
 * A single app name. Shared by both pages.
 *
 * [staggerIndex] drives the fade-in used on the favourites page; the drawer passes null because a
 * long, filterable list re-animating on every keystroke would be noise rather than polish.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppNameRow(
    app: AppItem,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    staggerIndex: Int? = null,
    /** Indented when the row sits inside a folder, which is how nesting reads without a container. */
    startPadding: Dp = 24.dp,
    /** Home uses a larger size than the drawer — few names in a lot of space can afford it. */
    textStyle: TextStyle = AppNameTextStyle
) {
    var visible by remember(app.packageName) { mutableStateOf(staggerIndex == null) }
    LaunchedEffect(app.packageName) {
        if (staggerIndex != null) {
            delay(staggerIndex.coerceAtMost(MAX_STAGGERED_ITEMS) * STAGGER_STEP_MS)
            visible = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "appNameFade"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha }
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
            .padding(start = startPadding, end = 24.dp, top = 14.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = app.displayName,
            style = textStyle,
            color = TextPrimary
        )
        when {
            app.isBlocked -> Badge(
                text = stringResource(R.string.home_badge_blocked),
                color = AccentBlocked
            )
            app.sessionLimitMinutes != null -> Badge(
                text = stringResource(R.string.home_badge_timer_minutes, app.sessionLimitMinutes),
                color = AccentTimer
            )
        }
    }
}

@Composable
private fun FilteredCountBadge(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clickable(onClick = onClick)
            .background(color = Surface, shape = RoundedCornerShape(percent = 50))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = stringResource(R.string.home_filtered_badge, count),
            style = BadgeTextStyle,
            color = TextSecondary
        )
    }
}

@Composable
private fun Badge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color = color, shape = RoundedCornerShape(percent = 50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text = text, style = BadgeTextStyle, color = Color.White)
    }
}

@Composable
private fun AppOptionsSheet(
    app: AppItem,
    onToggleFavourite: () -> Unit,
    onRename: () -> Unit,
    onHide: () -> Unit,
    onUnblock: () -> Unit,
    onRequestBlock: () -> Unit,
    onConfigure: () -> Unit,
    onMonochrome: () -> Unit,
    onMoveToFolder: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 24.dp)) {
        SheetOptionRow(
            text = if (app.isFavourite) {
                stringResource(R.string.home_option_remove_favourite)
            } else {
                stringResource(R.string.home_option_add_favourite)
            },
            onClick = onToggleFavourite
        )
        SheetOptionRow(text = stringResource(R.string.home_option_rename), onClick = onRename)
        SheetOptionRow(
            text = stringResource(R.string.home_option_move_to_folder),
            onClick = onMoveToFolder
        )
        SheetOptionRow(text = stringResource(R.string.home_option_hide), onClick = onHide)
        SheetOptionRow(text = stringResource(R.string.home_option_configure), onClick = onConfigure)
        SheetOptionRow(text = stringResource(R.string.home_option_monochrome), onClick = onMonochrome)
        SheetOptionRow(text = stringResource(R.string.home_option_app_info), onClick = onAppInfo)
        SheetOptionRow(
            text = if (app.isBlocked) {
                stringResource(R.string.home_option_unblock)
            } else {
                stringResource(R.string.home_option_block)
            },
            onClick = if (app.isBlocked) onUnblock else onRequestBlock,
            color = AccentBlocked
        )
        // Uninstall sits last and in the warning colour. It is the only row here that removes
        // something from the device rather than changing how Unplugg shows it.
        SheetOptionRow(
            text = stringResource(R.string.home_option_uninstall),
            onClick = onUninstall,
            color = AccentBlocked
        )
    }
}

@Composable
private fun SheetOptionRow(text: String, onClick: () -> Unit, color: Color = TextPrimary) {
    Text(
        text = text,
        style = AppNameTextStyle,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    )
}

@Composable
private fun RenameDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_rename_dialog_title)) },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true)
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) {
                Text(stringResource(R.string.home_rename_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.home_rename_cancel))
            }
        }
    )
}

private data class BlockDurationOption(val labelRes: Int, val durationMs: Long)

private val blockDurationOptions = listOf(
    BlockDurationOption(R.string.home_block_duration_4h, 4 * Constants.HOUR_IN_MILLIS),
    BlockDurationOption(R.string.home_block_duration_8h, 8 * Constants.HOUR_IN_MILLIS),
    BlockDurationOption(R.string.home_block_duration_24h, 24 * Constants.HOUR_IN_MILLIS),
    BlockDurationOption(R.string.home_block_duration_3d, 3 * Constants.DAY_IN_MILLIS),
    BlockDurationOption(R.string.home_block_duration_7d, 7 * Constants.DAY_IN_MILLIS),
    BlockDurationOption(R.string.home_block_duration_30d, 30 * Constants.DAY_IN_MILLIS)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockAppSheet(app: AppItem, onConfirm: (Long) -> Unit) {
    var selectedDuration by remember { mutableStateOf(blockDurationOptions[2].durationMs) }

    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(text = app.displayName, style = AppNameTextStyle, color = TextPrimary)
        Spacer(Modifier.height(16.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            blockDurationOptions.forEach { option ->
                FilterChip(
                    selected = selectedDuration == option.durationMs,
                    onClick = { selectedDuration = option.durationMs },
                    label = { Text(stringResource(option.labelRes)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentBlocked)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onConfirm(selectedDuration) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.home_block_confirm))
        }
    }
}


