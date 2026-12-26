package com.vikasdubey.unplugg.ui.home

import com.vikasdubey.unplugg.domain.model.AppItem
import java.util.Locale

/**
 * How well an app name answers a query. Lower is better, and the order is the whole point: pressing
 * Enter launches the first result, so the ranking has to put the app the user obviously meant at the
 * top rather than whichever one happens to sort first alphabetically.
 *
 * The drawer's own filter matches anywhere in the name and leaves the list alphabetical.
 * That is right for a list you scan, and wrong for a surface where one key press launches something.
 */
internal enum class MatchRank {
    /** The query is the whole name — "clock" for "Clock". */
    EXACT,

    /** The name starts with the query — "cal" for "Calendar". */
    PREFIX,

    /** Some later word starts with the query — "map" for "Google Maps". */
    WORD_PREFIX,

    /** The query appears somewhere inside — "cal" for "Truecaller". */
    CONTAINS
}

internal fun rankMatch(name: String, query: String): MatchRank? {
    val haystack = name.lowercase(Locale.getDefault())
    val needle = query.lowercase(Locale.getDefault())

    val at = haystack.indexOf(needle)
    if (at < 0) return null

    return when {
        haystack == needle -> MatchRank.EXACT
        at == 0 -> MatchRank.PREFIX
        // A word boundary is anything non-alphanumeric, so "Google Maps" and "Files-Go" both work.
        !haystack[at - 1].isLetterOrDigit() -> MatchRank.WORD_PREFIX
        else -> MatchRank.CONTAINS
    }
}

/**
 * Apps matching [query], best match first.
 *
 * Ties inside a rank fall back to alphabetical rather than to the input order, so the same query
 * always produces the same list — the same ordering rule as the usage
 * picker. A blank query returns nothing: an empty search surface should show nothing, not the
 * entire app list, because the first result is one key press from launching.
 */
fun searchApps(apps: List<AppItem>, query: String): List<AppItem> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return emptyList()

    return apps
        .mapNotNull { app -> rankMatch(app.displayName, trimmed)?.let { rank -> app to rank } }
        .sortedWith(
            compareBy(
                { (_, rank) -> rank.ordinal },
                { (app, _) -> app.displayName.lowercase(Locale.getDefault()) }
            )
        )
        .map { (app, _) -> app }
}

/**
 * The app that Enter launches, or null when nothing matches.
 *
 * Separate from [searchApps] so the launch path names what it depends on, rather than a `first()`
 * on a list that happens to be sorted correctly.
 */
fun selectTopMatch(apps: List<AppItem>, query: String): AppItem? =
    searchApps(apps, query).firstOrNull()
