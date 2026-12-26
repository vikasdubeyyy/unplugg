package com.vikasdubey.unplugg.domain.model

data class AppItem(
    val packageName: String,
    val displayName: String,
    val isBlocked: Boolean = false,
    val isFavourite: Boolean = false,
    val sessionLimitMinutes: Int? = null
)
