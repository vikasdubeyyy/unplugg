package com.vikasdubey.unplugg

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavType
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vikasdubey.unplugg.ui.features.BlockedAppsScreen
import com.vikasdubey.unplugg.ui.features.FavouritesScreen
import com.vikasdubey.unplugg.ui.features.FeaturesScreen
import com.vikasdubey.unplugg.ui.features.FoldersScreen
import com.vikasdubey.unplugg.ui.features.HiddenAppsScreen
import com.vikasdubey.unplugg.ui.features.MonochromeAppsScreen
import com.vikasdubey.unplugg.ui.features.NotificationFilterScreen
import com.vikasdubey.unplugg.ui.features.RenameAppsScreen
import com.vikasdubey.unplugg.ui.features.SessionLimitsScreen
import com.vikasdubey.unplugg.ui.home.HomeScreen
import com.vikasdubey.unplugg.ui.inbox.FilteredInboxScreen
import com.vikasdubey.unplugg.ui.nav.ROUTE_FEATURES
import com.vikasdubey.unplugg.ui.nav.ROUTE_HOME
import com.vikasdubey.unplugg.ui.nav.ROUTE_STATS
import com.vikasdubey.unplugg.ui.nav.TOP_LEVEL_ROUTES
import com.vikasdubey.unplugg.ui.nav.UnpluggBottomBar
import com.vikasdubey.unplugg.ui.schedules.CreateScheduleScreen
import com.vikasdubey.unplugg.ui.schedules.SchedulesScreen
import com.vikasdubey.unplugg.ui.setup.SetupScreen
import com.vikasdubey.unplugg.ui.stats.StatsScreen
import com.vikasdubey.unplugg.ui.theme.Background
import com.vikasdubey.unplugg.ui.theme.UnpluggTheme
import dagger.hilt.android.AndroidEntryPoint

private const val TAB_FADE_MS = 180

private const val ROUTE_SCHEDULES = "schedules"
private const val ROUTE_CREATE_SCHEDULE = "createSchedule"

/**
 * Editing reuses the create screen with the schedule's id appended, rather than a second screen.
 * The form is identical; only the seed values and the save verb differ.
 */
private const val ARG_SCHEDULE_ID = "scheduleId"
private const val ROUTE_EDIT_SCHEDULE = "createSchedule/{$ARG_SCHEDULE_ID}"
private const val ROUTE_ALLOW_LIST = "allowList"
private const val ROUTE_INBOX = "filteredInbox"
private const val ROUTE_BLOCKED_APPS = "blockedApps"
private const val ROUTE_SESSION_LIMITS = "sessionLimits"
private const val ROUTE_FAVOURITES = "favourites"
private const val ROUTE_HIDDEN_APPS = "hiddenApps"
private const val ROUTE_RENAME_APPS = "renameApps"
private const val ROUTE_MONOCHROME_APPS = "monochromeApps"
private const val ROUTE_SETUP = "setup"
private const val ROUTE_FOLDERS = "folders"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Match the AMOLED-black palette instead of the default translucent scrim, so the system
        // bars are indistinguishable from the app on an OLED panel.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )
        setContent {
            UnpluggTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    UnpluggApp()
                }
            }
        }
    }
}

@Composable
private fun UnpluggApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = Background,
        bottomBar = {
            // Detail screens go full-bleed; only the three tabs carry the bar.
            if (currentRoute in TOP_LEVEL_ROUTES) {
                UnpluggBottomBar(
                    currentRoute = currentRoute,
                    onSelect = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME,
            modifier = Modifier.padding(innerPadding),
            // Crossfade only — no slide. Sliding between top-level tabs reads as "travel" and
            // fights the stillness the launcher is going for.
            enterTransition = { fadeIn(tween(TAB_FADE_MS)) },
            exitTransition = { fadeOut(tween(TAB_FADE_MS)) },
            popEnterTransition = { fadeIn(tween(TAB_FADE_MS)) },
            popExitTransition = { fadeOut(tween(TAB_FADE_MS)) }
        ) {
            composable(ROUTE_HOME) {
                HomeScreen(onNavigateToInbox = { navController.navigate(ROUTE_INBOX) })
            }
            composable(ROUTE_FEATURES) {
                FeaturesScreen(
                    onNavigateToBlockedApps = { navController.navigate(ROUTE_BLOCKED_APPS) },
                    onNavigateToSchedules = { navController.navigate(ROUTE_SCHEDULES) },
                    onNavigateToSessionLimits = { navController.navigate(ROUTE_SESSION_LIMITS) },
                    onNavigateToFavourites = { navController.navigate(ROUTE_FAVOURITES) },
                    onNavigateToHiddenApps = { navController.navigate(ROUTE_HIDDEN_APPS) },
                    onNavigateToRenameApps = { navController.navigate(ROUTE_RENAME_APPS) },
                    onNavigateToAllowList = { navController.navigate(ROUTE_ALLOW_LIST) },
                    onNavigateToMonochromeApps = { navController.navigate(ROUTE_MONOCHROME_APPS) },
                    onNavigateToFolders = { navController.navigate(ROUTE_FOLDERS) },
                    onNavigateToSetup = { navController.navigate(ROUTE_SETUP) }
                )
            }
            composable(ROUTE_STATS) {
                StatsScreen(onBack = { navController.popBackStack() })
            }

            composable(ROUTE_SCHEDULES) {
                SchedulesScreen(
                    onNavigateToCreate = { navController.navigate(ROUTE_CREATE_SCHEDULE) },
                    onNavigateToEdit = { id -> navController.navigate("createSchedule/$id") },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_CREATE_SCHEDULE) {
                CreateScheduleScreen(onDone = { navController.popBackStack() })
            }
            composable(
                route = ROUTE_EDIT_SCHEDULE,
                arguments = listOf(navArgument(ARG_SCHEDULE_ID) { type = NavType.LongType })
            ) { entry ->
                CreateScheduleScreen(
                    onDone = { navController.popBackStack() },
                    scheduleId = entry.arguments?.getLong(ARG_SCHEDULE_ID)
                )
            }
            composable(ROUTE_ALLOW_LIST) {
                NotificationFilterScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_SETUP) {
                SetupScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_INBOX) {
                FilteredInboxScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_BLOCKED_APPS) {
                BlockedAppsScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_SESSION_LIMITS) {
                SessionLimitsScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_FAVOURITES) {
                FavouritesScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_HIDDEN_APPS) {
                HiddenAppsScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_RENAME_APPS) {
                RenameAppsScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_MONOCHROME_APPS) {
                MonochromeAppsScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_FOLDERS) {
                FoldersScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
