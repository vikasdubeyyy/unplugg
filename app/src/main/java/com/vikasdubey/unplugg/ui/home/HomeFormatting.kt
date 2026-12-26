package com.vikasdubey.unplugg.ui.home

/**
 * Ordinal suffix for a day of the month — 1st, 2nd, 3rd, 4th … 21st, 22nd, 23rd.
 *
 * `DateTimeFormatter` has no ordinal pattern, so this is hand-rolled. The 11–13 case is the whole
 * reason it needs a function rather than a lookup on the last digit: they end in 1, 2 and 3 but take
 * "th", so a naive implementation prints "11st".
 */
fun ordinalSuffix(dayOfMonth: Int): String = when {
    dayOfMonth in 11..13 -> "th"
    dayOfMonth % 10 == 1 -> "st"
    dayOfMonth % 10 == 2 -> "nd"
    dayOfMonth % 10 == 3 -> "rd"
    else -> "th"
}

/**
 * Fraction of the battery arc to fill, clamped to 0..1.
 *
 * `BatteryManager` returns -1 when capacity is unavailable, which must not render as a full or
 * negative arc — an indicator that lies is worse than one that is absent, so the caller treats null
 * as "draw nothing".
 */
fun batteryArcFraction(capacityPercent: Int): Float? =
    if (capacityPercent < 0) null else (capacityPercent / 100f).coerceIn(0f, 1f)
