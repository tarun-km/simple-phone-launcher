package org.arena.easyhome.core.time

import java.time.LocalTime
import org.arena.easyhome.core.config.PlanItem

/** Part of the day in words, the strongest orientation cue for people with memory loss. */
enum class DayPhase { MORNING, AFTERNOON, EVENING, NIGHT }

object DayClock {
    fun phase(time: LocalTime): DayPhase = when (time.hour) {
        in 5..11 -> DayPhase.MORNING
        in 12..16 -> DayPhase.AFTERNOON
        in 17..20 -> DayPhase.EVENING
        else -> DayPhase.NIGHT
    }

    private const val SUNRISE_MIN = 6 * 60
    private const val SUNSET_MIN = 18 * 60 + 30

    /**
     * Where the sun is on its arc, 0 at sunrise (06:00) and 1 at sunset (18:30), or null when it
     * is dark and the moon is shown. A fixed day keeps the cue predictable; it is a cue, not astronomy.
     */
    fun sunProgress(time: LocalTime): Float? {
        val m = time.hour * 60 + time.minute
        if (m < SUNRISE_MIN || m > SUNSET_MIN) return null
        return (m - SUNRISE_MIN).toFloat() / (SUNSET_MIN - SUNRISE_MIN)
    }

    /** Index of the plan step happening now (the latest step that has started), or -1 before the first. */
    fun currentStep(plan: List<PlanItem>, time: LocalTime): Int {
        val m = time.hour * 60 + time.minute
        return plan.indexOfLast { it.minuteOfDay <= m }
    }

    /** The next step still to come today, or null when the day's plan is done. */
    fun nextStep(plan: List<PlanItem>, time: LocalTime): PlanItem? {
        val m = time.hour * 60 + time.minute
        return plan.firstOrNull { it.minuteOfDay > m }
    }
}
