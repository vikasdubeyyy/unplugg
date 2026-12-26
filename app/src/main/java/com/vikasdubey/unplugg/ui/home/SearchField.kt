package com.vikasdubey.unplugg.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.DividerColor
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary

/** Hairline under the field, brightening on focus — the only chrome the field carries. */
private val UNDERLINE_HEIGHT = 1.dp

/** Tap target for the text itself. Comfortable to hit, with the 16sp text centred inside it. */
private val FIELD_HEIGHT = 28.dp

/** Gap between text and hairline. Small on purpose — the line belongs to the text, not under it. */
private val UNDERLINE_GAP = 3.dp

/**
 * The app's search input, shared by the drawer's filter and the swipe-up search surface.
 *
 * A `BasicTextField` rather than Material3's `OutlinedTextField`, because the stock component brings
 * a boxed border, its own internal padding and a floating-label slot — a lot of chrome for a screen
 * whose entire visual language is bare text separated by hairlines. The box read as a control
 * borrowed from a different app.
 *
 * What replaces it is the divider already used on the favourites page: a single hairline under the
 * text, brightening when focused so there is still feedback about where typing goes. Placeholder and
 * entered text share one style, so nothing shifts as the first character lands.
 */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearContentDescription: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val underlineColor by animateColorAsState(
        targetValue = if (focused) TextSecondary else DividerColor,
        label = "searchUnderline"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Fixed height with the text centred, rather than a min-height that top-aligns it.
            // Top-aligning leaves the slack below the text, where it reads as a gap above the
            // underline; centring splits it evenly so the field looks as tight as it measures.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(FIELD_HEIGHT),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = AppNameTextStyle.copy(color = TextPrimary),
                    cursorBrush = SolidColor(TextPrimary),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    interactionSource = interactionSource,
                    modifier = Modifier.fillMaxWidth()
                )
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = AppNameTextStyle,
                        color = TextSecondary
                    )
                }
            }

            if (value.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = clearContentDescription,
                    tint = TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(onClick = onClear)
                        // Padding inside the clickable, so the tap target stays comfortable while
                        // the glyph itself stays small.
                        .padding(6.dp)
                        .size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(UNDERLINE_GAP))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(UNDERLINE_HEIGHT)
                .background(underlineColor)
        )
    }
}
