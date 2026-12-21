package org.arena.easyhome.core.metrics

/**
 * What the home screen notices. Everything stays on the phone; the carer sees it as Insights.
 * Nothing here records who was called, only which tile.
 */
enum class EventType(val code: String) {
    /** The home screen became visible (start of a "time to call" measurement). */
    HOME_SHOWN("hs"),
    /** A tile was pressed (first touch). */
    TILE_PRESS("tp"),
    /** A tile opened its action. */
    TILE_OPEN("to"),
    /** A call tile placed a call. value = ms since HOME_SHOWN. */
    CALL_START("cs"),
    /** A call was stopped on the "Calling" screen: usually a wrong tap that did no harm. */
    CALL_STOPPED("cx"),
    /** A tap landed on nothing. */
    DEAD_TAP("dt"),
    /** A repeat tap was ignored by the double-action guard. */
    TAP_FILTERED("tf"),
    /** A hold was released before the ring filled. */
    HOLD_CANCELLED("hc"),
    /** A spoken tile was not tapped again in time. */
    CONFIRM_EXPIRED("ce"),
    LABEL_SPOKEN("ls"),
    TIME_SPOKEN("ts"),
    /** Back was pressed on the home screen and ignored. */
    EXIT_BLOCKED("eb"),
    /** The home screen was left without the person choosing a tile (recents, notification, a slip). */
    EXIT_UNPLANNED("eu"),
    CARER_OK("co"),
    CARER_FAIL("cf"),
    SOS("so"),
    SETUP_START("ss"),
    /** value = setup duration in ms. */
    SETUP_DONE("sd"),
    PHOTO_VIEW("pv"),
    ;

    companion object {
        private val byCode = entries.associateBy { it.code }
        fun fromCode(code: String): EventType? = byCode[code]
    }
}

/**
 * @param tile tile id, or empty.
 * @param variant layout trial arm ("A"/"B"), or empty when no trial runs.
 */
data class Event(
    val at: Long,
    val type: EventType,
    val tile: String = "",
    val variant: String = "",
    val value: Long = 0,
)

/** One event per line: `at,type,tile,variant,value`. Small, append-only, easy to inspect. */
object EventCodec {
    fun encode(e: Event): String = "${e.at},${e.type.code},${clean(e.tile)},${clean(e.variant)},${e.value}"

    fun decode(line: String): Event? {
        val p = line.trim().split(',')
        if (p.size != 5) return null
        val at = p[0].toLongOrNull() ?: return null
        val type = EventType.fromCode(p[1]) ?: return null
        val value = p[4].toLongOrNull() ?: return null
        return Event(at, type, p[2], p[3], value)
    }

    private fun clean(s: String): String = s.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(40)
}
