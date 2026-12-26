package com.vikasdubey.unplugg.ui.home

import com.vikasdubey.unplugg.domain.model.AppItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the swipe-up search surface's ranking.
 *
 * This matters more than the drawer's filter did: there, a bad order costs a moment's scanning,
 * because the user still taps the row they want. Here the head of the list is what Enter launches,
 * so getting the order wrong opens the wrong app.
 */
class AppSearchTest {

    private fun app(name: String) = AppItem(
        packageName = "pkg.${name.lowercase().replace(" ", "")}",
        displayName = name
    )

    private val apps = listOf(
        app("Calculator"),
        app("Calendar"),
        app("Camera"),
        app("Google Maps"),
        app("Truecaller"),
        app("Clock")
    )

    @Test
    fun `blank query matches nothing rather than everything`() {
        // The surface opens empty with the keyboard up. Listing every app there would put an
        // arbitrary one under Enter before the user has typed a thing.
        assertTrue(searchApps(apps, "").isEmpty())
        assertTrue(searchApps(apps, "   ").isEmpty())
        assertNull(selectTopMatch(apps, ""))
    }

    @Test
    fun `an exact name wins over a longer app that also starts with it`() {
        val withPrefixRival = apps + app("Clockwork Companion")

        assertEquals("Clock", selectTopMatch(withPrefixRival, "clock")?.displayName)
    }

    @Test
    fun `a prefix match beats a match buried inside another name`() {
        // "cal" is a prefix of Calculator/Calendar but sits mid-word in Truecaller. Truecaller must
        // not be what Enter opens.
        val top = selectTopMatch(apps, "cal")

        assertEquals("Calculator", top?.displayName)
        assertTrue(
            "Truecaller should still be offered, just not first",
            searchApps(apps, "cal").any { it.displayName == "Truecaller" }
        )
    }

    @Test
    fun `a later word starting with the query beats a mid-word match`() {
        val candidates = listOf(app("Google Maps"), app("Nomapster"))

        assertEquals("Google Maps", selectTopMatch(candidates, "map")?.displayName)
    }

    @Test
    fun `ranking runs exact then prefix then word-start then contains`() {
        val candidates = listOf(
            app("Recall"),        // contains
            app("Call Recorder"), // prefix
            app("Video Call"),    // word start
            app("Call")           // exact
        )

        assertEquals(
            listOf("Call", "Call Recorder", "Video Call", "Recall"),
            searchApps(candidates, "call").map { it.displayName }
        )
    }

    @Test
    fun `equal-ranked matches fall back to alphabetical so the order is stable`() {
        // Both are plain prefix matches. Without a deterministic tie-break the top match would
        // depend on the installed-app query order, which changes as apps are installed.
        val forwards = searchApps(listOf(app("Calendar"), app("Calculator")), "cal")
        val backwards = searchApps(listOf(app("Calculator"), app("Calendar")), "cal")

        assertEquals(listOf("Calculator", "Calendar"), forwards.map { it.displayName })
        assertEquals(forwards.map { it.displayName }, backwards.map { it.displayName })
    }

    @Test
    fun `matching ignores case in both directions`() {
        assertEquals("Camera", selectTopMatch(apps, "CAMERA")?.displayName)
        // A lowercase label matched by a capitalised query. The label is returned as installed --
        // search must not restyle app names.
        assertEquals("camera", selectTopMatch(listOf(app("camera")), "Camera")?.displayName)
    }

    @Test
    fun `surrounding whitespace is trimmed rather than failing to match`() {
        assertEquals("Clock", selectTopMatch(apps, "  clock  ")?.displayName)
    }

    @Test
    fun `no match yields no top match instead of an arbitrary app`() {
        assertTrue(searchApps(apps, "zzzz").isEmpty())
        assertNull(selectTopMatch(apps, "zzzz"))
    }

    @Test
    fun `a blocked app can still be the top match`() {
        // Enter then routes it to the blocked screen via onAppTap, which explains the block. Hiding
        // it from search would look like the app had been uninstalled.
        val blocked = AppItem(packageName = "pkg.bms", displayName = "BookMyShow", isBlocked = true)

        assertEquals(blocked, selectTopMatch(listOf(blocked), "book"))
    }

    @Test
    fun `non-latin labels are searchable`() {
        // The device has Devanagari app names; they group under # in the A-Z rail but must still be
        // reachable by typing.
        val devanagari = app("मराठी")

        assertEquals(devanagari, selectTopMatch(listOf(devanagari) + apps, "मरा"))
    }
}
