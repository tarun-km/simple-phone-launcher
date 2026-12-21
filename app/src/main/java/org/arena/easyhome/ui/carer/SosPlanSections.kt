package org.arena.easyhome.ui.carer

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import org.arena.easyhome.MainActivity
import org.arena.easyhome.R
import org.arena.easyhome.core.config.Contact
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.config.PhoneNumbers
import org.arena.easyhome.core.config.PlanItem
import org.arena.easyhome.core.config.TileKind
import org.arena.easyhome.core.sos.GeoPoint
import org.arena.easyhome.core.sos.SosMessage
import org.arena.easyhome.platform.has
import org.arena.easyhome.ui.home.TileText
import org.arena.easyhome.ui.theme.LocalEasyColors

val SosPermissions = arrayOf(
    Manifest.permission.SEND_SMS,
    Manifest.permission.CALL_PHONE,
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

/** Who gets help, what the message says, and which permissions are still missing. */
@Composable
fun SosEditor(activity: MainActivity, config: HomeConfig, onChange: (HomeConfig) -> Unit) {
    val c = LocalEasyColors.current
    val context = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val tick = activity.systemTick
    val sos = config.sos
    val candidates = config.tiles.filter { it.kind == TileKind.CALL && PhoneNumbers.isDialable(it.phone) }
        .map { Contact(TileText.label(context, it), it.phone) }
    var addingOther by remember { mutableStateOf(false) }
    var manualName by remember { mutableStateOf("") }
    var manualPhone by remember { mutableStateOf("") }

    // The family already on the home screen is almost always who should be told.
    LaunchedEffect(Unit) {
        if (sos.contacts.isEmpty() && candidates.isNotEmpty()) onChange(config.copy(sos = sos.copy(contacts = candidates)))
    }

    CarerCard {
        SwitchRow(stringResource(R.string.sos_enable), stringResource(R.string.sos_enable_detail), sos.enabled) {
            onChange(config.copy(sos = sos.copy(enabled = it)))
        }
        SwitchRow(stringResource(R.string.sos_location), stringResource(R.string.sos_location_detail), sos.sendLocation) {
            onChange(config.copy(sos = sos.copy(sendLocation = it)))
        }
    }
    CarerCard {
        CardTitle(stringResource(R.string.sos_contacts))
        Explain(stringResource(R.string.sos_contacts_explain))
        val all = (sos.contacts + candidates).distinctBy { it.phone }
        all.forEach { contact ->
            val checked = sos.contacts.any { it.phone == contact.phone }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                    val next = if (checked) sos.contacts.filterNot { it.phone == contact.phone } else sos.contacts + contact
                    onChange(config.copy(sos = sos.copy(contacts = next)))
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = checked, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = c.badge, checkmarkColor = c.onBadge))
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(contact.name.ifBlank { contact.phone }, style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Text(contact.phone, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
                }
                if (sos.contacts.firstOrNull()?.phone == contact.phone) {
                    Text(stringResource(R.string.sos_called_first), style = MaterialTheme.typography.labelMedium, color = c.ink)
                }
            }
        }
        if (!addingOther) {
            SecondaryButton(stringResource(R.string.sos_add_other), icon = Icons.Filled.Add) { addingOther = true }
            return@CarerCard
        }
        Field(manualName, { manualName = it.take(40) }, stringResource(R.string.call_name))
        Field(manualPhone, { manualPhone = it.take(24) }, stringResource(R.string.call_number), keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone))
        SecondaryButton(stringResource(R.string.add), enabled = PhoneNumbers.isDialable(PhoneNumbers.clean(manualPhone))) {
            onChange(config.copy(sos = sos.copy(contacts = sos.contacts + Contact(manualName.trim(), PhoneNumbers.clean(manualPhone)))))
            manualName = ""
            manualPhone = ""
            addingOther = false
        }
    }
    CarerCard {
        CardTitle(stringResource(R.string.permissions_title))
        StatusRow(context.has(Manifest.permission.SEND_SMS), stringResource(R.string.perm_sms))
        StatusRow(context.has(Manifest.permission.CALL_PHONE), stringResource(R.string.perm_call))
        StatusRow(context.has(Manifest.permission.ACCESS_FINE_LOCATION) || context.has(Manifest.permission.ACCESS_COARSE_LOCATION), stringResource(R.string.perm_location))
        if (SosPermissions.any { !context.has(it) }) {
            PrimaryButton(stringResource(R.string.permissions_allow), Modifier.fillMaxWidth()) { activity.requestPermissions(SosPermissions) }
        }
    }
    CarerCard {
        CardTitle(stringResource(R.string.sos_preview_title))
        val sample = SosMessage.compose(
            stringResource(R.string.sos_message),
            config.personName.ifBlank { stringResource(R.string.sos_someone) },
            LocalTime.of(9, 20).format(DateTimeFormatter.ofPattern("h:mm a")),
            GeoPoint(12.97160, 77.59460),
            stringResource(R.string.sos_no_location),
        )
        Text(sample, style = MaterialTheme.typography.bodyLarge, color = c.ink)
        Explain(stringResource(R.string.sos_limits))
    }
}

@Composable
fun SosSection(activity: MainActivity, config: HomeConfig, onBack: () -> Unit) {
    CarerScaffold(stringResource(R.string.section_sos), onBack = onBack) {
        Explain(stringResource(R.string.sos_explain))
        SosEditor(activity, config) { next -> activity.graph.config.update { next } }
    }
}

private val PlanSymbols = listOf("💊", "🍳", "🍵", "🍛", "🍽️", "🚶", "😴", "🛁", "📞", "📺", "🙏", "🛏️")

/** The day as numbered steps with a picture each; the home screen shows now and next. */
@Composable
fun PlanSection(activity: MainActivity, config: HomeConfig, onBack: () -> Unit) {
    val c = LocalEasyColors.current
    val update = { t: (HomeConfig) -> HomeConfig -> activity.graph.config.update(t) }
    var minute by remember { mutableIntStateOf(8 * 60) }
    var symbol by remember { mutableStateOf(PlanSymbols.first()) }
    var label by remember { mutableStateOf("") }
    val fmt = DateTimeFormatter.ofPattern(if (config.use24h) "HH:mm" else "h:mm a")
    CarerScaffold(stringResource(R.string.section_plan), onBack = onBack) {
        Explain(stringResource(R.string.plan_explain))
        if (config.dayPlan.isEmpty()) {
            val usual = listOf(
                PlanItem(8 * 60, stringResource(R.string.usual_medicine), "💊"), PlanItem(8 * 60 + 30, stringResource(R.string.usual_breakfast), "🍳"),
                PlanItem(10 * 60, stringResource(R.string.usual_walk), "🚶"), PlanItem(13 * 60, stringResource(R.string.usual_lunch), "🍛"),
                PlanItem(15 * 60, stringResource(R.string.usual_rest), "😴"), PlanItem(20 * 60, stringResource(R.string.usual_dinner), "🍽️"), PlanItem(21 * 60 + 30, stringResource(R.string.usual_sleep), "🛏️"),
            )
            CarerCard {
                CardTitle(stringResource(R.string.usual_title))
                Explain(stringResource(R.string.usual_explain))
                PrimaryButton(stringResource(R.string.usual_use), Modifier.fillMaxWidth()) { update { it.copy(dayPlan = usual) } }
            }
        }
        config.dayPlan.forEachIndexed { i, item ->
            CarerCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", style = MaterialTheme.typography.titleLarge, color = c.ink)
                    }
                    Text(item.symbol, fontSize = 30.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.label, style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Text(LocalTime.of(item.minuteOfDay / 60, item.minuteOfDay % 60).format(fmt), style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
                    }
                    IconButton(onClick = { update { it.copy(dayPlan = it.dayPlan.filterIndexed { j, _ -> j != i }) } }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = c.danger)
                    }
                }
            }
        }
        CarerCard {
            CardTitle(stringResource(R.string.plan_add))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { minute = (minute - 15 + 1440) % 1440 }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.Remove, stringResource(R.string.plan_earlier), tint = c.ink)
                }
                Text(LocalTime.of(minute / 60, minute % 60).format(fmt), style = MaterialTheme.typography.headlineMedium, color = c.ink)
                IconButton(onClick = { minute = (minute + 15) % 1440 }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.Add, stringResource(R.string.plan_later), tint = c.ink)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PlanSymbols.forEach { s ->
                    Box(
                        Modifier.size(52.dp).clip(CircleShape).background(if (s == symbol) c.sun else c.canvas).clickable { symbol = s },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(s, fontSize = 26.sp)
                    }
                }
            }
            Field(label, { label = it.take(40) }, stringResource(R.string.plan_label))
            PrimaryButton(stringResource(R.string.add), enabled = label.isNotBlank() && config.dayPlan.size < HomeConfig.MAX_PLAN_ITEMS) {
                update { it.copy(dayPlan = it.dayPlan + PlanItem(minute, label.trim(), symbol)) }
                label = ""
            }
        }
    }
}
