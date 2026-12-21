package org.arena.easyhome.data

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import java.util.UUID

/**
 * Names in the carer's own voice. Cheap phones often have no offline voice for Hindi or Kannada,
 * and a daughter saying "Priya" is easier to recognise than any engine.
 */
class VoiceStore(private val context: Context) {
    private val dir = File(context.filesDir, "voice").apply { mkdirs() }
    private var recorder: MediaRecorder? = null
    private var recording: File? = null
    private var player: MediaPlayer? = null

    fun has(name: String) = name.isNotBlank() && File(dir, name).exists()

    fun startRecording(): Boolean {
        stopPlaying()
        val file = File(dir, "voice-${UUID.randomUUID().toString().take(8)}.m4a")
        @Suppress("DEPRECATION")
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44_100)
            r.setAudioEncodingBitRate(96_000)
            r.setMaxDuration(MAX_MS)
            r.setOutputFile(file.path)
            r.prepare()
            r.start()
            recorder = r
            recording = file
            true
        } catch (e: Exception) {
            r.release()
            file.delete()
            false
        }
    }

    /** @return the saved file name, or null if nothing usable was recorded. */
    fun stopRecording(): String? {
        val r = recorder ?: return null
        val file = recording
        recorder = null
        recording = null
        return try {
            r.stop()
            file?.name
        } catch (e: RuntimeException) {
            // stop() throws when the button was let go before any sound was captured.
            file?.delete()
            null
        } finally {
            r.release()
        }
    }

    fun play(name: String): Boolean {
        if (!has(name)) return false
        stopPlaying()
        return try {
            player = MediaPlayer().apply {
                setDataSource(File(dir, name).path)
                setOnCompletionListener { stopPlaying() }
                prepare()
                start()
            }
            true
        } catch (e: Exception) {
            stopPlaying()
            false
        }
    }

    fun stopPlaying() {
        player?.release()
        player = null
    }

    fun delete(name: String) {
        if (name.isNotBlank()) File(dir, name).delete()
    }

    companion object {
        const val MAX_MS = 6_000
    }
}
