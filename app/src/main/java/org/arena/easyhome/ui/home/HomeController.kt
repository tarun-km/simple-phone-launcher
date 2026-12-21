package org.arena.easyhome.ui.home

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.arena.easyhome.MainActivity
import org.arena.easyhome.R
import org.arena.easyhome.core.config.PhoneNumbers
import org.arena.easyhome.core.config.TileConfig
import org.arena.easyhome.core.config.TileKind
import org.arena.easyhome.core.metrics.EventType
import org.arena.easyhome.core.profile.Activation
import org.arena.easyhome.graph
import org.arena.easyhome.platform.Intents
import org.arena.easyhome.ui.Screen

/**
 * What happens when the person touches the home screen. All of the safety rules live here:
 * repeat taps ignored, speak-before-open, hold-to-open, and every slip counted for the carer.
 */
class HomeController(private val activity: MainActivity) : HomeActions {
    override val interactive = true
    private val graph = activity.graph

    override var armedTile by mutableStateOf<String?>(null)
        private set
    /** Bumped on every action; the screen edge flashes for people who cannot hear the voice. */
    override var flashTick by mutableIntStateOf(0)
        private set

    /** Set for the two seconds between tapping a person and the call starting. */
    override var calling by mutableStateOf<TileConfig?>(null)
        private set

    private var armedAt = 0L
    private var lastActionAt = 0L
    var homeShownAt = System.currentTimeMillis()

    private fun now() = System.currentTimeMillis()
    private fun spec() = activity.currentSpec()
    private fun speak(text: String) = graph.speaker.speak(text)

    /** The carer's own recording wins over the phone's voice. */
    private fun say(tile: TileConfig, text: String) {
        graph.speaker.stop()
        if (!graph.voices.play(tile.voice)) speak(text)
    }

    override fun onPress(tile: TileConfig) {
        graph.events.log(EventType.TILE_PRESS, tile.id)
        val spec = spec()
        // In hold mode the name is said while the ring fills, so the person knows what they are holding.
        if (spec.speakLabels && (spec.activation == Activation.HOLD || tile.kind == TileKind.SOS)) {
            say(tile, TileText.spoken(activity, tile))
        }
    }

    override fun onTap(tile: TileConfig) {
        val spec = spec()
        val now = now()
        if (now - lastActionAt < spec.debounceMillis) {
            graph.events.log(EventType.TAP_FILTERED, tile.id)
            return
        }
        when (spec.activation) {
            Activation.TAP -> activate(tile)
            Activation.SPEAK_THEN_TAP ->
                if (armedTile == tile.id && now - armedAt <= spec.confirmWindowMillis) activate(tile) else arm(tile)
            Activation.HOLD -> Unit
        }
    }

    private fun arm(tile: TileConfig) {
        armedTile = tile.id
        armedAt = now()
        say(tile, TileText.spoken(activity, tile))
        graph.events.log(EventType.LABEL_SPOKEN, tile.id)
    }

    override fun onConfirmExpired(tileId: String) {
        if (armedTile == tileId) {
            armedTile = null
            graph.events.log(EventType.CONFIRM_EXPIRED, tileId)
        }
    }

    override fun onHoldComplete(tile: TileConfig) {
        if (now() - lastActionAt < spec().debounceMillis) {
            graph.events.log(EventType.TAP_FILTERED, tile.id)
            return
        }
        activate(tile)
    }

    override fun onHoldCancelled(tile: TileConfig) {
        graph.events.log(EventType.HOLD_CANCELLED, tile.id)
    }

    /** TalkBack double-tap: already a deliberate action, so it opens directly. */
    override fun onAccessibilityClick(tile: TileConfig) = activate(tile)

    override fun onDeadTap() {
        graph.events.log(EventType.DEAD_TAP)
        armedTile = null
    }

    fun clearArmed() {
        armedTile = null
        calling = null
    }

    override fun cancelCall() {
        val tile = calling ?: return
        calling = null
        graph.speaker.stop()
        graph.voices.stopPlaying()
        // Whatever is under the finger now must not open from the same shaky touch.
        lastActionAt = now()
        graph.events.log(EventType.CALL_STOPPED, tile.id)
    }

    private fun activate(tile: TileConfig) {
        val spec = spec()
        lastActionAt = now()
        armedTile = null
        if (spec.visualFeedback) flashTick++
        if (spec.hapticFeedback) activity.window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        graph.events.log(EventType.TILE_OPEN, tile.id)
        when (tile.kind) {
            TileKind.CALL -> {
                if (!PhoneNumbers.isDialable(tile.phone)) {
                    tell(activity.getString(R.string.speak_no_number))
                    return
                }
                startCall(tile)
            }
            TileKind.CAMERA -> if (!activity.launch(Intents.camera())) tell(activity.getString(R.string.speak_cannot_open))
            TileKind.PHOTOS ->
                if (graph.photos.album.value.isNotEmpty()) activity.go(Screen.Album)
                else if (!activity.launch(Intents.gallery())) tell(activity.getString(R.string.speak_no_photos))
            TileKind.APP -> if (!activity.launch(Intents.app(activity, tile.packageName))) tell(activity.getString(R.string.speak_cannot_open))
            TileKind.SOS -> {
                graph.events.log(EventType.SOS, tile.id)
                activity.startSos()
            }
        }
    }

    private fun startCall(tile: TileConfig) {
        val decidedAfter = now() - homeShownAt
        calling = tile
        if (spec().speakLabels) say(tile, activity.getString(R.string.speak_calling, TileText.label(activity, tile)))
        activity.lifecycleScope.launch {
            delay(CALL_GRACE_MS)
            if (calling !== tile) return@launch
            graph.events.log(EventType.CALL_START, tile.id, decidedAfter)
            if (!activity.launch(Intents.call(activity, tile.phone))) tell(activity.getString(R.string.speak_cannot_open))
            // The dialler covers this screen; clearing it now means coming back shows home, not "Calling".
            delay(1_200)
            if (calling === tile) calling = null
        }
    }

    private fun tell(text: String) {
        speak(text)
        Toast.makeText(activity, text, Toast.LENGTH_LONG).show()
    }

    companion object {
        /** Long enough to notice a wrong tap and stop, short enough not to feel stuck. */
        const val CALL_GRACE_MS = 2_000L
    }
}
