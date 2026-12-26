package com.vikasdubey.unplugg.ui.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the swipe-up threshold.
 *
 * The real risk in this gesture is not that it fails to fire but that it fires when it shouldn't —
 * on a page that also hosts a HorizontalPager and a scrolling list. Compose's convention is that a
 * finger moving up the screen produces a negative y delta.
 */
class SwipeUpGestureTest {

    private val threshold = 100f

    @Test
    fun `a short drag does not fire`() {
        val gesture = SwipeUpGesture(threshold)

        assertFalse(gesture.onUnconsumedDrag(-20f))
        assertFalse(gesture.onUnconsumedDrag(-30f))
    }

    @Test
    fun `fires once the accumulated travel reaches the threshold`() {
        val gesture = SwipeUpGesture(threshold)

        assertFalse(gesture.onUnconsumedDrag(-60f))
        assertTrue(gesture.onUnconsumedDrag(-40f))
    }

    @Test
    fun `a single delta past the threshold fires immediately`() {
        assertTrue(SwipeUpGesture(threshold).onUnconsumedDrag(-250f))
    }

    @Test
    fun `fires exactly once per gesture`() {
        val gesture = SwipeUpGesture(threshold)

        assertTrue(gesture.onUnconsumedDrag(-120f))
        // Search is already open; firing again would reopen it and wipe what was typed.
        assertFalse(gesture.onUnconsumedDrag(-120f))
        assertFalse(gesture.onUnconsumedDrag(-120f))
    }

    @Test
    fun `downward movement never fires`() {
        val gesture = SwipeUpGesture(threshold)

        assertFalse(gesture.onUnconsumedDrag(500f))
        assertFalse(gesture.onUnconsumedDrag(500f))
    }

    @Test
    fun `a reversal resets the accumulator rather than being ignored`() {
        val gesture = SwipeUpGesture(threshold)

        assertFalse(gesture.onUnconsumedDrag(-90f))
        // A wobble mid-scroll. Without the reset the next small upward nudge would cross the
        // threshold and spring search open during what was really a scroll.
        assertFalse(gesture.onUnconsumedDrag(10f))
        assertFalse(gesture.onUnconsumedDrag(-90f))
        assertTrue(gesture.onUnconsumedDrag(-15f))
    }

    @Test
    fun `reset allows a later gesture to fire again`() {
        val gesture = SwipeUpGesture(threshold)

        assertTrue(gesture.onUnconsumedDrag(-120f))
        gesture.reset()
        assertTrue(gesture.onUnconsumedDrag(-120f))
    }

    @Test
    fun `exactly reaching the threshold counts as a swipe`() {
        assertTrue(SwipeUpGesture(threshold).onUnconsumedDrag(-100f))
    }

    @Test
    fun `zero deltas neither fire nor reset progress`() {
        val gesture = SwipeUpGesture(threshold)

        assertFalse(gesture.onUnconsumedDrag(-90f))
        assertFalse(gesture.onUnconsumedDrag(0f))
        assertTrue("progress should have survived the zero", gesture.onUnconsumedDrag(-10f))
    }
}
