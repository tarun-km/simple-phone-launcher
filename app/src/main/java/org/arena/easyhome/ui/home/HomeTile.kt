package org.arena.easyhome.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import java.time.LocalTime
import kotlinx.coroutines.delay
import org.arena.easyhome.R
import org.arena.easyhome.core.config.TileConfig
import org.arena.easyhome.core.config.TileKind
import org.arena.easyhome.core.profile.Activation
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.core.time.DayClock
import org.arena.easyhome.data.PhotoStore
import org.arena.easyhome.ui.components.FitText
import org.arena.easyhome.ui.theme.LocalEasyColors

/**
 * One tile. People are their photo, Photos is the latest family photo, and each kind keeps its own
 * colour and place, so it can be recognised without reading. Holding fills the whole tile, which
 * is easier to notice than a small ring under a finger.
 */
@Composable
fun HomeTile(tile: TileConfig, spec: UiSpec, wide: Boolean, controller: HomeActions, photos: PhotoStore, modifier: Modifier) {
    val c = LocalEasyColors.current
    val context = LocalContext.current
    val isSos = tile.kind == TileKind.SOS
    val hold = isSos || spec.activation == Activation.HOLD
    val holdMs = if (isSos) spec.sosHoldMillis else spec.holdMillis
    val armed = controller.armedTile == tile.id
    // Help never fades: it must look ready at every moment.
    val otherArmed = controller.armedTile != null && !armed && !isSos
    val label = remember(tile, LocalConfiguration.current) { TileText.label(context, tile) }

    var holding by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(holding) {
        if (holding) progress.animateTo(1f, tween(holdMs.toInt(), easing = LinearEasing)) else progress.animateTo(0f, tween(180))
    }
    LaunchedEffect(armed) {
        if (armed) {
            delay(spec.confirmWindowMillis)
            controller.onConfirmExpired(tile.id)
        }
    }
    val press by animateFloatAsState(if (holding || armed) 0.97f else 1f, tween(120), label = "press")
    val fade by animateFloatAsState(if (otherArmed) 0.45f else 1f, tween(160), label = "fade")

    val hint = when {
        isSos -> stringResource(R.string.hint_hold_help)
        hold -> stringResource(R.string.hint_hold)
        else -> ""
    }
    val shape = RoundedCornerShape(30.dp)
    val background = when {
        isSos -> c.danger
        c.isDark -> c.surface
        tile.kind == TileKind.CAMERA -> Color(0xFFFFE58A)
        tile.kind == TileKind.PHOTOS -> Color(0xFFD9E9F2)
        tile.kind == TileKind.CALL -> Color(0xFFFFD9C4)
        else -> c.surface
    }
    Box(
        modifier
            .graphicsLayer { scaleX = press; scaleY = press; alpha = fade }
            .clip(shape)
            .background(background)
            .then(
                when {
                    armed -> Modifier.border(6.dp, c.accent, shape)
                    c.isDark && !isSos -> Modifier.border(2.dp, c.inkMuted, shape)
                    else -> Modifier
                },
            )
            .clearAndSetSemantics {
                contentDescription = if (tile.kind == TileKind.CALL) TileText.spoken(context, tile) else label
                role = Role.Button
                onClick(label) { controller.onAccessibilityClick(tile); true }
            }
            .easyGestures(
                key = tile, hold = hold, holdMillis = holdMs,
                onPress = { controller.onPress(tile) },
                onTap = { controller.onTap(tile) },
                onHoldStart = { holding = true },
                onHoldComplete = { holding = false; controller.onHoldComplete(tile) },
                onHoldCancel = { holding = false; controller.onHoldCancelled(tile) },
                enabled = controller.interactive,
            ),
    ) {
        // Help keeps its words readable while the fill rises behind them.
        if (isSos) HoldFill(progress.value, wide, Color.Black.copy(alpha = .38f))
        when (tile.kind) {
            TileKind.CALL -> {
                val photo by produceState<ImageBitmap?>(null, tile.photo) { value = photos.load(tile.photo) }
                PictureTile(photo.takeIf { spec.showPhotosInTiles }, label, hint, spec, wide, if (armed && !wide) null else Icons.Filled.Call, c.accent, if (c.isDark) Color.Black else Color.White) {
                    Monogram(label, it)
                }
            }
            TileKind.PHOTOS -> {
                val album by photos.album.collectAsState()
                val latest by produceState<ImageBitmap?>(null, album) { value = album.lastOrNull()?.let { photos.load(it) } }
                PictureTile(latest, label, hint, spec, wide, if (latest != null && (wide || !armed)) TileText.icon(tile.kind) else null, c.badge, c.onBadge) {
                    BigIcon(TileText.icon(tile.kind), it)
                }
            }
            TileKind.CAMERA -> PictureTile(null, label, hint, spec, wide, null, c.badge, c.onBadge) { BigIcon(TileText.icon(tile.kind), it) }
            TileKind.APP -> {
                val icon = remember(tile.packageName) {
                    try {
                        context.packageManager.getApplicationIcon(tile.packageName).toBitmap(192, 192).asImageBitmap()
                    } catch (e: Exception) {
                        null
                    }
                }
                PictureTile(null, label, hint, spec, wide, null, c.badge, c.onBadge) { size ->
                    if (icon != null) Image(icon, null, Modifier.size(size).clip(RoundedCornerShape(size * .24f))) else BigIcon(TileText.icon(tile.kind), size)
                }
            }
            TileKind.SOS -> SosTile(label, hint, spec, wide)
        }
        if (!isSos) HoldFill(progress.value, wide, c.accent.copy(alpha = .62f))
        if (armed) {
            Row(
                Modifier.align(if (wide) Alignment.CenterEnd else Alignment.TopCenter).padding(14.dp).clip(CircleShape).background(c.badge)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = c.onBadge, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                FitText(stringResource(R.string.hint_tap_again), 18f, c.onBadge, weight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BoxScope.HoldFill(progress: Float, wide: Boolean, color: Color) {
    if (progress <= 0f) return
    Box(
        Modifier.align(if (wide) Alignment.CenterStart else Alignment.BottomCenter)
            .then(if (wide) Modifier.fillMaxHeight().fillMaxWidth(progress) else Modifier.fillMaxWidth().fillMaxHeight(progress))
            .background(color),
    )
}

/** A photo that fills the tile (or a big picture when there is none), the name below, and a round action badge. */
@Composable
private fun PictureTile(
    photo: ImageBitmap?, label: String, hint: String, spec: UiSpec, wide: Boolean,
    badge: ImageVector?, badgeColor: Color, badgeTint: Color, fallback: @Composable (Dp) -> Unit,
) {
    val c = LocalEasyColors.current
    val size = spec.tileLabelSp.toFloat()
    if (wide) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (photo != null) Image(photo, null, Modifier.size(78.dp).clip(CircleShape), contentScale = ContentScale.Crop) else fallback(70.dp)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                FitText(label, size, c.ink, weight = FontWeight.Bold)
                if (hint.isNotEmpty()) FitText(hint, 19f, c.ink)
            }
            if (badge != null) RoundBadge(badge, badgeColor, badgeTint, 58.dp)
        }
        return
    }
    Box(Modifier.fillMaxSize()) {
        if (photo != null) {
            Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, -0.45f))
            // Only behind the name: a fade that covers the face defeats the point of the photo.
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(if (hint.isEmpty()) 84.dp else 106.dp)
                    .background(Brush.verticalGradient(0f to Color.Transparent, .5f to Color(0xA6101114), 1f to Color(0xEB101114))),
            )
        } else {
            Box(Modifier.padding(16.dp)) { fallback(64.dp) }
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 14.dp, bottom = 12.dp)) {
            val ink = if (photo != null) Color.White else c.ink
            FitText(label, size, ink, weight = FontWeight.Bold)
            if (hint.isNotEmpty()) FitText(hint, 18f, ink)
        }
        // Top corner, so the name has the whole width: long names and longer languages stay large.
        if (badge != null) Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) { RoundBadge(badge, badgeColor, badgeTint, 46.dp) }
    }
}

@Composable
private fun SosTile(label: String, hint: String, spec: UiSpec, wide: Boolean) {
    val c = LocalEasyColors.current
    val size = spec.tileLabelSp.toFloat()
    val mark: @Composable (Dp) -> Unit = { d ->
        Box(Modifier.size(d).clip(CircleShape).background(c.onDanger), contentAlignment = Alignment.Center) {
            FitText("SOS", d.value * .34f, c.danger, weight = FontWeight.Bold, align = TextAlign.Center)
        }
    }
    if (wide) {
        Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            mark(74.dp)
            Column(Modifier.padding(start = 18.dp)) {
                FitText(label, size * 1.1f, c.onDanger, weight = FontWeight.Bold)
                FitText(hint, 20f, c.onDanger)
            }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            mark(68.dp)
            Column {
                FitText(label, size, c.onDanger, weight = FontWeight.Bold)
                FitText(hint, 18f, c.onDanger)
            }
        }
    }
}

@Composable
fun RoundBadge(icon: ImageVector, background: Color, tint: Color, size: Dp) {
    Box(Modifier.size(size).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * .54f))
    }
}

@Composable
private fun BigIcon(icon: ImageVector, size: Dp) {
    val c = LocalEasyColors.current
    RoundBadge(icon, c.badge, c.onBadge, size)
}

/** For someone without a photo yet: their first letter, not an anonymous silhouette. */
@Composable
fun Monogram(name: String, size: Dp) {
    val c = LocalEasyColors.current
    Box(Modifier.size(size).clip(CircleShape).background(c.badge), contentAlignment = Alignment.Center) {
        FitText(name.trim().take(1).uppercase(), size.value * .5f, c.onBadge, weight = FontWeight.Bold, align = TextAlign.Center)
    }
}

/**
 * Two calm seconds between the tap and the dialler: who is being called, large, with one way out.
 * It turns a wrong tap into nothing at all instead of an awkward call.
 */
@Composable
fun CallingOverlay(tile: TileConfig, photos: PhotoStore, onStop: () -> Unit) {
    val c = LocalEasyColors.current
    val context = LocalContext.current
    val sky = c.sky(DayClock.phase(LocalTime.now()))
    val label = TileText.label(context, tile)
    val photo by produceState<ImageBitmap?>(null, tile.photo) { value = photos.load(tile.photo) }
    val pulse by rememberInfiniteTransition(label = "ring").animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "ring")
    val title = stringResource(R.string.speak_calling, label)
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(sky.top, sky.bottom))).easyGestures(
            key = tile.id, hold = false, holdMillis = 0, onPress = {}, onTap = {}, onHoldStart = {}, onHoldComplete = {}, onHoldCancel = {},
        ).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.weight(1f, fill = false).size(300.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                for (k in 0..1) {
                    val t = (pulse + k * .5f) % 1f
                    drawCircle(c.accent.copy(alpha = (1f - t) * .5f), radius = size.minDimension * (.32f + .18f * t))
                }
            }
            val p = photo
            if (p != null) Image(p, null, Modifier.size(200.dp).clip(CircleShape).border(6.dp, Color.White, CircleShape), contentScale = ContentScale.Crop)
            else Monogram(label, 200.dp)
        }
        Column(
            Modifier.clearAndSetSemantics { liveRegion = LiveRegionMode.Assertive; contentDescription = title },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FitText(stringResource(R.string.calling_word), 26f, sky.ink, Modifier.fillMaxWidth(), align = TextAlign.Center)
            FitText(label, 52f, sky.ink, Modifier.fillMaxWidth(), weight = FontWeight.Bold, align = TextAlign.Center)
        }
        Spacer(Modifier.height(32.dp))
        val stop = stringResource(R.string.calling_stop)
        Row(
            Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(48.dp)).background(c.danger)
                .clearAndSetSemantics { contentDescription = stop; role = Role.Button; onClick(stop) { onStop(); true } }
                .easyGestures(key = "stop", hold = false, holdMillis = 0, onPress = {}, onTap = onStop, onHoldStart = {}, onHoldComplete = {}, onHoldCancel = {}),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.CallEnd, null, tint = c.onDanger, modifier = Modifier.size(38.dp))
            Spacer(Modifier.width(14.dp))
            FitText(stop, 30f, c.onDanger, weight = FontWeight.Bold)
        }
    }
}
