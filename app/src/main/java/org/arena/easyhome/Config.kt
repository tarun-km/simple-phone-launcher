package org.arena.easyhome

/**
 * Settings a carer sets once. Hard-coded for the first slice; a later slice
 * will read them from a PIN-protected carer screen and signed QR/JSON config.
 */
object Config {
    /** Number the "Call family" tile dials. Empty means the dialler opens with no number. */
    const val FAMILY_NUMBER = ""

    /** Package of the one app the "My app" tile opens. Null hides the tile. */
    val CHOSEN_APP_PACKAGE: String? = null
}
