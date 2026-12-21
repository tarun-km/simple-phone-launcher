package org.arena.easyhome.core.profile

import kotlinx.serialization.Serializable

/**
 * The starting point a carer picks: who the phone is for. Each preset is a complete, tested
 * interface tuned for one kind of need. Presets can be combined with [SupportNeeds].
 */
@Serializable
enum class Preset {
    /** Memory loss, for example dementia: fewest choices, strong day and time orientation, family photos. */
    MEMORY,

    /** Intellectual disability or no reading: pictures first, hear a tile before it opens. */
    PICTURE,

    /** Low vision: very large, high-contrast text in one column. */
    LARGE,

    /** Tremor or limited hand control: press and hold to open, wide gaps, repeat taps ignored. */
    STEADY,

    /** An older adult who wants a calm, simple phone. */
    SIMPLE,
}

/** Extra needs that can be added to any preset. A person often has more than one. */
@Serializable
data class SupportNeeds(
    val lowVision: Boolean = false,
    val tremor: Boolean = false,
    val noReading: Boolean = false,
    val hearingLoss: Boolean = false,
)

/** How a tile is opened. */
@Serializable
enum class Activation {
    /** One tap opens. */
    TAP,

    /** First tap says the tile's name out loud; a second tap on the same tile opens it. */
    SPEAK_THEN_TAP,

    /** Press and hold until the ring fills. Stops tremor and brushing touches from opening things. */
    HOLD,
}

@Serializable
enum class ThemeKind { SOFT, HIGH_CONTRAST }

@Serializable
enum class LayoutKind { GRID, LIST }

/** FRIENDLY is Urbanist, from the reference design. HYPERLEGIBLE is Atkinson Hyperlegible, drawn for low vision. */
enum class TypefaceKind { FRIENDLY, HYPERLEGIBLE }

/** Optional changes laid over a resolved spec, used by carer layout trials (A/B). */
@Serializable
data class SpecOverrides(
    val layout: LayoutKind? = null,
    val maxTiles: Int? = null,
    val activation: Activation? = null,
) {
    val isEmpty: Boolean get() = layout == null && maxTiles == null && activation == null

    /** [other] wins wherever it sets a value. */
    fun mergedWith(other: SpecOverrides?): SpecOverrides = if (other == null) this else SpecOverrides(
        layout = other.layout ?: layout,
        maxTiles = other.maxTiles ?: maxTiles,
        activation = other.activation ?: activation,
    )
}

/**
 * Every measurable decision about the home screen for one person. The app draws exactly this,
 * and [org.arena.easyhome.core.design.DesignAudit] checks exactly this.
 */
data class UiSpec(
    val preset: Preset,
    val theme: ThemeKind,
    val typeface: TypefaceKind = TypefaceKind.FRIENDLY,
    val layout: LayoutKind,
    val columns: Int,
    /** Most tiles shown on the home screen, SOS included. */
    val maxTiles: Int,
    val tileMinHeightDp: Int,
    val tileGapDp: Int,
    val clockSp: Int,
    val weekdaySp: Int,
    val dateSp: Int,
    val tileLabelSp: Int,
    val activation: Activation,
    /** Hold time for [Activation.HOLD]. */
    val holdMillis: Long,
    /** How long a spoken tile stays ready for its second tap in [Activation.SPEAK_THEN_TAP]. */
    val confirmWindowMillis: Long,
    /** Taps within this time after opening something are ignored, so a shaky double tap never calls twice. */
    val debounceMillis: Long,
    /** Say a tile's name when it is pressed. */
    val speakLabels: Boolean,
    /** Show "Monday morning" style words and the sun/moon cue, not only numbers. */
    val showTimeOfDayWords: Boolean,
    /** Show the carer's plan for the day (Picture Routine style). */
    val showDayPlan: Boolean,
    /** Fill call tiles with the person's photo. */
    val showPhotosInTiles: Boolean,
    /** Hold time for the SOS tile, always required whatever [activation] is. */
    val sosHoldMillis: Long,
    val hapticFeedback: Boolean,
    /** Flash the screen edge on actions, for people who cannot hear the spoken feedback. */
    val visualFeedback: Boolean,
)

object UiSpecResolver {

    /** The tuned base interface for each preset. Values are explained in docs/DESIGN.md. */
    fun base(preset: Preset): UiSpec = when (preset) {
        Preset.MEMORY -> UiSpec(
            preset = preset, theme = ThemeKind.SOFT, layout = LayoutKind.GRID, columns = 2, maxTiles = 4,
            tileMinHeightDp = 168, tileGapDp = 16, clockSp = 76, weekdaySp = 40, dateSp = 26, tileLabelSp = 28,
            activation = Activation.TAP, holdMillis = 700, confirmWindowMillis = 4_000, debounceMillis = 1_200,
            speakLabels = true, showTimeOfDayWords = true, showDayPlan = true, showPhotosInTiles = true,
            sosHoldMillis = 3_000, hapticFeedback = true, visualFeedback = false,
        )
        Preset.PICTURE -> UiSpec(
            preset = preset, theme = ThemeKind.SOFT, layout = LayoutKind.GRID, columns = 2, maxTiles = 5,
            tileMinHeightDp = 128, tileGapDp = 14, clockSp = 64, weekdaySp = 36, dateSp = 24, tileLabelSp = 26,
            activation = Activation.SPEAK_THEN_TAP, holdMillis = 700, confirmWindowMillis = 4_000, debounceMillis = 900,
            speakLabels = true, showTimeOfDayWords = true, showDayPlan = true, showPhotosInTiles = true,
            sosHoldMillis = 3_000, hapticFeedback = true, visualFeedback = false,
        )
        Preset.LARGE -> UiSpec(
            preset = preset, theme = ThemeKind.HIGH_CONTRAST, typeface = TypefaceKind.HYPERLEGIBLE, layout = LayoutKind.LIST, columns = 1, maxTiles = 4,
            tileMinHeightDp = 104, tileGapDp = 16, clockSp = 84, weekdaySp = 48, dateSp = 32, tileLabelSp = 36,
            activation = Activation.TAP, holdMillis = 700, confirmWindowMillis = 4_000, debounceMillis = 1_000,
            speakLabels = true, showTimeOfDayWords = true, showDayPlan = false, showPhotosInTiles = true,
            sosHoldMillis = 3_000, hapticFeedback = true, visualFeedback = false,
        )
        Preset.STEADY -> UiSpec(
            preset = preset, theme = ThemeKind.SOFT, layout = LayoutKind.GRID, columns = 2, maxTiles = 4,
            tileMinHeightDp = 160, tileGapDp = 28, clockSp = 68, weekdaySp = 36, dateSp = 24, tileLabelSp = 28,
            activation = Activation.HOLD, holdMillis = 700, confirmWindowMillis = 4_000, debounceMillis = 1_500,
            speakLabels = false, showTimeOfDayWords = true, showDayPlan = false, showPhotosInTiles = true,
            sosHoldMillis = 3_000, hapticFeedback = true, visualFeedback = false,
        )
        Preset.SIMPLE -> UiSpec(
            preset = preset, theme = ThemeKind.SOFT, layout = LayoutKind.GRID, columns = 2, maxTiles = 6,
            tileMinHeightDp = 128, tileGapDp = 14, clockSp = 64, weekdaySp = 34, dateSp = 24, tileLabelSp = 24,
            activation = Activation.TAP, holdMillis = 700, confirmWindowMillis = 4_000, debounceMillis = 700,
            speakLabels = false, showTimeOfDayWords = true, showDayPlan = false, showPhotosInTiles = true,
            sosHoldMillis = 3_000, hapticFeedback = true, visualFeedback = false,
        )
    }

    /** Preset, then added needs, then trial overrides, in that order. */
    fun resolve(preset: Preset, needs: SupportNeeds = SupportNeeds(), overrides: SpecOverrides? = null): UiSpec {
        var s = base(preset)
        if (needs.lowVision) {
            s = s.copy(
                theme = ThemeKind.HIGH_CONTRAST,
                typeface = TypefaceKind.HYPERLEGIBLE,
                layout = LayoutKind.LIST,
                columns = 1,
                maxTiles = minOf(s.maxTiles, 4),
                tileMinHeightDp = 104,
                tileGapDp = maxOf(s.tileGapDp, 16),
                clockSp = maxOf(s.clockSp, 84),
                weekdaySp = maxOf(s.weekdaySp, 48),
                dateSp = maxOf(s.dateSp, 32),
                tileLabelSp = maxOf(s.tileLabelSp, 36),
                speakLabels = true,
            )
        }
        if (needs.tremor) {
            // Two quick taps are hard with a tremor, so speaking happens on press and opening needs a hold.
            s = s.copy(
                activation = Activation.HOLD,
                tileGapDp = maxOf(s.tileGapDp, 24),
                tileMinHeightDp = maxOf(s.tileMinHeightDp, 104),
                debounceMillis = maxOf(s.debounceMillis, 1_500),
            )
        }
        if (needs.noReading) {
            s = s.copy(speakLabels = true, showPhotosInTiles = true)
        }
        if (needs.hearingLoss) {
            s = s.copy(visualFeedback = true, hapticFeedback = true)
        }
        if (overrides != null) {
            overrides.layout?.let { layout ->
                s = s.copy(layout = layout, columns = if (layout == LayoutKind.LIST) 1 else 2)
            }
            overrides.maxTiles?.let { s = s.copy(maxTiles = it.coerceIn(2, 6)) }
            overrides.activation?.let { s = s.copy(activation = it) }
        }
        return s
    }
}
