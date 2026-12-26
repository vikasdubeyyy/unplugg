package com.vikasdubey.unplugg.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the drawer's A–Z index mapping.
 *
 * Pure Kotlin despite living in the UI package, so it runs as a JVM test. The rail itself can only
 * be judged by eye, but the mapping behind it is exactly the part that would silently scroll to the
 * wrong place — worth pinning down.
 */
class AlphabetIndexTest {

    @Test
    fun `empty list produces no index`() {
        assertTrue(buildLetterIndex(emptyList()).isEmpty())
    }

    @Test
    fun `maps each letter to the first app starting with it`() {
        val index = buildLetterIndex(listOf("Airtel", "Amazon", "Books", "Calendar"))

        assertEquals(0, index['A'])
        assertEquals(2, index['B'])
        assertEquals(3, index['C'])
    }

    @Test
    fun `letters with no apps are absent, so the rail can dim them`() {
        val index = buildLetterIndex(listOf("Airtel", "Camera"))

        assertFalse("B has no apps and must not be selectable", index.containsKey('B'))
        assertTrue(index.containsKey('A'))
        assertTrue(index.containsKey('C'))
    }

    @Test
    fun `lowercase names are indexed under their uppercase letter`() {
        // Real launcher labels are inconsistently cased -- "airtel live!" sits next to "Airtel".
        val index = buildLetterIndex(listOf("airtel live!", "Amazon"))

        assertEquals(0, index['A'])
        assertFalse(index.containsKey('a'))
    }

    @Test
    fun `names not starting with a letter collapse under hash`() {
        val index = buildLetterIndex(listOf("1Password", "99acres", "Alpha"))

        assertEquals("digits group under #", 0, index['#'])
        assertEquals(2, index['A'])
    }

    @Test
    fun `non-latin names group under hash rather than being dropped`() {
        // The device has Marathi/Devanagari app labels; they must land somewhere reachable rather
        // than vanishing from the rail entirely.
        val index = buildLetterIndex(listOf("मराठी", "Alpha"))

        assertEquals(0, index['#'])
        assertEquals(1, index['A'])
    }

    @Test
    fun `blank names are skipped without shifting later positions`() {
        val index = buildLetterIndex(listOf("", "Alpha", "Beta"))

        assertEquals("Alpha is still at its real list position", 1, index['A'])
        assertEquals(2, index['B'])
    }

    @Test
    fun `index positions address the original list, not a filtered one`() {
        val names = listOf("Airtel", "Amazon", "Books", "Calendar", "Camera")
        val index = buildLetterIndex(names)

        // Every recorded position must actually hold a name starting with that letter, otherwise
        // scrollToItem would land somewhere unrelated.
        index.forEach { (letter, position) ->
            val first = names[position].first().uppercaseChar()
            val expected = if (first in 'A'..'Z') first else '#'
            assertEquals("position $position should map back to $letter", letter, expected)
        }
    }

    @Test
    fun `rail alphabet is hash followed by A to Z`() {
        assertEquals(27, INDEX_LETTERS.size)
        assertEquals('#', INDEX_LETTERS.first())
        assertEquals('A', INDEX_LETTERS[1])
        assertEquals('Z', INDEX_LETTERS.last())
    }
}
