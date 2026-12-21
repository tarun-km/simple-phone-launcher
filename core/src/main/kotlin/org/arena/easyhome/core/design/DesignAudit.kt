package org.arena.easyhome.core.design

import kotlin.math.roundToInt
import org.arena.easyhome.core.profile.Activation
import org.arena.easyhome.core.profile.Preset
import org.arena.easyhome.core.profile.SupportNeeds
import org.arena.easyhome.core.profile.UiSpec

enum class Level { PASS, WARN, FAIL }

/**
 * Measurable design rules. Each has a target and a hard floor; sources and reasons are in
 * docs/DESIGN-METRICS.md. Messages are looked up by rule name in the app, so they can be translated.
 */
enum class Rule(val unit: String) {
    /** Choices visible at once. W3C COGA 4.6.3 asks for five or fewer main options. */
    CHOICES("choices"),
    /** Every tile is on screen at once: nothing to scroll for, nothing hidden below the edge. */
    FITS_SCREEN("dp"),
    /** Smallest tile height. 88 dp is about 14 mm, the size studies with older adults support. */
    TARGET_SIZE("dp"),
    /** Gap between tiles. */
    TARGET_SPACING("dp"),
    LABEL_TEXT("sp"),
    CLOCK_TEXT("sp"),
    /** Main text on every background (WCAG 1.4.6 AAA is 7:1). */
    TEXT_CONTRAST(":1"),
    /** Secondary text (WCAG 1.4.3 AA is 4.5:1). */
    MUTED_CONTRAST(":1"),
    /** Graphics and badges against their background (WCAG 1.4.11 is 3:1). */
    NONTEXT_CONTRAST(":1"),
    DANGER_CONTRAST(":1"),
    /** No reading needed: every tile can say its name. */
    VOICE_LABELS(""),
    /** Emergency action needs a deliberate hold (COGA "help users avoid mistakes"). */
    SOS_GUARD("ms"),
    /** Repeat taps are ignored long enough that a shaky double tap never calls twice. */
    DOUBLE_ACTION_GUARD("ms"),
    /** Hold to open must be deliberate but not tiring. */
    HOLD_LENGTH("ms"),
    /** Time to hear a spoken tile and tap again (WCAG 2.2.1, enough time). */
    CONFIRM_WINDOW("ms"),
    /** Day and time shown in words, not only digits, for people with memory loss. */
    ORIENTATION(""),
}

data class Finding(val rule: Rule, val level: Level, val measured: Double, val target: Double)

data class AuditReport(val findings: List<Finding>) {
    val passed: Int get() = findings.count { it.level == Level.PASS }
    val warned: Int get() = findings.count { it.level == Level.WARN }
    val failed: Int get() = findings.count { it.level == Level.FAIL }

    /** 0..100: a pass counts fully, a warning counts half. */
    val score: Int
        get() = if (findings.isEmpty()) 100 else (100.0 * (passed + 0.5 * warned) / findings.size).roundToInt()

    fun find(rule: Rule): Finding? = findings.firstOrNull { it.rule == rule }
}

object DesignAudit {

    /**
     * @param visibleChoices tiles actually on the home screen right now (SOS included).
     * @param layout the solved layout for this phone; when given, real tile height is measured, not the profile's wish.
     */
    fun audit(spec: UiSpec, palette: Palette, needs: SupportNeeds, visibleChoices: Int, layout: HomeLayout? = null): AuditReport {
        val f = mutableListOf<Finding>()

        f += atMost(Rule.CHOICES, visibleChoices.toDouble(), target = 5.0, hardLimit = 7.0)
        if (layout != null) f += Finding(Rule.FITS_SCREEN, if (layout.scrolls) Level.FAIL else Level.PASS, layout.usedHeightDp.toDouble(), layout.screenHeightDp.toDouble())
        f += atLeast(Rule.TARGET_SIZE, (layout?.tileHeightDp ?: spec.tileMinHeightDp).toDouble(), target = 88.0, floor = 48.0)
        val gapTarget = if (needs.tremor || spec.activation == Activation.HOLD) 24.0 else 12.0
        f += atLeast(Rule.TARGET_SPACING, (layout?.gapDp ?: spec.tileGapDp).toDouble(), target = gapTarget, floor = 8.0)
        f += atLeast(Rule.LABEL_TEXT, spec.tileLabelSp.toDouble(), target = 24.0, floor = 18.0)
        f += atLeast(Rule.CLOCK_TEXT, spec.clockSp.toDouble(), target = 56.0, floor = 40.0)

        val textPairs = listOf(
            palette.ink to palette.surface,
            palette.ink to palette.canvas,
            palette.onBadge to palette.badge,
        ) + palette.skies.flatMap { listOf(it.ink to it.top, it.ink to it.bottom) }
        f += atLeast(Rule.TEXT_CONTRAST, textPairs.minOf { Contrast.ratio(it.first, it.second) }, target = 7.0, floor = 4.5)
        f += atLeast(
            Rule.MUTED_CONTRAST,
            minOf(Contrast.ratio(palette.inkMuted, palette.surface), Contrast.ratio(palette.inkMuted, palette.canvas)),
            target = 4.5,
            floor = 4.5,
        )
        val graphicPairs = listOf(
            palette.accent to palette.surface,
            palette.accent to palette.canvas,
            palette.badge to palette.surface,
        )
        f += atLeast(Rule.NONTEXT_CONTRAST, graphicPairs.minOf { Contrast.ratio(it.first, it.second) }, target = 3.0, floor = 3.0)
        f += atLeast(Rule.DANGER_CONTRAST, Contrast.ratio(palette.onDanger, palette.danger), target = 4.5, floor = 4.5)

        val needsVoice = needs.noReading || spec.preset == Preset.PICTURE
        if (needsVoice) {
            f += Finding(Rule.VOICE_LABELS, if (spec.speakLabels) Level.PASS else Level.FAIL, if (spec.speakLabels) 1.0 else 0.0, 1.0)
        }

        f += atLeast(Rule.SOS_GUARD, spec.sosHoldMillis.toDouble(), target = 2_000.0, floor = 1_000.0)
        val guardTarget = if (needs.tremor) 1_000.0 else 500.0
        f += atLeast(Rule.DOUBLE_ACTION_GUARD, spec.debounceMillis.toDouble(), target = guardTarget, floor = 250.0)

        if (spec.activation == Activation.HOLD) {
            val hold = spec.holdMillis.toDouble()
            val level = when {
                hold in 400.0..1_500.0 -> Level.PASS
                hold in 250.0..3_000.0 -> Level.WARN
                else -> Level.FAIL
            }
            f += Finding(Rule.HOLD_LENGTH, level, hold, 1_500.0)
        }
        if (spec.activation == Activation.SPEAK_THEN_TAP) {
            f += atLeast(Rule.CONFIRM_WINDOW, spec.confirmWindowMillis.toDouble(), target = 3_000.0, floor = 2_000.0)
        }
        if (spec.preset == Preset.MEMORY) {
            f += Finding(
                Rule.ORIENTATION,
                if (spec.showTimeOfDayWords) Level.PASS else Level.FAIL,
                if (spec.showTimeOfDayWords) 1.0 else 0.0,
                1.0,
            )
        }
        return AuditReport(f)
    }

    private fun atLeast(rule: Rule, measured: Double, target: Double, floor: Double): Finding {
        val level = when {
            measured >= target -> Level.PASS
            measured >= floor -> Level.WARN
            else -> Level.FAIL
        }
        return Finding(rule, level, measured, target)
    }

    private fun atMost(rule: Rule, measured: Double, target: Double, hardLimit: Double): Finding {
        val level = when {
            measured <= target -> Level.PASS
            measured <= hardLimit -> Level.WARN
            else -> Level.FAIL
        }
        return Finding(rule, level, measured, target)
    }
}
