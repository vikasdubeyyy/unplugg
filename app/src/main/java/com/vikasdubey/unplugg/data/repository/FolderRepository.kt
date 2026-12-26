package com.vikasdubey.unplugg.data.repository

import com.vikasdubey.unplugg.data.db.Folder
import com.vikasdubey.unplugg.data.db.FolderApp
import com.vikasdubey.unplugg.data.db.FolderDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for folders.
 *
 * Two invariants live here rather than in the UI, so every caller gets them:
 *
 *  1. **An app belongs to at most one folder.** Adding it to a folder removes it from any other
 *     first, which is what makes the long-press action a genuine "Move to folder" rather than a
 *     "copy" that quietly leaves the app in two places.
 *  2. **Folders are independent of favourites.** Putting an app in a folder does not unpin it, and
 *     unpinning does not remove it from its folder. They answer different questions — "what do I
 *     reach for" versus "what belongs together" — and coupling them would mean one action silently
 *     undoing another.
 */
@Singleton
class FolderRepository @Inject constructor(
    private val dao: FolderDao
) {
    val folders: Flow<List<Folder>> = dao.getFolders()
    val folderApps: Flow<List<FolderApp>> = dao.getFolderApps()

    /** Returns the new folder's id. Appended after any existing folders. */
    suspend fun createFolder(name: String): Long =
        dao.insertFolder(Folder(name = name.trim(), position = dao.nextFolderPosition()))

    suspend fun folderById(folderId: Long): Folder? = dao.getFolder(folderId)

    suspend fun renameFolder(folder: Folder, newName: String) {
        dao.updateFolder(folder.copy(name = newName.trim()))
    }

    /** Memberships go with it via `ON DELETE CASCADE`; the apps themselves are untouched. */
    suspend fun deleteFolder(folderId: Long) = dao.deleteFolder(folderId)

    /** Moves [packageName] into [folderId], removing it from whichever folder it was in before. */
    suspend fun moveAppToFolder(packageName: String, folderId: Long) {
        dao.removeAppFromAllFolders(packageName)
        dao.insertFolderApp(
            FolderApp(
                folderId = folderId,
                packageName = packageName,
                position = dao.nextAppPosition(folderId)
            )
        )
    }

    suspend fun removeAppFromFolders(packageName: String) = dao.removeAppFromAllFolders(packageName)
}
