package com.vikasdubey.unplugg.data.repository

import com.vikasdubey.unplugg.data.db.Folder
import com.vikasdubey.unplugg.data.db.FolderApp
import com.vikasdubey.unplugg.domain.model.AppItem
import com.vikasdubey.unplugg.domain.model.FolderWithApps

/**
 * Joins folders, their memberships and the live app list into something renderable.
 *
 * A pure function rather than a Room `@Relation`, because the join is not actually against the
 * database: `folder_apps` stores package names, but the app list the UI shows has already been
 * filtered for hidden apps and rewritten with the user's renames upstream in `HomeViewModel`. A
 * relation would return the raw membership and lose all of that.
 *
 * Both orderings are applied here rather than trusted from the caller, so the result is correct
 * whether or not the DAO's `ORDER BY` survives a future query change — and so the tests exercise the
 * real ordering rule instead of the DAO's.
 */
fun buildFoldersWithApps(
    folders: List<Folder>,
    memberships: List<FolderApp>,
    apps: List<AppItem>
): List<FolderWithApps> {
    val appsByPackage = apps.associateBy { it.packageName }
    val byFolder = memberships.groupBy { it.folderId }

    return folders
        .sortedWith(compareBy({ it.position }, { it.id }))
        .map { folder ->
            FolderWithApps(
                id = folder.id,
                name = folder.name,
                // mapNotNull drops memberships whose app is not in the visible list -- uninstalled,
                // hidden, or mid-update. The membership row survives in the database on purpose, so
                // unhiding an app puts it back where the user left it rather than losing placement.
                apps = byFolder[folder.id]
                    .orEmpty()
                    .sortedBy { it.position }
                    .mapNotNull { appsByPackage[it.packageName] }
            )
        }
}

/** The folder a package currently sits in, or null. Drives the long-press sheet's current state. */
fun folderIdFor(packageName: String, memberships: List<FolderApp>): Long? =
    memberships.firstOrNull { it.packageName == packageName }?.folderId
