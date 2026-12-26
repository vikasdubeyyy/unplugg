package com.vikasdubey.unplugg.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests for what Back does from inside Home.
 *
 * This is a regression suite before it is anything else. A bug once shipped: pressing Back with
 * a query typed into the drawer's search field **closed the app**, because none of Home's transient
 * state is on the NavHost back stack and nothing was unwinding it. Every case below is one the user
 * can reach in two gestures.
 */
class HomeBackActionTest {

    /** Named so each case states only what it is actually varying. */
    private fun back(
        tourVisible: Boolean = false,
        searchVisible: Boolean = false,
        onDrawerPage: Boolean = false,
        drawerQueryBlank: Boolean = true
    ) = resolveHomeBack(tourVisible, searchVisible, onDrawerPage, drawerQueryBlank)

    @Test
    fun `back with a query in the drawer clears it instead of leaving`() {
        // The reported bug. Back landed on the NavHost, found nothing to pop from the start
        // destination, and finished the activity mid-search.
        assertEquals(
            HomeBackAction.ClearDrawerQuery,
            back(onDrawerPage = true, drawerQueryBlank = false)
        )
    }

    @Test
    fun `back on the drawer with no query returns to favourites`() {
        assertEquals(HomeBackAction.GoToFavourites, back(onDrawerPage = true))
    }

    @Test
    fun `back closes the search surface first, whatever is underneath it`() {
        // The surface is reached by a gesture from either page, so it must win regardless of what
        // the drawer's own state happens to be at the time.
        assertEquals(HomeBackAction.CloseSearch, back(searchVisible = true))
        assertEquals(
            HomeBackAction.CloseSearch,
            back(searchVisible = true, onDrawerPage = true, drawerQueryBlank = false)
        )
    }

    @Test
    fun `back dismisses the tour before anything underneath it`() {
        // The tour draws over everything and swallows every pointer event, so it must swallow Back
        // too. Before this it claimed no Back at all: modal to touch, transparent to Back, so the
        // press fell through and -- as the home app -- did nothing visible whatsoever.
        assertEquals(HomeBackAction.DismissTour, back(tourVisible = true))
        assertEquals(
            HomeBackAction.DismissTour,
            back(tourVisible = true, onDrawerPage = true, drawerQueryBlank = false)
        )
    }

    @Test
    fun `back on the favourites page with nothing open resolves to a no-op`() {
        // Nothing left to unwind, and the press is still consumed. Letting it through finishes the
        // activity, and as the home app the system relaunches it immediately -- Home drops away and
        // springs back, which is what the user saw and reported.
        assertEquals(HomeBackAction.LeaveHome, back())
    }

    @Test
    fun `a stale drawer query on the favourites page does not trap back`() {
        // The drawer's filter survives page swipes by design. Back from favourites must
        // not start clearing state belonging to a page the user is not looking at, or Back would
        // appear to do nothing at all.
        assertEquals(HomeBackAction.LeaveHome, back(drawerQueryBlank = false))
    }

    @Test
    fun `repeated back presses unwind one layer at a time and terminate`() {
        // Walks the whole stack from its deepest reachable point: the tour up, search open behind
        // it, a query typed on the drawer. Each press must peel exactly one layer and the loop must
        // reach a terminal state rather than cycling.
        var tourVisible = true
        var searchVisible = true
        var onDrawerPage = true
        var queryBlank = false
        val sequence = mutableListOf<HomeBackAction>()

        repeat(5) {
            val action = resolveHomeBack(tourVisible, searchVisible, onDrawerPage, queryBlank)
            sequence += action
            when (action) {
                HomeBackAction.DismissTour -> tourVisible = false
                HomeBackAction.CloseSearch -> searchVisible = false
                HomeBackAction.ClearDrawerQuery -> queryBlank = true
                HomeBackAction.GoToFavourites -> onDrawerPage = false
                HomeBackAction.LeaveHome -> Unit
            }
        }

        assertEquals(
            listOf(
                HomeBackAction.DismissTour,
                HomeBackAction.CloseSearch,
                HomeBackAction.ClearDrawerQuery,
                HomeBackAction.GoToFavourites,
                HomeBackAction.LeaveHome
            ),
            sequence
        )
    }

    @Test
    fun `every state resolves to exactly one action and none is unreachable`() {
        // Guards the when-ordering itself: if a later branch were shadowed by an earlier one, its
        // action would never be produced by any input.
        val produced = buildSet {
            listOf(true, false).forEach { tour ->
                listOf(true, false).forEach { search ->
                    listOf(true, false).forEach { drawer ->
                        listOf(true, false).forEach { blank ->
                            add(resolveHomeBack(tour, search, drawer, blank))
                        }
                    }
                }
            }
        }

        assertEquals(HomeBackAction.entries.toSet(), produced)
    }
}
