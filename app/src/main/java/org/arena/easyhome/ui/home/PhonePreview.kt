package org.arena.easyhome.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import java.time.LocalDate
import java.time.LocalTime
import org.arena.easyhome.R
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.profile.Activation
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.data.PhotoStore
import org.arena.easyhome.ui.theme.EasyHomeTheme

/**
 * The real home screen, drawn small. The carer sees this person's own family and names in each
 * profile, not a sketch of what it might look like. It is the same code the person uses.
 */
@Composable
fun PhonePreview(config: HomeConfig, spec: UiSpec, photos: PhotoStore, width: Dp, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val frame = width * 0.03f
    val inner = width - frame * 2
    val label = stringResource(R.string.preview_description)
    // The hear-then-tap profile is shown mid-way, with a tile waiting for its second tap.
    val actions = remember(config, spec) {
        val waiting = if (spec.activation == Activation.SPEAK_THEN_TAP) config.visibleTiles(spec).firstOrNull()?.id else null
        object : HomeActions { override val armedTile = waiting }
    }
    // A fixed morning, so previews of different profiles can be compared side by side.
    val now = remember { LocalDate.now().atTime(LocalTime.of(9, 20)) }
    Box(
        modifier.size(width, inner * (SCREEN_H / SCREEN_W) + frame * 2)
            .clip(RoundedCornerShape(width * .12f)).background(Color(0xFF1B1D21)).padding(frame)
            .clip(RoundedCornerShape(width * .095f)).clearAndSetSemantics { contentDescription = label },
    ) {
        CompositionLocalProvider(LocalDensity provides Density(density.density * (inner.value / SCREEN_W), 1f)) {
            EasyHomeTheme(spec) {
                Box(Modifier.fillMaxSize()) {
                    HomeScreen(config, spec, now, actions, photos, onSpeakToday = {}, onCarerHold = {})
                }
            }
        }
    }
}

private const val SCREEN_W = 360f
private const val SCREEN_H = 760f
