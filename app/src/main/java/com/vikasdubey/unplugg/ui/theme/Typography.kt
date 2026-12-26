package com.vikasdubey.unplugg.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography = Typography(
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
)

val ClockTextStyle = TextStyle(
    fontWeight = FontWeight.W200,
    fontSize = 52.sp
)

val DateTextStyle = TextStyle(
    fontWeight = FontWeight.W400,
    fontSize = 13.sp
)

val SectionLabelTextStyle = TextStyle(
    fontWeight = FontWeight.W400,
    fontSize = 10.sp,
    letterSpacing = 1.5.sp
)

val AppNameTextStyle = TextStyle(
    fontWeight = FontWeight.W400,
    fontSize = 16.sp
)

val BadgeTextStyle = TextStyle(
    fontWeight = FontWeight.W400,
    fontSize = 11.sp
)

val DockLabelTextStyle = TextStyle(
    fontWeight = FontWeight.W400,
    fontSize = 12.sp
)

val FeatureTitleTextStyle = TextStyle(
    fontWeight = FontWeight.W500,
    fontSize = 14.sp
)

val FeatureSubtitleTextStyle = TextStyle(
    fontWeight = FontWeight.W400,
    fontSize = 11.sp
)

val NavLabelTextStyle = TextStyle(
    fontWeight = FontWeight.W500,
    fontSize = 10.sp
)

/**
 * Favourite app names on the home screen — larger than the drawer's rows.
 *
 * The home page holds a handful of names in a lot of empty space, so they can afford to be big;
 * the drawer holds 246 and cannot. Same family, different job.
 */
val HomeFavouriteTextStyle = TextStyle(
    fontWeight = FontWeight.W400,
    fontSize = 22.sp
)

/**
 * Section headers on the Features list.
 *
 * Heavier and brighter than [SectionLabelTextStyle], which is used where a label only needs to whisper. Once the row icons were removed there was nothing to aim at, so the group headers became
 * the navigation aid: find the right section, then read three or four rows instead of thirteen.
 *
 * Deliberately not coloured. Chroma was just removed from this screen on purpose, and reintroducing
 * it here would partly undo that — weight, size and spacing anchor the eye without it.
 */
val FeatureSectionLabelTextStyle = TextStyle(
    fontWeight = FontWeight.W500,
    fontSize = 11.sp,
    letterSpacing = 1.8.sp
)
