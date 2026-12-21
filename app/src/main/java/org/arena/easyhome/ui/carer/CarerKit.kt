package org.arena.easyhome.ui.carer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.arena.easyhome.R
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.profile.Preset
import org.arena.easyhome.core.profile.UiSpecResolver
import org.arena.easyhome.data.PhotoStore
import org.arena.easyhome.ui.components.Chip
import org.arena.easyhome.ui.components.IconBadge
import org.arena.easyhome.ui.home.PhonePreview
import org.arena.easyhome.ui.theme.LocalEasyColors

/** Every carer screen: title bar with back, a scrolling column of cards, and optional buttons pinned below. */
@Composable
fun CarerScaffold(
    title: String, onBack: (() -> Unit)?, modifier: Modifier = Modifier,
    bottom: (@Composable RowScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalEasyColors.current
    Column(Modifier.fillMaxSize().background(c.canvas).then(modifier).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp).clip(CircleShape).background(c.surface)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = c.ink)
                }
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, color = c.ink, modifier = Modifier.padding(start = if (onBack != null) 14.dp else 6.dp).semantics { heading() })
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            content()
            Spacer(Modifier.height(16.dp))
        }
        if (bottom != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), content = bottom)
        }
    }
}

@Composable
fun Field(value: String, onChange: (String) -> Unit, label: String, keyboard: KeyboardOptions = KeyboardOptions.Default, isError: Boolean = false, singleLine: Boolean = true) {
    val c = LocalEasyColors.current
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = singleLine, isError = isError, keyboardOptions = keyboard,
        shape = RoundedCornerShape(18.dp), textStyle = MaterialTheme.typography.bodyLarge,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = c.surface, unfocusedContainerColor = c.surface, errorContainerColor = c.surface,
            focusedBorderColor = c.ink, unfocusedBorderColor = c.inkMuted, focusedLabelColor = c.ink, unfocusedLabelColor = c.inkMuted, cursorColor = c.ink,
        ),
    )
}

/** Deleting always asks first: a mis-tap here would take a person off someone's home screen. */
@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val c = LocalEasyColors.current
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = c.surface, shape = RoundedCornerShape(28.dp),
        title = { Text(title) }, text = { Text(text, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = { TextButton(onClick = { onDismiss(); onConfirm() }) { Text(confirm, color = c.danger, style = MaterialTheme.typography.labelLarge) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = c.ink, style = MaterialTheme.typography.labelLarge) } },
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = LocalEasyColors.current.inkMuted, modifier = Modifier.padding(start = 6.dp, top = 6.dp).semantics { heading() })
}

@Composable
fun CarerCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = LocalEasyColors.current.surface) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun Explain(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = LocalEasyColors.current.inkMuted)
}

@Composable
fun CardTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, color = LocalEasyColors.current.ink)
}

@Composable
fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalEasyColors.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Switch) { onChange(!checked) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
        }
        Switch(
            checked = checked, onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = c.accent, checkedThumbColor = Color.White, checkedBorderColor = c.accent,
                uncheckedTrackColor = c.canvas, uncheckedThumbColor = c.inkMuted, uncheckedBorderColor = c.inkMuted,
            ),
        )
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    val c = LocalEasyColors.current
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 56.dp), shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = c.badge, contentColor = c.onBadge),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 18.sp)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    val c = LocalEasyColors.current
    OutlinedButton(
        onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 56.dp), shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.5.dp, c.ink), colors = ButtonDefaults.outlinedButtonColors(contentColor = c.ink),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 16.sp)
    }
}

@Composable
fun StatusRow(ok: Boolean, text: String, action: String? = null, onAction: (() -> Unit)? = null) {
    val c = LocalEasyColors.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(if (ok) c.accent else c.sun), contentAlignment = Alignment.Center) {
            Icon(if (ok) Icons.Filled.Check else Icons.Filled.PriorityHigh, contentDescription = null, tint = if (ok) Color.White else c.ink, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = c.ink, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            TextButton(onClick = onAction) { Text(action, color = c.ink, style = MaterialTheme.typography.labelLarge) }
        }
    }
}

// ---------- PIN pad ----------

/** Large digit keys, so a carer with gloves or an older carer can still unlock. */
@Composable
fun PinPad(entered: String, onDigit: (Char) -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalEasyColors.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            repeat(maxOf(4, entered.length)) { i ->
                Box(Modifier.size(18.dp).clip(CircleShape).background(if (i < entered.length) c.ink else c.outline))
            }
        }
        val keys = listOf("123", "456", "789", "_0<")
        keys.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { k ->
                    when (k) {
                        '_' -> Spacer(Modifier.size(80.dp))
                        '<' -> Box(
                            Modifier.size(80.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onDelete),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = stringResource(R.string.pin_delete), tint = c.ink) }
                        else -> Box(
                            Modifier.size(80.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape)
                                .clickable(role = Role.Button) { onDigit(k) },
                            contentAlignment = Alignment.Center,
                        ) { Text(k.toString(), fontSize = 30.sp, color = c.ink) }
                    }
                }
            }
        }
    }
}

// ---------- Profiles ----------

@Composable
fun presetName(p: Preset): String = stringResource(
    when (p) {
        Preset.MEMORY -> R.string.preset_memory
        Preset.PICTURE -> R.string.preset_picture
        Preset.LARGE -> R.string.preset_large
        Preset.STEADY -> R.string.preset_steady
        Preset.SIMPLE -> R.string.preset_simple
    },
)

@Composable
fun presetWho(p: Preset): String = stringResource(
    when (p) {
        Preset.MEMORY -> R.string.preset_memory_who
        Preset.PICTURE -> R.string.preset_picture_who
        Preset.LARGE -> R.string.preset_large_who
        Preset.STEADY -> R.string.preset_steady_who
        Preset.SIMPLE -> R.string.preset_simple_who
    },
)

@Composable
fun presetHow(p: Preset): String = stringResource(
    when (p) {
        Preset.MEMORY -> R.string.preset_memory_how
        Preset.PICTURE -> R.string.preset_picture_how
        Preset.LARGE -> R.string.preset_large_how
        Preset.STEADY -> R.string.preset_steady_how
        Preset.SIMPLE -> R.string.preset_simple_how
    },
)

/** A profile choice, showing this person's own home screen in that profile. */
@Composable
fun PresetCard(preset: Preset, config: HomeConfig, photos: PhotoStore, selected: Boolean, onClick: () -> Unit) {
    val c = LocalEasyColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = c.surface,
        border = if (selected) BorderStroke(4.dp, c.accent) else null,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            PhonePreview(config.copy(preset = preset), UiSpecResolver.resolve(preset, config.needs, config.custom), photos, 112.dp)
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(presetName(preset), style = MaterialTheme.typography.headlineSmall, color = c.ink)
                Text(presetWho(preset), style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text(presetHow(preset), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                if (selected) Chip(stringResource(R.string.selected), c.accent, Color.White)
            }
        }
    }
}

@Composable
fun BigNote(text: String, color: Color = LocalEasyColors.current.ink) {
    Text(text, style = MaterialTheme.typography.headlineLarge, color = color)
}

@Composable
fun MenuTile(icon: ImageVector, title: String, detail: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalEasyColors.current
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(24.dp), color = c.surface) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IconBadge(icon, size = 44.dp)
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 2)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted, maxLines = 2)
        }
    }
}
