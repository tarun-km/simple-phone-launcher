package org.arena.easyhome.data

import android.content.Context
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.arena.easyhome.core.config.ConfigCodec
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.config.ConfigValidator
import org.arena.easyhome.core.metrics.Event
import org.arena.easyhome.core.metrics.EventCodec
import org.arena.easyhome.core.metrics.EventType
import org.arena.easyhome.core.security.AttemptState
import org.arena.easyhome.core.security.Attempts
import org.arena.easyhome.core.security.PinHasher
import org.arena.easyhome.core.security.PinRecord

/** The carer's settings, as JSON in private storage, with the previous version kept as a backup. */
class ConfigStore(private val context: Context) {
    private val file = File(context.filesDir, "config.json")
    private val backup = File(context.filesDir, "config.bak.json")
    private val _state = MutableStateFlow(load())
    val state: StateFlow<HomeConfig> = _state
    val current: HomeConfig get() = _state.value

    private fun load(): HomeConfig {
        for (f in listOf(file, backup)) {
            if (!f.exists()) continue
            try {
                return ConfigCodec.fromJson(f.readText())
            } catch (e: Exception) {
                // Fall through to the backup, then to defaults: the home screen must always open.
            }
        }
        return HomeConfig()
    }

    @Synchronized
    fun update(transform: (HomeConfig) -> HomeConfig) {
        val next = ConfigValidator.normalize(transform(_state.value))
        try {
            if (file.exists()) file.copyTo(backup, overwrite = true)
            val tmp = File(context.filesDir, "config.json.tmp")
            tmp.writeText(ConfigCodec.toJson(next))
            if (!tmp.renameTo(file)) {
                file.delete()
                tmp.renameTo(file)
            }
        } catch (e: IOException) {
            // Keep running with the new settings in memory; the next save tries again.
        }
        _state.value = next
        LocalePrefs.save(context, next.languageTag)
    }
}

/** The UI language must be known before any screen is drawn, so it is mirrored in prefs. */
object LocalePrefs {
    private const val PREFS = "easyhome_ui"
    private const val KEY = "lang"
    fun read(context: Context): String = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
    fun save(context: Context, tag: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
    }
}

/** Append-only event log, written off the main thread. Never leaves the phone. */
class EventLog(context: Context) {
    private val file = File(context.filesDir, "events.csv")
    private val writer = Executors.newSingleThreadExecutor()

    /** Today's layout trial arm, stamped on every event. */
    @Volatile
    var variant: String = ""

    fun log(type: EventType, tile: String = "", value: Long = 0) {
        val e = Event(System.currentTimeMillis(), type, tile, variant, value)
        writer.execute {
            try {
                file.appendText(EventCodec.encode(e) + "\n")
            } catch (ignored: IOException) {
            }
        }
    }

    suspend fun readAll(): List<Event> = withContext(Dispatchers.IO) {
        if (!file.exists()) emptyList() else file.useLines { lines -> lines.mapNotNull(EventCodec::decode).toList() }
    }

    fun clear() {
        writer.execute { file.delete() }
    }

    /** Keeps the newest ~20,000 events (about a year of normal use) once the file passes 1 MB. */
    fun pruneIfLarge() {
        writer.execute {
            if (!file.exists() || file.length() < 1_000_000) return@execute
            val keep = file.readLines().takeLast(20_000)
            file.writeText(keep.joinToString("\n", postfix = "\n"))
        }
    }
}

sealed interface PinCheck {
    data object Ok : PinCheck
    data class Wrong(val failures: Int) : PinCheck
    data class Locked(val remainingMs: Long) : PinCheck
}

/** Carer PIN: only a salted PBKDF2 hash is stored, with a wrong-PIN lockout that survives restarts. */
class PinStore(context: Context) {
    private val prefs = context.getSharedPreferences("easyhome_secure", Context.MODE_PRIVATE)

    fun hasPin(): Boolean = prefs.getString("pin", null)?.let(PinRecord::decode) != null

    suspend fun setPin(pin: String) = withContext(Dispatchers.Default) {
        val record = PinHasher.create(pin)
        prefs.edit().putString("pin", record.encode()).putInt("fails", 0).putLong("locked", 0).apply()
    }

    suspend fun check(pin: String, now: Long = System.currentTimeMillis()): PinCheck = withContext(Dispatchers.Default) {
        val record = prefs.getString("pin", null)?.let(PinRecord::decode) ?: return@withContext PinCheck.Ok
        val state = AttemptState(prefs.getInt("fails", 0), prefs.getLong("locked", 0))
        if (!Attempts.canTry(state, now)) return@withContext PinCheck.Locked(Attempts.remainingLock(state, now))
        if (PinHasher.verify(pin, record)) {
            prefs.edit().putInt("fails", 0).putLong("locked", 0).apply()
            PinCheck.Ok
        } else {
            val next = Attempts.failed(state, now)
            prefs.edit().putInt("fails", next.failures).putLong("locked", next.lockedUntil).apply()
            if (!Attempts.canTry(next, now)) PinCheck.Locked(Attempts.remainingLock(next, now)) else PinCheck.Wrong(next.failures)
        }
    }
}
