package com.vikasdubey.unplugg.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.ui.theme.Background
import com.vikasdubey.unplugg.ui.theme.DividerColor
import com.vikasdubey.unplugg.ui.theme.NavLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel

const val ROUTE_HOME = "home"
const val ROUTE_FEATURES = "features"
const val ROUTE_STATS = "stats"

/** The three top-level destinations, in tab order. */
val TOP_LEVEL_ROUTES = listOf(ROUTE_HOME, ROUTE_FEATURES, ROUTE_STATS)

private data class NavTab(val route: String, val labelRes: Int)

private val tabs = listOf(
    NavTab(ROUTE_HOME, R.string.nav_home),
    NavTab(ROUTE_FEATURES, R.string.nav_features),
    NavTab(ROUTE_STATS, R.string.nav_stats)
)

/**
 * Hand-rolled rather than Material3's `NavigationBar` so it matches the launcher's flat AMOLED
 * palette — the stock component brings its own elevation, indicator pill and tonal surface.
 *
 * Text-only, like everything else. Selection is carried by alpha alone, which is the same signal the
 * page-indicator dots and the A–Z rail already use.
 */
@Composable
fun UnpluggBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    Column(modifier = Modifier.background(Background)) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(DividerColor)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { if (!selected) onSelect(tab.route) }
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    // Label only. The icons were redundant beside their own names, and a text-only
                    // launcher whose own chrome is iconographic is arguing with itself.
                    Text(
                        text = stringResource(tab.labelRes),
                        style = NavLabelTextStyle,
                        color = if (selected) TextPrimary else TextSectionLabel
                    )
                }
            }
        }
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}
