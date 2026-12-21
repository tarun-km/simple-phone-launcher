package org.arena.easyhome.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import org.arena.easyhome.R
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.config.PlanItem
import org.arena.easyhome.core.config.TileConfig
import org.arena.easyhome.core.design.HomeLayout
import org.arena.easyhome.core.design.HomeLayoutSolver
import org.arena.easyhome.core.design.PlanMode
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.core.time.DayClock
import org.arena.easyhome.core.time.DayPhase
import org.arena.easyhome.data.PhotoStore
import org.arena.easyhome.ui.components.FitText
import org.arena.easyhome.ui.components.SkyArt
import org.arena.easyhome.ui.theme.LocalEasyColors

/** Everything the person sees: today, the day's plan, and a few big tiles. No menus and no scrolling. */
@Composable
fun HomeScreen(
    config: HomeConfig,
    spec: UiSpec,
    now: LocalDateTime,
    controller: HomeActions,
    photos: PhotoStore,
    onSpeakToday: (String) -> Unit,
    onCarerHold: () -> Unit,
) {
    val c = LocalEasyColors.current
    // Text sizes come from the person's profile, already large and measured to fit, so the phone's
    // own font setting is not applied a second time here. Carer screens do follow it.
    val density = LocalDensity.current
    // A tablet is read from further away (on a shelf, as a day clock), so everything grows with it.
    val smallest = LocalConfiguration.current.smallestScreenWidthDp
    val zoom = if (controller.interactive && smallest >= 600) (smallest / 440f).coerceAtMost(2.2f) else 1f
    CompositionLocalProvider(LocalDensity provides Density(density.density * zoom, 1f)) {
        Box(Modifier.fillMaxSize().background(c.canvas).deadTaps(controller.interactive, controller::onDeadTap)) {
            BoxWithConstraints(Modifier.fillMaxSize().then(if (controller.interactive) Modifier.windowInsetsPadding(WindowInsets.displayCutout) else Modifier)) {
                val tiles = config.visibleTiles(spec)
                val hasPlan = spec.showDayPlan && config.dayPlan.isNotEmpty()
                val w = maxWidth.value.toInt()
                val h = maxHeight.value.toInt()
                val tall = isTallScript()
                val layout = remember(w, h, spec, tiles.size, hasPlan, tall) { HomeLayoutSolver.solve(w, h, spec, tiles.size, hasPlan, tall) }
                val today: @Composable (Modifier) -> Unit = { m -> TodayCard(config, spec, layout.heroScale, now, onSpeakToday, onCarerHold, controller.interactive, m) }
                val plan: @Composable () -> Unit = {
                    when (layout.planMode) {
                        PlanMode.ROUTE -> DayRoute(config.dayPlan, now.toLocalTime(), config.use24h)
                        PlanMode.LINE -> PlanLine(config.dayPlan, now.toLocalTime(), config.use24h)
                        PlanMode.HIDDEN -> Unit
                    }
                }
                val pad = Modifier.fillMaxSize().padding(HomeLayoutSolver.PADDING.dp)
                if (layout.sideBySide) {
                    Row(pad, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(0.46f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(HomeLayoutSolver.SECTION_GAP.dp)) {
                            today(Modifier.weight(1f))
                            plan()
                        }
                        TileArea(layout, spec, tiles, controller, photos, Modifier.weight(0.54f))
                    }
                } else {
                    Column(
                        if (layout.scrolls) pad.verticalScroll(rememberScrollState()) else pad,
                        verticalArrangement = Arrangement.spacedBy(HomeLayoutSolver.SECTION_GAP.dp),
                    ) {
                        today(Modifier.height(layout.heroHeightDp.dp))
                        plan()
                        TileArea(layout, spec, tiles, controller, photos, Modifier)
                    }
                }
            }
            Flash(controller.flashTick)
            controller.calling?.let { CallingOverlay(it, photos, onStop = controller::cancelCall) }
        }
    }
}

/** Scripts whose lines need extra height. Read from the language in use, not the phone model. */
@Composable
fun isTallScript(): Boolean {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    return locale.language in setOf("hi", "mr", "ne", "sa", "kn", "te", "ta", "ml", "bn", "as", "gu", "pa", "or", "si", "th", "my", "km", "ur", "ar", "fa")
}

// ---------- Today ----------

data class TodayText(
    val greeting: String, val weekday: String, val phase: DayPhase, val phaseWord: String,
    val time: String, val amPm: String, val date: String, val spoken: String,
)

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
    val hello = stringResource(
        when (phase) {
            DayPhase.MORNING -> R.string.greeting_morning
            DayPhase.AFTERNOON -> R.string.greeting_afternoon
            DayPhase.EVENING -> R.string.greeting_evening
            // "Good night" is a goodbye. Someone awake at 2 am needs to know it is night, not be dismissed.
            DayPhase.NIGHT -> R.string.greeting_night
        },
    )
    val greeting = if (name.isBlank()) hello else stringResource(R.string.greeting_named, hello, name)
    val weekday = now.format(DateTimeFormatter.ofPattern("EEEE", locale))
    val time = now.format(DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm", locale))
    val amPm = if (use24h) "" else now.format(DateTimeFormatter.ofPattern("a", locale)).lowercase(locale)
    val date = now.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
    val spoken = stringResource(R.string.speak_today, weekday, phaseWord, "$time $amPm".trim(), date)
    return TodayText(greeting, weekday, phase, phaseWord, time, amPm, date, spoken)
}

/**
 * The orientation card: weekday, time, date, and a sky that matches the hour.
 * Tap: the phone says it all out loud. Press and hold for three seconds: carer settings. The bar
 * for that only appears after the first second, so everyday touches never reveal it.
 */
@Composable
fun TodayCard(
    config: HomeConfig, spec: UiSpec, scale: Float, now: LocalDateTime,
    onSpeak: (String) -> Unit, onCarerHold: () -> Unit, interactive: Boolean, modifier: Modifier = Modifier,
) {
    val c = LocalEasyColors.current
    val t = rememberTodayText(now, config.use24h, config.personName)
    val sky = c.sky(t.phase)
    var holding by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(holding) {
        if (holding) progress.animateTo(1f, tween(CARER_HOLD_MS.toInt(), easing = LinearEasing)) else progress.snapTo(0f)
    }
    val tapHint = stringResource(R.string.today_tap_hint)
    val carerHint = stringResource(R.string.carer_title)
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(sky.top, sky.bottom), Offset.Zero, Offset.Infinite))
            .then(if (c.isDark) Modifier.border(2.dp, c.outline, shape) else Modifier)
            .clearAndSetSemantics {
                contentDescription = t.spoken
                role = Role.Button
                onClick(tapHint) { onSpeak(t.spoken); true }
                customActions = listOf(CustomAccessibilityAction(carerHint) { onCarerHold(); true })
            }
            .easyGestures(
                key = t.spoken, hold = true, holdMillis = CARER_HOLD_MS,
                onPress = {}, onTap = {},
                onHoldStart = { holding = true },
                onHoldComplete = { holding = false; onCarerHold() },
                onHoldCancel = {
                    // A short press is an ordinary tap: say the day and time.
                    if (progress.value < 0.25f) onSpeak(t.spoken)
                    holding = false
                },
                enabled = interactive,
            ),
    ) {
        // Sky and the word for the part of the day, together, on the right.
        Column(
            Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 14.dp).width((112 * scale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SkyArt(DayClock.sunProgress(now.toLocalTime()), t.phase, Modifier.fillMaxWidth().height((78 * scale).dp))
            if (spec.showTimeOfDayWords) FitText(t.phaseWord, 21f * scale.coerceAtLeast(.85f), sky.ink, align = TextAlign.Center, weight = FontWeight.SemiBold)
        }
        val tall = isTallScript()
        fun line(sp: Float) = Modifier.height(HomeLayoutSolver.lineHeight(sp, tall).dp)
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = HomeLayoutSolver.HERO_PADDING.dp), verticalArrangement = Arrangement.Center) {
            val beside = Modifier.fillMaxWidth().padding(end = (112 * scale).dp)
            FitText(t.greeting, HomeLayoutSolver.GREETING_SP * scale, sky.ink, beside.then(line(HomeLayoutSolver.GREETING_SP * scale)))
            FitText(t.weekday, spec.weekdaySp * scale, sky.ink, beside.then(line(spec.weekdaySp * scale)), weight = FontWeight.SemiBold)
            Row(Modifier.height(HomeLayoutSolver.clockHeight(spec.clockSp * scale).dp), verticalAlignment = Alignment.Bottom) {
                Text(
                    t.time, color = sky.ink, maxLines = 1, softWrap = false,
                    fontSize = (spec.clockSp * scale).sp, lineHeight = (spec.clockSp * scale * 1.02f).sp, letterSpacing = (-1.5).sp,
                    fontWeight = if (c.isDark) FontWeight.Bold else FontWeight.Light,
                )
                if (t.amPm.isNotEmpty()) {
                    Text(
                        t.amPm, color = sky.ink, maxLines = 1, softWrap = false, fontSize = (spec.dateSp * scale).sp,
                        fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 8.dp, bottom = (spec.clockSp * scale * .12f).dp),
                    )
                }
            }
            FitText(t.date, spec.dateSp * scale, sky.ink, Modifier.fillMaxWidth().padding(end = 44.dp).then(line(spec.dateSp * scale)))
        }
        // The one hint that this card talks.
        Box(
            Modifier.align(Alignment.BottomEnd).padding(14.dp).size(40.dp).clip(CircleShape).background(sky.ink.copy(alpha = if (c.isDark) .16f else .1f)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = sky.ink, modifier = Modifier.size(22.dp)) }
        if (progress.value > 0.33f) {
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(((progress.value - 0.33f) / 0.67f).coerceIn(0f, 1f)).height(6.dp).background(sky.ink))
        }
    }
}

const val CARER_HOLD_MS = 3_000L

// ---------- Day plan ----------

@Composable
private fun planTime(item: PlanItem, use24h: Boolean): String {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    return LocalTime.of(item.minuteOfDay / 60, item.minuteOfDay % 60)
        .format(DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", locale)).lowercase(locale)
}

/** The day as a route, like the map in the reference design: done, now, and what is still to come. */
@Composable
fun DayRoute(plan: List<PlanItem>, now: LocalTime, use24h: Boolean) {
    val c = LocalEasyColors.current
    val current = DayClock.currentStep(plan, now)
    val start = (current - 1).coerceIn(0, (plan.size - 5).coerceAtLeast(0))
    val shown = plan.drop(start).take(5)
    val nowIndex = current - start
    val summary = planSummary(plan, now, use24h)
    Box(
        Modifier.fillMaxWidth().height(HomeLayoutSolver.ROUTE_HEIGHT.dp).clip(RoundedCornerShape(28.dp)).background(c.surface)
            .clearAndSetSemantics { contentDescription = summary },
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 10.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.fillMaxWidth().height(66.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val y = 52.dp.toPx()
                    val slot = size.width / shown.size
                    val stroke = 5.dp.toPx()
                    val from = slot / 2
                    val to = size.width - slot / 2
                    val here = if (nowIndex < 0) from else slot * nowIndex + slot / 2
                    drawLine(c.outline, Offset(from, y), Offset(to, y), stroke, StrokeCap.Round)
                    if (nowIndex > 0) drawLine(c.accent, Offset(from, y), Offset(here, y), stroke, StrokeCap.Round)
                }
                Row(Modifier.fillMaxSize()) {
                    shown.forEachIndexed { i, item ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.height(38.dp), contentAlignment = Alignment.Center) {
                                Text(item.symbol.ifBlank { "•" }, fontSize = if (i == nowIndex) 30.sp else 24.sp, color = c.ink)
                            }
                            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                Box(
                                    Modifier.size(if (i == nowIndex) 28.dp else 22.dp).clip(CircleShape).background(if (i <= nowIndex) c.accent else c.surface)
                                        .border(3.dp, if (i <= nowIndex) c.accent else c.inkMuted, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (i < nowIndex) Icon(Icons.Filled.Check, null, tint = c.surface, modifier = Modifier.size(15.dp))
                                    if (i == nowIndex) Box(Modifier.size(10.dp).clip(CircleShape).background(c.surface))
                                }
                            }
                        }
                    }
                }
            }
            NowNext(plan.getOrNull(current), DayClock.nextStep(plan, now), use24h, Modifier.padding(horizontal = 10.dp))
        }
    }
}

@Composable
private fun planSummary(plan: List<PlanItem>, now: LocalTime, use24h: Boolean): String {
    val current = plan.getOrNull(DayClock.currentStep(plan, now))
    val next = DayClock.nextStep(plan, now)
    val a = current?.let { stringResource(R.string.plan_now, it.label) } ?: ""
    val b = next?.let { stringResource(R.string.plan_next, it.label, planTime(it, use24h)) } ?: ""
    return "$a. $b".trim(' ', '.')
}

@Composable
private fun NowNext(current: PlanItem?, next: PlanItem?, use24h: Boolean, modifier: Modifier = Modifier, symbols: Boolean = false) {
    val c = LocalEasyColors.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (current != null) {
            val text = stringResource(R.string.plan_now, current.label)
            FitText(if (symbols) "${current.symbol} $text" else text, 20f, c.ink, Modifier.weight(1f), weight = FontWeight.Bold)
        }
        if (next != null) {
            val text = "${next.label} ${planTime(next, use24h)}"
            FitText(
                if (symbols) "${next.symbol} $text" else text, 18f, c.inkMuted, Modifier.weight(1f),
                align = if (current == null) TextAlign.Start else TextAlign.End,
            )
        }
    }
}

/** The same plan in one line, for smaller screens. */
@Composable
fun PlanLine(plan: List<PlanItem>, now: LocalTime, use24h: Boolean) {
    val c = LocalEasyColors.current
    val summary = planSummary(plan, now, use24h)
    Box(
        Modifier.fillMaxWidth().height(HomeLayoutSolver.LINE_HEIGHT.dp).clip(RoundedCornerShape(24.dp)).background(c.surface)
            .clearAndSetSemantics { contentDescription = summary },
        contentAlignment = Alignment.Center,
    ) {
        NowNext(plan.getOrNull(DayClock.currentStep(plan, now)), DayClock.nextStep(plan, now), use24h, Modifier.padding(horizontal = 16.dp), symbols = true)
    }
}

// ---------- Tiles ----------

@Composable
private fun TileArea(
    layout: HomeLayout, spec: UiSpec, tiles: List<TileConfig>,
    controller: HomeActions, photos: PhotoStore, modifier: Modifier,
) {
    val gap = layout.gapDp.dp
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        tiles.chunked(layout.columns).forEach { row ->
            Row(Modifier.fillMaxWidth().height(layout.tileHeightDp.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
                // An odd last tile, usually Help, takes the full width instead of leaving a hole.
                val wide = layout.columns == 1 || row.size < layout.columns
                row.forEach { tile -> HomeTile(tile, spec, wide, controller, photos, Modifier.weight(1f).fillMaxHeight()) }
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
    LaunchedEffect(tick) { alpha.animateTo(0f, tween(900)) }
    if (alpha.value > 0f) Box(Modifier.fillMaxSize().border(14.dp, c.accent.copy(alpha = alpha.value)))
}
