package org.arena.easyhome.core.design

import kotlin.math.roundToInt
import org.arena.easyhome.core.profile.Activation
import org.arena.easyhome.core.profile.LayoutKind
import org.arena.easyhome.core.profile.UiSpec

enum class PlanMode { ROUTE, LINE, HIDDEN }

/**
 * The home screen, measured for one phone. All sizes in dp.
 * @param sideBySide today on the left and tiles on the right (landscape and tablets).
 * @param heroScale how much the today card shrank to make room, 1 = full size.
 * @param scrolls true only if the screen is too small for even the smallest safe tiles.
 */
data class HomeLayout(
    val sideBySide: Boolean,
    val columns: Int,
    val rows: Int,
    val heroScale: Float,
    val heroHeightDp: Int,
    val planMode: PlanMode,
    val gapDp: Int,
    val tileHeightDp: Int,
    val usedHeightDp: Int,
    val screenHeightDp: Int,
    val scrolls: Boolean,
)

/**
 * Fits the whole home screen on one page. Someone with memory loss will not discover a tile below
 * the edge, and Help must never need a scroll. So decoration gives way first (the day route becomes
 * one line, then goes), then the today card shrinks, and tiles are the last thing to lose space.
 */
object HomeLayoutSolver {
    const val PADDING = 12
    const val SECTION_GAP = 12
    const val ROUTE_HEIGHT = 124
    const val LINE_HEIGHT = 60
    const val SMALLEST_TILE = 72

    const val HERO_PADDING = 12
    const val GREETING_SP = 20

    /** Room for one line of words. Devanagari, Kannada and similar scripts stack marks above and below the letters. */
    fun lineHeight(sizeSp: Float, tallScript: Boolean): Float = sizeSp * if (tallScript) 1.55f else 1.28f

    /** Digits have nothing above or below them in any language here. */
    fun clockHeight(sizeSp: Float): Float = sizeSp * 1.08f

    /** Today card height: greeting, weekday, clock and date lines plus padding. The app gives each line exactly this room. */
    fun heroHeight(spec: UiSpec, scale: Float, tallScript: Boolean = false): Int =
        (lineHeight(GREETING_SP * scale, tallScript) + lineHeight(spec.weekdaySp * scale, tallScript) +
            clockHeight(spec.clockSp * scale) + lineHeight(spec.dateSp * scale, tallScript) + 2 * HERO_PADDING + 2).roundToInt()

    private data class Try(val plan: PlanMode, val scale: Float)

    private val ladder = listOf(
        Try(PlanMode.ROUTE, 1f), Try(PlanMode.ROUTE, .88f), Try(PlanMode.LINE, 1f), Try(PlanMode.LINE, .85f),
        Try(PlanMode.LINE, .72f), Try(PlanMode.HIDDEN, .85f), Try(PlanMode.HIDDEN, .72f), Try(PlanMode.HIDDEN, .6f), Try(PlanMode.HIDDEN, .54f),
    )

    fun solve(widthDp: Int, heightDp: Int, spec: UiSpec, tileCount: Int, hasPlan: Boolean, tallScript: Boolean = false): HomeLayout {
        val inner = heightDp - 2 * PADDING
        val side = widthDp > heightDp && widthDp >= 480
        val columns = when {
            // A single column would be too short beside the today card, so wide screens use two.
            spec.layout == LayoutKind.LIST -> if (side && tileCount > 2) 2 else 1
            else -> spec.columns.coerceAtLeast(1)
        }
        val rows = ((tileCount + columns - 1) / columns).coerceAtLeast(1)
        // Wide gaps are the point of the hold profiles, so they only shrink to 24.
        val minGap = if (spec.activation == Activation.HOLD) minOf(24, spec.tileGapDp) else minOf(12, spec.tileGapDp)
        val steps = ladder.filter { hasPlan || it.plan == PlanMode.HIDDEN || it.scale == 1f }.map { if (hasPlan) it else it.copy(plan = PlanMode.HIDDEN) }.distinct()

        for (gap in listOf(spec.tileGapDp, minGap).distinct()) {
            for (step in steps) solveStep(inner, heightDp, spec, side, columns, rows, gap, step, spec.tileMinHeightDp, tallScript)?.let { return it }
        }
        for (floor in listOf(96, 84, SMALLEST_TILE)) for (step in steps) {
            solveStep(inner, heightDp, spec, side, columns, rows, minGap, step, floor, tallScript)?.let { return it }
        }
        val last = steps.last()
        val hero = heroHeight(spec, last.scale, tallScript)
        val used = (if (side) 0 else hero + SECTION_GAP) + rows * SMALLEST_TILE + (rows - 1) * minGap + 2 * PADDING
        return HomeLayout(side, columns, rows, last.scale, hero, last.plan, minGap, SMALLEST_TILE, used, heightDp, scrolls = true)
    }

    private fun solveStep(inner: Int, screen: Int, spec: UiSpec, side: Boolean, columns: Int, rows: Int, gap: Int, step: Try, minTile: Int, tallScript: Boolean): HomeLayout? {
        val hero = heroHeight(spec, step.scale, tallScript)
        val plan = when (step.plan) {
            PlanMode.ROUTE -> ROUTE_HEIGHT + SECTION_GAP
            PlanMode.LINE -> LINE_HEIGHT + SECTION_GAP
            PlanMode.HIDDEN -> 0
        }
        if (side && hero + plan > inner) return null
        val forTiles = if (side) inner else inner - hero - plan - SECTION_GAP
        val tile = (forTiles - (rows - 1) * gap) / rows
        if (tile < minTile) return null
        return HomeLayout(side, columns, rows, step.scale, hero, step.plan, gap, tile, screen, screen, scrolls = false)
    }
}
