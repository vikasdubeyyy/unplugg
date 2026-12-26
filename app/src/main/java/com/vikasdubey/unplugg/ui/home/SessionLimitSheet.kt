package com.vikasdubey.unplugg.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.data.db.SessionConfig
import com.vikasdubey.unplugg.domain.model.AppItem
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.TextPrimary

private val PRESET_MINUTE_OPTIONS = listOf(
    1 to R.string.session_limit_minutes_1,
    5 to R.string.session_limit_minutes_5,
    10 to R.string.session_limit_minutes_10,
    15 to R.string.session_limit_minutes_15,
    30 to R.string.session_limit_minutes_30
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionLimitSheet(
    app: AppItem,
    initialConfig: SessionConfig?,
    onSave: (delayEnabled: Boolean, limitMinutes: Int?) -> Unit
) {
    var delayEnabled by remember { mutableStateOf(initialConfig?.delayEnabled ?: false) }
    var limitEnabled by remember { mutableStateOf(initialConfig?.limitMinutes != null) }
    val presetValues = PRESET_MINUTE_OPTIONS.map { it.first }
    var isCustomSelected by remember {
        mutableStateOf(initialConfig?.limitMinutes != null && initialConfig.limitMinutes !in presetValues)
    }
    var selectedPreset by remember {
        mutableStateOf(initialConfig?.limitMinutes?.takeIf { it in presetValues } ?: 15)
    }
    var customText by remember {
        mutableStateOf(if (isCustomSelected) initialConfig?.limitMinutes?.toString().orEmpty() else "")
    }

    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(text = app.displayName, style = AppNameTextStyle, color = TextPrimary)
        Spacer(Modifier.height(20.dp))

        ToggleRow(
            label = stringResource(R.string.session_limit_sheet_delay_toggle),
            checked = delayEnabled,
            onCheckedChange = { delayEnabled = it }
        )
        Spacer(Modifier.height(16.dp))
        ToggleRow(
            label = stringResource(R.string.session_limit_sheet_limit_toggle),
            checked = limitEnabled,
            onCheckedChange = { limitEnabled = it }
        )

        if (limitEnabled) {
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PRESET_MINUTE_OPTIONS.forEach { (minutes, labelRes) ->
                    FilterChip(
                        selected = !isCustomSelected && selectedPreset == minutes,
                        onClick = {
                            selectedPreset = minutes
                            isCustomSelected = false
                        },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
                FilterChip(
                    selected = isCustomSelected,
                    onClick = { isCustomSelected = true },
                    label = { Text(stringResource(R.string.session_limit_custom)) }
                )
            }

            if (isCustomSelected) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = customText,
                    onValueChange = { customText = it.filter(Char::isDigit) },
                    placeholder = { Text(stringResource(R.string.session_limit_custom_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        val effectiveMinutes = if (isCustomSelected) customText.toIntOrNull() else selectedPreset
        val canSave = !limitEnabled || (effectiveMinutes != null && effectiveMinutes > 0)

        Button(
            onClick = { onSave(delayEnabled, if (limitEnabled) effectiveMinutes else null) },
            enabled = canSave,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.session_limit_save))
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = AppNameTextStyle, color = TextPrimary)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
