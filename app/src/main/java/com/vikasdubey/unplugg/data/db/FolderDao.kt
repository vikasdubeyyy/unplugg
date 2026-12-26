package com.vikasdubey.unplugg.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {

    @Query("SELECT * FROM folders ORDER BY position ASC, id ASC")
    fun getFolders(): Flow<List<Folder>>

    /**
     * Every membership row, for all folders at once.
     *
     * One query rather than one per folder: the home screen renders every folder together, and the
     * repository joins these against the app list in memory. `getFocusStreakDays` making
     * up to 30 sequential queries is the standing warning against the per-item shape.
     */
    @Query("SELECT * FROM folder_apps ORDER BY position ASC")
    fun getFolderApps(): Flow<List<FolderApp>>

    @Query("SELECT * FROM folders WHERE id = :folderId")
    suspend fun getFolder(folderId: Long): Folder?

    @Insert
    suspend fun insertFolder(folder: Folder): Long

    @Update
    suspend fun updateFolder(folder: Folder)

    /** Memberships go with it via `ON DELETE CASCADE`. */
    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    /** REPLACE so re-adding an app already in the folder moves it rather than failing. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderApp(folderApp: FolderApp)

    @Query("DELETE FROM folder_apps WHERE folderId = :folderId AND packageName = :packageName")
    suspend fun removeAppFromFolder(folderId: Long, packageName: String)

    /** Removes an app from every folder — used when reassigning, so it lands in exactly one. */
    @Query("DELETE FROM folder_apps WHERE packageName = :packageName")
    suspend fun removeAppFromAllFolders(packageName: String)

    /**
     * Next free position. `COALESCE(MAX(...), -1) + 1` yields 0 for an empty table, so the first
     * row lands at 0 without a separate empty case.
     */
    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM folders")
    suspend fun nextFolderPosition(): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM folder_apps WHERE folderId = :folderId")
    suspend fun nextAppPosition(folderId: Long): Int
}
