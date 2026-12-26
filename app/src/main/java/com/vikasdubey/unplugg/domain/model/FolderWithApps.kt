package com.vikasdubey.unplugg.domain.model

/**
 * A folder resolved against the live app list, ready to render.
 *
 * [apps] is in the order the user arranged, not alphabetical — ordering is the reason `folder_apps`
 * carries a position column at all.
 *
 * Memberships whose package is no longer installed, hidden or otherwise absent from the app list are
 * dropped when this is built, so a folder never renders a row that cannot be launched. The membership
 * row itself is deliberately **not** deleted: an app that disappears because it was hidden, or is
 * mid-update, would otherwise lose its folder placement permanently and silently.
 */
data class FolderWithApps(
    val id: Long,
    val name: String,
    val apps: List<AppItem>
) {
    val isEmpty: Boolean get() = apps.isEmpty()
}
