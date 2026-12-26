package com.vikasdubey.unplugg.domain.model

/**
 * One app's share of today's screen time.
 *
 * [fractionOfTop] is relative to the heaviest app in the list (not to the day's total), so the
 * longest bar in the chart always fills the row.
 */
data class AppUsage(
    val packageName: String,
    val displayName: String,
    val totalMs: Long,
    val fractionOfTop: Float
)
