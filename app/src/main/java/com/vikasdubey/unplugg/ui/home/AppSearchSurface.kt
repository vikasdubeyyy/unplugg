package com.vikasdubey.unplugg.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.domain.model.AppItem
import com.vikasdubey.unplugg.ui.theme.Background
import com.vikasdubey.unplugg.ui.theme.DateTextStyle
import com.vikasdubey.unplugg.ui.theme.DividerColor
import com.vikasdubey.unplugg.ui.theme.SectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel

/**
 * Search as a launch path rather than a filter: swipe up, the keyboard is already open, type a few
 * letters, press Enter and the top match opens.
 *
 * This is a different interaction from the drawer's search field, which narrows a list you then tap.
 * As the main way to open anything it takes fewer actions
 * — no swipe-then-reach-for-a-field, no tap on a result.
 */
@Composable
fun AppSearchSurface(
    query: String,
    results: List<AppItem>,
    onQueryChange: (String) -> Unit,
    onLaunchTopMatch: () -> Unit,
    onTap: (String) -> Unit,
    onLongPress: (AppItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }

    // Back is handled by HomeScreen, not here. Home has three layers of transient state that Back
    // has to unwind in order (this surface, then the drawer filter, then the page), and splitting
    // that across two BackHandlers meant neither knew the full picture -- which is how the drawer's
    // filter ended up with no handler at all and Back closed the app mid-search. See resolveHomeBack.

    // The keyboard being already up is the entire point of the surface, so it is requested as soon
    // as the surface composes rather than waiting for a tap on the field.
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .imePadding()
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.search_placeholder),
                clearContentDescription = stringResource(R.string.search_clear),
                // Clearing text leaves the surface open with the keyboard up. On a surface reached
                // by a gesture, closing on clear would make a mistyped query cost the whole gesture
                // again — so clearing and dismissing are separate controls.
                onClear = { onQueryChange("") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onLaunchTopMatch() }),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
            )

            Spacer(Modifier.width(8.dp))

            // Back also dismisses, but this surface is reached by an invisible gesture — leaving an
            // invisible gesture as the only way out would be the same discoverability mistake this
            // session exists to fix.
            Text(
                text = stringResource(R.string.search_cancel),
                style = DateTextStyle,
                color = TextSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        when {
            query.isBlank() -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.search_hint),
                    style = DateTextStyle,
                    color = TextSecondary
                )
            }

            results.isEmpty() -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.drawer_no_results),
                    style = DateTextStyle,
                    color = TextSecondary
                )
            }

            else -> Column(modifier = Modifier.weight(1f)) {
                // Naming the row Enter will open removes the guesswork about what the key does.
                Text(
                    text = stringResource(R.string.search_top_match_label),
                    style = SectionLabelTextStyle,
                    color = TextSectionLabel,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(Modifier.height(4.dp))

                LazyColumn(modifier = Modifier.weight(1f)) {
                    itemsIndexed(results, key = { _, app -> app.packageName }) { index, app ->
                        AppNameRow(
                            app = app,
                            onTap = { onTap(app.packageName) },
                            onLongPress = { onLongPress(app) },
                            // Only the top match is emphasised; the rest are ordinary rows.
                            staggerIndex = if (index == 0) 0 else null
                        )
                    }
                }
            }
        }
    }
}
