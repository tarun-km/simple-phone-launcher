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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.arena.easyhome.R
import org.arena.easyhome.core.design.Palette
import org.arena.easyhome.core.profile.LayoutKind
import org.arena.easyhome.core.profile.Preset
import org.arena.easyhome.core.profile.ThemeKind
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.core.time.DayPhase
import org.arena.easyhome.ui.components.IconBadge
import org.arena.easyhome.ui.theme.EasyColors
import org.arena.easyhome.ui.theme.LocalEasyColors

/** Every carer screen: title bar with back, then a scrolling column of cards. */
@Composable
fun CarerScaffold(title: String, onBack: () -> Unit, scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalEasyColors.current
    Column(Modifier.fillMaxSize().background(c.canvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(56.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = c.ink)
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, color = c.ink, modifier = Modifier.padding(start = 4.dp))
        }
        val base = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp)
        Column(
            if (scroll) base.verticalScroll(rememberScrollState()) else base,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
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
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = c.badge, checkedThumbColor = c.onBadge),
        )
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    val c = LocalEasyColors.current
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.height(56.dp), shape = RoundedCornerShape(28.dp),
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
        onClick = onClick, enabled = enabled, modifier = modifier.height(52.dp), shape = RoundedCornerShape(26.dp),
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
        Box(Modifier.size(28.dp).clip(CircleShape).background(if (ok) c.accent else c.outline), contentAlignment = Alignment.Center) {
            Icon(if (ok) Icons.Filled.CheckCircle else Icons.Filled.Lock, contentDescription = null, tint = c.ink, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = c.ink, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            SecondaryButton(action, onClick = onAction)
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

/** A profile choice with a live miniature of the home screen it produces. */
@Composable
fun PresetCard(preset: Preset, spec: UiSpec, selected: Boolean, onClick: () -> Unit) {
    val c = LocalEasyColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = c.surface,
        border = BorderStroke(if (selected) 4.dp else 1.dp, if (selected) c.accent else c.outline),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            MiniPreview(spec, Modifier.width(84.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(presetName(preset), style = MaterialTheme.typography.titleLarge, color = c.ink, modifier = Modifier.weight(1f))
                    if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = stringResource(R.string.selected), tint = c.accent)
                }
                Text(presetWho(preset), style = MaterialTheme.typography.bodyMedium, color = c.ink, fontWeight = FontWeight.Medium)
                Text(presetHow(preset), style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
            }
        }
    }
}

/** A tiny, faithful sketch of the home screen a spec produces: theme, card, tile count and gaps. */
@Composable
fun MiniPreview(spec: UiSpec, modifier: Modifier = Modifier) {
    val p = EasyColors(Palette.of(spec.theme), spec.theme == ThemeKind.HIGH_CONTRAST)
    val tiles = spec.maxTiles
    val columns = if (spec.layout == LayoutKind.LIST) 1 else spec.columns
    val rows = (tiles + columns - 1) / columns
    val gap = (spec.tileGapDp / 8f).coerceIn(1.5f, 4f).dp
    Column(
        modifier.aspectRatio(0.52f).clip(RoundedCornerShape(14.dp)).background(p.canvas).border(1.dp, p.outline, RoundedCornerShape(14.dp)).padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(8.dp)).background(p.sky(DayPhase.MORNING).top)) {
            Box(Modifier.padding(5.dp).width(26.dp).height(7.dp).clip(RoundedCornerShape(3.dp)).background(p.sky(DayPhase.MORNING).ink))
            Box(Modifier.align(Alignment.BottomStart).padding(5.dp).width(18.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(p.sky(DayPhase.MORNING).ink.copy(alpha = 0.6f)))
            Box(Modifier.align(Alignment.CenterEnd).padding(5.dp).size(9.dp).clip(CircleShape).background(p.sun))
        }
        repeat(rows) { r ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                repeat(columns) { col ->
                    val index = r * columns + col
                    if (index < tiles) {
                        val isSos = index == tiles - 1
                        Box(
                            Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(6.dp)).background(if (isSos) p.danger else p.surface)
                                .border(0.5.dp, p.outline, RoundedCornerShape(6.dp)),
                        ) {
                            Box(Modifier.padding(3.dp).size(7.dp).clip(CircleShape).background(if (isSos) p.onDanger else p.badge))
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun BigNote(text: String, color: Color = LocalEasyColors.current.ink) {
    Text(text, fontSize = 20.sp, color = color, textAlign = TextAlign.Start, lineHeight = 28.sp)
}

@Composable
fun MenuTile(icon: ImageVector, title: String, detail: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalEasyColors.current
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(24.dp), color = c.surface) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            IconBadge(icon, size = 44.dp)
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 2)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted, maxLines = 2)
        }
    }
}
