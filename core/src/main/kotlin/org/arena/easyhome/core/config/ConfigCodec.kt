package org.arena.easyhome.core.config

import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlinx.serialization.json.Json

/**
 * Turns a [HomeConfig] into a setup link a carer can send over WhatsApp or show as a QR code:
 *
 *     easyhome://setup?v=1&d=<deflated JSON, base64url>&h=<checksum>
 *
 * Photos never leave the phone. The checksum catches broken or edited links; it is not a
 * secret. Applying a link on a phone that has a carer PIN always asks for that PIN.
 */
object ConfigCodec {
    const val SCHEME = "easyhome"
    const val HOST = "setup"
    const val LINK_VERSION = 1
    private const val MAX_INFLATED_BYTES = 64 * 1024
    private const val CHECKSUM_SALT = "easyhome-setup-v1"

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val compactJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    fun toJson(config: HomeConfig): String = json.encodeToString(HomeConfig.serializer(), config)

    fun fromJson(text: String): HomeConfig = ConfigValidator.normalize(json.decodeFromString(HomeConfig.serializer(), text))

    /** What a setup link carries: no photos or voice recordings, no running trial, no local "done" flag. */
    fun shareable(config: HomeConfig): HomeConfig = config.copy(
        tiles = config.tiles.map { it.copy(photo = "", voice = "") },
        trial = null,
        setupDone = false,
    )

    fun toShareLink(config: HomeConfig): String {
        val payload = compactJson.encodeToString(HomeConfig.serializer(), shareable(config)).toByteArray(Charsets.UTF_8)
        val data = Base64.getUrlEncoder().withoutPadding().encodeToString(deflate(payload))
        return "$SCHEME://$HOST?v=$LINK_VERSION&d=$data&h=${checksum(payload)}"
    }

    sealed interface ParseResult {
        data class Ok(val config: HomeConfig) : ParseResult
        data class Error(val reason: Reason) : ParseResult
    }

    enum class Reason { NOT_A_SETUP_LINK, NEWER_VERSION, DAMAGED, TOO_LARGE }

    fun parseShareLink(link: String): ParseResult {
        val trimmed = link.trim()
        val prefix = "$SCHEME://$HOST?"
        if (!trimmed.startsWith(prefix)) return ParseResult.Error(Reason.NOT_A_SETUP_LINK)
        val params = trimmed.removePrefix(prefix).split('&').mapNotNull {
            val i = it.indexOf('=')
            if (i <= 0) null else it.substring(0, i) to it.substring(i + 1)
        }.toMap()
        val version = params["v"]?.toIntOrNull() ?: return ParseResult.Error(Reason.NOT_A_SETUP_LINK)
        if (version > LINK_VERSION) return ParseResult.Error(Reason.NEWER_VERSION)
        val data = params["d"] ?: return ParseResult.Error(Reason.NOT_A_SETUP_LINK)
        val hash = params["h"] ?: return ParseResult.Error(Reason.DAMAGED)
        val payload = try {
            inflate(Base64.getUrlDecoder().decode(data))
        } catch (e: TooLarge) {
            return ParseResult.Error(Reason.TOO_LARGE)
        } catch (e: Exception) {
            return ParseResult.Error(Reason.DAMAGED)
        }
        if (!MessageDigest.isEqual(checksum(payload).toByteArray(), hash.toByteArray())) return ParseResult.Error(Reason.DAMAGED)
        return try {
            val config = compactJson.decodeFromString(HomeConfig.serializer(), payload.toString(Charsets.UTF_8))
            ParseResult.Ok(ConfigValidator.normalize(config))
        } catch (e: Exception) {
            ParseResult.Error(Reason.DAMAGED)
        }
    }

    private fun checksum(payload: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(CHECKSUM_SALT.toByteArray(Charsets.UTF_8))
        md.update(payload)
        return md.digest().take(8).joinToString("") { "%02x".format(it) }
    }

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) out.write(buf, 0, deflater.deflate(buf))
        deflater.end()
        return out.toByteArray()
    }

    private class TooLarge : Exception()

    private fun inflate(input: ByteArray): ByteArray {
        val inflater = Inflater()
        inflater.setInput(input)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        try {
            while (!inflater.finished()) {
                val n = inflater.inflate(buf)
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) throw IllegalStateException("truncated")
                out.write(buf, 0, n)
                if (out.size() > MAX_INFLATED_BYTES) throw TooLarge()
            }
        } finally {
            inflater.end()
        }
        return out.toByteArray()
    }
}
