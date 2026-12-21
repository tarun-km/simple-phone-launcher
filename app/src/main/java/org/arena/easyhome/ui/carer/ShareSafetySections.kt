package org.arena.easyhome.ui.carer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.launch
import org.arena.easyhome.MainActivity
import org.arena.easyhome.R
import org.arena.easyhome.core.config.ConfigCodec
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.security.PinHasher
import org.arena.easyhome.ui.theme.LocalEasyColors

object QrCode {
    fun bitmap(text: String, size: Int = 720): Bitmap {
        val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 2)
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(size * size) { i -> if (matrix.get(i % size, i / size)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }
}

/** Set up a second phone (or a parent's phone far away) from this one, by link or QR code. */
@Composable
fun ShareSection(activity: MainActivity, config: HomeConfig, onBack: () -> Unit) {
    val context = LocalContext.current
    val link = remember(config) { ConfigCodec.toShareLink(config) }
    val qr = remember(link) { QrCode.bitmap(link).asImageBitmap() }
    var pasted by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val badLink = stringResource(R.string.import_bad_link)
    CarerScaffold(stringResource(R.string.section_share), onBack = onBack) {
        Explain(stringResource(R.string.share_explain))
        CarerCard {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(
                    qr, contentDescription = stringResource(R.string.share_qr_description),
                    modifier = Modifier.size(260.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(8.dp),
                )
            }
            Explain(stringResource(R.string.share_what, link.length))
        }
        PrimaryButton(stringResource(R.string.share_send), Modifier.fillMaxWidth(), icon = Icons.Filled.Share) {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link)
            activity.launch(Intent.createChooser(send, context.getString(R.string.share_send)))
        }
        SecondaryButton(stringResource(R.string.share_copy), Modifier.fillMaxWidth(), icon = Icons.Filled.ContentCopy) {
            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("EasyHome", link))
            Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
        }
        CarerCard {
            CardTitle(stringResource(R.string.share_apply_title))
            Field(pasted, { pasted = it.trim(); error = null }, stringResource(R.string.share_paste))
            error?.let { Text(it, color = LocalEasyColors.current.danger) }
            PrimaryButton(stringResource(R.string.share_apply), enabled = pasted.isNotBlank()) {
                if (activity.openSetupLink(pasted) != null) error = badLink
            }
        }
    }
}

/** Enter a new PIN twice. */
@Composable
fun PinSetup(onDone: (String) -> Unit) {
    var first by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var mismatch by remember { mutableStateOf(false) }
    Text(
        stringResource(if (first == null) R.string.pin_new else R.string.pin_confirm),
        style = MaterialTheme.typography.titleLarge, color = LocalEasyColors.current.ink,
    )
    if (mismatch) Text(stringResource(R.string.pin_mismatch), color = LocalEasyColors.current.danger)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        PinPad(pin, onDigit = { if (pin.length < 8) pin += it }, onDelete = { pin = pin.dropLast(1) })
    }
    PrimaryButton(stringResource(R.string.next), Modifier.fillMaxWidth(), enabled = PinHasher.isValidPin(pin)) {
        val f = first
        if (f == null) {
            first = pin
            mismatch = false
        } else if (f == pin) {
            onDone(pin)
        } else {
            first = null
            mismatch = true
        }
        pin = ""
    }
}

@Composable
fun HomeRoleCard(activity: MainActivity) {
    @Suppress("UNUSED_VARIABLE") val tick = activity.systemTick
    val isHome = activity.graph.kiosk.isDefaultHome()
    CarerCard {
        CardTitle(stringResource(R.string.home_title))
        StatusRow(isHome, stringResource(if (isHome) R.string.home_yes else R.string.home_no))
        Explain(stringResource(R.string.home_explain))
        if (!isHome) PrimaryButton(stringResource(R.string.home_make), Modifier.fillMaxWidth()) { activity.requestHomeRole() }
    }
}

/** Staying on the home screen, the carer PIN, and a clear way back to a normal phone. */
@Composable
fun SafetySection(activity: MainActivity, config: HomeConfig, onBack: () -> Unit) {
    val c = LocalEasyColors.current
    val context = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val tick = activity.systemTick
    val kiosk = activity.graph.kiosk
    val scope = rememberCoroutineScope()
    var showStrong by remember { mutableStateOf(false) }
    var changingPin by remember { mutableStateOf(false) }
    var confirmRelease by remember { mutableStateOf(false) }
    val saved = stringResource(R.string.saved)
    CarerScaffold(stringResource(R.string.section_safety), onBack = onBack) {
        HomeRoleCard(activity)
        CarerCard {
            SwitchRow(stringResource(R.string.keep_screen_on), stringResource(R.string.keep_screen_on_detail), config.keepScreenOn) { on ->
                activity.graph.config.update { it.copy(keepScreenOn = on) }
            }
        }
        CarerCard {
            CardTitle(stringResource(R.string.strong_title))
            Explain(stringResource(R.string.strong_explain))
            if (kiosk.isDeviceOwner()) {
                SwitchRow(stringResource(R.string.strong_switch), stringResource(R.string.strong_switch_detail), activity.strongLockWanted) {
                    activity.strongLockWanted = it
                }
                SecondaryButton(stringResource(R.string.strong_release)) { confirmRelease = true }
            } else {
                if (!showStrong) {
                    SecondaryButton(stringResource(R.string.strong_show)) { showStrong = true }
                    return@CarerCard
                }
                Explain(stringResource(R.string.strong_steps))
                Text(kiosk.adbCommand, fontFamily = FontFamily.Monospace, color = c.ink, style = MaterialTheme.typography.bodyMedium)
                SecondaryButton(stringResource(R.string.share_copy), icon = Icons.Filled.ContentCopy) {
                    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("adb", kiosk.adbCommand))
                    Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
                }
            }
        }
        CarerCard {
            CardTitle(stringResource(R.string.pin_section))
            if (changingPin) {
                PinSetup { pin ->
                    scope.launch {
                        activity.graph.pins.setPin(pin)
                        changingPin = false
                        Toast.makeText(context, saved, Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Explain(stringResource(R.string.pin_section_explain))
                SecondaryButton(stringResource(R.string.pin_change)) { changingPin = true }
            }
        }
        CarerCard {
            CardTitle(stringResource(R.string.normal_title))
            Explain(stringResource(R.string.normal_explain))
            SecondaryButton(stringResource(R.string.normal_open)) {
                activity.releaseLock()
                activity.launch(Intent(Settings.ACTION_HOME_SETTINGS))
            }
        }
    }
    if (confirmRelease) {
        AlertDialog(
            onDismissRequest = { confirmRelease = false },
            title = { Text(stringResource(R.string.strong_release)) },
            text = { Text(stringResource(R.string.strong_release_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    activity.releaseLock()
                    activity.strongLockWanted = false
                    kiosk.releaseDeviceOwner()
                    confirmRelease = false
                }) { Text(stringResource(R.string.strong_release)) }
            },
            dismissButton = { TextButton(onClick = { confirmRelease = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
