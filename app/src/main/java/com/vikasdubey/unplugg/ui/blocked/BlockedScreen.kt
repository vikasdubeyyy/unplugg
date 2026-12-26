package com.vikasdubey.unplugg.ui.blocked

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.ui.theme.AccentBlocked
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.Background
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary

@Composable
fun BlockedScreen(
    packageName: String,
    onBack: () -> Unit,
    viewModel: BlockedScreenViewModel = hiltViewModel()
) {
    LaunchedEffect(packageName) { viewModel.load(packageName) }

    val appName by viewModel.appName.collectAsState()
    val timeRemainingText by viewModel.timeRemainingText.collectAsState()

    // Subtle scale-in so the screen arrives rather than snapping in — this interrupts the user
    // mid-reach for an app, and an abrupt cut reads as a crash.
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.92f,
        animationSpec = tween(durationMillis = 260),
        label = "blockedScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "blockedFade"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = contentAlpha
            }
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = appName,
            style = AppNameTextStyle,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.blocked_screen_message),
            color = AccentBlocked,
            textAlign = TextAlign.Center
        )
        if (timeRemainingText.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = timeRemainingText,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(40.dp))
        TextButton(onClick = onBack) {
            Text(stringResource(R.string.blocked_screen_back), color = TextPrimary)
        }
    }
}
