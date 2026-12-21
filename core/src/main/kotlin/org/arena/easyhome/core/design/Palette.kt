package org.arena.easyhome.core.design

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.arena.easyhome.core.profile.ThemeKind

/**
 * Colours as 0xAARRGGBB. The app theme and the design audit both read these, so what is
 * checked is exactly what is drawn.
 *
 * SOFT follows the reference design (soft grey canvas, peach hero card, ink badges, green and sun
 * yellow accents) with one change found by the audit: the reference green #10A86E is 2.9:1 on
 * the light card, below the 3:1 needed for graphics, so EasyHome uses #0E9762.
 */
data class Palette(
    val canvas: Long,
    val surface: Long,
    val ink: Long,
    val inkMuted: Long,
    /** Graphics only (bars, route dots, selected rings). Never carries text. */
    val accent: Long,
    val sun: Long,
    val moon: Long,
    val heroTop: Long,
    val heroBottom: Long,
    val onHero: Long,
    /** Filled buttons and icon badges. */
    val badge: Long,
    val onBadge: Long,
    val danger: Long,
    val onDanger: Long,
    val outline: Long,
) {
    companion object {
        val SOFT = Palette(
            canvas = 0xFFEEEFF0,
            surface = 0xFFF8F8F9,
            ink = 0xFF1B1D21,
            inkMuted = 0xFF55595F,
            accent = 0xFF0E9762,
            sun = 0xFFFFD400,
            moon = 0xFF9AA3B5,
            heroTop = 0xFFF6C9B4,
            heroBottom = 0xFFF4ECE8,
            onHero = 0xFF1B1D21,
            badge = 0xFF1B1D21,
            onBadge = 0xFFFFFFFF,
            danger = 0xFFC62828,
            onDanger = 0xFFFFFFFF,
            outline = 0xFFD5D7DB,
        )

        val HIGH_CONTRAST = Palette(
            canvas = 0xFF000000,
            surface = 0xFF15171B,
            ink = 0xFFFFFFFF,
            inkMuted = 0xFFD7D9DD,
            accent = 0xFFFFD400,
            sun = 0xFFFFD400,
            moon = 0xFFE6E9F0,
            heroTop = 0xFF1B1D21,
            heroBottom = 0xFF0B0C0E,
            onHero = 0xFFFFFFFF,
            badge = 0xFFFFD400,
            onBadge = 0xFF000000,
            danger = 0xFFFF6B6B,
            onDanger = 0xFF000000,
            outline = 0xFF5A5E66,
        )

        fun of(theme: ThemeKind): Palette = when (theme) {
            ThemeKind.SOFT -> SOFT
            ThemeKind.HIGH_CONTRAST -> HIGH_CONTRAST
        }
    }
}

/** WCAG 2.x relative luminance and contrast ratio. */
object Contrast {
    fun luminance(argb: Long): Double {
        val r = channel(((argb shr 16) and 0xFF) / 255.0)
        val g = channel(((argb shr 8) and 0xFF) / 255.0)
        val b = channel((argb and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun ratio(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun channel(c: Double): Double = if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}
