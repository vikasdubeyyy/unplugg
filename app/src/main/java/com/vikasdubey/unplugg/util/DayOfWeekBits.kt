package com.vikasdubey.unplugg.util

import java.time.DayOfWeek

/** Weekday bitmask for schedules: Mon=1, Tue=2, Wed=4 ... Sun=64. */
object DayOfWeekBits {
    const val MONDAY = 1
    const val TUESDAY = 2
    const val WEDNESDAY = 4
    const val THURSDAY = 8
    const val FRIDAY = 16
    const val SATURDAY = 32
    const val SUNDAY = 64

    val ORDERED = listOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY)

    fun bitFor(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

    /** Explodes a stored bitmask back into the set of day bits the editor's chips work in. */
    fun toDaySet(bitmask: Int): Set<Int> = ORDERED.filter { it and bitmask != 0 }.toSet()
}
