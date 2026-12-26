package com.vikasdubey.unplugg.ui.home

/**
 * What Back should do from somewhere inside Home.
 *
 * Home holds three layers of transient state — the search surface, the drawer's filter, and which
 * pager page you are on — none of which are navigation destinations, so none of them are on the
 * NavHost's back stack. Without this, Back from any of them falls straight through to the NavHost,
 * finds Home is the start destination with nothing to pop, and finishes the activity. The user sees
 * the app close while they were in the middle of typing.
 */
enum class HomeBackAction {
    /**
     * Dismiss the coach-mark tour, exactly as Skip does.
     *
     * Back dismisses rather than stepping backwards. The tour is optional and Skip is on every step,
     * so a Back that crawls back through steps would trap someone trying to escape — the opposite of
     * what the gesture is for.
     */
    DismissTour,

    /** Dismiss the swipe-up search surface. */
    CloseSearch,

    /** Empty the drawer's filter, restoring the full list, without leaving the drawer. */
    ClearDrawerQuery,

    /** Swipe back to the favourites page from the drawer. */
    GoToFavourites,

    /**
     * Nothing left to unwind, so Back does nothing.
     *
     * **The press is still consumed.** An earlier version disabled the handler here on the reasoning
     * that the system would then "correctly do nothing" on a home app. It does not: the press reaches
     * `ComponentActivity`, which finishes the activity, and since Unplugg is the home app with
     * `launchMode="singleTask"` the system relaunches it immediately — Home visibly drops away and
     * springs back. Swallowing Back at the root is what every launcher does, because a home screen
     * has nowhere to go back to.
     */
    LeaveHome
}

/**
 * Resolves Back to exactly one action, unwinding the most recently opened state first.
 *
 * The order is what makes this feel right: clearing a query you just typed must beat leaving the
 * page you typed it on, and leaving that page must beat leaving Home. Each Back press peels off one
 * layer, so the gesture is always reversible until there is genuinely nothing left.
 */
fun resolveHomeBack(
    tourVisible: Boolean,
    searchVisible: Boolean,
    onDrawerPage: Boolean,
    drawerQueryBlank: Boolean
): HomeBackAction = when {
    // The tour is drawn over everything and swallows every pointer event, so it has to swallow Back
    // too. A scrim that is modal to touch but transparent to Back is the inconsistency that makes
    // Back feel broken -- it appeared to do nothing at all while the tour was up.
    tourVisible -> HomeBackAction.DismissTour
    searchVisible -> HomeBackAction.CloseSearch
    onDrawerPage && !drawerQueryBlank -> HomeBackAction.ClearDrawerQuery
    onDrawerPage -> HomeBackAction.GoToFavourites
    else -> HomeBackAction.LeaveHome
}
