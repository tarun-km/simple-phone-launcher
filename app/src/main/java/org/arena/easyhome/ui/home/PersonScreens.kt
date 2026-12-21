package org.arena.easyhome.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.arena.easyhome.R
import org.arena.easyhome.core.config.Contact
import org.arena.easyhome.data.PhotoStore
import org.arena.easyhome.platform.SosProgress
import org.arena.easyhome.platform.Step
import org.arena.easyhome.ui.components.FitText
import org.arena.easyhome.ui.theme.LocalEasyColors

/**
 * The family album: one photo at a time, two big arrows and a big Home button. A gallery app's
 * menus, sharing and editing are where people get lost, so they are simply not here.
 */
@Composable
fun AlbumScreen(photos: PhotoStore, onPhotoShown: () -> Unit, onHome: () -> Unit) {
    val names by photos.album.collectAsState()
    var index by rememberSaveable { mutableIntStateOf(Int.MAX_VALUE) }
    val safeIndex = if (names.isEmpty()) 0 else index.coerceIn(0, names.lastIndex)
    val bitmap by produceState<ImageBitmap?>(null, names, safeIndex) { value = names.getOrNull(safeIndex)?.let { photos.load(it) } }
    LaunchedEffect(safeIndex, names.size) { if (names.isNotEmpty()) onPhotoShown() }

    Column(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Box(
            Modifier.weight(1f).fillMaxWidth().pointerInput(names.size) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -120) index = (safeIndex + 1).coerceAtMost(names.lastIndex)
                        if (total > 120) index = (safeIndex - 1).coerceAtLeast(0)
                    },
                ) { _, dx -> total += dx }
            },
            contentAlignment = Alignment.Center,
        ) {
            bitmap?.let { Image(it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
            if (names.isEmpty()) Text(stringResource(R.string.album_empty), color = Color.White, fontSize = 24.sp)
        }
        if (names.size > 1) {
            Text(
                stringResource(R.string.album_count, safeIndex + 1, names.size),
                color = Color.White, fontSize = 18.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BigRoundButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.album_previous), enabled = safeIndex > 0) {
                index = (safeIndex - 1).coerceAtLeast(0)
            }
            Button(
                onClick = onHome,
                modifier = Modifier.height(72.dp),
                shape = RoundedCornerShape(36.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
            ) {
                Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.go_home), fontSize = 24.sp)
            }
            BigRoundButton(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.album_next), enabled = safeIndex < names.lastIndex) {
                index = (safeIndex + 1).coerceAtMost(names.lastIndex)
            }
        }
    }
}

@Composable
private fun BigRoundButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(80.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Color.White, contentColor = Color.Black,
            disabledContainerColor = Color(0xFF3A3A3A), disabledContentColor = Color(0xFF8A8A8A),
        ),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(40.dp))
    }
}

/**
 * Getting help. Calm, plain and honest: who is being called, and for each person whether the text
 * really went out. Nobody should believe a message was sent when it was not.
 */
@Composable
fun SosScreen(
    contacts: List<Contact>, photoOf: (Contact) -> String, photos: PhotoStore,
    progress: SosProgress, onCallAgain: (Contact) -> Unit, onHome: () -> Unit,
) {
    val c = LocalEasyColors.current
    val first = contacts.firstOrNull()
    Column(
        Modifier.fillMaxSize().background(c.danger).windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FitText(stringResource(R.string.sos_title), 42f, c.onDanger, Modifier.fillMaxWidth(), weight = FontWeight.Bold, align = TextAlign.Center)
        if (first == null) {
            Spacer(Modifier.weight(1f))
            FitText(stringResource(R.string.sos_no_contact), 30f, c.onDanger, Modifier.fillMaxWidth(), lines = 4, align = TextAlign.Center)
            Spacer(Modifier.weight(1f))
        } else {
            val name = first.name.ifBlank { first.phone }
            val photo by produceState<ImageBitmap?>(null, first) { value = photos.load(photoOf(first)) }
            Box(Modifier.weight(1f).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                val p = photo
                if (p != null) Image(p, null, Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true).clip(CircleShape).border(6.dp, c.onDanger, CircleShape), contentScale = ContentScale.Crop)
                else Monogram(name, 150.dp)
            }
            FitText(
                stringResource(
                    when (progress.call) {
                        Step.WAITING -> R.string.sos_working
                        Step.DONE -> R.string.sos_calling
                        Step.FAILED -> R.string.sos_call_failed
                    },
                    name,
                ),
                32f, c.onDanger, Modifier.fillMaxWidth(), weight = FontWeight.Bold, align = TextAlign.Center,
            )
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.Black.copy(alpha = if (c.isDark) .12f else .24f)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                contacts.forEachIndexed { i, contact ->
                    val step = progress.texts.getOrElse(i) { Step.WAITING }
                    StatusLine(
                        step,
                        stringResource(
                            when (step) {
                                Step.WAITING -> R.string.sos_sending
                                Step.DONE -> R.string.sos_sent
                                Step.FAILED -> R.string.sos_not_sent
                            },
                            contact.name.ifBlank { contact.phone },
                        ),
                    )
                }
                // Where they are only matters to someone whose text arrived.
                if (progress.location != Step.WAITING && Step.DONE in progress.texts) {
                    StatusLine(progress.location, stringResource(if (progress.location == Step.DONE) R.string.sos_with_location else R.string.sos_without_location))
                }
            }
            WideButton(Icons.Filled.Call, stringResource(R.string.sos_call_again), c.onDanger, c.danger) { onCallAgain(first) }
        }
        WideButton(Icons.Filled.Home, stringResource(R.string.go_home), Color.Transparent, c.onDanger, onHome)
    }
}

@Composable
private fun WideButton(icon: ImageVector, text: String, background: Color, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(38.dp)).background(background).border(3.dp, LocalEasyColors.current.onDanger, RoundedCornerShape(38.dp))
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(32.dp))
        Spacer(Modifier.width(12.dp))
        FitText(text, 26f, tint, weight = FontWeight.Bold)
    }
}

@Composable
private fun StatusLine(step: Step, text: String) {
    val c = LocalEasyColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(if (step == Step.WAITING) Color.Transparent else c.onDanger), contentAlignment = Alignment.Center) {
            when (step) {
                Step.WAITING -> CircularProgressIndicator(color = c.onDanger, strokeWidth = 3.dp, modifier = Modifier.size(26.dp))
                Step.DONE -> Icon(Icons.Filled.Check, null, tint = c.danger, modifier = Modifier.size(22.dp))
                Step.FAILED -> Icon(Icons.Filled.Close, null, tint = c.danger, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        FitText(text, 21f, c.onDanger, Modifier.weight(1f))
    }
}
