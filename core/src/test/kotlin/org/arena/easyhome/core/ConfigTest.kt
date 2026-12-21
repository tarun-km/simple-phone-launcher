package org.arena.easyhome.core

import org.arena.easyhome.core.config.ConfigCodec
import org.arena.easyhome.core.config.ConfigIssue
import org.arena.easyhome.core.config.ConfigValidator
import org.arena.easyhome.core.config.Contact
import org.arena.easyhome.core.config.HomeConfig
import org.arena.easyhome.core.config.PhoneNumbers
import org.arena.easyhome.core.config.PlanItem
import org.arena.easyhome.core.config.SosConfig
import org.arena.easyhome.core.config.TileConfig
import org.arena.easyhome.core.config.TileKind
import org.arena.easyhome.core.config.TrialConfig
import org.arena.easyhome.core.profile.LayoutKind
import org.arena.easyhome.core.profile.Preset
import org.arena.easyhome.core.profile.SpecOverrides
import org.arena.easyhome.core.profile.SupportNeeds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigTest {

    private val sample = HomeConfig(
        personName = "Amma",
        preset = Preset.PICTURE,
        needs = SupportNeeds(noReading = true),
        languageTag = "kn",
        tiles = listOf(
            TileConfig("priya", TileKind.CALL, "Priya", "+91 98450-12345", photo = "priya.jpg", voice = "priya.m4a"),
            TileConfig("photos", TileKind.PHOTOS),
            TileConfig("sos", TileKind.SOS),
        ),
        sos = SosConfig(contacts = listOf(Contact("Priya", "+91 98450 12345"))),
        dayPlan = listOf(PlanItem(13 * 60, "Lunch", "🍛"), PlanItem(8 * 60, "Medicine", "💊")),
        trial = TrialConfig(20_000, 14, b = SpecOverrides(layout = LayoutKind.LIST)),
        setupDone = true,
    )

    @Test
    fun shareLinkRoundTripsWithoutPhotosOrTrial() {
        val link = ConfigCodec.toShareLink(sample)
        assertTrue(link.startsWith("easyhome://setup?v=1&d="))
        val parsed = ConfigCodec.parseShareLink(link)
        assertTrue(parsed is ConfigCodec.ParseResult.Ok)
        val c = (parsed as ConfigCodec.ParseResult.Ok).config
        assertEquals("Amma", c.personName)
        assertEquals(Preset.PICTURE, c.preset)
        assertEquals("+919845012345", c.tiles.first().phone)
        assertEquals("", c.tiles.first().photo)
        assertEquals("", c.tiles.first().voice)
        assertNull(c.trial)
        assertFalse(c.setupDone)
        // Plan comes back sorted by time.
        assertEquals("Medicine", c.dayPlan.first().label)
    }

    @Test
    fun aShareLinkFitsInAQrCode() {
        // A version 25 QR code at medium error correction holds about 1,500 bytes.
        assertTrue(ConfigCodec.toShareLink(sample).length < 1_200)
    }

    @Test
    fun editedLinkIsRejected() {
        val link = ConfigCodec.toShareLink(sample)
        val tampered = link.replace(Regex("h=[0-9a-f]+"), "h=0000000000000000")
        assertEquals(
            ConfigCodec.ParseResult.Error(ConfigCodec.Reason.DAMAGED),
            ConfigCodec.parseShareLink(tampered),
        )
    }

    @Test
    fun junkIsNotASetupLink() {
        assertEquals(
            ConfigCodec.ParseResult.Error(ConfigCodec.Reason.NOT_A_SETUP_LINK),
            ConfigCodec.parseShareLink("https://example.com/?d=abc"),
        )
        assertEquals(
            ConfigCodec.ParseResult.Error(ConfigCodec.Reason.DAMAGED),
            ConfigCodec.parseShareLink("easyhome://setup?v=1&d=%%%&h=1"),
        )
    }

    @Test
    fun linksFromANewerAppAreRefusedPolitely() {
        val link = ConfigCodec.toShareLink(sample).replace("v=1", "v=9")
        assertEquals(ConfigCodec.ParseResult.Error(ConfigCodec.Reason.NEWER_VERSION), ConfigCodec.parseShareLink(link))
    }

    @Test
    fun jsonRoundTripKeepsEverything() {
        val back = ConfigCodec.fromJson(ConfigCodec.toJson(sample))
        assertEquals(ConfigValidator.normalize(sample), back)
    }

    @Test
    fun unknownFieldsFromLaterVersionsAreIgnored() {
        val json = ConfigCodec.toJson(sample).replaceFirst("{", "{\"futureField\":42,")
        assertEquals("Amma", ConfigCodec.fromJson(json).personName)
    }

    @Test
    fun normalizeMakesIdsUniqueAndCleansNumbers() {
        val c = ConfigValidator.normalize(
            HomeConfig(
                tiles = listOf(
                    TileConfig("a", TileKind.CALL, phone = " (080) 2222-3333 "),
                    TileConfig("a", TileKind.CALL, phone = "112"),
                ),
                sos = SosConfig(contacts = listOf(Contact("x", "12"), Contact("y", "+44 20 7946 0000"))),
            ),
        )
        assertEquals(listOf("a", "a-1"), c.tiles.map { it.id })
        assertEquals("08022223333", c.tiles[0].phone)
        assertEquals(listOf("+442079460000"), c.sos.contacts.map { it.phone })
    }

    @Test
    fun issuesTellTheCarerWhatIsMissing() {
        val c = HomeConfig(tiles = listOf(TileConfig("c", TileKind.CALL), TileConfig("s", TileKind.SOS)))
        val issues = ConfigValidator.issues(c, maxTilesForProfile = 1)
        assertTrue(ConfigIssue.CALL_TILE_WITHOUT_NUMBER in issues)
        assertTrue(ConfigIssue.SOS_WITHOUT_CONTACTS in issues)
        assertTrue(ConfigIssue.TOO_MANY_TILES_FOR_PROFILE in issues)
    }

    @Test
    fun specFollowsCarerChoicesThenTodaysTrialArm() {
        val c = HomeConfig(
            preset = Preset.SIMPLE,
            custom = SpecOverrides(maxTiles = 4),
            trial = TrialConfig(startEpochDay = 10, days = 2, b = SpecOverrides(layout = LayoutKind.LIST)),
        )
        assertEquals(LayoutKind.GRID, c.spec(10).layout)
        assertEquals(LayoutKind.LIST, c.spec(11).layout)
        assertEquals(4, c.spec(11).maxTiles)
        assertEquals(LayoutKind.GRID, c.spec(12).layout)
    }

    @Test
    fun helpIsNeverTheTileThatGetsDropped() {
        val people = (1..6).map { TileConfig("p$it", TileKind.CALL, phone = "11$it") }
        val c = HomeConfig(preset = Preset.MEMORY, tiles = listOf(TileConfig("sos", TileKind.SOS)) + people)
        val shown = c.visibleTiles(c.spec(0))
        assertEquals(4, shown.size)
        assertEquals(TileKind.SOS, shown.last().kind)
        assertEquals(listOf("p1", "p2", "p3"), shown.dropLast(1).map { it.id })
        assertTrue(c.copy(sos = SosConfig(enabled = false)).visibleTiles(c.spec(0)).none { it.kind == TileKind.SOS })
    }

    @Test
    fun aCraftedLinkCannotPointAtOtherFiles() {
        val c = ConfigValidator.normalize(HomeConfig(tiles = listOf(TileConfig("x", TileKind.CALL, photo = "../../shared_prefs/a.xml", voice = "/etc/hosts"))))
        assertFalse('/' in c.tiles[0].photo || '/' in c.tiles[0].voice)
    }

    @Test
    fun phoneNumbers() {
        assertEquals("+919845012345", PhoneNumbers.clean("+91 98450-12345"))
        assertTrue(PhoneNumbers.isDialable("112"))
        assertFalse(PhoneNumbers.isDialable("12"))
        assertFalse(PhoneNumbers.isDialable("+1234567890123456"))
    }
}
