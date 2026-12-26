package com.vikasdubey.unplugg.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val UnpluggColorScheme = darkColorScheme(
    background = Background,
    surface = Surface,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun UnpluggTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UnpluggColorScheme,
        typography = Typography,
        content = content
    )
}
