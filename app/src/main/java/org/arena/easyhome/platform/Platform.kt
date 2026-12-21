package org.arena.easyhome.platform

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.arena.easyhome.core.config.Contact
import org.arena.easyhome.core.config.PhoneNumbers
import org.arena.easyhome.core.sos.GeoPoint

fun Context.has(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/** Intents for each tile, with fallbacks for cheap phones that lack an app. */
object Intents {
    /** Direct call when allowed (one tap, no second screen); otherwise the dialler with the number filled in. */
    fun call(context: Context, phone: String): Intent {
        val uri = Uri.fromParts("tel", PhoneNumbers.clean(phone), null)
        return if (context.has(Manifest.permission.CALL_PHONE)) Intent(Intent.ACTION_CALL, uri) else Intent(Intent.ACTION_DIAL, uri)
    }

    fun camera(): Intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)

    fun gallery(): Intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)

    fun app(context: Context, pkg: String): Intent? = context.packageManager.getLaunchIntentForPackage(pkg)

    fun sms(phone: String, text: String): Intent =
        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + PhoneNumbers.clean(phone))).putExtra("sms_body", text)

    fun voiceSettings(): Intent = Intent("com.android.settings.TTS_SETTINGS")

    fun appSettings(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))

    fun start(context: Context, intent: Intent?): Boolean {
        if (intent == null) return false
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }
}

/** Device admin receiver, needed only for the optional strong lock (device owner). */
class EasyHomeAdminReceiver : DeviceAdminReceiver()

/**
 * Keeping the person on the home screen. Three levels:
 * 1. Default home app: the Home button always comes back here.
 * 2. Back blocked and the system bars hidden (always, from the activity).
 * 3. Strong lock: when a carer makes EasyHome the device owner over USB, Android lock task
 *    mode allows only EasyHome and the apps its tiles open, with no notifications.
 */
class Kiosk(private val context: Context) {
    private val dpm = context.getSystemService(DevicePolicyManager::class.java)
    private val admin = ComponentName(context, EasyHomeAdminReceiver::class.java)

    fun isDefaultHome(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val info = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return info?.activityInfo?.packageName == context.packageName
    }

    /** The system "choose home app" request on Android 10+, or the home settings page. */
    fun homeRequestIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = context.getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
                return roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun isDeviceOwner(): Boolean = dpm?.isDeviceOwnerApp(context.packageName) == true

    val adbCommand: String get() = "adb shell dpm set-device-owner ${context.packageName}/${EasyHomeAdminReceiver::class.java.name}"

    /** Allows only EasyHome and the apps its tiles need while locked. */
    fun allowPackages(extra: Collection<String>) {
        if (!isDeviceOwner()) return
        val pm = context.packageManager
        val needed = buildSet {
            add(context.packageName)
            addAll(extra)
            context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage?.let { add(it) }
            pm.resolveActivity(Intents.camera(), 0)?.activityInfo?.packageName?.let { add(it) }
            pm.resolveActivity(Intents.gallery(), 0)?.activityInfo?.packageName?.let { add(it) }
            add("com.android.server.telecom")
        }
        dpm?.setLockTaskPackages(admin, needed.toTypedArray())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // Keep the power menu so the phone can still be switched off.
            dpm?.setLockTaskFeatures(admin, DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS)
        }
    }

    fun isLockTaskActive(): Boolean {
        val am = context.getSystemService(ActivityManager::class.java) ?: return false
        return am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    @Suppress("DEPRECATION")
    fun releaseDeviceOwner() {
        if (isDeviceOwner()) dpm?.clearDeviceOwnerApp(context.packageName)
    }
}

data class SosOutcome(val messagesSent: Int, val messagesFailed: Int, val calling: Boolean, val hadLocation: Boolean, val smsAllowed: Boolean)

/**
 * The SOS sequence: get a location fix quickly if allowed, text every SOS contact, then call the
 * first one. Each step can fail on its own and the screen says exactly which did.
 */
class SosRunner(private val context: Context) {

    suspend fun locate(timeoutMs: Long = 8_000): GeoPoint? {
        if (!context.has(Manifest.permission.ACCESS_FINE_LOCATION) && !context.has(Manifest.permission.ACCESS_COARSE_LOCATION)) return null
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val fresh = lastKnown(lm)?.takeIf { System.currentTimeMillis() - it.time < 5 * 60_000 }
        if (fresh != null) return fresh.toPoint()
        val current = withTimeoutOrNull(timeoutMs) { currentLocation(lm) }
        return (current ?: lastKnown(lm))?.toPoint()
    }

    fun sendTexts(contacts: List<Contact>, text: String): Pair<Int, Int> {
        if (!context.has(Manifest.permission.SEND_SMS)) return 0 to contacts.size
        @Suppress("DEPRECATION")
        val sms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
            ?: return 0 to contacts.size
        var sent = 0
        var failed = 0
        for (c in contacts) {
            try {
                sms.sendMultipartTextMessage(c.phone, null, sms.divideMessage(text), null, null)
                sent++
            } catch (e: Exception) {
                failed++
            }
        }
        return sent to failed
    }

    @SuppressLint("MissingPermission")
    private fun lastKnown(lm: LocationManager): Location? = try {
        lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
    } catch (e: SecurityException) {
        null
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(lm: LocationManager): Location? = suspendCancellableCoroutine { cont ->
        val provider = when {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }
        if (provider == null) {
            cont.resume(null)
            return@suspendCancellableCoroutine
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                lm.getCurrentLocation(provider, signal, context.mainExecutor) { loc -> if (cont.isActive) cont.resume(loc) }
            } else {
                val listener = object : android.location.LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (cont.isActive) cont.resume(location)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                cont.invokeOnCancellation { lm.removeUpdates(listener) }
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }
        } catch (e: Exception) {
            if (cont.isActive) cont.resume(null)
        }
    }

    private fun Location.toPoint() = GeoPoint(latitude, longitude, if (hasAccuracy()) accuracy else null)
}
