package com.vikasdubey.unplugg.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A named group of apps on the home screen.
 *
 * Stored in Room rather than DataStore because a folder has identity, a name and *ordered*
 * membership — that is a relation, and Preferences DataStore has neither a map nor a list type.
 * Renames (prefixed keys) and schedule packages (a CSV column) already work around that; both are
 * fine once and awkward twice.
 */
@Entity(tableName = "folders")
data class Folder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Order among folders. Contiguous from 0, assigned on insert. */
    val position: Int
)

/**
 * One app's membership of one folder.
 *
 * A junction table rather than a CSV column on [Folder] — the same shape `BlockSchedule` uses for
 * its package list. CSV was acceptable there because a schedule's packages are an unordered set read
 * all at once; folder contents are ordered and edited one app at a time, so a real row per membership
 * avoids read-modify-write on a string every time a single app moves.
 *
 * `CASCADE` on delete means removing a folder takes its memberships with it, so a deleted folder
 * cannot leave orphaned rows that would silently reappear if an id were ever reused.
 */
@Entity(
    tableName = "folder_apps",
    primaryKeys = ["folderId", "packageName"],
    foreignKeys = [
        ForeignKey(
            entity = Folder::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("folderId")]
)
data class FolderApp(
    val folderId: Long,
    val packageName: String,
    /** Order within the folder. Contiguous from 0, assigned on insert. */
    val position: Int
)
