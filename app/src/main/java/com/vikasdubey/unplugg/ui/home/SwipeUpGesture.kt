package com.vikasdubey.unplugg.ui.home

/**
 * Accumulates unconsumed upward drag until it is unmistakably a "swipe up", then fires once.
 *
 * This exists as a plain class rather than a `Modifier` so the threshold behaviour is testable. The
 * gesture has to coexist with two other gestures on the same screen, and the arithmetic is the part
 * that decides whether it steals from them:
 *
 *  - the **HorizontalPager**'s drag is on the other axis, so it never sees these deltas at all;
 *  - the **favourites list**'s scroll gets first refusal, because this is fed from nested scroll's
 *    post-scroll phase — only what the list declined to consume reaches here. A list that can still
 *    scroll therefore keeps scrolling, and only a list already at its end passes the drag on.
 *
 * Deltas follow Compose's convention: a finger moving up the screen produces a **negative** y.
 */
class SwipeUpGesture(private val thresholdPx: Float) {

    private var accumulated = 0f
    private var fired = false

    /**
     * Feeds one unconsumed delta in. Returns true exactly once per gesture, at the moment the
     * accumulated upward travel passes the threshold.
     */
    fun onUnconsumedDrag(deltaY: Float): Boolean {
        // Any downward movement means this is a wobble or a reversal, not a swipe up. Starting over
        // rather than merely ignoring it stops a shaky scroll from creeping over the threshold.
        if (deltaY > 0f) {
            accumulated = 0f
            return false
        }

        if (fired) return false

        accumulated += deltaY
        if (accumulated <= -thresholdPx) {
            fired = true
            return true
        }
        return false
    }

    /** Called when the pointer lifts, so the next gesture starts from zero. */
    fun reset() {
        accumulated = 0f
        fired = false
    }
}
