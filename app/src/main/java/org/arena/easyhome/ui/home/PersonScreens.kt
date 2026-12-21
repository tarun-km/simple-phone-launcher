package org.arena.easyhome.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.arena.easyhome.R
import org.arena.easyhome.data.PhotoStore
import org.arena.easyhome.platform.SosOutcome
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
private fun BigRoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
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
 * Help is on its way. Calm, plain and honest: each step says whether it worked, so nobody
 * believes a message went out when it did not.
 */
@Composable
fun SosScreen(helperName: String?, run: suspend () -> SosOutcome?, onHome: () -> Unit) {
    val c = LocalEasyColors.current
    var outcome by remember { mutableStateOf<SosOutcome?>(null) }
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        outcome = run()
        done = true
    }
    Column(
        Modifier.fillMaxSize().background(c.danger).windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(stringResource(R.string.sos_title), color = c.onDanger, fontSize = 44.sp, fontWeight = FontWeight.Bold)
        if (!done) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = c.onDanger, modifier = Modifier.size(36.dp))
                Spacer(Modifier.width(16.dp))
                Text(stringResource(R.string.sos_working), color = c.onDanger, fontSize = 24.sp)
            }
        } else {
            val o = outcome
            if (o == null || helperName == null) {
                StatusLine(false, stringResource(R.string.sos_no_contact))
            } else {
                StatusLine(o.messagesSent > 0, if (o.messagesSent > 0) stringResource(R.string.sos_sent, o.messagesSent) else stringResource(R.string.sos_not_sent))
                if (o.messagesSent > 0) StatusLine(o.hadLocation, stringResource(if (o.hadLocation) R.string.sos_with_location else R.string.sos_without_location))
                StatusLine(o.calling, if (o.calling) stringResource(R.string.sos_calling, helperName) else stringResource(R.string.sos_call_failed))
            }
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onHome,
            modifier = Modifier.fillMaxWidth().height(84.dp),
            shape = RoundedCornerShape(42.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.onDanger, contentColor = c.danger),
        ) {
            Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.go_home), fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatusLine(ok: Boolean, text: String) {
    val c = LocalEasyColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(c.onDanger), contentAlignment = Alignment.Center) {
            Icon(if (ok) Icons.Filled.Check else Icons.Filled.Close, contentDescription = null, tint = c.danger, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(text, color = c.onDanger, fontSize = 22.sp)
    }
}
