package org.arena.easyhome.ui.carer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.arena.easyhome.MainActivity
import org.arena.easyhome.R
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.design.DesignAudit
import org.arena.easyhome.core.design.Palette
import org.arena.easyhome.core.metrics.EventType
import org.arena.easyhome.core.profile.Activation
import org.arena.easyhome.core.profile.LayoutKind
import org.arena.easyhome.core.profile.Preset
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.core.profile.UiSpecResolver
import org.arena.easyhome.data.PinCheck
import org.arena.easyhome.platform.Intents
import org.arena.easyhome.platform.VoiceStatus
import org.arena.easyhome.ui.CarerSection
import org.arena.easyhome.ui.Screen
import org.arena.easyhome.ui.components.BigNumber
import org.arena.easyhome.ui.components.EasyCard
import org.arena.easyhome.ui.components.HeroCard
import org.arena.easyhome.ui.theme.LocalEasyColors

@Composable
fun CarerScreen(activity: MainActivity, config: HomeConfig, spec: UiSpec, section: CarerSection) {
    val back = { activity.go(Screen.Carer(CarerSection.MENU)) }
    when (section) {
        CarerSection.MENU -> CarerMenu(activity, config, spec)
        CarerSection.PROFILE -> ProfileSection(activity, config, back)
        CarerSection.TILES -> TilesSection(activity, config, spec, back)
        CarerSection.SOS -> SosSection(activity, config, back)
        CarerSection.PLAN -> PlanSection(activity, config, back)
        CarerSection.ALBUM -> AlbumSection(activity, back)
        CarerSection.INSIGHTS -> InsightsSection(activity, config, back)
        CarerSection.DESIGN -> DesignSection(config, spec, back)
        CarerSection.TRIAL -> TrialSection(activity, config, back)
        CarerSection.SHARE -> ShareSection(activity, config, back)
        CarerSection.SAFETY -> SafetySection(activity, config, back)
        CarerSection.LANGUAGE -> LanguageSection(activity, config, back)
    }
}

@Composable
private fun CarerMenu(activity: MainActivity, config: HomeConfig, spec: UiSpec) {
    val c = LocalEasyColors.current
    val report = remember(spec, config.tiles) {
        DesignAudit.audit(spec, Palette.of(spec.theme), config.needs, config.visibleTiles(spec).size)
    }
    val open = { s: CarerSection -> activity.go(Screen.Carer(s)) }
    CarerScaffold(stringResource(R.string.carer_title), onBack = { activity.go(Screen.Home) }) {
        HeroCard {
            Text(config.personName.ifBlank { stringResource(R.string.carer_unnamed) }, style = MaterialTheme.typography.headlineLarge, color = c.ink)
            Text(presetName(config.preset), style = MaterialTheme.typography.titleMedium, color = c.ink)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                BigNumber("${report.score}", stringResource(R.string.design_score_unit), color = c.ink)
                Spacer(Modifier.weight(1f))
                PrimaryButton(stringResource(R.string.carer_done)) { activity.go(Screen.Home) }
            }
        }
        val items = listOf(
            Triple(CarerSection.PROFILE, Icons.Filled.Accessibility, R.string.section_profile) to R.string.section_profile_detail,
            Triple(CarerSection.TILES, Icons.Filled.Apps, R.string.section_tiles) to R.string.section_tiles_detail,
            Triple(CarerSection.SOS, Icons.Filled.Warning, R.string.section_sos) to R.string.section_sos_detail,
            Triple(CarerSection.PLAN, Icons.Filled.Schedule, R.string.section_plan) to R.string.section_plan_detail,
            Triple(CarerSection.ALBUM, Icons.Filled.PhotoLibrary, R.string.section_album) to R.string.section_album_detail,
            Triple(CarerSection.INSIGHTS, Icons.Filled.Insights, R.string.section_insights) to R.string.section_insights_detail,
            Triple(CarerSection.DESIGN, Icons.Filled.Rule, R.string.section_design) to R.string.section_design_detail,
            Triple(CarerSection.TRIAL, Icons.Filled.Science, R.string.section_trial) to R.string.section_trial_detail,
            Triple(CarerSection.SHARE, Icons.Filled.QrCode, R.string.section_share) to R.string.section_share_detail,
            Triple(CarerSection.SAFETY, Icons.Filled.Security, R.string.section_safety) to R.string.section_safety_detail,
            Triple(CarerSection.LANGUAGE, Icons.Filled.Language, R.string.section_language) to R.string.section_language_detail,
        )
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (t, detail) ->
                    MenuTile(t.second, stringResource(t.third), stringResource(detail), Modifier.weight(1f)) { open(t.first) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** PIN check before any carer screen. Wrong PINs are counted and lock the pad for a while. */
@Composable
fun PinGateScreen(activity: MainActivity, then: Screen) {
    val graph = activity.graph
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val wrong = stringResource(R.string.pin_wrong)
    val lockedText = stringResource(R.string.pin_locked)
    LaunchedEffect(Unit) {
        if (!graph.pins.hasPin()) activity.go(then)
    }
    CarerScaffold(stringResource(R.string.pin_title), onBack = { activity.onBack() }) {
        Explain(stringResource(R.string.pin_explain))
        message?.let { Text(it, color = LocalEasyColors.current.danger, style = MaterialTheme.typography.titleMedium) }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PinPad(
                entered = pin,
                onDigit = { d -> if (pin.length < 8 && !busy) pin += d },
                onDelete = { pin = pin.dropLast(1) },
            )
        }
        PrimaryButton(stringResource(R.string.pin_unlock), Modifier.fillMaxWidth(), enabled = pin.length >= 4 && !busy) {
            busy = true
            scope.launch {
                when (val r = graph.pins.check(pin)) {
                    PinCheck.Ok -> {
                        graph.events.log(EventType.CARER_OK)
                        activity.go(then)
                    }
                    is PinCheck.Wrong -> {
                        graph.events.log(EventType.CARER_FAIL)
                        message = wrong
                    }
                    is PinCheck.Locked -> {
                        graph.events.log(EventType.CARER_FAIL)
                        message = String.format(lockedText, (r.remainingMs / 1000).coerceAtLeast(1))
                    }
                }
                pin = ""
                busy = false
            }
        }
    }
}

/** Shows what a setup link will change before anything is applied. */
@Composable
fun ImportScreen(activity: MainActivity, current: HomeConfig, incoming: HomeConfig) {
    val c = LocalEasyColors.current
    CarerScaffold(stringResource(R.string.import_title), onBack = { activity.onBack() }) {
        CarerCard {
            CardTitle(incoming.personName.ifBlank { stringResource(R.string.carer_unnamed) })
            Text(presetName(incoming.preset), style = MaterialTheme.typography.titleMedium, color = c.ink)
            Explain(stringResource(R.string.import_summary, incoming.tiles.size, incoming.sos.contacts.size, incoming.dayPlan.size))
            Explain(stringResource(R.string.import_photos_note))
        }
        PrimaryButton(stringResource(R.string.import_apply), Modifier.fillMaxWidth()) {
            val photosById = current.tiles.associate { it.id to it.photo }
            activity.graph.config.update {
                incoming.copy(
                    tiles = incoming.tiles.map { t -> t.copy(photo = photosById[t.id] ?: "") },
                    setupDone = current.setupDone,
                    trial = current.trial,
                )
            }
            activity.graph.speaker.setLanguage(incoming.languageTag)
            // A fresh phone still needs its own carer PIN and home-screen choice.
            activity.go(if (current.setupDone) Screen.Carer(CarerSection.MENU) else Screen.Setup(startStep = SETUP_STEP_PIN))
        }
        SecondaryButton(stringResource(R.string.cancel), Modifier.fillMaxWidth()) { activity.onBack() }
    }
}

// ---------- Who it's for ----------

@Composable
fun ProfilePicker(config: HomeConfig, onChange: (HomeConfig) -> Unit) {
    Preset.entries.forEach { p ->
        PresetCard(p, UiSpecResolver.resolve(p, config.needs), selected = config.preset == p) {
            onChange(config.copy(preset = p))
        }
    }
    CarerCard {
        CardTitle(stringResource(R.string.needs_title))
        Explain(stringResource(R.string.needs_explain))
        val n = config.needs
        SwitchRow(stringResource(R.string.need_low_vision), stringResource(R.string.need_low_vision_detail), n.lowVision) {
            onChange(config.copy(needs = n.copy(lowVision = it)))
        }
        SwitchRow(stringResource(R.string.need_tremor), stringResource(R.string.need_tremor_detail), n.tremor) {
            onChange(config.copy(needs = n.copy(tremor = it)))
        }
        SwitchRow(stringResource(R.string.need_no_reading), stringResource(R.string.need_no_reading_detail), n.noReading) {
            onChange(config.copy(needs = n.copy(noReading = it)))
        }
        SwitchRow(stringResource(R.string.need_hearing), stringResource(R.string.need_hearing_detail), n.hearingLoss) {
            onChange(config.copy(needs = n.copy(hearingLoss = it)))
        }
    }
}

@Composable
private fun ProfileSection(activity: MainActivity, config: HomeConfig, onBack: () -> Unit) {
    val update = { next: HomeConfig -> activity.graph.config.update { next } }
    CarerScaffold(stringResource(R.string.section_profile), onBack = onBack) {
        Explain(stringResource(R.string.profile_explain))
        ProfilePicker(config, update)
        CarerCard {
            CardTitle(stringResource(R.string.custom_title))
            Explain(stringResource(R.string.custom_explain))
            val o = config.custom
            ChoiceRow(
                stringResource(R.string.custom_layout),
                listOf(null to stringResource(R.string.custom_auto), LayoutKind.GRID to stringResource(R.string.layout_grid), LayoutKind.LIST to stringResource(R.string.layout_list)),
                o.layout,
            ) { update(config.copy(custom = o.copy(layout = it))) }
            ChoiceRow(
                stringResource(R.string.custom_tiles),
                listOf(null to stringResource(R.string.custom_auto), 2 to "2", 3 to "3", 4 to "4", 6 to "6"),
                o.maxTiles,
            ) { update(config.copy(custom = o.copy(maxTiles = it))) }
            ChoiceRow(
                stringResource(R.string.custom_activation),
                listOf(
                    null to stringResource(R.string.custom_auto),
                    Activation.TAP to stringResource(R.string.activation_tap),
                    Activation.SPEAK_THEN_TAP to stringResource(R.string.activation_speak),
                    Activation.HOLD to stringResource(R.string.activation_hold),
                ),
                o.activation,
            ) { update(config.copy(custom = o.copy(activation = it))) }
            SwitchRow(stringResource(R.string.clock_24h), null, config.use24h) { update(config.copy(use24h = it)) }
        }
    }
}

@Composable
fun <T> ChoiceRow(title: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    val c = LocalEasyColors.current
    Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink)
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(label, style = MaterialTheme.typography.bodyLarge) },
                modifier = Modifier.height(48.dp),
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.badge, selectedLabelColor = c.onBadge),
            )
        }
    }
}

// ---------- Language and voice ----------

@Composable
private fun LanguageSection(activity: MainActivity, config: HomeConfig, onBack: () -> Unit) {
    val status by activity.graph.speaker.status.collectAsState()
    CarerScaffold(stringResource(R.string.section_language), onBack = onBack) {
        CarerCard {
            CardTitle(stringResource(R.string.language_title))
            ChoiceRow(
                stringResource(R.string.language_pick),
                listOf("" to stringResource(R.string.language_device), "en" to "English", "hi" to "हिन्दी", "kn" to "ಕನ್ನಡ"),
                config.languageTag,
            ) { activity.setLanguage(it) }
        }
        CarerCard {
            CardTitle(stringResource(R.string.voice_title))
            StatusRow(
                ok = status == VoiceStatus.READY,
                text = stringResource(
                    when (status) {
                        VoiceStatus.READY -> R.string.voice_ready
                        VoiceStatus.LANGUAGE_MISSING -> R.string.voice_missing
                        VoiceStatus.NO_ENGINE -> R.string.voice_none
                        VoiceStatus.STARTING -> R.string.voice_starting
                    },
                ),
            )
            Explain(stringResource(R.string.voice_explain))
            SecondaryButton(stringResource(R.string.voice_settings)) { activity.launch(Intents.voiceSettings()) }
            SecondaryButton(stringResource(R.string.voice_test)) {
                activity.graph.speaker.speak(activity.getString(R.string.voice_sample, config.personName.ifBlank { "" }))
            }
        }
    }
}

const val SETUP_STEP_PIN = 5
