package com.vikasdubey.unplugg.ui.schedules

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests for the schedule dial's geometry.
 *
 * All of it is angle arithmetic with a wrap-around, which is the part that silently produces a
 * window the user did not draw. The composable on top can only be judged by eye; this cannot.
 */
class TimeDialGeometryTest {

    @Test
    fun `midnight is at the top and the day runs clockwise`() {
        assertEquals(0f, minutesToDegrees(0))
        assertEquals(90f, minutesToDegrees(6 * 60))
        assertEquals(180f, minutesToDegrees(12 * 60))
        assertEquals(270f, minutesToDegrees(18 * 60))
    }

    @Test
    fun `a full day wraps back to the top rather than overshooting`() {
        assertEquals(0f, minutesToDegrees(MINUTES_IN_DAY))
        assertEquals(minutesToDegrees(60), minutesToDegrees(MINUTES_IN_DAY + 60))
    }

    @Test
    fun `degrees convert back to the minute they came from`() {
        listOf(0, 5, 355, 720, 1435).forEach { minutes ->
            assertEquals(minutes, degreesToMinutes(minutesToDegrees(minutes)))
        }
    }

    @Test
    fun `dragging snaps to five-minute steps`() {
        // A fingertip covers several minutes of arc. Without snapping the picker produces times like
        // 10:37 that nobody meant.
        assertEquals(0, degreesToMinutes(minutesToDegrees(2)))
        assertEquals(5, degreesToMinutes(minutesToDegrees(3)))
        assertEquals(10, degreesToMinutes(minutesToDegrees(8)))
    }

    @Test
    fun `touch position maps to the clock face`() {
        // Screen y grows downward, so "up" is negative dy. Top is midnight, then clockwise.
        assertEquals(0, offsetToMinutes(0f, -100f))
        assertEquals(6 * 60, offsetToMinutes(100f, 0f))
        assertEquals(12 * 60, offsetToMinutes(0f, 100f))
        assertEquals(18 * 60, offsetToMinutes(-100f, 0f))
    }

    @Test
    fun `touch mapping ignores distance from the centre`() {
        // Only the angle matters, so a drag that wanders outward still tracks the same time.
        assertEquals(offsetToMinutes(10f, -10f), offsetToMinutes(300f, -300f))
    }

    @Test
    fun `sweep measures clockwise from start to end`() {
        assertEquals(8 * 60, sweepMinutes(9 * 60, 17 * 60))
    }

    @Test
    fun `an overnight window is a normal sweep, not a negative one`() {
        // 22:30 to 01:00. The repository has already handles wrap-around; the dial just
        // draws what it already understood, so no "+1d" apology is needed.
        assertEquals(150, sweepMinutes(22 * 60 + 30, 60))
    }

    @Test
    fun `equal ends are zero length rather than a whole day`() {
        // Matches getActiveSchedules, which treats an equal pair as never active. Reading it as 24
        // hours would silently turn a mistake into an all-day block.
        assertEquals(0, sweepMinutes(9 * 60, 9 * 60))
    }

    @Test
    fun `a one-minute-short window is not mistaken for an empty one`() {
        assertEquals(MINUTES_IN_DAY - 5, sweepMinutes(0, MINUTES_IN_DAY - 5))
    }

    @Test
    fun `the nearer handle is grabbed`() {
        val start = 9 * 60
        val end = 17 * 60

        assertEquals(Handle.START, nearestHandle(10 * 60, start, end))
        assertEquals(Handle.END, nearestHandle(16 * 60, start, end))
    }

    @Test
    fun `handle proximity is measured the short way round the dial`() {
        // Touch at 23:00 with start 01:00 and end 12:00: start is two hours away across midnight,
        // end is eleven the other way. Measuring only forwards would grab the wrong one.
        assertEquals(Handle.START, nearestHandle(23 * 60, 60, 12 * 60))
    }

    @Test
    fun `coincident handles resolve consistently`() {
        assertEquals(Handle.START, nearestHandle(0, 600, 600))
    }

    @Test
    fun `angular distance never exceeds half a day`() {
        listOf(0 to 720, 0 to 721, 100 to 1400, 5 to 5).forEach { (a, b) ->
            val d = angularDistance(a, b)
            assert(d in 0..MINUTES_IN_DAY / 2) { "distance $d out of range for $a,$b" }
        }
    }
}
