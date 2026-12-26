package com.vikasdubey.unplugg.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the tour's step sequencing.
 *
 * Small, but this is the logic that decides whether the tour ever ends — and an onboarding flow
 * that cannot be finished is worse than no onboarding at all.
 */
class CoachMarkStepsTest {

    @Test
    fun `advancing walks every step then signals completion`() {
        var index: Int? = 0
        val visited = mutableListOf<Int>()

        while (index != null) {
            visited += index
            index = nextStep(index)
        }

        assertEquals(COACH_STEPS.indices.toList(), visited)
    }

    @Test
    fun `null after the final step is what persists completion`() {
        assertNull(nextStep(COACH_STEPS.lastIndex))
    }

    @Test
    fun `only the final step reads as last`() {
        assertTrue(isLastStep(COACH_STEPS.lastIndex))
        assertFalse(isLastStep(0))
    }

    @Test
    fun `an out-of-range index still terminates`() {
        // Guards against a stale persisted step surviving a build that shortened the tour.
        assertTrue(isLastStep(COACH_STEPS.size + 5))
        assertNull(nextStep(COACH_STEPS.size + 5))
    }

    @Test
    fun `the tour stays short enough to sit through`() {
        assertTrue("4-5 steps; a longer tour is a wall", COACH_STEPS.size in 4..5)
    }

    @Test
    fun `every step has distinct copy`() {
        assertEquals(COACH_STEPS.size, COACH_STEPS.map { it.titleRes }.distinct().size)
        assertEquals(COACH_STEPS.size, COACH_STEPS.map { it.bodyRes }.distinct().size)
    }

    @Test
    fun `the tour covers the gestures that have no on-screen affordance`() {
        // Swipe-left and swipe-up are invisible; the A-Z rail and bottom bar are at least visible.
        // If a future edit drops one of the first two, the tour has lost its reason to exist.
        assertEquals(CoachAnchor.CENTRE, COACH_STEPS[0].anchor)
        assertEquals(CoachAnchor.CENTRE, COACH_STEPS[1].anchor)
        assertTrue(COACH_STEPS.any { it.anchor == CoachAnchor.RIGHT_EDGE })
        assertTrue(COACH_STEPS.any { it.anchor == CoachAnchor.BOTTOM })
    }
}
