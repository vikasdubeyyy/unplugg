package com.vikasdubey.unplugg.util

object Constants {
    const val DATABASE_NAME = "unplugg.db"
    const val PREFERENCES_NAME = "unplugg_preferences"
    const val MINUTE_IN_MILLIS = 60_000L
    const val HOUR_IN_MILLIS = 60 * MINUTE_IN_MILLIS
    const val DAY_IN_MILLIS = 24 * HOUR_IN_MILLIS
    const val SESSION_DELAY_SECONDS = 15
    const val SESSION_EXTENSION_MINUTES = 5

    /** Daily screen-time target the Stats screen measures against, and the basis of the focus streak. */
    const val DAILY_GOAL_MS = 2 * HOUR_IN_MILLIS

    /** How many apps the Stats bar chart lists. */
    const val STATS_TOP_APPS = 5

    /**
     * Below this many apps the drawer's A–Z rail is hidden — a short list is faster to scan than
     * to index, and the rail would just be clutter down the edge.
     */
    const val DRAWER_INDEX_MIN_APPS = 20

    /**
     * How far the finger must travel upward, past what the favourites list itself consumed, before
     * swipe-up opens search. Well above the touch slop so an over-scroll at the end of a short list
     * does not spring search open, and well below a full flick so the gesture still feels cheap.
     */
    const val SEARCH_SWIPE_THRESHOLD_DP = 56

    /** Upper bound on how far back the focus streak will walk, to cap the number of usage queries. */
    const val STATS_STREAK_LOOKBACK_DAYS = 30

    /**
     * Accessibility "colour correction" secure-settings keys (hidden `@SystemApi` constants, so
     * referenced as raw strings). Driving these gives real, system-wide grayscale but requires
     * WRITE_SECURE_SETTINGS — granted once via ADB. Mode 0 is monochromacy (full grayscale).
     */
    const val SETTING_DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
    const val SETTING_DALTONIZER = "accessibility_display_daltonizer"
    const val DALTONIZER_MODE_MONOCHROMACY = 0

    /**
     * Transient system windows that fire TYPE_WINDOW_STATE_CHANGED (heads-up notifications, the
     * status bar / quick-settings shade, volume panel, etc.) but are not genuine foreground-app
     * switches. Session tracking must ignore these so a notification popping up mid-session doesn't
     * reset the timer or re-trigger the launch-delay gate when the user returns to the app.
     */
    val TRANSIENT_SYSTEM_PACKAGES = setOf(
        "com.android.systemui"
    )
}
