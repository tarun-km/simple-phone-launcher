package org.arena.easyhome.ui.carer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import java.util.UUID
import kotlinx.coroutines.launch
import org.arena.easyhome.MainActivity
import org.arena.easyhome.R
import org.arena.easyhome.core.config.ConfigIssue
import org.arena.easyhome.core.config.ConfigValidator
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.config.PhoneNumbers
import org.arena.easyhome.core.config.TileConfig
import org.arena.easyhome.core.config.TileKind
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.data.PhotoStore
import org.arena.easyhome.ui.components.IconBadge
import org.arena.easyhome.ui.home.TileText
import org.arena.easyhome.ui.theme.LocalEasyColors

/** Pick a phone number from contacts. The pick grants read access to that one row only: no contacts permission. */
class PickPhoneContact : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit) = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = if (resultCode == Activity.RESULT_OK) intent?.data else null
}

data class PickedContact(val name: String, val phone: String, val photoUri: Uri?)

fun readPickedContact(context: Context, uri: Uri): PickedContact? = try {
    context.contentResolver.query(
        uri,
        arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
        ),
        null, null, null,
    )?.use { cur ->
        if (!cur.moveToFirst()) null
        else PickedContact(cur.getString(0) ?: "", cur.getString(1) ?: "", cur.getString(2)?.let(Uri::parse))
    }
} catch (e: Exception) {
    null
}

@Composable
fun TilesSection(activity: MainActivity, config: HomeConfig, spec: UiSpec, onBack: () -> Unit) {
    val c = LocalEasyColors.current
    val context = LocalContext.current
    var editing by remember { mutableStateOf<TileConfig?>(null) }
    var pickingApp by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    val update = { t: (HomeConfig) -> HomeConfig -> activity.graph.config.update(t) }
    val issues = remember(config, spec) { ConfigValidator.issues(config, spec.maxTiles) }

    CarerScaffold(stringResource(R.string.section_tiles), onBack = onBack) {
        Explain(stringResource(R.string.tiles_explain, spec.maxTiles))
        if (ConfigIssue.TOO_MANY_TILES_FOR_PROFILE in issues) {
            Text(stringResource(R.string.tiles_too_many, spec.maxTiles), color = c.danger, style = MaterialTheme.typography.titleMedium)
        }
        if (ConfigIssue.CALL_TILE_WITHOUT_NUMBER in issues) {
            Text(stringResource(R.string.tiles_missing_number), color = c.danger, style = MaterialTheme.typography.titleMedium)
        }
        config.tiles.forEachIndexed { index, tile ->
            TileRow(
                tile = tile,
                shown = index < spec.maxTiles,
                photos = activity.graph.photos,
                onEdit = { if (tile.kind == TileKind.APP) pickingApp = true.also { editing = tile } else editing = tile },
                onUp = if (index > 0) ({ update { it.copy(tiles = it.tiles.toMutableList().apply { add(index - 1, removeAt(index)) }) } }) else null,
                onDown = if (index < config.tiles.lastIndex) ({ update { it.copy(tiles = it.tiles.toMutableList().apply { add(index + 1, removeAt(index)) }) } }) else null,
                onDelete = {
                    activity.graph.photos.delete(tile.photo)
                    update { it.copy(tiles = it.tiles.filterNot { t -> t.id == tile.id }) }
                },
            )
        }
        PrimaryButton(stringResource(R.string.tiles_add), Modifier.fillMaxWidth(), icon = Icons.Filled.Add) { adding = true }
    }

    if (adding) {
        AlertDialog(
            onDismissRequest = { adding = false },
            confirmButton = { TextButton(onClick = { adding = false }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.tiles_add)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(TileKind.CALL, TileKind.PHOTOS, TileKind.CAMERA, TileKind.APP, TileKind.SOS).forEach { kind ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                                adding = false
                                val tile = TileConfig(id = "${kind.name.lowercase()}-${UUID.randomUUID().toString().take(6)}", kind = kind)
                                when (kind) {
                                    TileKind.CALL -> editing = tile
                                    TileKind.APP -> { editing = tile; pickingApp = true }
                                    else -> update { it.copy(tiles = it.tiles + tile) }
                                }
                            }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBadge(TileText.icon(kind), size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(TileText.label(context, TileConfig("x", kind)), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            },
        )
    }

    val current = editing
    if (current != null && current.kind == TileKind.CALL) {
        CallEditor(
            activity = activity,
            initial = current,
            onDismiss = { editing = null },
            onSave = { saved ->
                editing = null
                update { cfg ->
                    if (cfg.tiles.any { it.id == saved.id }) cfg.copy(tiles = cfg.tiles.map { if (it.id == saved.id) saved else it })
                    else cfg.copy(tiles = cfg.tiles + saved)
                }
            },
        )
    }
    if (current != null && current.kind == TileKind.APP && pickingApp) {
        AppPicker(
            onDismiss = { pickingApp = false; editing = null },
            onPick = { pkg ->
                pickingApp = false
                editing = null
                val saved = current.copy(packageName = pkg)
                update { cfg ->
                    if (cfg.tiles.any { it.id == saved.id }) cfg.copy(tiles = cfg.tiles.map { if (it.id == saved.id) saved else it })
                    else cfg.copy(tiles = cfg.tiles + saved)
                }
            },
        )
    }
}

@Composable
private fun TileRow(
    tile: TileConfig,
    shown: Boolean,
    photos: PhotoStore,
    onEdit: () -> Unit,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    val c = LocalEasyColors.current
    val context = LocalContext.current
    val photo by produceState<ImageBitmap?>(null, tile.photo) { value = photos.load(tile.photo) }
    CarerCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val p = photo
            if (p != null) {
                Image(p, null, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(CircleShape))
            } else {
                IconBadge(TileText.icon(tile.kind), size = 52.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(TileText.label(context, tile), style = MaterialTheme.typography.titleMedium, color = c.ink)
                val detail = when (tile.kind) {
                    TileKind.CALL -> tile.phone.ifBlank { stringResource(R.string.tiles_no_number) }
                    TileKind.APP -> tile.packageName
                    else -> ""
                }
                if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
                if (!shown) Text(stringResource(R.string.tiles_hidden), style = MaterialTheme.typography.bodyMedium, color = c.danger)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (tile.kind == TileKind.CALL || tile.kind == TileKind.APP) {
                IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) { Icon(Icons.Filled.Edit, stringResource(R.string.edit), tint = c.ink) }
            }
            IconButton(onClick = { onUp?.invoke() }, enabled = onUp != null, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.ArrowUpward, stringResource(R.string.move_up), tint = if (onUp != null) c.ink else c.outline)
            }
            IconButton(onClick = { onDown?.invoke() }, enabled = onDown != null, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.ArrowDownward, stringResource(R.string.move_down), tint = if (onDown != null) c.ink else c.outline)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) { Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = c.danger) }
        }
    }
}

/** A person to call: name, number and photo. Contacts and photos are picked, never read in bulk. */
@Composable
fun CallEditor(activity: MainActivity, initial: TileConfig, onDismiss: () -> Unit, onSave: (TileConfig) -> Unit) {
    val c = LocalEasyColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photos = activity.graph.photos
    var name by remember { mutableStateOf(initial.label) }
    var phone by remember { mutableStateOf(initial.phone) }
    var photo by remember { mutableStateOf(initial.photo) }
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
        if (name.isBlank()) name = picked.name
        phone = picked.phone
        if (photo.isBlank() && picked.photoUri != null) scope.launch {
            photos.import(picked.photoUri, PhotoStore.TILE_PREFIX)?.let { photo = it }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.call_editor_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(stringResource(R.string.call_pick_contact), Modifier.fillMaxWidth(), icon = Icons.Filled.Contacts) {
                    activity.launchPicker { pickContact.launch(Unit) }
                }
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(40) }, singleLine = true,
                    label = { Text(stringResource(R.string.call_name)) }, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it.take(24) }, singleLine = true,
                    label = { Text(stringResource(R.string.call_number)) }, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = phone.isNotBlank() && !PhoneNumbers.isDialable(PhoneNumbers.clean(phone)),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val p = preview
                    if (p != null) {
                        Image(p, null, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(CircleShape))
                        Spacer(Modifier.width(12.dp))
                    }
                    SecondaryButton(stringResource(if (p == null) R.string.call_add_photo else R.string.call_change_photo), icon = Icons.Filled.Photo) {
                        activity.launchPicker { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    }
                }
                Explain(stringResource(R.string.call_photo_explain))
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(initial.copy(label = name.trim(), phone = PhoneNumbers.clean(phone), photo = photo)) },
                enabled = name.isNotBlank() && PhoneNumbers.isDialable(PhoneNumbers.clean(phone)),
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        containerColor = c.surface,
    )
}

private data class AppEntry(val pkg: String, val label: String, val icon: ImageBitmap?)

@Composable
private fun AppPicker(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val apps by produceState<List<AppEntry>?>(null) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                .map { it.activityInfo.packageName }
                .distinct()
                .filter { it != context.packageName }
                .mapNotNull { pkg ->
                    try {
                        val info = pm.getApplicationInfo(pkg, 0)
                        AppEntry(pkg, pm.getApplicationLabel(info).toString(), pm.getApplicationIcon(info).toBitmap(96, 96).asImageBitmap())
                    } catch (e: Exception) {
                        null
                    }
                }
                .sortedBy { it.label.lowercase() }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_pick_title)) },
        text = {
            val list = apps
            if (list == null) {
                Text(stringResource(R.string.loading))
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(list, key = { it.pkg }) { app ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPick(app.pkg) }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            app.icon?.let { Image(it, null, Modifier.size(40.dp)) }
                            Spacer(Modifier.width(12.dp))
                            Text(app.label, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** The family album the Photos tile opens. */
@Composable
fun AlbumSection(activity: MainActivity, onBack: () -> Unit) {
    val c = LocalEasyColors.current
    val photos = activity.graph.photos
    val names by photos.album.collectAsState()
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(30)) { uris ->
        scope.launch { uris.forEach { photos.import(it, PhotoStore.ALBUM_PREFIX) } }
    }
    CarerScaffold(stringResource(R.string.section_album), onBack = onBack) {
        Explain(stringResource(R.string.album_explain))
        PrimaryButton(stringResource(R.string.album_add), Modifier.fillMaxWidth(), icon = Icons.Filled.Add) {
            activity.launchPicker { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        }
        Text(stringResource(R.string.album_count_carer, names.size), style = MaterialTheme.typography.titleMedium, color = c.ink)
        names.reversed().chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { name ->
                    val bmp by produceState<ImageBitmap?>(null, name) { value = photos.load(name) }
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(c.outline)) {
                        bmp?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(1f)) }
                        IconButton(
                            onClick = { photos.delete(name) },
                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(40.dp).clip(CircleShape).background(c.surface),
                        ) { Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = c.danger) }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
