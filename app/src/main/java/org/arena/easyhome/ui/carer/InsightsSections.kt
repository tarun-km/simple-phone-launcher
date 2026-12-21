package org.arena.easyhome.ui.carer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import org.arena.easyhome.MainActivity
import org.arena.easyhome.R
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.config.TrialConfig
import org.arena.easyhome.core.design.DesignAudit
import org.arena.easyhome.core.design.HomeLayoutSolver
import org.arena.easyhome.core.design.Level
import org.arena.easyhome.core.design.Palette
import org.arena.easyhome.core.design.Rule
import org.arena.easyhome.core.metrics.Event
import org.arena.easyhome.core.metrics.InsightsCalculator
import org.arena.easyhome.core.metrics.LayoutTrial
import org.arena.easyhome.core.profile.Activation
import org.arena.easyhome.core.profile.LayoutKind
import org.arena.easyhome.core.profile.SpecOverrides
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.ui.components.BarChart
import org.arena.easyhome.ui.components.BigNumber
import org.arena.easyhome.ui.components.CardHeader
import org.arena.easyhome.ui.components.Chip
import org.arena.easyhome.ui.components.EasyCard
import org.arena.easyhome.ui.components.HeroCard
import org.arena.easyhome.ui.components.PictogramRow
import org.arena.easyhome.ui.components.Pie
import org.arena.easyhome.ui.home.TileText
import org.arena.easyhome.ui.home.isTallScript
import org.arena.easyhome.ui.theme.LocalEasyColors

/** On-phone usage numbers for the carer, mapped to the product's success measures. */
@Composable
fun InsightsSection(activity: MainActivity, config: HomeConfig, onBack: () -> Unit) {
    val c = LocalEasyColors.current
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    var days by remember { mutableIntStateOf(7) }
    var refresh by remember { mutableIntStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }
    val events by produceState<List<Event>?>(null, refresh) { value = activity.graph.events.readAll() }
    val today = LocalDate.now()
    val ins = remember(events, days) { events?.let { InsightsCalculator.compute(it, today, ZoneId.systemDefault(), days) } }
    val labels = remember(config.tiles) { config.tiles.associate { it.id to TileText.label(context, it) } }

    CarerScaffold(stringResource(R.string.section_insights), onBack = onBack) {
        Explain(stringResource(R.string.insights_explain))
        ChoiceRow(null, listOf(7 to stringResource(R.string.days_7), 30 to stringResource(R.string.days_30)), days) { days = it }
        if (ins == null) {
            Text(stringResource(R.string.loading))
            return@CarerScaffold
        }

        EasyCard {
            CardHeader(Icons.Filled.Call, stringResource(R.string.insights_calls))
            Spacer(Modifier.height(8.dp))
            BigNumber("${ins.calls}", stringResource(R.string.unit_calls))
            val dayFmt = DateTimeFormatter.ofPattern(if (days <= 7) "EEE" else "d", locale)
            BarChart(
                values = ins.callsByDay.map { it.count },
                highlight = ins.callsByDay.lastIndex,
                labels = ins.callsByDay.mapIndexed { i, d -> if (days <= 7 || i % 5 == 4 || i == ins.callsByDay.lastIndex) d.date.format(dayFmt) else "" },
            )
        }

        EasyCard {
            CardHeader(Icons.Filled.Timer, stringResource(R.string.insights_time_to_call))
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val median = ins.medianTimeToCallMs
                    BigNumber(median?.let { "${(it / 1000.0).roundToInt()}" } ?: "–", stringResource(R.string.unit_seconds))
                    val under = ins.callsUnderMinute
                    Explain(
                        if (under == null) stringResource(R.string.insights_no_calls)
                        else stringResource(R.string.insights_under_minute, (under * 100).roundToInt()),
                    )
                }
                Pie(ins.callsUnderMinute?.toFloat() ?: 0f, Modifier.size(96.dp))
            }
            Explain(stringResource(R.string.insights_goal_call))
        }

        EasyCard {
            CardHeader(Icons.Filled.TouchApp, stringResource(R.string.insights_mis_taps))
            Spacer(Modifier.height(8.dp))
            val rate = ins.misTapRate
            BigNumber(rate?.let { "${(it * 100).roundToInt()}" } ?: "–", "%")
            PictogramRow(10, highlighted = rate?.let { (it * 10).roundToInt() } ?: 0, icon = Icons.Filled.TouchApp)
            Explain(stringResource(R.string.insights_mis_taps_explain, ins.misTaps))
        }

        EasyCard {
            CardHeader(Icons.Filled.Home, stringResource(R.string.insights_exits))
            Spacer(Modifier.height(8.dp))
            Row {
                Column(Modifier.weight(1f)) {
                    BigNumber("${ins.exitsUnplanned}", "", size = 48.sp)
                    Explain(stringResource(R.string.insights_exits_unplanned))
                }
                Column(Modifier.weight(1f)) {
                    BigNumber("${ins.exitsBlocked}", "", size = 48.sp)
                    Explain(stringResource(R.string.insights_exits_blocked))
                }
            }
            Explain(stringResource(R.string.insights_goal_exits))
        }

        if (ins.tileOpens.isNotEmpty()) {
            EasyCard {
                CardHeader(Icons.Filled.Star, stringResource(R.string.insights_most_used))
                Spacer(Modifier.height(8.dp))
                val max = ins.tileOpens.first().second.coerceAtLeast(1)
                ins.tileOpens.take(6).forEach { (id, n) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(labels[id] ?: id, style = MaterialTheme.typography.titleMedium, color = c.ink, modifier = Modifier.width(120.dp))
                        Box(Modifier.weight(1f).height(14.dp)) {
                            Box(Modifier.fillMaxWidth(n.toFloat() / max).height(14.dp).clip(RoundedCornerShape(7.dp)).background(c.accent))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("$n", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    }
                }
            }
        }

        EasyCard {
            CardHeader(Icons.Filled.Schedule, stringResource(R.string.insights_hours))
            Spacer(Modifier.height(8.dp))
            val peak = ins.activeHours.indices.maxByOrNull { ins.activeHours[it] } ?: 0
            BarChart(ins.activeHours, highlight = if (ins.activeHours[peak] > 0) peak else -1, labels = (0 until 24).map { if (it % 6 == 0) "$it" else "" }, height = 80.dp)
        }

        EasyCard {
            CardHeader(Icons.Filled.Shield, stringResource(R.string.insights_other))
            Spacer(Modifier.height(4.dp))
            Explain(stringResource(R.string.insights_stopped, ins.callsStopped))
            Explain(stringResource(R.string.insights_sos, ins.sos))
            Explain(stringResource(R.string.insights_pin_fails, ins.carerFailures))
            Explain(stringResource(R.string.insights_photos, ins.photoViews))
            ins.lastSetupMs?.let { Explain(stringResource(R.string.insights_setup_time, (it / 60_000.0).roundToInt().coerceAtLeast(1))) }
        }

        Explain(stringResource(R.string.insights_privacy))
        SecondaryButton(stringResource(R.string.insights_clear)) { confirmClear = true }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.insights_clear)) },
            text = { Text(stringResource(R.string.insights_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    activity.graph.events.clear()
                    confirmClear = false
                    refresh++
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun ruleTitle(rule: Rule): String = stringResource(
    when (rule) {
        Rule.CHOICES -> R.string.rule_choices
        Rule.FITS_SCREEN -> R.string.rule_fits
        Rule.TARGET_SIZE -> R.string.rule_target_size
        Rule.TARGET_SPACING -> R.string.rule_target_spacing
        Rule.LABEL_TEXT -> R.string.rule_label_text
        Rule.CLOCK_TEXT -> R.string.rule_clock_text
        Rule.TEXT_CONTRAST -> R.string.rule_text_contrast
        Rule.MUTED_CONTRAST -> R.string.rule_muted_contrast
        Rule.NONTEXT_CONTRAST -> R.string.rule_nontext_contrast
        Rule.DANGER_CONTRAST -> R.string.rule_danger_contrast
        Rule.VOICE_LABELS -> R.string.rule_voice_labels
        Rule.SOS_GUARD -> R.string.rule_sos_guard
        Rule.DOUBLE_ACTION_GUARD -> R.string.rule_double_action
        Rule.HOLD_LENGTH -> R.string.rule_hold_length
        Rule.CONFIRM_WINDOW -> R.string.rule_confirm_window
        Rule.ORIENTATION -> R.string.rule_orientation
    },
)

@Composable
private fun ruleWhy(rule: Rule): String = stringResource(
    when (rule) {
        Rule.CHOICES -> R.string.rule_choices_why
        Rule.FITS_SCREEN -> R.string.rule_fits_why
        Rule.TARGET_SIZE -> R.string.rule_target_size_why
        Rule.TARGET_SPACING -> R.string.rule_target_spacing_why
        Rule.LABEL_TEXT -> R.string.rule_label_text_why
        Rule.CLOCK_TEXT -> R.string.rule_clock_text_why
        Rule.TEXT_CONTRAST -> R.string.rule_text_contrast_why
        Rule.MUTED_CONTRAST -> R.string.rule_muted_contrast_why
        Rule.NONTEXT_CONTRAST -> R.string.rule_nontext_contrast_why
        Rule.DANGER_CONTRAST -> R.string.rule_danger_contrast_why
        Rule.VOICE_LABELS -> R.string.rule_voice_labels_why
        Rule.SOS_GUARD -> R.string.rule_sos_guard_why
        Rule.DOUBLE_ACTION_GUARD -> R.string.rule_double_action_why
        Rule.HOLD_LENGTH -> R.string.rule_hold_length_why
        Rule.CONFIRM_WINDOW -> R.string.rule_confirm_window_why
        Rule.ORIENTATION -> R.string.rule_orientation_why
    },
)

private fun fmt(v: Double): String = if (v == v.roundToInt().toDouble()) "${v.roundToInt()}" else String.format(Locale.ROOT, "%.1f", v)

/** Every measurable design rule, scored live for this person's profile. */
@Composable
fun DesignSection(config: HomeConfig, spec: UiSpec, onBack: () -> Unit) {
    val c = LocalEasyColors.current
    val window = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current.density
    val tall = isTallScript()
    val report = remember(spec, config, window) {
        val n = config.visibleTiles(spec).size
        val layout = HomeLayoutSolver.solve((window.width / density).toInt(), (window.height / density).toInt(), spec, n, spec.showDayPlan && config.dayPlan.isNotEmpty(), tall)
        DesignAudit.audit(spec, Palette.of(spec.theme), config.needs, n, layout)
    }
    CarerScaffold(stringResource(R.string.section_design), onBack = onBack) {
        HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BigNumber("${report.score}", stringResource(R.string.design_score_unit), color = c.ink)
                    Text(stringResource(R.string.design_counts, report.passed, report.warned, report.failed), color = c.ink, style = MaterialTheme.typography.titleMedium)
                }
                Pie(report.score / 100f, Modifier.size(96.dp))
            }
        }
        Explain(stringResource(R.string.design_explain))
        report.findings.forEach { f ->
            CarerCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val (bg, fg, text) = when (f.level) {
                        Level.PASS -> Triple(c.accent, Color.White, stringResource(R.string.level_pass))
                        Level.WARN -> Triple(c.sun, c.ink, stringResource(R.string.level_warn))
                        Level.FAIL -> Triple(c.danger, c.onDanger, stringResource(R.string.level_fail))
                    }
                    Chip(text, bg, fg)
                    Spacer(Modifier.width(10.dp))
                    Text(ruleTitle(f.rule), style = MaterialTheme.typography.titleMedium, color = c.ink)
                }
                Explain(ruleWhy(f.rule))
                if (f.rule.unit.isNotEmpty()) {
                    Text(
                        stringResource(R.string.design_measured, "${fmt(f.measured)} ${f.rule.unit}", "${fmt(f.target)} ${f.rule.unit}"),
                        style = MaterialTheme.typography.bodyLarge, color = c.ink,
                    )
                }
            }
        }
    }
}

@Composable
fun describe(o: SpecOverrides): String {
    if (o.isEmpty) return stringResource(R.string.trial_current_layout)
    val parts = buildList {
        o.layout?.let { add(stringResource(if (it == LayoutKind.LIST) R.string.layout_list else R.string.layout_grid)) }
        o.maxTiles?.let { add(stringResource(R.string.trial_tiles_n, it)) }
        o.activation?.let {
            add(
                stringResource(
                    when (it) {
                        Activation.TAP -> R.string.activation_tap
                        Activation.SPEAK_THEN_TAP -> R.string.activation_speak
                        Activation.HOLD -> R.string.activation_hold
                    },
                ),
            )
        }
    }
    return parts.joinToString(" · ")
}

/** Carer-run A/B: two layouts on alternate days, judged on this person's own calls and slips. */
@Composable
fun TrialSection(activity: MainActivity, config: HomeConfig, onBack: () -> Unit) {
    val c = LocalEasyColors.current
    val todayEpoch = LocalDate.now().toEpochDay()
    val update = { t: (HomeConfig) -> HomeConfig -> activity.graph.config.update(t) }
    val trial = config.trial
    CarerScaffold(stringResource(R.string.section_trial), onBack = onBack) {
        Explain(stringResource(R.string.trial_explain))
        if (trial == null) {
            var layout by remember { mutableStateOf<LayoutKind?>(LayoutKind.LIST) }
            var tiles by remember { mutableStateOf<Int?>(null) }
            var activation by remember { mutableStateOf<Activation?>(null) }
            var length by remember { mutableIntStateOf(14) }
            CarerCard {
                CardTitle(stringResource(R.string.trial_b_title))
                ChoiceRow(stringResource(R.string.custom_layout), listOf(null to stringResource(R.string.trial_same), LayoutKind.GRID to stringResource(R.string.layout_grid), LayoutKind.LIST to stringResource(R.string.layout_list)), layout) { layout = it }
                ChoiceRow(stringResource(R.string.custom_tiles), listOf(null to stringResource(R.string.trial_same), 2 to "2", 3 to "3", 4 to "4"), tiles) { tiles = it }
                ChoiceRow(
                    stringResource(R.string.custom_activation),
                    listOf(null to stringResource(R.string.trial_same), Activation.TAP to stringResource(R.string.activation_tap), Activation.SPEAK_THEN_TAP to stringResource(R.string.activation_speak), Activation.HOLD to stringResource(R.string.activation_hold)),
                    activation,
                ) { activation = it }
                ChoiceRow(stringResource(R.string.trial_length), listOf(14 to stringResource(R.string.days_14), 28 to stringResource(R.string.days_28)), length) { length = it }
                val b = SpecOverrides(layout, tiles, activation)
                PrimaryButton(stringResource(R.string.trial_start), Modifier.fillMaxWidth(), enabled = !b.isEmpty, icon = Icons.Filled.Science) {
                    update { it.copy(trial = TrialConfig(startEpochDay = todayEpoch, days = length, a = SpecOverrides(), b = b)) }
                }
            }
        } else {
            val events by produceState<List<Event>?>(null, trial) { value = activity.graph.events.readAll() }
            val result = remember(events, trial) { events?.let { LayoutTrial.evaluate(it, trial, ZoneId.systemDefault()) } }
            val todayArm = LayoutTrial.variantOn(trial, todayEpoch)
            HeroCard {
                BigNumber("${LayoutTrial.dayOf(trial, todayEpoch)}", stringResource(R.string.trial_of_days, trial.days), color = c.ink)
                Text(
                    if (todayArm != null) stringResource(R.string.trial_today, todayArm) else stringResource(R.string.trial_finished),
                    color = c.ink, style = MaterialTheme.typography.titleMedium,
                )
            }
            if (result != null) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(result.a to trial.a, result.b to trial.b).forEach { (arm, o) ->
                        val wins = result.enoughData && (result.fasterArm == arm.variant || result.steadierArm == arm.variant)
                        Column(
                            Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(28.dp)).background(c.surface)
                                .then(if (wins) Modifier.border(4.dp, c.accent, RoundedCornerShape(28.dp)) else Modifier).padding(16.dp),
                        ) {
                            Text(stringResource(R.string.trial_layout_name, arm.variant), style = MaterialTheme.typography.titleLarge, color = c.ink)
                            Text(describe(o), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                            Spacer(Modifier.height(10.dp))
                            BigNumber(arm.medianTimeToCallMs?.let { "${(it / 1000.0).roundToInt()}" } ?: "–", stringResource(R.string.unit_seconds), size = 44.sp)
                            Text(stringResource(R.string.trial_median), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                            Spacer(Modifier.height(8.dp))
                            BigNumber(arm.misTapRate?.let { "${(it * 100).roundToInt()}" } ?: "–", "%", size = 44.sp)
                            Text(stringResource(R.string.trial_mistaps), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.trial_calls, arm.calls), style = MaterialTheme.typography.titleSmall, color = c.ink)
                        }
                    }
                }
                CarerCard {
                    if (!result.enoughData) {
                        Explain(stringResource(R.string.trial_not_enough, LayoutTrial.MIN_CALLS_PER_ARM, LayoutTrial.MIN_DAYS_PER_ARM))
                    } else {
                        result.fasterArm?.let { Text(stringResource(R.string.trial_faster, it), style = MaterialTheme.typography.titleMedium, color = c.ink) }
                        result.steadierArm?.let { Text(stringResource(R.string.trial_steadier, it), style = MaterialTheme.typography.titleMedium, color = c.ink) }
                        if (result.fasterArm == null && result.steadierArm == null) Explain(stringResource(R.string.trial_tie))
                    }
                    Explain(stringResource(R.string.trial_caveat))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(stringResource(R.string.trial_keep, "A"), Modifier.weight(1f)) {
                    update { it.copy(custom = it.custom.mergedWith(trial.a), trial = null) }
                }
                SecondaryButton(stringResource(R.string.trial_keep, "B"), Modifier.weight(1f)) {
                    update { it.copy(custom = it.custom.mergedWith(trial.b), trial = null) }
                }
            }
            SecondaryButton(stringResource(R.string.trial_stop), Modifier.fillMaxWidth()) { update { it.copy(trial = null) } }
        }
    }
}
