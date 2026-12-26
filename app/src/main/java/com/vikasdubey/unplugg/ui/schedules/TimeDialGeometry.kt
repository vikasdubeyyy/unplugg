package com.vikasdubey.unplugg.ui.schedules

import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * A full day, in minutes.
 *
 * These helpers survive the removal of the first dial attempt: angle conversion, five-minute
 * snapping, clockwise sweep and handle proximity are all correct and all tested, and a rebuilt dial
 * will need every one of them. What was deleted is the *model* on top: the
 * control should be one selection ring walked twice rather than two rings.
 */
const val MINUTES_IN_DAY = 24 * 60

/**
 * Finger resolution. A fingertip covers several minutes of arc, so unsnapped dragging produces
 * times like 10:37 that nobody meant and that read as noise in the schedule list.
 */
const val DIAL_SNAP_MINUTES = 5

/** Which end of the range a drag is moving. */
enum class Handle { START, END }

/**
 * Degrees clockwise from twelve o'clock for a given minute of the day.
 *
 * **24-hour face, deliberately.** A 12-hour dial draws a 45-minute window and a 12h45m window as the
 * identical arc — the reference app has exactly that ambiguity and resolves it only in its text
 * readout. The picture is the whole reason to build a dial, so the picture must not lie.
 */
fun minutesToDegrees(minutes: Int): Float =
    (minutes.floorMod(MINUTES_IN_DAY).toFloat() / MINUTES_IN_DAY) * 360f

/** Inverse of [minutesToDegrees], snapped to [DIAL_SNAP_MINUTES]. */
fun degreesToMinutes(degrees: Float): Int {
    val normalised = degrees.mod(360f)
    val raw = (normalised / 360f) * MINUTES_IN_DAY
    val snapped = (raw / DIAL_SNAP_MINUTES).roundToInt() * DIAL_SNAP_MINUTES
    return snapped.floorMod(MINUTES_IN_DAY)
}

/**
 * The minute a touch at ([dx], [dy]) from the dial's centre points at.
 *
 * `atan2(dx, -dy)` rather than the usual `atan2(dy, dx)`: screen y grows downward, and we want zero
 * at the top increasing clockwise, which is how a clock reads.
 */
fun offsetToMinutes(dx: Float, dy: Float): Int =
    degreesToMinutes(Math.toDegrees(atan2(dx.toDouble(), -dy.toDouble())).toFloat())

/**
 * Length of the window in minutes, going clockwise from [start] to [end].
 *
 * Wrap-around is a normal window, not an error — `ScheduleRepository.getActiveSchedules` has
 * handles overnight ranges, so the dial simply draws what the repository already
 * understood. Equal start and end is **zero length**, matching the repository's own rule that an
 * equal pair is never active rather than always active.
 */
fun sweepMinutes(start: Int, end: Int): Int =
    (end - start).floorMod(MINUTES_IN_DAY)

/**
 * Which handle a touch should grab: whichever is nearer going *either* way round the dial.
 *
 * Ties go to START. With both handles on the same minute the range is zero-length and neither is
 * more correct, so a stable answer beats a clever one.
 */
fun nearestHandle(touchMinutes: Int, start: Int, end: Int): Handle {
    val toStart = angularDistance(touchMinutes, start)
    val toEnd = angularDistance(touchMinutes, end)
    return if (toEnd < toStart) Handle.END else Handle.START
}

/** Shortest distance between two minutes of the day, in either direction. */
fun angularDistance(a: Int, b: Int): Int {
    val forward = (a - b).floorMod(MINUTES_IN_DAY)
    return minOf(forward, MINUTES_IN_DAY - forward)
}

/** Kotlin's `%` keeps the sign of the dividend; dial maths needs a always-positive modulo. */
private fun Int.floorMod(divisor: Int): Int = ((this % divisor) + divisor) % divisor
