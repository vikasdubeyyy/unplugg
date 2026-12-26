package com.vikasdubey.unplugg.domain.model

/**
 * Unplugg-specific event tallies for a single day. The system's usage stats can't supply these —
 * only Unplugg knows when it blocked a launch, started a session, or showed a launch delay.
 */
data class DailyCounters(
    val blocks: Int = 0,
    val sessions: Int = 0,
    val delays: Int = 0
)
