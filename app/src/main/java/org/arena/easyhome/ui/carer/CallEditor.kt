package org.arena.easyhome.ui.carer

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.arena.easyhome.MainActivity
import org.arena.easyhome.R
import org.arena.easyhome.core.config.PhoneNumbers
import org.arena.easyhome.core.config.TileConfig
import org.arena.easyhome.data.PhotoStore
import org.arena.easyhome.data.VoiceStore
import org.arena.easyhome.platform.has
import org.arena.easyhome.ui.home.Monogram
import org.arena.easyhome.ui.home.RoundBadge
import org.arena.easyhome.ui.theme.LocalEasyColors

/**
 * One person to call: face, name, number, and their name in a voice the person knows. Contacts and
 * photos are picked one at a time, so the app never asks to read all of either.
 */
@Composable
fun CallEditor(activity: MainActivity, initial: TileConfig, onDismiss: () -> Unit, onSave: (TileConfig) -> Unit) {
    val c = LocalEasyColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photos = activity.graph.photos
    val voices = activity.graph.voices
    var name by remember { mutableStateOf(initial.label) }
    var phone by remember { mutableStateOf(initial.phone) }
    var photo by remember { mutableStateOf(initial.photo) }
    var voice by remember { mutableStateOf(initial.voice) }
    var recording by remember { mutableStateOf(false) }
    val preview by produceState<ImageBitmap?>(null, photo) { value = photos.load(photo) }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            photos.import(uri, PhotoStore.TILE_PREFIX)?.let { new ->
                if (photo != initial.photo) photos.delete(photo)
                photo = new
            }
        }
    }
    val pickContact = rememberLauncherForActivityResult(PickPhoneContact()) { uri ->
        val picked = uri?.let { readPickedContact(context, it) } ?: return@rememberLauncherForActivityResult
        name = picked.name.take(40)
        phone = picked.phone
        if (photo.isBlank() && picked.photoUri != null) scope.launch {
            photos.import(picked.photoUri, PhotoStore.TILE_PREFIX)?.let { photo = it }
        }
    }

    fun stopRecording() {
        if (!recording) return
        recording = false
        // Closing the file can take a moment on a slow phone; the button must not freeze meanwhile.
        scope.launch {
            withContext(Dispatchers.IO) { voices.stopRecording() }?.let { new ->
                if (voice != initial.voice) voices.delete(voice)
                voice = new
                voices.play(new)
            }
        }
    }

    fun startRecording() {
        if (!context.has(Manifest.permission.RECORD_AUDIO)) {
            activity.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO)) { granted ->
                if (granted.values.any { it }) recording = voices.startRecording()
            }
        } else {
            recording = voices.startRecording()
        }
    }
    LaunchedEffect(recording) {
        if (recording) {
            delay(VoiceStore.MAX_MS - 200L)
            stopRecording()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            voices.stopRecording()?.let(voices::delete)
            voices.stopPlaying()
        }
    }

    val cancel = {
        // Files picked but not saved would otherwise stay on the phone forever.
        if (photo != initial.photo) photos.delete(photo)
        if (voice != initial.voice) voices.delete(voice)
        onDismiss()
    }
    var asking by remember { mutableStateOf(false) }
    val leave = {
        val changed = name != initial.label || phone != initial.phone || photo != initial.photo || voice != initial.voice
        if (changed) asking = true else cancel()
    }
    if (asking) {
        ConfirmDialog(
            stringResource(R.string.discard_title), stringResource(R.string.discard_text), stringResource(R.string.discard),
            onConfirm = cancel, onDismiss = { asking = false },
        )
    }
    Dialog(onDismissRequest = leave, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = true }
        }
        CarerScaffold(
            stringResource(R.string.call_editor_title), onBack = leave, modifier = Modifier.imePadding(),
            bottom = {
                PrimaryButton(
                    stringResource(R.string.save), Modifier.weight(1f),
                    enabled = name.isNotBlank() && PhoneNumbers.isDialable(PhoneNumbers.clean(phone)) && !recording,
                ) {
                    if (photo != initial.photo) photos.delete(initial.photo)
                    if (voice != initial.voice) voices.delete(initial.voice)
                    onSave(initial.copy(label = name.trim(), phone = PhoneNumbers.clean(phone), photo = photo, voice = voice))
                }
            },
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(164.dp).clip(RoundedCornerShape(48.dp)).clickable(role = Role.Button, onClickLabel = stringResource(R.string.call_add_photo)) {
                        activity.launchPicker { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    val p = preview
                    if (p != null) Image(p, null, Modifier.size(156.dp).clip(CircleShape).border(5.dp, Color.White, CircleShape), contentScale = ContentScale.Crop)
                    else Monogram(name.ifBlank { "+" }, 156.dp)
                    Box(Modifier.align(Alignment.BottomEnd)) { RoundBadge(Icons.Filled.AddAPhoto, c.accent, Color.White, 52.dp) }
                }
            }
            SecondaryButton(stringResource(R.string.call_pick_contact), Modifier.fillMaxWidth(), icon = Icons.Filled.Contacts) {
                activity.launchPicker { pickContact.launch(Unit) }
            }
            Field(name, { name = it.take(40) }, stringResource(R.string.call_name), keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next))
            Field(
                phone, { phone = it.take(24) }, stringResource(R.string.call_number), keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                isError = phone.isNotBlank() && !PhoneNumbers.isDialable(PhoneNumbers.clean(phone)),
            )
            CarerCard {
                CardTitle(stringResource(R.string.voice_record_title))
                Explain(stringResource(R.string.voice_record_explain))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (recording) {
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(28.dp)).background(c.danger).clickable(role = Role.Button) { stopRecording() }.size(56.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        ) {
                            androidx.compose.material3.Icon(Icons.Filled.Stop, null, tint = c.onDanger)
                            Text(stringResource(R.string.voice_recording), color = c.onDanger, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        SecondaryButton(
                            stringResource(if (voice.isBlank()) R.string.voice_record else R.string.voice_record_again), Modifier.weight(1f), icon = Icons.Filled.Mic,
                        ) { startRecording() }
                        if (voice.isNotBlank()) SecondaryButton(stringResource(R.string.voice_play), icon = Icons.Filled.PlayArrow) { voices.play(voice) }
                    }
                }
            }
            Explain(stringResource(R.string.call_photo_explain))
        }
    }
}
