package org.arena.easyhome.core

import org.arena.easyhome.core.design.Contrast
import org.arena.easyhome.core.design.DesignAudit
import org.arena.easyhome.core.design.Level
import org.arena.easyhome.core.design.Palette
import org.arena.easyhome.core.design.Rule
import org.arena.easyhome.core.profile.Activation
import org.arena.easyhome.core.profile.LayoutKind
import org.arena.easyhome.core.profile.Preset
import org.arena.easyhome.core.profile.SpecOverrides
import org.arena.easyhome.core.profile.SupportNeeds
import org.arena.easyhome.core.profile.ThemeKind
import org.arena.easyhome.core.profile.UiSpecResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileAndDesignTest {

    private val allNeeds = listOf(
        SupportNeeds(),
        SupportNeeds(lowVision = true),
        SupportNeeds(tremor = true),
        SupportNeeds(noReading = true),
        SupportNeeds(hearingLoss = true),
        SupportNeeds(lowVision = true, tremor = true, noReading = true, hearingLoss = true),
    )

    @Test
    fun everyPresetAndNeedCombinationPassesTheAuditWithoutFailures() {
        for (preset in Preset.entries) for (needs in allNeeds) {
            val spec = UiSpecResolver.resolve(preset, needs)
            val report = DesignAudit.audit(spec, Palette.of(spec.theme), needs, visibleChoices = spec.maxTiles)
            val failures = report.findings.filter { it.level == Level.FAIL }
            assertTrue("$preset $needs failed: $failures", failures.isEmpty())
            assertTrue("$preset $needs score ${report.score}", report.score >= 90)
        }
    }

    @Test
    fun memoryPresetHasFewChoicesAndWordsForTime() {
        val s = UiSpecResolver.resolve(Preset.MEMORY)
        assertEquals(4, s.maxTiles)
        assertTrue(s.showTimeOfDayWords)
        assertTrue(s.debounceMillis >= 1_000)
    }

    @Test
    fun pictureSpeaksBeforeOpening() {
        val s = UiSpecResolver.resolve(Preset.PICTURE)
        assertEquals(Activation.SPEAK_THEN_TAP, s.activation)
        assertTrue(s.speakLabels)
    }

    @Test
    fun tremorSwitchesToHoldWithWideGaps() {
        val s = UiSpecResolver.resolve(Preset.PICTURE, SupportNeeds(tremor = true))
        assertEquals(Activation.HOLD, s.activation)
        assertTrue(s.tileGapDp >= 24)
        assertTrue(s.debounceMillis >= 1_500)
    }

    @Test
    fun lowVisionGoesHighContrastSingleColumn() {
        val s = UiSpecResolver.resolve(Preset.MEMORY, SupportNeeds(lowVision = true))
        assertEquals(ThemeKind.HIGH_CONTRAST, s.theme)
        assertEquals(LayoutKind.LIST, s.layout)
        assertEquals(1, s.columns)
        assertTrue(s.tileLabelSp >= 36)
    }

    @Test
    fun trialOverridesApplyLast() {
        val s = UiSpecResolver.resolve(Preset.SIMPLE, overrides = SpecOverrides(layout = LayoutKind.LIST, maxTiles = 3))
        assertEquals(LayoutKind.LIST, s.layout)
        assertEquals(1, s.columns)
        assertEquals(3, s.maxTiles)
    }

    @Test
    fun contrastMatchesWcagReferenceValues() {
        assertEquals(21.0, Contrast.ratio(0xFF000000, 0xFFFFFFFF), 0.01)
        assertEquals(1.0, Contrast.ratio(0xFF777777, 0xFF777777), 0.001)
        // #767676 on white is the classic 4.54:1 AA boundary.
        assertEquals(4.54, Contrast.ratio(0xFF767676, 0xFFFFFFFF), 0.01)
    }

    @Test
    fun referenceGreenIsTooFaintForGraphicsButEasyHomeGreenPasses() {
        val surface = Palette.SOFT.surface
        assertTrue(Contrast.ratio(0xFF10A86E, surface) < 3.0)
        assertTrue(Contrast.ratio(Palette.SOFT.accent, surface) >= 3.0)
        // White text on the reference green fails AA, which is why buttons are ink, not green.
        assertTrue(Contrast.ratio(0xFFFFFFFF, 0xFF10A86E) < 4.5)
    }

    @Test
    fun auditFlagsAClutteredScreen() {
        val spec = UiSpecResolver.resolve(Preset.SIMPLE)
        val report = DesignAudit.audit(spec, Palette.SOFT, SupportNeeds(), visibleChoices = 12)
        assertEquals(Level.FAIL, report.find(Rule.CHOICES)?.level)
    }

    @Test
    fun auditFlagsMissingVoiceForNonReaders() {
        val spec = UiSpecResolver.resolve(Preset.SIMPLE).copy(speakLabels = false)
        val report = DesignAudit.audit(spec, Palette.SOFT, SupportNeeds(noReading = true), visibleChoices = 4)
        assertEquals(Level.FAIL, report.find(Rule.VOICE_LABELS)?.level)
    }

    @Test
    fun auditFlagsAnUnguardedSosButton() {
        val spec = UiSpecResolver.resolve(Preset.MEMORY).copy(sosHoldMillis = 300)
        val report = DesignAudit.audit(spec, Palette.SOFT, SupportNeeds(), visibleChoices = 4)
        assertEquals(Level.FAIL, report.find(Rule.SOS_GUARD)?.level)
    }
}
