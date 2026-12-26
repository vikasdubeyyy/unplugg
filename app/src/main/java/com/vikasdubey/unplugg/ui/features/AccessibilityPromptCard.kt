package com.vikasdubey.unplugg.ui.features

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.ui.theme.AccentBlocked
import com.vikasdubey.unplugg.ui.theme.FeatureSubtitleTextStyle
import com.vikasdubey.unplugg.ui.theme.FeatureTitleTextStyle
import com.vikasdubey.unplugg.ui.theme.Surface
import com.vikasdubey.unplugg.ui.theme.TextFeatureSubtitle
import com.vikasdubey.unplugg.ui.theme.TextPrimary

/**
 * Shown whenever the accessibility service is off, on the screens whose features depend on it.
 *
 * Deliberately *not* dismissible, despite the session brief calling it a "one-time" card: session
 * limits and the launch delay silently do nothing without this permission, and a card the user can
 * permanently dismiss would hide a broken feature forever. It disappears by itself the moment the
 * service is enabled, which is the behaviour "one-time" is really after.
 */
@Composable
fun AccessibilityPromptCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .background(color = Surface, shape = RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.accessibility_prompt_title),
            style = FeatureTitleTextStyle,
            color = AccentBlocked
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.accessibility_prompt_body),
            style = FeatureSubtitleTextStyle,
            color = TextFeatureSubtitle
        )
        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        ) {
            Text(stringResource(R.string.accessibility_prompt_action), color = TextPrimary)
        }
    }
}

/** Re-runs [onResume] whenever the screen comes back, so returning from Settings re-checks. */
@Composable
fun OnResumeEffect(onResume: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}
