package com.vikasdubey.unplugg.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.domain.model.AppItem
import com.vikasdubey.unplugg.ui.theme.AccentBlocked
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.DateTextStyle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary

@Composable
fun MonochromeSheet(
    app: AppItem,
    isMonochrome: Boolean,
    isSupported: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(text = app.displayName, style = AppNameTextStyle, color = TextPrimary)
        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.monochrome_sheet_toggle),
                style = AppNameTextStyle,
                color = TextPrimary
            )
            Switch(checked = isMonochrome, onCheckedChange = onToggle)
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.monochrome_sheet_subtitle),
            style = DateTextStyle,
            color = TextSecondary
        )

        // Grayscale is driven by a protected system setting, so it stays inert until the
        // one-time ADB grant is done. Say so rather than letting the toggle look effective.
        if (!isSupported) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.monochrome_sheet_setup_required),
                style = DateTextStyle,
                color = AccentBlocked
            )
        }
    }
}
