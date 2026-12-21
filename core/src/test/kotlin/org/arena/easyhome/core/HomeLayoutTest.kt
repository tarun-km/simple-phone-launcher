package org.arena.easyhome.core

import org.arena.easyhome.core.design.HomeLayoutSolver
import org.arena.easyhome.core.design.PlanMode
import org.arena.easyhome.core.profile.Preset
import org.arena.easyhome.core.profile.SupportNeeds
import org.arena.easyhome.core.profile.UiSpecResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutTest {
    /** Usable sizes in dp, from an old 4.7 inch phone to a tablet, both ways up. */
    private val screens = listOf(360 to 568, 360 to 640, 360 to 720, 360 to 800, 393 to 852, 411 to 891, 600 to 960, 800 to 1280, 800 to 360, 1280 to 800)
    private val needs = listOf(SupportNeeds(), SupportNeeds(lowVision = true), SupportNeeds(tremor = true), SupportNeeds(lowVision = true, tremor = true))

    @Test
    fun noProfileEverNeedsScrollingOnAnyCommonScreen() {
        for (p in Preset.entries) for (n in needs) for ((w, h) in screens) for (plan in listOf(true, false)) for (tall in listOf(false, true)) {
            val spec = UiSpecResolver.resolve(p, n)
            val l = HomeLayoutSolver.solve(w, h, spec, spec.maxTiles, plan && spec.showDayPlan, tall)
            val where = "$p $n ${w}x$h plan=$plan tall=$tall -> $l"
            assertFalse(where, l.scrolls)
            assertTrue(where, l.tileHeightDp >= HomeLayoutSolver.SMALLEST_TILE)
            val hero = if (l.sideBySide) 0 else l.heroHeightDp + HomeLayoutSolver.SECTION_GAP
            val planH = if (l.sideBySide) 0 else when (l.planMode) {
                PlanMode.ROUTE -> HomeLayoutSolver.ROUTE_HEIGHT + HomeLayoutSolver.SECTION_GAP
                PlanMode.LINE -> HomeLayoutSolver.LINE_HEIGHT + HomeLayoutSolver.SECTION_GAP
                PlanMode.HIDDEN -> 0
            }
            val total = 2 * HomeLayoutSolver.PADDING + hero + planH + l.rows * l.tileHeightDp + (l.rows - 1) * l.gapDp
            assertTrue("$where total=$total", total <= h)
        }
    }

    @Test
    fun aCommonPhoneKeepsTheFullCardAndRoute() {
        val spec = UiSpecResolver.resolve(Preset.MEMORY)
        val l = HomeLayoutSolver.solve(360, 800, spec, 4, hasPlan = true)
        assertEquals(PlanMode.ROUTE, l.planMode)
        assertEquals(1f, l.heroScale)
        assertTrue(l.tileHeightDp >= 160)
    }

    @Test
    fun decorationGivesWayBeforeTilesDo() {
        val spec = UiSpecResolver.resolve(Preset.PICTURE)
        val l = HomeLayoutSolver.solve(360, 640, spec, 6, hasPlan = true)
        assertTrue(l.planMode != PlanMode.ROUTE)
        assertTrue(l.tileHeightDp >= 96)
    }

    @Test
    fun tremorKeepsItsWideGapsOnSmallScreens() {
        val spec = UiSpecResolver.resolve(Preset.STEADY)
        assertTrue(HomeLayoutSolver.solve(360, 568, spec, 4, false).gapDp >= 24)
    }

    @Test
    fun tabletsAndLandscapePutTodayBesideTheTiles() {
        val spec = UiSpecResolver.resolve(Preset.MEMORY)
        assertTrue(HomeLayoutSolver.solve(1280, 800, spec, 4, true).sideBySide)
        assertTrue(HomeLayoutSolver.solve(800, 360, spec, 4, true).sideBySide)
        assertFalse(HomeLayoutSolver.solve(800, 1280, spec, 4, true).sideBySide)
    }

    @Test
    fun anImpossiblySmallScreenIsReportedNotHidden() {
        assertTrue(HomeLayoutSolver.solve(200, 260, UiSpecResolver.resolve(Preset.PICTURE), 6, true).scrolls)
    }
}
