package com.vikasdubey.unplugg.ui.features

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.ui.theme.AccentBlocked
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.FeatureSubtitleTextStyle
import com.vikasdubey.unplugg.ui.theme.TextFeatureSubtitle
import com.vikasdubey.unplugg.ui.theme.Background
import com.vikasdubey.unplugg.ui.theme.TextPrimary

@Composable
fun NotificationFilterScreen(
    onBack: () -> Unit,
    viewModel: NotificationFilterViewModel = hiltViewModel()
) {
    val apps by viewModel.apps.collectAsState()
    val filterEnabled by viewModel.filterEnabled.collectAsState()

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
                text = stringResource(R.string.notification_filter_back),
                color = TextPrimary,
                modifier = Modifier.clickable(onClick = onBack)
            )
        }

        Text(
            text = stringResource(R.string.notification_filter_title),
            style = AppNameTextStyle,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.notification_filter_description),
            style = FeatureSubtitleTextStyle,
            color = TextFeatureSubtitle,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        // Without this, switching apps on here does nothing and nothing says why -- isFiltered()
        // short-circuits on the global flag before it looks at the package. That is the same
        // silent-failure shape the Setup screen exists to eliminate.
        if (!filterEnabled) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.notification_filter_disabled_notice),
                style = FeatureSubtitleTextStyle,
                color = AccentBlocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(apps, key = { it.packageName }) { app ->
                NotificationFilterRow(
                    app = app,
                    onToggle = { silenced -> viewModel.onToggleSilenced(app.packageName, silenced) }
                )
            }
        }
    }
}

@Composable
private fun NotificationFilterRow(app: NotificationFilterAppUi, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = app.displayName, style = AppNameTextStyle, color = TextPrimary)
        // On means silenced, matching the direction of the feature's own name and of the global
        // toggle on the Features screen.
        Switch(checked = app.silenced, onCheckedChange = onToggle)
    }
}
