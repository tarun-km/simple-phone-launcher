package org.arena.easyhome.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** A stored carer PIN: only a salted PBKDF2 hash is kept, never the PIN. */
data class PinRecord(val iterations: Int, val salt: ByteArray, val hash: ByteArray) {
    fun encode(): String {
        val b64 = Base64.getEncoder()
        return "v1:$iterations:${b64.encodeToString(salt)}:${b64.encodeToString(hash)}"
    }

    override fun equals(other: Any?): Boolean =
        other is PinRecord && iterations == other.iterations && salt.contentEquals(other.salt) && hash.contentEquals(other.hash)

    override fun hashCode(): Int = 31 * iterations + salt.contentHashCode()

    companion object {
        fun decode(text: String): PinRecord? {
            val parts = text.split(':')
            if (parts.size != 4 || parts[0] != "v1") return null
            return try {
                val b64 = Base64.getDecoder()
                PinRecord(parts[1].toInt(), b64.decode(parts[2]), b64.decode(parts[3]))
            } catch (e: Exception) {
                null
            }
        }
    }
}

object PinHasher {
    /** Tuned to take well under a second on a low-end 2 GB phone. */
    const val ITERATIONS = 60_000

    fun isValidPin(pin: String): Boolean = pin.length in 4..8 && pin.all { it in '0'..'9' }

    fun create(pin: String, iterations: Int = ITERATIONS, random: SecureRandom = SecureRandom()): PinRecord {
        require(isValidPin(pin)) { "PIN must be 4 to 8 digits" }
        val salt = ByteArray(16).also(random::nextBytes)
        return PinRecord(iterations, salt, hash(pin, salt, iterations))
    }

    fun verify(pin: String, record: PinRecord): Boolean =
        isValidPin(pin) && MessageDigest.isEqual(hash(pin, record.salt, record.iterations), record.hash)

    private fun hash(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

/** Wrong-PIN lockout state, kept as plain data so the app can persist it across restarts. */
data class AttemptState(val failures: Int = 0, val lockedUntil: Long = 0)

object Attempts {
    /** After 5 wrong PINs wait 30 seconds; after 10, wait 5 minutes each time. */
    fun lockMillisFor(failures: Int): Long = when {
        failures >= 10 -> 5 * 60_000L
        failures >= 5 -> 30_000L
        else -> 0L
    }

    fun canTry(state: AttemptState, now: Long): Boolean = now >= state.lockedUntil

    fun remainingLock(state: AttemptState, now: Long): Long = (state.lockedUntil - now).coerceAtLeast(0)

    fun failed(state: AttemptState, now: Long): AttemptState {
        val failures = state.failures + 1
        val lock = lockMillisFor(failures)
        return AttemptState(failures, if (lock > 0 && failures % 5 == 0 || failures > 10) now + lock else state.lockedUntil)
    }

    fun succeeded(): AttemptState = AttemptState()
}
