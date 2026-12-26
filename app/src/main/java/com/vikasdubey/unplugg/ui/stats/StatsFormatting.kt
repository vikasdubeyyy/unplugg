package com.vikasdubey.unplugg.ui.stats

import android.content.Context
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.util.Constants

/** Formats a duration as "1h 42m", or "42m" when under an hour. */
fun formatDuration(context: Context, ms: Long): String {
    val totalMinutes = ms / Constants.MINUTE_IN_MILLIS
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) {
        context.getString(R.string.stats_duration_hours_minutes, hours, minutes)
    } else {
        context.getString(R.string.stats_duration_minutes, minutes)
    }
}
