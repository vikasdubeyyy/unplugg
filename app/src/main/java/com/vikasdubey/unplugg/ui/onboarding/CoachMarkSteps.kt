package com.vikasdubey.unplugg.ui.onboarding

import androidx.annotation.StringRes
import com.vikasdubey.unplugg.R

/**
 * Where a step's caption sits, and which edge it points at.
 *
 * Deliberately coarse. Anchoring a coach mark to the exact measured bounds of a live composable
 * means threading `onGloballyPositioned` coordinates out of four different widgets — two of which
 * (the A–Z rail, the bottom bar) are not even in the same composition as the tour. A card pinned to
 * the right region of the screen teaches the same thing at a fraction of the wiring.
 */
enum class CoachAnchor {
    /** Caption near the top — for things taught about the upper screen. */
    TOP,

    /** Caption centred — for whole-screen gestures. */
    CENTRE,

    /** Caption above the bottom bar, pointing down at it. */
    BOTTOM,

    /** Caption centred but shifted left, so the highlighted right edge stays clear. */
    RIGHT_EDGE
}

/** One screen of the tour. */
data class CoachStep(
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    val anchor: CoachAnchor
)

/**
 * The tour, in the order the gestures are actually needed.
 *
 * Swipe-left comes first because it is the easiest to miss: two muted
 * dots are the only hint a second page existed. Swipe-up follows because it has no
 * on-screen affordance at all. The A–Z rail is third since it only exists on the page step one just
 * taught. Long-press and the bottom bar close it out; both are discoverable by accident eventually,
 * where the first three are not.
 *
 * Five steps and no more: a tour is a cost the user pays before they get to their home screen.
 */
val COACH_STEPS: List<CoachStep> = listOf(
    CoachStep(
        titleRes = R.string.tour_drawer_title,
        bodyRes = R.string.tour_drawer_body,
        anchor = CoachAnchor.CENTRE
    ),
    CoachStep(
        titleRes = R.string.tour_search_title,
        bodyRes = R.string.tour_search_body,
        anchor = CoachAnchor.CENTRE
    ),
    CoachStep(
        titleRes = R.string.tour_index_title,
        bodyRes = R.string.tour_index_body,
        anchor = CoachAnchor.RIGHT_EDGE
    ),
    CoachStep(
        titleRes = R.string.tour_longpress_title,
        bodyRes = R.string.tour_longpress_body,
        anchor = CoachAnchor.TOP
    ),
    CoachStep(
        titleRes = R.string.tour_nav_title,
        bodyRes = R.string.tour_nav_body,
        anchor = CoachAnchor.BOTTOM
    )
)

/** True when [index] is the last step, so the button reads "Done" rather than "Next". */
fun isLastStep(index: Int): Boolean = index >= COACH_STEPS.lastIndex

/**
 * The step to show after advancing from [index], or null when the tour is over.
 *
 * Null is the signal to persist completion — the caller does not have to know how many steps there
 * are, which is what keeps "never re-show once finished" from depending on a count in two places.
 */
fun nextStep(index: Int): Int? = if (isLastStep(index)) null else index + 1
