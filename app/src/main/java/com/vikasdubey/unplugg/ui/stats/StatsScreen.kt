package com.vikasdubey.unplugg.ui.stats

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.domain.model.AppUsage
import com.vikasdubey.unplugg.ui.theme.AccentBlocked
import com.vikasdubey.unplugg.ui.theme.AccentTimer
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.Background
import com.vikasdubey.unplugg.ui.theme.ClockTextStyle
import com.vikasdubey.unplugg.ui.theme.DateTextStyle
import com.vikasdubey.unplugg.ui.theme.DividerColor
import com.vikasdubey.unplugg.ui.theme.SectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.Surface
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel

@Composable
fun StatsScreen(
    onBack: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    // Usage access is granted in system Settings, so re-check on resume rather than
    // leaving the prompt up after the user comes back having granted it.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.stats_back),
                color = TextPrimary,
                modifier = Modifier.clickable(onClick = onBack)
            )
        }

        Text(
            text = stringResource(R.string.stats_title),
            style = AppNameTextStyle,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(Modifier.height(16.dp))

        when {
            state.loading -> Unit
            !state.hasUsageAccess -> UsageAccessPrompt()
            else -> StatsContent(state)
        }
    }
}

@Composable
private fun UsageAccessPrompt() {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))
        Text(
            text = stringResource(R.string.stats_permission_message),
            style = DateTextStyle,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
            Text(stringResource(R.string.stats_permission_button))
        }
    }
}

@Composable
private fun StatsContent(state: StatsUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        TotalTodayCard(state)

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiniStat(
                value = state.blockedCount.toString(),
                label = stringResource(R.string.stats_metric_blocked),
                modifier = Modifier.weight(1f)
            )
            MiniStat(
                value = state.sessionCount.toString(),
                label = stringResource(R.string.stats_metric_sessions),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiniStat(
                value = state.delaysTriggered.toString(),
                label = stringResource(R.string.stats_metric_delays),
                modifier = Modifier.weight(1f)
            )
            MiniStat(
                value = state.focusStreakDays.toString(),
                label = stringResource(R.string.stats_metric_streak),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(28.dp))

        Text(
            text = stringResource(R.string.stats_top_apps_label),
            style = SectionLabelTextStyle,
            color = TextSectionLabel,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(Modifier.height(12.dp))

        if (state.topApps.isEmpty()) {
            Text(
                text = stringResource(R.string.stats_empty),
                style = DateTextStyle,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        } else {
            state.topApps.forEach { app -> UsageBar(app) }
        }

        Spacer(Modifier.height(24.dp))
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun TotalTodayCard(state: StatsUiState) {
    val overGoal = state.goalProgress >= 1f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .background(color = Surface, shape = RoundedCornerShape(16.dp))
            .padding(20.dp)
    ) {
        Text(
            text = stringResource(R.string.stats_total_today_label),
            style = SectionLabelTextStyle,
            color = TextSectionLabel
        )
        Spacer(Modifier.height(8.dp))
        Text(text = state.totalTodayFormatted, style = ClockTextStyle, color = TextPrimary)

        Spacer(Modifier.height(16.dp))
        ProgressBar(
            fraction = state.goalProgress,
            color = if (overGoal) AccentBlocked else AccentTimer
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.stats_goal_label, state.goalFormatted),
            style = DateTextStyle,
            color = TextSecondary
        )

        state.savedVsYesterday?.let { comparison ->
            Spacer(Modifier.height(12.dp))
            Text(text = comparison, style = DateTextStyle, color = TextSecondary)
        }
    }
}

@Composable
private fun ProgressBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .background(color = DividerColor, shape = RoundedCornerShape(percent = 50))
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .background(color = color, shape = RoundedCornerShape(percent = 50))
            )
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(color = Surface, shape = RoundedCornerShape(12.dp))
            .padding(vertical = 16.dp, horizontal = 14.dp)
    ) {
        Text(text = value, style = AppNameTextStyle, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(text = label, style = SectionLabelTextStyle, color = TextSectionLabel)
    }
}

@Composable
private fun UsageBar(app: AppUsage) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = app.displayName, style = DateTextStyle, color = TextPrimary)
            Text(
                text = formatDuration(context, app.totalMs),
                style = DateTextStyle,
                color = TextSecondary
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(color = DividerColor, shape = RoundedCornerShape(percent = 50))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(app.fractionOfTop)
                    .height(8.dp)
                    .background(color = TextSecondary, shape = RoundedCornerShape(percent = 50))
            )
        }
    }
}
