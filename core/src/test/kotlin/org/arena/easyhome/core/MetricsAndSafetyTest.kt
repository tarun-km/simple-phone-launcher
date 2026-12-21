package org.arena.easyhome.core

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.arena.easyhome.core.config.PlanItem
import org.arena.easyhome.core.config.TrialConfig
import org.arena.easyhome.core.metrics.Event
import org.arena.easyhome.core.metrics.EventCodec
import org.arena.easyhome.core.metrics.EventType
import org.arena.easyhome.core.metrics.InsightsCalculator
import org.arena.easyhome.core.metrics.LayoutTrial
import org.arena.easyhome.core.profile.LayoutKind
import org.arena.easyhome.core.profile.SpecOverrides
import org.arena.easyhome.core.security.AttemptState
import org.arena.easyhome.core.security.Attempts
import org.arena.easyhome.core.security.PinHasher
import org.arena.easyhome.core.security.PinRecord
import org.arena.easyhome.core.sos.GeoPoint
import org.arena.easyhome.core.sos.SosMessage
import org.arena.easyhome.core.time.DayClock
import org.arena.easyhome.core.time.DayPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetricsAndSafetyTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 21)
    private fun at(day: LocalDate, h: Int, m: Int = 0) = day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun eventsSurviveTheirFileFormat() {
        val e = Event(123L, EventType.CALL_START, "priya", "B", 42_000)
        assertEquals(e, EventCodec.decode(EventCodec.encode(e)))
        assertNull(EventCodec.decode("garbage"))
        assertNull(EventCodec.decode("1,zz,,,0"))
        // Commas in ids can never break a line.
        assertEquals("abc", EventCodec.decode(EventCodec.encode(Event(1, EventType.TILE_OPEN, "a,b,c")))!!.tile)
    }

    @Test
    fun insightsCountCallsSpeedAndMisTaps() {
        val events = listOf(
            Event(at(today, 9), EventType.CALL_START, "priya", value = 20_000),
            Event(at(today, 9), EventType.TILE_OPEN, "priya"),
            Event(at(today, 18), EventType.CALL_START, "ravi", value = 90_000),
            Event(at(today, 18), EventType.TILE_OPEN, "ravi"),
            Event(at(today.minusDays(1), 10), EventType.CALL_START, "priya", value = 30_000),
            Event(at(today.minusDays(1), 10), EventType.TILE_OPEN, "priya"),
            Event(at(today, 9, 30), EventType.DEAD_TAP),
            Event(at(today, 9, 31), EventType.TAP_FILTERED),
            Event(at(today, 12), EventType.EXIT_BLOCKED),
            // Outside the 7-day window: ignored.
            Event(at(today.minusDays(9), 10), EventType.CALL_START, "priya", value = 1_000),
        )
        val ins = InsightsCalculator.compute(events, today, zone)
        assertEquals(3, ins.calls)
        assertEquals(7, ins.callsByDay.size)
        assertEquals(2, ins.callsByDay.last().count)
        assertEquals(1, ins.callsByDay[5].count)
        assertEquals(30_000L, ins.medianTimeToCallMs)
        assertEquals(2.0 / 3, ins.callsUnderMinute!!, 1e-9)
        assertEquals(2, ins.misTaps)
        assertEquals(2.0 / 5, ins.misTapRate!!, 1e-9)
        assertEquals(1, ins.exitsBlocked)
        assertEquals("priya" to 2, ins.tileOpens.first())
        assertEquals(2, ins.activeHours[9] + ins.activeHours[10])
    }

    @Test
    fun emptyInsightsHaveNoFakeNumbers() {
        val ins = InsightsCalculator.compute(emptyList(), today, zone)
        assertNull(ins.medianTimeToCallMs)
        assertNull(ins.callsUnderMinute)
        assertNull(ins.misTapRate)
    }

    @Test
    fun trialAlternatesDaysAndStopsAtTheEnd() {
        val trial = TrialConfig(startEpochDay = 100, days = 4, b = SpecOverrides(layout = LayoutKind.LIST))
        assertEquals(listOf("A", "B", "A", "B"), (100L..103L).map { LayoutTrial.variantOn(trial, it) })
        assertNull(LayoutTrial.variantOn(trial, 99))
        assertNull(LayoutTrial.variantOn(trial, 104))
        assertTrue(LayoutTrial.isFinished(trial, 104))
    }

    @Test
    fun trialNeedsEnoughDataBeforeNamingAWinner() {
        val start = today.minusDays(13)
        val trial = TrialConfig(start.toEpochDay(), 14, b = SpecOverrides(layout = LayoutKind.LIST))
        val events = mutableListOf<Event>()
        for (d in 0 until 14) {
            val day = start.plusDays(d.toLong())
            val v = if (d % 2 == 0) "A" else "B"
            repeat(2) { i ->
                val ttc = if (v == "A") 40_000L else 25_000L
                events += Event(at(day, 9 + i), EventType.CALL_START, "priya", v, ttc)
                events += Event(at(day, 9 + i), EventType.TILE_OPEN, "priya", v)
            }
            if (v == "A") events += Event(at(day, 15), EventType.DEAD_TAP, variant = v)
        }
        val r = LayoutTrial.evaluate(events, trial, zone)
        assertTrue(r.enoughData)
        assertEquals(14, r.a.calls)
        assertEquals("B", r.fasterArm)
        assertEquals("B", r.steadierArm)

        val thin = LayoutTrial.evaluate(events.take(6), trial, zone)
        assertFalse(thin.enoughData)
        assertNull(thin.fasterArm)
    }

    @Test
    fun pinIsHashedAndVerified() {
        val record = PinHasher.create("2580", iterations = 1_000)
        assertTrue(PinHasher.verify("2580", record))
        assertFalse(PinHasher.verify("2581", record))
        assertFalse(PinHasher.verify("abc", record))
        assertEquals(record, PinRecord.decode(record.encode()))
        assertNull(PinRecord.decode("v2:junk"))
        assertFalse(PinHasher.isValidPin("123"))
        assertTrue(PinHasher.isValidPin("12345678"))
    }

    @Test
    fun wrongPinsLockForAWhile() {
        var s = AttemptState()
        repeat(4) { s = Attempts.failed(s, now = 1_000) }
        assertTrue(Attempts.canTry(s, 1_000))
        s = Attempts.failed(s, now = 1_000)
        assertFalse(Attempts.canTry(s, 1_000))
        assertEquals(30_000L, Attempts.remainingLock(s, 1_000))
        assertTrue(Attempts.canTry(s, 31_000))
        assertEquals(AttemptState(), Attempts.succeeded())
    }

    @Test
    fun dayPhasesAndSun() {
        assertEquals(DayPhase.MORNING, DayClock.phase(LocalTime.of(9, 20)))
        assertEquals(DayPhase.AFTERNOON, DayClock.phase(LocalTime.of(12, 0)))
        assertEquals(DayPhase.EVENING, DayClock.phase(LocalTime.of(19, 0)))
        assertEquals(DayPhase.NIGHT, DayClock.phase(LocalTime.of(2, 0)))
        assertNull(DayClock.sunProgress(LocalTime.of(22, 0)))
        assertEquals(0f, DayClock.sunProgress(LocalTime.of(6, 0))!!, 0.001f)
        assertNotNull(DayClock.sunProgress(LocalTime.of(12, 15)))
    }

    @Test
    fun dayPlanKnowsNowAndNext() {
        val plan = listOf(PlanItem(8 * 60, "Medicine"), PlanItem(13 * 60, "Lunch"), PlanItem(21 * 60, "Sleep"))
        assertEquals(-1, DayClock.currentStep(plan, LocalTime.of(7, 0)))
        assertEquals(1, DayClock.currentStep(plan, LocalTime.of(14, 0)))
        assertEquals("Sleep", DayClock.nextStep(plan, LocalTime.of(14, 0))?.label)
        assertNull(DayClock.nextStep(plan, LocalTime.of(22, 0)))
    }

    @Test
    fun sosMessageCarriesAMapLinkOrSaysWhy() {
        val t = "%1\$s needs help. %2\$s. %3\$s"
        assertEquals(
            "Amma needs help. 9:20. https://maps.google.com/?q=12.97160,77.59460",
            SosMessage.compose(t, "Amma", "9:20", GeoPoint(12.9716, 77.5946), "No location"),
        )
        assertEquals("Amma needs help. 9:20. No location", SosMessage.compose(t, "Amma", "9:20", null, "No location"))
        assertEquals(
            "Amma needs help. 9:20. 40 min ago: https://maps.google.com/?q=12.97160,77.59460",
            SosMessage.compose(t, "Amma", "9:20", GeoPoint(12.9716, 77.5946, ageMinutes = 40), "No location", "%1\$d min ago: %2\$s"),
        )
        assertEquals(1, SosMessage.segmentsNeeded("short"))
        assertEquals(2, SosMessage.segmentsNeeded("मदद".repeat(30)))
    }
}
