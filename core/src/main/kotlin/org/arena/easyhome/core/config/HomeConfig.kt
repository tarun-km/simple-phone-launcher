package org.arena.easyhome.core.config

import kotlinx.serialization.Serializable
import org.arena.easyhome.core.metrics.LayoutTrial
import org.arena.easyhome.core.profile.Preset
import org.arena.easyhome.core.profile.SpecOverrides
import org.arena.easyhome.core.profile.SupportNeeds
import org.arena.easyhome.core.profile.UiSpec
import org.arena.easyhome.core.profile.UiSpecResolver

@Serializable
enum class TileKind { CALL, CAMERA, PHOTOS, APP, SOS }

/**
 * One tile on the home screen.
 * @param label empty means "use the translated default for this kind".
 * @param photo a file name in the app's private storage. Never shared in setup links.
 * @param voice a recording of the name in the carer's own voice, played instead of the phone's voice. Never shared.
 */
@Serializable
data class TileConfig(
    val id: String,
    val kind: TileKind,
    val label: String = "",
    val phone: String = "",
    val packageName: String = "",
    val photo: String = "",
    val voice: String = "",
)

@Serializable
data class Contact(val name: String, val phone: String)

@Serializable
data class SosConfig(
    val enabled: Boolean = true,
    /** Everyone here gets a text; the first one is also called. */
    val contacts: List<Contact> = emptyList(),
    val sendLocation: Boolean = true,
)

/** One step of the day, shown as a numbered route on the home screen. */
@Serializable
data class PlanItem(
    /** Minutes after midnight, 0..1439. */
    val minuteOfDay: Int,
    val label: String,
    /** A single picture symbol (emoji), so no reading is needed. */
    val symbol: String = "",
)

/** A carer-run A/B trial: the home screen alternates between layout A and B each day. */
@Serializable
data class TrialConfig(
    val startEpochDay: Long,
    val days: Int = 14,
    val a: SpecOverrides = SpecOverrides(),
    val b: SpecOverrides,
)

/** Everything a carer sets. Stored on the phone as JSON and shareable as a setup link. */
@Serializable
data class HomeConfig(
    val schema: Int = SCHEMA,
    val personName: String = "",
    val preset: Preset = Preset.MEMORY,
    val needs: SupportNeeds = SupportNeeds(),
    /** Carer's own layout choices on top of the preset (for example the winner of a trial). */
    val custom: SpecOverrides = SpecOverrides(),
    /** BCP-47 tag such as "hi" or "kn"; empty follows the phone. */
    val languageTag: String = "",
    val use24h: Boolean = false,
    val tiles: List<TileConfig> = defaultTiles(),
    val sos: SosConfig = SosConfig(),
    val dayPlan: List<PlanItem> = emptyList(),
    /** Back does nothing on the home screen and attempts are counted. */
    val blockBack: Boolean = true,
    val keepScreenOn: Boolean = false,
    val trial: TrialConfig? = null,
    val setupDone: Boolean = false,
) {
    /** The interface to draw today: preset, needs, carer choices, then today's trial arm. */
    fun spec(epochDay: Long): UiSpec {
        val arm = when (LayoutTrial.variantOn(trial, epochDay)) {
            "A" -> trial?.a
            "B" -> trial?.b
            else -> null
        }
        return UiSpecResolver.resolve(preset, needs, custom.mergedWith(arm))
    }

    /**
     * The tiles to show, in order. Help is never the tile that gets dropped for lack of room, and it
     * always sits last, in the same corner, so it can be found without looking.
     */
    fun visibleTiles(spec: UiSpec): List<TileConfig> {
        val help = if (sos.enabled) tiles.firstOrNull { it.kind == TileKind.SOS } else null
        val others = tiles.filter { it.kind != TileKind.SOS }.take(spec.maxTiles - if (help != null) 1 else 0)
        return if (help != null) others + help else others
    }

    companion object {
        const val SCHEMA = 1
        const val MAX_TILES = 12
        const val MAX_PLAN_ITEMS = 10
        const val MAX_SOS_CONTACTS = 5

        fun defaultTiles(): List<TileConfig> = listOf(
            TileConfig(id = "call-1", kind = TileKind.CALL),
            TileConfig(id = "photos", kind = TileKind.PHOTOS),
            TileConfig(id = "camera", kind = TileKind.CAMERA),
            TileConfig(id = "sos", kind = TileKind.SOS),
        )
    }
}
