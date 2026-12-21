package org.arena.easyhome.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.delay
import org.arena.easyhome.R
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.config.PlanItem
import org.arena.easyhome.core.config.TileConfig
import org.arena.easyhome.core.config.TileKind
import org.arena.easyhome.core.profile.Activation
import org.arena.easyhome.core.profile.LayoutKind
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.core.time.DayClock
import org.arena.easyhome.core.time.DayPhase
import org.arena.easyhome.data.PhotoStore
import org.arena.easyhome.ui.components.EasyCard
import org.arena.easyhome.ui.components.IconBadge
import org.arena.easyhome.ui.components.SunMoon
import org.arena.easyhome.ui.theme.LocalEasyColors

/** Everything the person sees: today, the day's plan, and a few big tiles. No menus anywhere. */
@Composable
fun HomeScreen(
    config: HomeConfig,
    spec: UiSpec,
    now: LocalDateTime,
    controller: HomeController,
    photos: PhotoStore,
    onSpeakToday: (String) -> Unit,
    onCarerHold: () -> Unit,
) {
    val c = LocalEasyColors.current
    Box(Modifier.fillMaxSize().background(c.canvas).deadTaps(controller::onDeadTap)) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(minOf(spec.tileGapDp, 20).dp),
        ) {
            TodayCard(config, spec, now, onSpeakToday, onCarerHold)
            if (spec.showDayPlan && config.dayPlan.isNotEmpty()) {
                DayRoute(config.dayPlan, now.toLocalTime(), config.use24h)
            }
            TileArea(
                tiles = config.tiles.take(spec.maxTiles),
                spec = spec,
                controller = controller,
                photos = photos,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
        Flash(controller.flashTick)
    }
}

// ---------- Today ----------

data class TodayText(val greeting: String, val weekday: String, val phase: String, val time: String, val amPm: String, val date: String, val spoken: String)

@Composable
fun rememberTodayText(now: LocalDateTime, use24h: Boolean, name: String): TodayText {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val phase = DayClock.phase(now.toLocalTime())
    val phaseWord = stringResource(
        when (phase) {
            DayPhase.MORNING -> R.string.phase_morning
            DayPhase.AFTERNOON -> R.string.phase_afternoon
            DayPhase.EVENING -> R.string.phase_evening
            DayPhase.NIGHT -> R.string.phase_night
        },
    )
    val greetingBase = stringResource(
        when (phase) {
            DayPhase.MORNING -> R.string.greeting_morning
            DayPhase.AFTERNOON -> R.string.greeting_afternoon
            DayPhase.EVENING -> R.string.greeting_evening
            DayPhase.NIGHT -> R.string.greeting_night
        },
    )
    val greeting = if (name.isBlank()) greetingBase else stringResource(R.string.greeting_named, greetingBase, name)
    val weekday = now.format(DateTimeFormatter.ofPattern("EEEE", locale))
    val time = now.format(DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm", locale))
    val amPm = if (use24h) "" else now.format(DateTimeFormatter.ofPattern("a", locale))
    val date = now.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
    val spoken = stringResource(R.string.speak_today, weekday, phaseWord, "$time $amPm".trim(), date)
    return TodayText(greeting, weekday, phaseWord, time, amPm, date, spoken)
}

/**
 * The orientation card. Tap: the phone says the day, time and date. Press and hold for three
 * seconds: carer settings (a thin bar appears only after the first second, so it stays unnoticed).
 */
@Composable
fun TodayCard(config: HomeConfig, spec: UiSpec, now: LocalDateTime, onSpeak: (String) -> Unit, onCarerHold: () -> Unit) {
    val c = LocalEasyColors.current
    val t = rememberTodayText(now, config.use24h, config.personName)
    var holding by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(holding) {
        if (holding) progress.animateTo(1f, tween(CARER_HOLD_MS.toInt(), easing = LinearEasing)) else progress.snapTo(0f)
    }
    val tapHint = stringResource(R.string.today_tap_hint)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.verticalGradient(listOf(c.heroTop, c.heroBottom)))
            .semantics(mergeDescendants = true) {
                contentDescription = t.spoken
                role = Role.Button
                onClick(tapHint) { onSpeak(t.spoken); true }
            }
            .easyGestures(
                key = "today", hold = true, holdMillis = CARER_HOLD_MS,
                onPress = {}, onTap = {},
                onHoldStart = { holding = true },
                onHoldComplete = { holding = false; onCarerHold() },
                onHoldCancel = {
                    // A short press is a normal tap: say the day and time.
                    if (progress.value < 0.25f) onSpeak(t.spoken)
                    holding = false
                },
            )
            .padding(horizontal = 22.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t.greeting, fontSize = (spec.dateSp * 0.8f).sp, color = c.onHero, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(t.weekday, fontSize = spec.weekdaySp.sp, fontWeight = FontWeight.Medium, color = c.onHero, lineHeight = (spec.weekdaySp * 1.1f).sp)
                if (spec.showTimeOfDayWords) {
                    Text(t.phase, fontSize = spec.dateSp.sp, color = c.onHero)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(t.time, fontSize = spec.clockSp.sp, fontWeight = FontWeight.Light, color = c.onHero, lineHeight = spec.clockSp.sp)
                    if (t.amPm.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Text(t.amPm, fontSize = spec.dateSp.sp, color = c.onHero, modifier = Modifier.padding(bottom = (spec.clockSp * 0.16f).dp))
                    }
                }
                Text(t.date, fontSize = spec.dateSp.sp, color = c.onHero)
            }
            if (spec.showTimeOfDayWords) {
                SunMoon(
                    progress = DayClock.sunProgress(now.toLocalTime()),
                    description = t.phase,
                    modifier = Modifier.size(width = 104.dp, height = 84.dp),
                )
            }
        }
        if (progress.value > 0.33f) {
            Box(
                Modifier.align(Alignment.BottomStart).padding(top = 4.dp).fillMaxWidth(((progress.value - 0.33f) / 0.67f).coerceIn(0f, 1f))
                    .height(3.dp).clip(CircleShape).background(c.onHero.copy(alpha = 0.6f)),
            )
        }
    }
}

const val CARER_HOLD_MS = 3_000L

// ---------- Day plan, drawn like a route ----------

@Composable
fun DayRoute(plan: List<PlanItem>, now: LocalTime, use24h: Boolean) {
    val c = LocalEasyColors.current
    val current = DayClock.currentStep(plan, now)
    val next = DayClock.nextStep(plan, now)
    val start = (current - 1).coerceIn(0, (plan.size - 5).coerceAtLeast(0))
    val shown = plan.drop(start).take(5)
    val fmt = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", LocalConfiguration.current.locales[0] ?: Locale.getDefault())
    EasyCard(padding = 14.dp) {
        Box(Modifier.fillMaxWidth()) {
            Canvas(Modifier.fillMaxWidth().height(56.dp)) {
                val y = 34.dp.toPx() + 16.dp.toPx()
                val slot = size.width / shown.size.coerceAtLeast(1)
                drawLine(c.accent, Offset(slot / 2, y), Offset(size.width - slot / 2, y), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
            }
            Row(Modifier.fillMaxWidth()) {
                shown.forEachIndexed { i, item ->
                    val index = start + i
                    val isNow = index == current
                    val isPast = index < current
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(item.symbol.ifBlank { "•" }, fontSize = 26.sp, modifier = Modifier.height(34.dp))
                        Box(
                            Modifier.size(if (isNow) 36.dp else 32.dp).clip(CircleShape)
                                .background(if (isNow) c.accent else if (isPast) c.outline else c.badge),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("${index + 1}", color = if (isNow) c.ink else if (isPast) c.ink else c.onBadge, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
        val line = when {
            current >= 0 && (next == null || current == plan.lastIndex) -> stringResource(R.string.plan_now, plan[current].symbol, plan[current].label)
            next != null -> stringResource(R.string.plan_next, next.symbol, next.label, LocalTime.of(next.minuteOfDay / 60, next.minuteOfDay % 60).format(fmt))
            else -> ""
        }
        if (line.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(line, fontSize = 20.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ---------- Tiles ----------

@Composable
fun TileArea(tiles: List<TileConfig>, spec: UiSpec, controller: HomeController, photos: PhotoStore, modifier: Modifier) {
    val columns = if (spec.layout == LayoutKind.LIST) 1 else spec.columns.coerceAtLeast(1)
    val rows = tiles.chunked(columns)
    BoxWithConstraints(modifier) {
        val gap = spec.tileGapDp.dp
        val available = maxHeight - gap * (rows.size - 1).coerceAtLeast(0)
        val rowHeight = maxOf(spec.tileMinHeightDp.dp, if (rows.isEmpty()) 0.dp else available / rows.size)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(gap)) {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { tile ->
                        HomeTile(tile, spec, controller, photos, Modifier.weight(1f).fillMaxHeight())
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
fun HomeTile(tile: TileConfig, spec: UiSpec, controller: HomeController, photos: PhotoStore, modifier: Modifier) {
    val c = LocalEasyColors.current
    val context = LocalContext.current
    val isSos = tile.kind == TileKind.SOS
    val hold = isSos || spec.activation == Activation.HOLD
    val holdMs = if (isSos) spec.sosHoldMillis else spec.holdMillis
    val armed = controller.armedTile == tile.id
    val label = remember(tile, LocalConfiguration.current) { TileText.label(context, tile) }
    val photo by produceState<ImageBitmap?>(null, tile.photo) { value = photos.load(tile.photo) }
    val showPhoto = photo != null && spec.showPhotosInTiles && tile.kind == TileKind.CALL

    var holding by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(holding) {
        if (holding) progress.animateTo(1f, tween(holdMs.toInt(), easing = LinearEasing)) else progress.snapTo(0f)
    }
    LaunchedEffect(armed) {
        if (armed) {
            delay(spec.confirmWindowMillis)
            controller.onConfirmExpired(tile.id)
        }
    }

    val shape = RoundedCornerShape(28.dp)
    val background = if (isSos) c.danger else c.surface
    val textColor = when {
        showPhoto -> Color.White
        isSos -> c.onDanger
        else -> c.ink
    }
    val hint = when {
        armed -> stringResource(R.string.hint_tap_again)
        isSos -> stringResource(R.string.hint_hold_help)
        hold -> stringResource(R.string.hint_hold)
        else -> ""
    }
    Box(
        modifier
            .scale(if (holding) 0.97f else 1f)
            .clip(shape)
            .background(background)
            .border(if (armed) 5.dp else 1.dp, if (armed) c.accent else c.outline, shape)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                role = Role.Button
                onClick(label) { controller.onAccessibilityClick(tile); true }
            }
            .easyGestures(
                key = tile.id, hold = hold, holdMillis = holdMs,
                onPress = { controller.onPress(tile) },
                onTap = { controller.onTap(tile) },
                onHoldStart = { holding = true },
                onHoldComplete = { holding = false; controller.onHoldComplete(tile) },
                onHoldCancel = { holding = false; controller.onHoldCancelled(tile) },
            ),
    ) {
        if (showPhoto) {
            Image(photo!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color(0xE6000000))))
        }
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(contentAlignment = Alignment.Center) {
                if (isSos) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(c.onDanger), contentAlignment = Alignment.Center) {
                        Text("SOS", color = c.danger, fontWeight = FontWeight.Black, fontSize = 17.sp)
                    }
                } else {
                    IconBadge(TileText.icon(tile.kind), size = 56.dp)
                }
                if (hold && progress.value > 0f) {
                    val ring = if (isSos) c.onDanger else c.accent
                    Canvas(Modifier.size(72.dp)) {
                        drawArc(ring, -90f, 360f * progress.value, false, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
            Column {
                Text(
                    label, fontSize = spec.tileLabelSp.sp, fontWeight = FontWeight.Medium, color = textColor,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = (spec.tileLabelSp * 1.1f).sp,
                )
                if (hint.isNotEmpty()) {
                    Text(hint, fontSize = (spec.tileLabelSp * 0.6f).coerceAtLeast(16f).sp, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Screen-edge flash for people with hearing loss: every action is also seen. */
@Composable
fun Flash(tick: Int) {
    if (tick == 0) return
    val c = LocalEasyColors.current
    val alpha = remember(tick) { Animatable(1f) }
    LaunchedEffect(tick) { alpha.animateTo(0f, tween(700)) }
    if (alpha.value > 0f) {
        Box(Modifier.fillMaxSize().border(10.dp, c.accent.copy(alpha = alpha.value)))
    }
}
