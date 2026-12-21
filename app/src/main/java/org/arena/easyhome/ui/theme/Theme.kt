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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.arena.easyhome.core.design.Palette
import org.arena.easyhome.core.profile.Preset
import org.arena.easyhome.core.profile.ThemeKind
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.core.profile.UiSpecResolver

/** Compose colours built from the audited core [Palette], so what is drawn is what is checked. */
@Immutable
data class EasyColors(
    val canvas: Color,
    val surface: Color,
    val ink: Color,
    val inkMuted: Color,
    val accent: Color,
    val sun: Color,
    val moon: Color,
    val heroTop: Color,
    val heroBottom: Color,
    val onHero: Color,
    val badge: Color,
    val onBadge: Color,
    val danger: Color,
    val onDanger: Color,
    val outline: Color,
    val isDark: Boolean,
)

fun Palette.toColors(dark: Boolean) = EasyColors(
    canvas = Color(canvas), surface = Color(surface), ink = Color(ink), inkMuted = Color(inkMuted),
    accent = Color(accent), sun = Color(sun), moon = Color(moon), heroTop = Color(heroTop),
    heroBottom = Color(heroBottom), onHero = Color(onHero), badge = Color(badge), onBadge = Color(onBadge),
    danger = Color(danger), onDanger = Color(onDanger), outline = Color(outline), isDark = dark,
)

val LocalEasyColors = staticCompositionLocalOf { Palette.SOFT.toColors(false) }
val LocalUiSpec = staticCompositionLocalOf { UiSpecResolver.resolve(Preset.MEMORY) }

/** System sans-serif: it carries Devanagari, Kannada and other Indian scripts on every phone. */
private val Sans = FontFamily.SansSerif

private val EasyTypography = Typography(
    displayLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Light, fontSize = 64.sp, letterSpacing = (-1).sp),
    headlineLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 34.sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 28.sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 18.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 18.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 14.sp),
)

@Composable
fun EasyHomeTheme(spec: UiSpec, content: @Composable () -> Unit) {
    val dark = spec.theme == ThemeKind.HIGH_CONTRAST
    val c = Palette.of(spec.theme).toColors(dark)
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.badge, onPrimary = c.onBadge, background = c.canvas, onBackground = c.ink,
            surface = c.surface, onSurface = c.ink, surfaceVariant = c.surface, onSurfaceVariant = c.inkMuted,
            secondary = c.accent, outline = c.outline, error = c.danger, onError = c.onDanger,
        )
    } else {
        lightColorScheme(
            primary = c.badge, onPrimary = c.onBadge, background = c.canvas, onBackground = c.ink,
            surface = c.surface, onSurface = c.ink, surfaceVariant = c.canvas, onSurfaceVariant = c.inkMuted,
            secondary = c.accent, outline = c.outline, error = c.danger, onError = c.onDanger,
            primaryContainer = c.heroTop, onPrimaryContainer = c.onHero,
        )
    }
    MaterialTheme(colorScheme = scheme, typography = EasyTypography) {
        CompositionLocalProvider(LocalEasyColors provides c, LocalUiSpec provides spec) {
            content()
        }
    }
}

/** Carer screens always use the soft theme: the carer is not the person the profile is for. */
val CarerSpec: UiSpec = UiSpecResolver.resolve(Preset.SIMPLE)
