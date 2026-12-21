package org.arena.easyhome

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.telephony.TelephonyManager
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.arena.easyhome.core.config.ConfigCodec
import org.arena.easyhome.core.config.Contact
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.config.PhoneNumbers
import org.arena.easyhome.core.config.TileKind
import org.arena.easyhome.core.metrics.EventType
import org.arena.easyhome.core.metrics.LayoutTrial
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.core.sos.SosMessage
import org.arena.easyhome.data.LocalePrefs
import org.arena.easyhome.platform.Intents
import org.arena.easyhome.platform.SosProgress
import org.arena.easyhome.platform.SosRunner
import org.arena.easyhome.platform.Step
import org.arena.easyhome.ui.CarerSection
import org.arena.easyhome.ui.Screen
import org.arena.easyhome.ui.carer.CarerScreen
import org.arena.easyhome.ui.carer.ImportScreen
import org.arena.easyhome.ui.carer.PinGateScreen
import org.arena.easyhome.ui.home.AlbumScreen
import org.arena.easyhome.ui.home.HomeController
import org.arena.easyhome.ui.home.HomeScreen
import org.arena.easyhome.ui.home.SosScreen
import org.arena.easyhome.ui.home.TileText
import org.arena.easyhome.ui.setup.SetupWizard
import org.arena.easyhome.ui.theme.CarerSpec
import org.arena.easyhome.ui.theme.EasyHomeTheme

class MainActivity : ComponentActivity() {
    val graph: AppGraph get() = applicationContext.graph

    var screen by mutableStateOf<Screen>(Screen.Home)
        private set

    /** Bumped when something outside Compose changes (permissions, home role), so status rows refresh. */
    var systemTick by mutableIntStateOf(0)
        private set

    lateinit var home: HomeController
        private set

    private var intentionalLeaveAt = 0L
    private var stoppedAt = 0L
    private var permissionCallback: ((Map<String, Boolean>) -> Unit)? = null

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        permissionCallback?.invoke(result)
        permissionCallback = null
        systemTick++
    }
    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { systemTick++ }

    override fun attachBaseContext(newBase: Context) {
        val tag = LocalePrefs.read(newBase)
        if (tag.isBlank()) {
            super.attachBaseContext(newBase)
        } else {
            val conf = Configuration(newBase.resources.configuration)
            conf.setLocale(Locale.forLanguageTag(tag))
            super.attachBaseContext(newBase.createConfigurationContext(conf))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        home = HomeController(this)
        if (!graph.config.current.setupDone) screen = Screen.Setup()
        handleIntent(intent)
        setContent { Root(this) }
        graph.speaker.warmUp()
    }

    fun currentSpec(): UiSpec = graph.config.current.spec(LocalDate.now().toEpochDay())

    fun go(next: Screen) {
        val wasCarerSide = screen.isCarerSide
        screen = next
        if (next == Screen.Home) {
            home.clearArmed()
            home.homeShownAt = System.currentTimeMillis()
            graph.events.log(EventType.HOME_SHOWN)
            applyLock()
        }
        if (next.isCarerSide && !wasCarerSide) releaseLock()
        applySystemBars()
    }

    fun onBack() {
        when (val s = screen) {
            Screen.Home -> graph.events.log(EventType.EXIT_BLOCKED)
            Screen.Album, Screen.Sos -> go(Screen.Home)
            is Screen.Gate -> go(if (graph.config.current.setupDone) Screen.Home else Screen.Setup())
            is Screen.Carer -> go(if (s.section == CarerSection.MENU) Screen.Home else Screen.Carer(CarerSection.MENU))
            is Screen.Import -> go(if (graph.config.current.setupDone) Screen.Home else Screen.Setup())
            is Screen.Setup -> Unit
        }
    }

    /** Opens another app on purpose, so leaving the home screen is not counted as a slip. */
    fun launch(intent: Intent?): Boolean {
        intentionalLeaveAt = System.currentTimeMillis()
        return Intents.start(this, intent)
    }

    /** Runs a system picker (photos, contacts) without counting the trip away as a slip. */
    fun launchPicker(block: () -> Unit) {
        intentionalLeaveAt = System.currentTimeMillis()
        block()
    }

    fun requestPermissions(perms: Array<String>, then: (Map<String, Boolean>) -> Unit = {}) {
        intentionalLeaveAt = System.currentTimeMillis()
        permissionCallback = then
        permissionLauncher.launch(perms)
    }

    fun requestHomeRole() {
        intentionalLeaveAt = System.currentTimeMillis()
        roleLauncher.launch(graph.kiosk.homeRequestIntent())
    }

    fun setLanguage(tag: String) {
        graph.config.update { it.copy(languageTag = tag) }
        graph.speaker.setLanguage(tag)
        recreate()
    }

    var strongLockWanted: Boolean
        get() = getSharedPreferences("easyhome_ui", MODE_PRIVATE).getBoolean("strongLock", false)
        set(value) {
            getSharedPreferences("easyhome_ui", MODE_PRIVATE).edit().putBoolean("strongLock", value).apply()
            systemTick++
        }

    private fun applyLock() {
        val kiosk = graph.kiosk
        if (!strongLockWanted || !kiosk.isDeviceOwner() || screen != Screen.Home || kiosk.isLockTaskActive()) return
        kiosk.allowPackages(graph.config.current.tiles.filter { it.kind == TileKind.APP }.map { it.packageName })
        try {
            startLockTask()
        } catch (e: Exception) {
            // Lock task can be refused while a system dialog is open; the next resume tries again.
        }
    }

    fun releaseLock() {
        if (graph.kiosk.isLockTaskActive()) {
            try {
                stopLockTask()
            } catch (e: Exception) {
            }
        }
    }

    /**
     * Android shows a one-time "Viewing full screen" notice. Going full screen on the last setup page
     * means the carer meets it, not the person.
     */
    fun previewFullScreen() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun applySystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (screen.isCarerSide) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            // The notification shade and recent apps are the easiest ways to get lost.
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        if (graph.config.current.keepScreenOn && !screen.isCarerSide) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_VIEW && intent.data?.scheme == ConfigCodec.SCHEME) {
            openSetupLink(intent.dataString ?: "")
            return
        }
        // Debug builds only: lets the screenshot script open a carer page directly.
        val section = if (BuildConfig.DEBUG) intent.getStringExtra("section") else null
        if (section != null) {
            go(if (section == "SETUP") Screen.Setup(intent.getIntExtra("step", 0)) else Screen.Carer(CarerSection.valueOf(section)))
            return
        }
        // Pressing Home while EasyHome is open always comes back to the home screen.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME) &&
            graph.config.current.setupDone && screen !is Screen.Setup && screen !is Screen.Home
        ) {
            go(Screen.Home)
        }
    }

    /** @return null when the link opened, or why it did not. */
    fun openSetupLink(link: String): ConfigCodec.Reason? = when (val r = ConfigCodec.parseShareLink(link)) {
        is ConfigCodec.ParseResult.Ok -> {
            val target = Screen.Import(r.config)
            go(if (graph.pins.hasPin()) Screen.Gate(target) else target)
            null
        }
        is ConfigCodec.ParseResult.Error -> {
            Toast.makeText(this, getString(R.string.import_bad_link), Toast.LENGTH_LONG).show()
            r.reason
        }
    }

    override fun onResume() {
        super.onResume()
        val now = System.currentTimeMillis()
        val config = graph.config.current
        graph.events.variant = LayoutTrial.variantOn(config.trial, LocalDate.now().toEpochDay()) ?: ""
        if (screen.isCarerSide && screen !is Screen.Setup && config.setupDone && stoppedAt > 0 && now - stoppedAt > CARER_TIMEOUT_MS) {
            go(Screen.Home)
        } else if (screen == Screen.Home) {
            home.homeShownAt = now
            graph.events.log(EventType.HOME_SHOWN)
            applyLock()
        }
        applySystemBars()
        systemTick++
    }

    override fun onStop() {
        super.onStop()
        val now = System.currentTimeMillis()
        val interactive = getSystemService(PowerManager::class.java)?.isInteractive ?: false
        // Not exits: the screen turning off, a tile opening something, or the phone's own call screen
        // (which can appear seconds after a tile is tapped, or on its own for an incoming call).
        val callAudio = (getSystemService(AudioManager::class.java)?.mode ?: AudioManager.MODE_NORMAL) != AudioManager.MODE_NORMAL
        if (screen == Screen.Home && !isChangingConfigurations && interactive && !callAudio && now - intentionalLeaveAt > LEAVE_WINDOW_MS) {
            graph.events.log(EventType.EXIT_UNPLANNED)
        }
        stoppedAt = now
    }

    /** People who get the SOS text; the first one is called. Falls back to the first call tile. */
    fun helpContacts(config: HomeConfig = graph.config.current): List<Contact> =
        config.sos.contacts.ifEmpty {
            config.tiles.filter { it.kind == TileKind.CALL && PhoneNumbers.isDialable(it.phone) }
                .take(1).map { Contact(TileText.label(this, it), it.phone) }
        }

    /** Progress of the running SOS, or null. Kept here so it survives the dialler covering the screen. */
    var sos by mutableStateOf<SosProgress?>(null)
        private set
    private var sosJob: Job? = null

    fun startSos() {
        val config = graph.config.current
        val contacts = helpContacts(config)
        sosJob?.cancel()
        sos = SosProgress(texts = contacts.map { Step.WAITING })
        go(Screen.Sos)
        if (contacts.isEmpty()) return
        sosJob = lifecycleScope.launch {
            val runner = SosRunner(this@MainActivity)
            val place = if (config.sos.sendLocation) runner.locate() else null
            sos = sos?.copy(location = if (place != null) Step.DONE else Step.FAILED)
            val locale = resources.configuration.locales[0] ?: Locale.getDefault()
            val text = SosMessage.compose(
                getString(R.string.sos_message),
                config.personName.ifBlank { getString(R.string.sos_someone) },
                LocalDateTime.now().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)),
                place,
                getString(R.string.sos_no_location),
                getString(R.string.sos_old_location),
            )
            contacts.forEachIndexed { i, contact ->
                launch {
                    val ok = runner.sendText(contact, text)
                    sos = sos?.let { p -> p.copy(texts = p.texts.toMutableList().also { it[i] = if (ok) Step.DONE else Step.FAILED }) }
                }
            }
            // The call does not wait for the texts to be confirmed.
            callHelp(contacts.first())
        }
    }

    fun callHelp(contact: Contact) {
        val airplane = Settings.Global.getInt(contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        val simReady = getSystemService(TelephonyManager::class.java)?.simState == TelephonyManager.SIM_STATE_READY
        // The dialler still opens, because it can offer to turn the radio on, but this is not "calling".
        val started = launch(Intents.call(this, contact.phone)) && !airplane && simReady
        sos = sos?.copy(call = if (started) Step.DONE else Step.FAILED)
    }

    companion object {
        /** A slow phone can take this long to bring another app to the front after a tap. */
        const val LEAVE_WINDOW_MS = 10_000L

        /** Carer settings close themselves if the phone is left for two minutes. */
        const val CARER_TIMEOUT_MS = 2 * 60_000L
    }
}

/** A clock that ticks on the second, so the time on screen is never stale. */
@Composable
fun rememberNow(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1_000L - LocalTime.now().nano / 1_000_000L % 1_000L)
        }
    }
    return now
}

@Composable
fun Root(activity: MainActivity) {
    val graph = activity.graph
    val config by graph.config.state.collectAsStateWithLifecycle()
    val now = rememberNow()
    val epochDay = now.toLocalDate().toEpochDay()
    val spec = remember(config, epochDay) { config.spec(epochDay) }
    BackHandler { activity.onBack() }
    when (val screen = activity.screen) {
        Screen.Home -> EasyHomeTheme(spec) {
            HomeScreen(
                config = config, spec = spec, now = now, controller = activity.home, photos = graph.photos,
                onSpeakToday = {
                    graph.speaker.speak(it)
                    graph.events.log(EventType.TIME_SPOKEN)
                },
                onCarerHold = { activity.go(Screen.Gate(Screen.Carer())) },
            )
        }
        Screen.Album -> EasyHomeTheme(spec) {
            AlbumScreen(graph.photos, onPhotoShown = { graph.events.log(EventType.PHOTO_VIEW) }, onHome = { activity.go(Screen.Home) })
        }
        Screen.Sos -> EasyHomeTheme(spec) {
            SosScreen(
                contacts = activity.helpContacts(config),
                photoOf = { contact -> config.tiles.firstOrNull { it.phone == contact.phone }?.photo ?: "" },
                photos = graph.photos,
                progress = activity.sos ?: SosProgress(),
                onCallAgain = { activity.callHelp(it) },
                onHome = { activity.go(Screen.Home) },
            )
        }
        is Screen.Gate -> EasyHomeTheme(CarerSpec) { PinGateScreen(activity, screen.then) }
        is Screen.Carer -> EasyHomeTheme(CarerSpec) { CarerScreen(activity, config, spec, screen.section) }
        is Screen.Setup -> EasyHomeTheme(CarerSpec) { SetupWizard(activity, config, screen.startStep) }
        is Screen.Import -> EasyHomeTheme(CarerSpec) { ImportScreen(activity, config, screen.config) }
    }
}
