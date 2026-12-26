package com.vikasdubey.unplugg.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeFormattingTest {

    @Test
    fun `ordinals follow the last digit`() {
        assertEquals("st", ordinalSuffix(1))
        assertEquals("nd", ordinalSuffix(2))
        assertEquals("rd", ordinalSuffix(3))
        assertEquals("th", ordinalSuffix(4))
        assertEquals("st", ordinalSuffix(21))
        assertEquals("nd", ordinalSuffix(22))
        assertEquals("rd", ordinalSuffix(23))
        assertEquals("st", ordinalSuffix(31))
    }

    @Test
    fun `the teens are the exception and take th`() {
        // 11, 12 and 13 end in 1, 2 and 3 but are "eleventh", "twelfth", "thirteenth". A naive
        // last-digit rule prints "11st", which is the whole reason this is a function.
        assertEquals("th", ordinalSuffix(11))
        assertEquals("th", ordinalSuffix(12))
        assertEquals("th", ordinalSuffix(13))
    }

    @Test
    fun `every day of a month gets a suffix`() {
        (1..31).forEach { day ->
            assertEquals("day $day", 2, ordinalSuffix(day).length)
        }
    }

    @Test
    fun `battery maps percent to a fraction`() {
        assertEquals(0f, batteryArcFraction(0))
        assertEquals(0.71f, batteryArcFraction(71)!!, 0.001f)
        assertEquals(1f, batteryArcFraction(100))
    }

    @Test
    fun `unavailable capacity yields null rather than a misleading arc`() {
        // BatteryManager returns -1 when it cannot answer. Drawing that as a full or empty arc
        // would be an indicator that lies, which is worse than one that is absent.
        assertNull(batteryArcFraction(-1))
    }

    @Test
    fun `an over-range reading is clamped rather than overdrawn`() {
        assertEquals(1f, batteryArcFraction(140))
    }
}
