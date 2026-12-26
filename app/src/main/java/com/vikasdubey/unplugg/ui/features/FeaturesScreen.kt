package com.vikasdubey.unplugg.ui.features

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.Background
import com.vikasdubey.unplugg.ui.theme.BadgeTextStyle
import com.vikasdubey.unplugg.ui.theme.FeatureSectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.FeatureSubtitleTextStyle
import com.vikasdubey.unplugg.ui.theme.FeatureTitleTextStyle
import com.vikasdubey.unplugg.ui.theme.SectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.Surface
import com.vikasdubey.unplugg.ui.theme.TextFeatureSubtitle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel

/**
 * Row height, floored by Material3's 48dp Switch touch target.
 *
 * 56 = the 48dp target plus 4dp of padding either side, which is as tight as the rows can go while
 * every one of them stays the same height. Below this the toggle rows start growing past the plain
 * ones again and the list goes back to looking unevenly spaced.
 */
private val FEATURE_ROW_MIN_HEIGHT = 56.dp

/**
 * Settings-style index of every feature. Top-level tab, so it has no back affordance — the bottom
 * navigation owns movement between Home / Features / Stats.
 */
@Composable
fun FeaturesScreen(
    onNavigateToBlockedApps: () -> Unit = {},
    onNavigateToSchedules: () -> Unit = {},
    onNavigateToSessionLimits: () -> Unit = {},
    onNavigateToFavourites: () -> Unit = {},
    onNavigateToHiddenApps: () -> Unit = {},
    onNavigateToRenameApps: () -> Unit = {},
    onNavigateToAllowList: () -> Unit = {},
    onNavigateToMonochromeApps: () -> Unit = {},
    onNavigateToFolders: () -> Unit = {},
    onNavigateToSetup: () -> Unit = {},
    viewModel: FeaturesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val accessibilityEnabled by viewModel.accessibilityEnabled.collectAsState()

    OnResumeEffect { viewModel.refreshAccessibilityStatus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Spacer(Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.features_title),
            style = AppNameTextStyle,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        if (!accessibilityEnabled) {
            Spacer(Modifier.height(16.dp))
            AccessibilityPromptCard()
        }

        // Setup sits above every feature section on purpose: none of the rows below work properly
        // until the grants behind this one are in place, and each of them fails silently.
        SectionLabel(stringResource(R.string.features_section_setup))

        FeatureRow(
            title = stringResource(R.string.features_setup),
            subtitle = stringResource(R.string.features_setup_subtitle),
            onClick = onNavigateToSetup
        )

        SectionLabel(stringResource(R.string.features_section_focus))

        FeatureRow(
            title = stringResource(R.string.features_app_blocker),
            subtitle = stringResource(R.string.features_app_blocker_subtitle),
            badgeCount = state.blockedCount,
            onClick = onNavigateToBlockedApps
        )
        FeatureRow(
            title = stringResource(R.string.features_schedules),
            subtitle = stringResource(R.string.features_schedules_subtitle),
            onClick = onNavigateToSchedules
        )
        FeatureRow(
            title = stringResource(R.string.features_session_limits),
            subtitle = stringResource(R.string.features_session_limits_subtitle),
            onClick = onNavigateToSessionLimits,
            toggle = state.sessionLimitsEnabled,
            onToggle = viewModel::onSetSessionLimitsEnabled
        )
        FeatureRow(
            title = stringResource(R.string.features_launch_delay),
            subtitle = stringResource(R.string.features_launch_delay_subtitle),
            toggle = state.launchDelayEnabled,
            onToggle = viewModel::onSetLaunchDelayEnabled
        )

        SectionLabel(stringResource(R.string.features_section_home))

        FeatureRow(
            title = stringResource(R.string.features_text_launcher),
            subtitle = stringResource(R.string.features_text_launcher_subtitle),
            toggle = true,
            toggleEnabled = false,
            onToggle = {}
        )
        FeatureRow(
            title = stringResource(R.string.features_favourites),
            subtitle = stringResource(R.string.features_favourites_subtitle),
            badgeCount = state.favouritesCount,
            onClick = onNavigateToFavourites
        )
        FeatureRow(
            title = stringResource(R.string.features_folders),
            subtitle = stringResource(R.string.features_folders_subtitle_active),
            badgeCount = state.folderCount,
            onClick = onNavigateToFolders
        )
        FeatureRow(
            title = stringResource(R.string.features_hide_apps),
            subtitle = stringResource(R.string.features_hide_apps_subtitle),
            badgeCount = state.hiddenCount,
            onClick = onNavigateToHiddenApps
        )
        FeatureRow(
            title = stringResource(R.string.features_rename_apps),
            subtitle = stringResource(R.string.features_rename_apps_subtitle),
            onClick = onNavigateToRenameApps
        )
        FeatureRow(
            title = stringResource(R.string.features_swipe_search),
            subtitle = stringResource(R.string.features_swipe_search_subtitle),
            toggle = state.swipeUpSearchEnabled,
            onToggle = viewModel::onSetSwipeUpSearchEnabled
        )
        FeatureRow(
            title = stringResource(R.string.features_tour),
            subtitle = stringResource(R.string.features_tour_subtitle),
            onClick = viewModel::onReplayTour
        )

        SectionLabel(stringResource(R.string.features_section_notifications))

        FeatureRow(
            title = stringResource(R.string.features_notification_filter),
            subtitle = stringResource(R.string.features_notification_filter_subtitle),
            badgeCount = state.notificationFilteredCount,
            onClick = onNavigateToAllowList,
            toggle = state.notificationFilterEnabled,
            onToggle = viewModel::onSetNotificationFilterEnabled
        )
        FeatureRow(
            title = stringResource(R.string.features_monochrome),
            subtitle = stringResource(R.string.features_monochrome_subtitle),
            badgeCount = state.monochromeCount,
            onClick = onNavigateToMonochromeApps
        )

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    // Generous space above, tight below: the gap belongs to the boundary between groups, not to the
    // header itself, so each section reads as one block rather than a header floating between two.
    Spacer(Modifier.height(24.dp))
    Text(
        text = text,
        style = FeatureSectionLabelTextStyle,
        color = TextSecondary,
        modifier = Modifier.padding(horizontal = 24.dp)
    )
    Spacer(Modifier.height(6.dp))
}

/**
 * One settings row. Trailing content is whichever of badge / toggle / chevron applies — a row can
 * carry both a toggle and a chevron (the global switch plus a per-app configuration screen).
 */
@Composable
private fun FeatureRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    toggle: Boolean? = null,
    toggleEnabled: Boolean = true,
    onToggle: (Boolean) -> Unit = {}
) {
    val clickable = enabled && onClick != null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (clickable) Modifier.clickable { onClick?.invoke() } else Modifier)
            // Every row is held to the same height, whether or not it carries a Switch. Material3
            // enforces a 48dp minimum touch target on Switch, which is taller than a title-plus-
            // subtitle column -- so toggle rows sat noticeably further apart than plain ones. The
            // fix raises the others to match rather than shrinking the switch, since the touch
            // target is the one part of this that is not a style choice.
            .heightIn(min = FEATURE_ROW_MIN_HEIGHT)
            .padding(horizontal = 24.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = FeatureTitleTextStyle,
                color = if (enabled) TextPrimary else TextSectionLabel
            )
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, style = FeatureSubtitleTextStyle, color = TextFeatureSubtitle)
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (badgeCount > 0) CountBadge(badgeCount)
            if (toggle != null) {
                Switch(
                    checked = toggle,
                    onCheckedChange = onToggle,
                    enabled = toggleEnabled,
                    colors = SwitchDefaults.colors(
                        disabledCheckedThumbColor = TextPrimary,
                        disabledCheckedTrackColor = TextSectionLabel
                    )
                )
            }
        }
    }
}

@Composable
private fun CountBadge(count: Int) {
    Box(
        modifier = Modifier
            .background(color = Surface, shape = RoundedCornerShape(percent = 50))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(text = count.toString(), style = BadgeTextStyle, color = TextFeatureSubtitle)
    }
}
