package org.arena.easyhome.core.metrics

import java.time.LocalDate
import java.time.ZoneId
import org.arena.easyhome.core.config.TrialConfig

/**
 * A carer-run A/B trial on one person: layout A on even days, B on odd days, then compare
 * time-to-call and mis-taps. Alternating days balances weekdays and weekends between arms.
 * One person is not a population: the result says what works for this person, nothing more.
 */
object LayoutTrial {
    const val MIN_CALLS_PER_ARM = 8
    const val MIN_DAYS_PER_ARM = 3

    fun variantOn(trial: TrialConfig?, epochDay: Long): String? {
        if (trial == null) return null
        val d = epochDay - trial.startEpochDay
        if (d < 0 || d >= trial.days) return null
        return if (d % 2 == 0L) "A" else "B"
    }

    fun isFinished(trial: TrialConfig, epochDay: Long): Boolean = epochDay - trial.startEpochDay >= trial.days

    fun dayOf(trial: TrialConfig, epochDay: Long): Int = (epochDay - trial.startEpochDay + 1).toInt().coerceIn(0, trial.days)

    data class Arm(val variant: String, val calls: Int, val medianTimeToCallMs: Long?, val misTapRate: Double?, val activeDays: Int)

    data class Result(val a: Arm, val b: Arm, val enoughData: Boolean, val fasterArm: String?, val steadierArm: String?)

    fun evaluate(events: List<Event>, trial: TrialConfig, zone: ZoneId): Result {
        val start = LocalDate.ofEpochDay(trial.startEpochDay)
        val end = start.plusDays((trial.days - 1).toLong())
        val arms = listOf("A", "B").map { v ->
            val ins = InsightsCalculator.compute(events, end, zone, trial.days, variant = v)
            Arm(v, ins.calls, ins.medianTimeToCallMs, ins.misTapRate, ins.callsByDay.count { it.count > 0 })
        }
        val (a, b) = arms
        val enough = arms.all { it.calls >= MIN_CALLS_PER_ARM && it.activeDays >= MIN_DAYS_PER_ARM }
        val faster = if (!enough || a.medianTimeToCallMs == null || b.medianTimeToCallMs == null) null
        else if (a.medianTimeToCallMs < b.medianTimeToCallMs) "A" else if (b.medianTimeToCallMs < a.medianTimeToCallMs) "B" else null
        val steadier = if (!enough || a.misTapRate == null || b.misTapRate == null) null
        else if (a.misTapRate < b.misTapRate) "A" else if (b.misTapRate < a.misTapRate) "B" else null
        return Result(a, b, enough, faster, steadier)
    }
}
