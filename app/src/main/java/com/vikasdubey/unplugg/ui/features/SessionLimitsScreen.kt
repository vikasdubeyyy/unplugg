package com.vikasdubey.unplugg.ui.features

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.domain.model.AppItem
import com.vikasdubey.unplugg.ui.home.SessionLimitSheet
import com.vikasdubey.unplugg.ui.theme.Surface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionLimitsScreen(
    onBack: () -> Unit,
    viewModel: AppManagementViewModel = hiltViewModel()
) {
    val apps by viewModel.allApps.collectAsState()
    val accessibilityEnabled by viewModel.accessibilityEnabled.collectAsState()
    var configTarget by remember { mutableStateOf<AppItem?>(null) }

    OnResumeEffect { viewModel.refreshAccessibilityStatus() }

    FeatureDetailScaffold(
        title = stringResource(R.string.session_limits_title),
        description = stringResource(R.string.session_limits_description),
        onBack = onBack
    ) {
        if (!accessibilityEnabled) {
            AccessibilityPromptCard()
            Spacer(Modifier.height(16.dp))
        }

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(apps, key = { it.packageName }) { app ->
                val config = viewModel.getSessionConfig(app.packageName)
                val subtitle = when {
                    config == null -> stringResource(R.string.session_limits_not_configured)
                    config.limitMinutes != null && config.delayEnabled ->
                        stringResource(R.string.session_limits_limit_and_delay, config.limitMinutes)
                    config.limitMinutes != null ->
                        stringResource(R.string.session_limits_limit_only, config.limitMinutes)
                    config.delayEnabled -> stringResource(R.string.session_limits_delay_only)
                    else -> stringResource(R.string.session_limits_not_configured)
                }
                AppRow(
                    displayName = app.displayName,
                    subtitle = subtitle,
                    modifier = Modifier.clickable { configTarget = app }
                )
            }
        }
    }

    configTarget?.let { app ->
        ModalBottomSheet(
            onDismissRequest = { configTarget = null },
            sheetState = rememberModalBottomSheetState(),
            containerColor = Surface
        ) {
            SessionLimitSheet(
                app = app,
                initialConfig = viewModel.getSessionConfig(app.packageName),
                onSave = { delayEnabled, limitMinutes ->
                    viewModel.onSaveSessionConfig(app.packageName, delayEnabled, limitMinutes)
                    configTarget = null
                }
            )
        }
    }
}
