package com.vikasdubey.unplugg.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.Background
import com.vikasdubey.unplugg.ui.theme.DividerColor
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.util.Constants
import kotlin.math.ceil

@Composable
fun DelayOverlay(
    appName: String,
    onCancel: () -> Unit,
    onProceed: () -> Unit
) {
    val progress = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = Constants.SESSION_DELAY_SECONDS * 1000,
                easing = LinearEasing
            )
        )
        onProceed()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background.copy(alpha = 0.97f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress.value },
                    modifier = Modifier.size(96.dp),
                    color = TextPrimary,
                    trackColor = DividerColor,
                    strokeWidth = 4.dp
                )
                Text(
                    text = "${ceil(progress.value * Constants.SESSION_DELAY_SECONDS).toInt()}",
                    style = AppNameTextStyle,
                    color = TextPrimary
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(text = appName, style = AppNameTextStyle, color = TextPrimary)
            Spacer(Modifier.height(32.dp))
            Row {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.delay_overlay_cancel), color = TextPrimary)
                }
                Spacer(Modifier.width(16.dp))
                TextButton(onClick = onProceed) {
                    Text(stringResource(R.string.delay_overlay_open_anyway), color = TextPrimary)
                }
            }
        }
    }
}
