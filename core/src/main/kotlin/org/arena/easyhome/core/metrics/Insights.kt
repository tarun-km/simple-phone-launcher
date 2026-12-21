package org.arena.easyhome.core.metrics

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DayCount(val date: LocalDate, val count: Int)

/**
 * The numbers a carer sees. They map to the product's success measures in README.md:
 * calls placed unaided within a minute, carer setup under 10 minutes, zero accidental exits.
 */
data class Insights(
    /** Calls per day, oldest first, ending today. */
    val callsByDay: List<DayCount>,
    val calls: Int,
    val opens: Int,
    val medianTimeToCallMs: Long?,
    /** Share of calls placed within 60 s of the home screen appearing, 0..1. */
    val callsUnderMinute: Double?,
    val misTaps: Int,
    /** Mis-taps divided by (opens + mis-taps), 0..1. */
    val misTapRate: Double?,
    val exitsBlocked: Int,
    val exitsUnplanned: Int,
    /** Tile id to times opened, most used first. */
    val tileOpens: List<Pair<String, Int>>,
    /** Opens per hour of the day, 24 entries. */
    val activeHours: List<Int>,
    val sos: Int,
    val carerFailures: Int,
    val lastSetupMs: Long?,
    val photoViews: Int,
    /** Calls stopped before they started. */
    val callsStopped: Int,
    val days: Int,
) {
    companion object {
        const val UNDER_MINUTE_MS = 60_000L
    }
}

object InsightsCalculator {

    /**
     * @param days window length ending with [today].
     * @param variant when set, only events from that layout trial arm count.
     */
    fun compute(events: List<Event>, today: LocalDate, zone: ZoneId, days: Int = 7, variant: String? = null): Insights {
        val first = today.minusDays((days - 1).toLong())
        val fromMs = first.atStartOfDay(zone).toInstant().toEpochMilli()
        val toMs = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val inWindow = events.filter { it.at in fromMs until toMs && (variant == null || it.variant == variant) }

        val callEvents = inWindow.filter { it.type == EventType.CALL_START }
        val perDay = callEvents.groupingBy { dateOf(it.at, zone) }.eachCount()
        val callsByDay = (0 until days).map { i ->
            val d = first.plusDays(i.toLong())
            DayCount(d, perDay[d] ?: 0)
        }
        val ttc = callEvents.map { it.value }.filter { it > 0 }
        val opens = inWindow.count { it.type == EventType.TILE_OPEN }
        val misTaps = inWindow.count {
            it.type == EventType.DEAD_TAP || it.type == EventType.TAP_FILTERED ||
                it.type == EventType.HOLD_CANCELLED || it.type == EventType.CONFIRM_EXPIRED
        }
        val hours = IntArray(24)
        inWindow.filter { it.type == EventType.TILE_OPEN }.forEach {
            hours[Instant.ofEpochMilli(it.at).atZone(zone).hour]++
        }
        val tileOpens = inWindow.filter { it.type == EventType.TILE_OPEN && it.tile.isNotEmpty() }
            .groupingBy { it.tile }.eachCount()
            .toList().sortedByDescending { it.second }

        return Insights(
            callsByDay = callsByDay,
            calls = callEvents.size,
            opens = opens,
            medianTimeToCallMs = median(ttc),
            callsUnderMinute = if (ttc.isEmpty()) null else ttc.count { it <= Insights.UNDER_MINUTE_MS }.toDouble() / ttc.size,
            misTaps = misTaps,
            misTapRate = if (opens + misTaps == 0) null else misTaps.toDouble() / (opens + misTaps),
            exitsBlocked = inWindow.count { it.type == EventType.EXIT_BLOCKED },
            exitsUnplanned = inWindow.count { it.type == EventType.EXIT_UNPLANNED },
            tileOpens = tileOpens,
            activeHours = hours.toList(),
            sos = inWindow.count { it.type == EventType.SOS },
            carerFailures = inWindow.count { it.type == EventType.CARER_FAIL },
            lastSetupMs = events.lastOrNull { it.type == EventType.SETUP_DONE }?.value,
            photoViews = inWindow.count { it.type == EventType.PHOTO_VIEW },
            callsStopped = inWindow.count { it.type == EventType.CALL_STOPPED },
            days = days,
        )
    }

    fun median(values: List<Long>): Long? {
        if (values.isEmpty()) return null
        val s = values.sorted()
        val mid = s.size / 2
        return if (s.size % 2 == 1) s[mid] else (s[mid - 1] + s[mid]) / 2
    }

    private fun dateOf(at: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
}
