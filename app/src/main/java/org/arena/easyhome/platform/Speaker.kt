package org.arena.easyhome.platform

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class VoiceStatus { STARTING, READY, LANGUAGE_MISSING, NO_ENGINE }

/**
 * Spoken labels through the phone's own offline text-to-speech engine. If the chosen language
 * has no voice installed it falls back to the phone's language and says so in carer settings.
 */
class Speaker(private val context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private var locale: Locale = Locale.getDefault()
    private val _status = MutableStateFlow(VoiceStatus.STARTING)
    val status: StateFlow<VoiceStatus> = _status

    fun warmUp() {
        if (tts == null) tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(result: Int) {
        ready = result == TextToSpeech.SUCCESS
        if (!ready) {
            _status.value = VoiceStatus.NO_ENGINE
            return
        }
        tts?.setSpeechRate(0.9f)
        applyLocale()
        pending?.let { speak(it) }
        pending = null
    }

    fun setLanguage(tag: String) {
        locale = if (tag.isBlank()) Locale.getDefault() else Locale.forLanguageTag(tag)
        if (ready) applyLocale()
    }

    private fun applyLocale() {
        val engine = tts ?: return
        val r = engine.setLanguage(locale)
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.getDefault())
            _status.value = VoiceStatus.LANGUAGE_MISSING
        } else {
            _status.value = VoiceStatus.READY
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        warmUp()
        if (!ready) {
            pending = text
            return
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "easyhome")
    }

    fun stop() {
        tts?.stop()
    }
}
