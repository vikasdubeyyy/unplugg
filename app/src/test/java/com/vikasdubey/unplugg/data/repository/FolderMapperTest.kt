package com.vikasdubey.unplugg.data.repository

import com.vikasdubey.unplugg.data.db.Folder
import com.vikasdubey.unplugg.data.db.FolderApp
import com.vikasdubey.unplugg.domain.model.AppItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the folder join.
 *
 * The ordering rules are the point: folder contents are ordered by user intent rather than
 * alphabetically, which is the whole reason `folder_apps` carries a position column and the reason
 * Room was chosen over DataStore for this.
 */
class FolderMapperTest {

    private fun app(pkg: String, name: String = pkg) = AppItem(packageName = pkg, displayName = name)

    private val mail = app("com.mail", "Mail")
    private val chat = app("com.chat", "Chat")
    private val docs = app("com.docs", "Docs")
    private val allApps = listOf(mail, chat, docs)

    private val work = Folder(id = 1, name = "Work", position = 0)
    private val play = Folder(id = 2, name = "Play", position = 1)

    @Test
    fun `folder contents follow stored position, not alphabetical order`() {
        // "Mail" before "Chat" is not alphabetical -- it is what the user arranged, and rendering it
        // alphabetically would silently discard their ordering.
        val result = buildFoldersWithApps(
            folders = listOf(work),
            memberships = listOf(
                FolderApp(1, "com.mail", position = 0),
                FolderApp(1, "com.chat", position = 1)
            ),
            apps = allApps
        )

        assertEquals(listOf("Mail", "Chat"), result.single().apps.map { it.displayName })
    }

    @Test
    fun `position is respected even when the membership list arrives out of order`() {
        // Sorting happens here rather than being trusted from the DAO, so a future query change
        // cannot silently reorder what the user sees.
        val result = buildFoldersWithApps(
            folders = listOf(work),
            memberships = listOf(
                FolderApp(1, "com.docs", position = 2),
                FolderApp(1, "com.mail", position = 0),
                FolderApp(1, "com.chat", position = 1)
            ),
            apps = allApps
        )

        assertEquals(listOf("Mail", "Chat", "Docs"), result.single().apps.map { it.displayName })
    }

    @Test
    fun `folders themselves are ordered by position`() {
        val result = buildFoldersWithApps(
            folders = listOf(play, work),
            memberships = emptyList(),
            apps = allApps
        )

        assertEquals(listOf("Work", "Play"), result.map { it.name })
    }

    @Test
    fun `a membership whose app is not visible is dropped rather than rendered`() {
        // Hidden or uninstalled apps must not produce a row that cannot be launched.
        val result = buildFoldersWithApps(
            folders = listOf(work),
            memberships = listOf(
                FolderApp(1, "com.mail", position = 0),
                FolderApp(1, "com.gone", position = 1)
            ),
            apps = allApps
        )

        assertEquals(listOf("Mail"), result.single().apps.map { it.displayName })
    }

    @Test
    fun `dropping an invisible app does not disturb the order of the rest`() {
        val result = buildFoldersWithApps(
            folders = listOf(work),
            memberships = listOf(
                FolderApp(1, "com.mail", position = 0),
                FolderApp(1, "com.gone", position = 1),
                FolderApp(1, "com.chat", position = 2)
            ),
            apps = allApps
        )

        assertEquals(listOf("Mail", "Chat"), result.single().apps.map { it.displayName })
    }

    @Test
    fun `an empty folder still renders, so it can be filled`() {
        // A folder that vanished when emptied would be impossible to add the first app to.
        val result = buildFoldersWithApps(listOf(work), emptyList(), allApps)

        assertEquals(1, result.size)
        assertTrue(result.single().isEmpty)
    }

    @Test
    fun `memberships are scoped to their own folder`() {
        val result = buildFoldersWithApps(
            folders = listOf(work, play),
            memberships = listOf(
                FolderApp(1, "com.mail", position = 0),
                FolderApp(2, "com.chat", position = 0)
            ),
            apps = allApps
        )

        assertEquals(listOf("Mail"), result[0].apps.map { it.displayName })
        assertEquals(listOf("Chat"), result[1].apps.map { it.displayName })
    }

    @Test
    fun `renames and other upstream edits carry through`() {
        // The app list is already filtered and renamed by HomeViewModel, which is exactly why this
        // join is done in memory rather than as a Room @Relation.
        val renamed = listOf(AppItem(packageName = "com.mail", displayName = "Work Mail"))

        val result = buildFoldersWithApps(
            folders = listOf(work),
            memberships = listOf(FolderApp(1, "com.mail", position = 0)),
            apps = renamed
        )

        assertEquals("Work Mail", result.single().apps.single().displayName)
    }

    @Test
    fun `folderIdFor finds the folder an app sits in`() {
        val memberships = listOf(
            FolderApp(1, "com.mail", position = 0),
            FolderApp(2, "com.chat", position = 0)
        )

        assertEquals(2L, folderIdFor("com.chat", memberships))
        assertNull("an unfiled app has no folder", folderIdFor("com.docs", memberships))
    }

    @Test
    fun `no folders yields no rows rather than a placeholder`() {
        assertTrue(buildFoldersWithApps(emptyList(), emptyList(), allApps).isEmpty())
    }
}
