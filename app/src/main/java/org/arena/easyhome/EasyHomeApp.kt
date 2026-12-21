package org.arena.easyhome

import android.app.Application
import android.content.Context
import org.arena.easyhome.data.ConfigStore
import org.arena.easyhome.data.EventLog
import org.arena.easyhome.data.PhotoStore
import org.arena.easyhome.data.PinStore
import org.arena.easyhome.data.VoiceStore
import org.arena.easyhome.platform.Kiosk
import org.arena.easyhome.platform.Speaker

/** Plain constructor wiring: few objects, no framework, easy to read on a 2 GB phone. */
class AppGraph(app: Application) {
    val config = ConfigStore(app)
    val events = EventLog(app)
    val pins = PinStore(app)
    val photos = PhotoStore(app)
    val voices = VoiceStore(app)
    val speaker = Speaker(app)
    val kiosk = Kiosk(app)
}

class EasyHomeApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        graph.speaker.setLanguage(graph.config.current.languageTag)
        graph.events.pruneIfLarge()
    }
}

val Context.graph: AppGraph get() = (applicationContext as EasyHomeApp).graph
