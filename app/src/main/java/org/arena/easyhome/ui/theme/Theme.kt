package org.arena.easyhome.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.arena.easyhome.R
import org.arena.easyhome.core.design.Palette
import org.arena.easyhome.core.profile.Preset
import org.arena.easyhome.core.profile.ThemeKind
import org.arena.easyhome.core.profile.TypefaceKind
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.core.profile.UiSpecResolver
import org.arena.easyhome.core.time.DayPhase

@Immutable
data class SkyColors(val top: Color, val bottom: Color, val ink: Color)

/** Compose colours built from the audited core [Palette], so what is drawn is what is checked. */
@Immutable
data class EasyColors(val palette: Palette, val isDark: Boolean) {
    val canvas = Color(palette.canvas)
    val surface = Color(palette.surface)
    val ink = Color(palette.ink)
    val inkMuted = Color(palette.inkMuted)
    val accent = Color(palette.accent)
    val sun = Color(palette.sun)
    val moon = Color(palette.moon)
    val badge = Color(palette.badge)
    val onBadge = Color(palette.onBadge)
    val danger = Color(palette.danger)
    val onDanger = Color(palette.onDanger)
    val outline = Color(palette.outline)

    fun sky(phase: DayPhase): SkyColors = palette.sky(phase).let { SkyColors(Color(it.top), Color(it.bottom), Color(it.ink)) }
}

val LocalEasyColors = staticCompositionLocalOf { EasyColors(Palette.SOFT, false) }
val LocalUiSpec = staticCompositionLocalOf { UiSpecResolver.resolve(Preset.MEMORY) }

@OptIn(ExperimentalTextApi::class)
private fun urbanist(weight: FontWeight) =
    Font(R.font.urbanist, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

/** From the reference design. Scripts it lacks (Devanagari, Kannada) fall back to the phone's own Noto fonts. */
val Urbanist = FontFamily(
    urbanist(FontWeight.Light), urbanist(FontWeight.Normal), urbanist(FontWeight.Medium),
    urbanist(FontWeight.SemiBold), urbanist(FontWeight.Bold),
)

/** Drawn by the Braille Institute so similar letters (I l 1, 0 O) cannot be confused. Used for low vision. */
val Hyperlegible = FontFamily(Font(R.font.atkinson_regular, FontWeight.Normal), Font(R.font.atkinson_bold, FontWeight.Bold))

private fun type(family: FontFamily): Typography {
    fun s(size: Int, weight: FontWeight, line: Float = 1.25f, spacing: TextUnit = 0.em) =
        TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = (size * line).sp, letterSpacing = spacing)
    return Typography(
        displayLarge = s(64, FontWeight.Light, 1.05f, (-0.02).em),
        headlineLarge = s(36, FontWeight.Medium, 1.15f, (-0.01).em),
        headlineMedium = s(28, FontWeight.Medium, 1.2f, (-0.01).em),
        headlineSmall = s(24, FontWeight.Medium, 1.2f),
        titleLarge = s(21, FontWeight.SemiBold),
        titleMedium = s(18, FontWeight.SemiBold),
        titleSmall = s(16, FontWeight.SemiBold),
        bodyLarge = s(18, FontWeight.Medium, 1.4f),
        bodyMedium = s(16, FontWeight.Medium, 1.4f),
        bodySmall = s(14, FontWeight.Medium, 1.4f),
        labelLarge = s(17, FontWeight.SemiBold),
        labelMedium = s(14, FontWeight.SemiBold),
        labelSmall = s(13, FontWeight.SemiBold),
    )
}

@Composable
fun EasyHomeTheme(spec: UiSpec, content: @Composable () -> Unit) {
    val dark = spec.theme == ThemeKind.HIGH_CONTRAST
    val c = EasyColors(Palette.of(spec.theme), dark)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = c.badge, onPrimary = c.onBadge, background = c.canvas, onBackground = c.ink,
        surface = c.surface, onSurface = c.ink, surfaceVariant = c.canvas, onSurfaceVariant = c.inkMuted,
        surfaceContainer = c.surface, surfaceContainerHigh = c.surface, surfaceContainerHighest = c.outline,
        secondary = c.accent, outline = c.outline, outlineVariant = c.outline, error = c.danger, onError = c.onDanger,
    )
    MaterialTheme(colorScheme = scheme, typography = type(if (spec.typeface == TypefaceKind.HYPERLEGIBLE) Hyperlegible else Urbanist)) {
        CompositionLocalProvider(LocalEasyColors provides c, LocalUiSpec provides spec, content = content)
    }
}

/** Carer screens always use the soft theme: the carer is not the person the profile is for. */
val CarerSpec: UiSpec = UiSpecResolver.resolve(Preset.SIMPLE)
