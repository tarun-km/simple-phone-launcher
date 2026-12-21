package org.arena.easyhome.ui.setup

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.UUID
import kotlinx.coroutines.launch
import org.arena.easyhome.MainActivity
import org.arena.easyhome.R
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.config.PhoneNumbers
import org.arena.easyhome.core.config.TileConfig
import org.arena.easyhome.core.config.TileKind
import org.arena.easyhome.core.metrics.EventType
import org.arena.easyhome.ui.Screen
import org.arena.easyhome.ui.carer.CallEditor
import org.arena.easyhome.ui.carer.CarerCard
import org.arena.easyhome.ui.carer.CarerScaffold
import org.arena.easyhome.ui.carer.ChoiceRow
import org.arena.easyhome.ui.carer.Explain
import org.arena.easyhome.ui.carer.HomeRoleCard
import org.arena.easyhome.ui.carer.PinSetup
import org.arena.easyhome.ui.carer.PrimaryButton
import org.arena.easyhome.ui.carer.ProfilePicker
import org.arena.easyhome.ui.carer.SecondaryButton
import org.arena.easyhome.ui.carer.SosEditor
import org.arena.easyhome.ui.carer.StatusRow
import org.arena.easyhome.ui.carer.BigNote
import org.arena.easyhome.ui.carer.MiniPreview
import org.arena.easyhome.ui.home.TileText
import org.arena.easyhome.ui.theme.LocalEasyColors

private const val STEPS = 8

/**
 * First-run setup for the carer, one question per page. Target from README.md: done in under
 * 10 minutes without a manual. The time it takes is recorded so that target can be checked.
 */
@Composable
fun SetupWizard(activity: MainActivity, config: HomeConfig, startStep: Int) {
    val graph = activity.graph
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by rememberSaveable { mutableIntStateOf(startStep) }
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var editing by remember { mutableStateOf<TileConfig?>(null) }
    var pasteLink by remember { mutableStateOf("") }
    val update = { t: (HomeConfig) -> HomeConfig -> graph.config.update(t) }

    LaunchedEffect(Unit) {
        if (startedAt == 0L) {
            startedAt = System.currentTimeMillis()
            graph.events.log(EventType.SETUP_START)
        }
    }
    BackHandler(enabled = step > 0) { step-- }

    val title = stringResource(R.string.setup_title)
    CarerScaffold(title, onBack = { if (step > 0) step-- }) {
        StepDots(step)
        when (step) {
            0 -> {
                BigNote(stringResource(R.string.setup_welcome))
                Explain(stringResource(R.string.setup_welcome_detail))
                CarerCard {
                    Text(stringResource(R.string.setup_have_link), style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(pasteLink, { pasteLink = it.trim() }, label = { Text(stringResource(R.string.share_paste)) }, modifier = Modifier.fillMaxWidth())
                    SecondaryButton(stringResource(R.string.share_apply), enabled = pasteLink.isNotBlank()) { activity.openSetupLink(pasteLink) }
                }
            }
            1 -> {
                BigNote(stringResource(R.string.setup_name_q))
                OutlinedTextField(
                    config.personName, { v -> update { it.copy(personName = v.take(40)) } },
                    label = { Text(stringResource(R.string.setup_name_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                Explain(stringResource(R.string.setup_name_detail))
                ChoiceRow(
                    stringResource(R.string.language_pick),
                    listOf("" to stringResource(R.string.language_device), "en" to "English", "hi" to "हिन्दी", "kn" to "ಕನ್ನಡ"),
                    config.languageTag,
                ) { activity.setLanguage(it) }
            }
            2 -> {
                BigNote(stringResource(R.string.setup_profile_q))
                Explain(stringResource(R.string.profile_explain))
                ProfilePicker(config) { next -> update { next } }
            }
            3 -> {
                BigNote(stringResource(R.string.setup_family_q))
                Explain(stringResource(R.string.setup_family_detail))
                config.tiles.filter { it.kind == TileKind.CALL }.forEach { tile ->
                    CarerCard {
                        Text(TileText.label(context, tile), style = MaterialTheme.typography.titleLarge)
                        StatusRow(PhoneNumbers.isDialable(tile.phone), tile.phone.ifBlank { stringResource(R.string.tiles_no_number) })
                        SecondaryButton(stringResource(R.string.edit)) { editing = tile }
                    }
                }
                PrimaryButton(stringResource(R.string.setup_add_person), Modifier.fillMaxWidth(), icon = Icons.Filled.Add) {
                    editing = TileConfig(id = "call-${UUID.randomUUID().toString().take(6)}", kind = TileKind.CALL)
                }
            }
            4 -> {
                BigNote(stringResource(R.string.setup_sos_q))
                SosEditor(activity, config) { next -> update { next } }
            }
            5 -> {
                BigNote(stringResource(R.string.setup_pin_q))
                Explain(stringResource(R.string.setup_pin_detail))
                if (graph.pins.hasPin()) {
                    StatusRow(true, stringResource(R.string.setup_pin_set))
                }
                PinSetup { pin ->
                    scope.launch {
                        graph.pins.setPin(pin)
                        step++
                    }
                }
            }
            6 -> {
                BigNote(stringResource(R.string.setup_home_q))
                HomeRoleCard(activity)
                CarerCard {
                    StatusRow(
                        context.checkSelfPermission(Manifest.permission.CALL_PHONE) == android.content.pm.PackageManager.PERMISSION_GRANTED,
                        stringResource(R.string.perm_call),
                    )
                    Explain(stringResource(R.string.setup_call_perm_detail))
                    SecondaryButton(stringResource(R.string.permissions_allow)) { activity.requestPermissions(arrayOf(Manifest.permission.CALL_PHONE)) }
                }
            }
            else -> {
                BigNote(stringResource(R.string.setup_done_title))
                Explain(stringResource(R.string.setup_done_detail))
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    MiniPreview(activity.currentSpec(), Modifier.size(width = 140.dp, height = 270.dp))
                }
                PrimaryButton(stringResource(R.string.setup_finish), Modifier.fillMaxWidth()) {
                    update { it.copy(setupDone = true) }
                    graph.events.log(EventType.SETUP_DONE, value = System.currentTimeMillis() - startedAt)
                    activity.go(Screen.Home)
                }
            }
        }
        if (step < STEPS - 1 && step != 5) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step > 0) SecondaryButton(stringResource(R.string.back), Modifier.weight(1f)) { step-- }
                PrimaryButton(stringResource(if (step == 0) R.string.setup_start else R.string.next), Modifier.weight(1f)) { step++ }
            }
        } else if (step == 5 && graph.pins.hasPin()) {
            SecondaryButton(stringResource(R.string.setup_keep_pin), Modifier.fillMaxWidth()) { step++ }
        }
    }

    editing?.let { tile ->
        CallEditor(
            activity = activity,
            initial = tile,
            onDismiss = { editing = null },
            onSave = { saved ->
                editing = null
                update { cfg ->
                    val exists = cfg.tiles.any { it.id == saved.id }
                    if (exists) cfg.copy(tiles = cfg.tiles.map { if (it.id == saved.id) saved else it })
                    else {
                        // New people go before Photos/Camera/SOS so they stay on screen.
                        val firstOther = cfg.tiles.indexOfFirst { it.kind != TileKind.CALL }.let { if (it < 0) cfg.tiles.size else it }
                        cfg.copy(tiles = cfg.tiles.toMutableList().apply { add(firstOther, saved) })
                    }
                }
            },
        )
    }
}

@Composable
private fun StepDots(step: Int) {
    val c = LocalEasyColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(STEPS) { i ->
            Box(Modifier.size(if (i == step) 14.dp else 10.dp).clip(CircleShape).background(if (i <= step) c.accent else c.outline))
        }
    }
    Text(stringResource(R.string.setup_step, step + 1, STEPS), style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
}
