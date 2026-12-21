package org.arena.easyhome.core.config

/** Phone numbers as typed by carers: "+91 98450-12345" becomes "+919845012345". */
object PhoneNumbers {
    fun clean(raw: String): String {
        val trimmed = raw.trim()
        val digits = trimmed.filter { it.isDigit() }
        return if (trimmed.startsWith("+")) "+$digits" else digits
    }

    /** Allows short emergency numbers such as 112 and full international numbers (E.164 max 15 digits). */
    fun isDialable(clean: String): Boolean {
        val digits = clean.removePrefix("+")
        return digits.length in 3..15 && digits.all { it.isDigit() }
    }
}

enum class ConfigIssue { CALL_TILE_WITHOUT_NUMBER, APP_TILE_WITHOUT_APP, SOS_WITHOUT_CONTACTS, TOO_MANY_TILES_FOR_PROFILE }

object ConfigValidator {

    /** Cleans a config so the rest of the app can trust it: bounded sizes, clean numbers, unique ids. */
    fun normalize(config: HomeConfig): HomeConfig {
        val seen = HashSet<String>()
        val tiles = config.tiles.take(HomeConfig.MAX_TILES).mapIndexed { index, tile ->
            var id = tile.id.filter { it.isLetterOrDigit() || it == '-' }.take(32).ifEmpty { "tile-$index" }
            while (!seen.add(id)) id = "$id-$index"
            tile.copy(
                id = id,
                label = tile.label.trim().take(40),
                phone = if (tile.kind == TileKind.CALL) PhoneNumbers.clean(tile.phone) else "",
                packageName = if (tile.kind == TileKind.APP) tile.packageName.trim().take(200) else "",
                photo = fileName(tile.photo),
                voice = fileName(tile.voice),
            )
        }
        val plan = config.dayPlan
            .map { it.copy(minuteOfDay = it.minuteOfDay.coerceIn(0, 1439), label = it.label.trim().take(40), symbol = it.symbol.take(8)) }
            .sortedBy { it.minuteOfDay }
            .take(HomeConfig.MAX_PLAN_ITEMS)
        val sosContacts = config.sos.contacts
            .map { Contact(it.name.trim().take(40), PhoneNumbers.clean(it.phone)) }
            .filter { PhoneNumbers.isDialable(it.phone) }
            .distinctBy { it.phone }
            .take(HomeConfig.MAX_SOS_CONTACTS)
        return config.copy(
            schema = HomeConfig.SCHEMA,
            personName = config.personName.trim().take(40),
            languageTag = config.languageTag.filter { it.isLetterOrDigit() || it == '-' }.take(12),
            tiles = tiles,
            dayPlan = plan,
            sos = config.sos.copy(contacts = sosContacts),
        )
    }

    /** Only plain names inside private storage: no slashes, so a crafted link can never point elsewhere. */
    private fun fileName(s: String) = s.filter { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' }.take(80)

    /** Things the carer should fix. None of them stop the home screen from working. */
    fun issues(config: HomeConfig, maxTilesForProfile: Int): List<ConfigIssue> {
        val out = mutableListOf<ConfigIssue>()
        if (config.tiles.any { it.kind == TileKind.CALL && !PhoneNumbers.isDialable(it.phone) }) out += ConfigIssue.CALL_TILE_WITHOUT_NUMBER
        if (config.tiles.any { it.kind == TileKind.APP && it.packageName.isBlank() }) out += ConfigIssue.APP_TILE_WITHOUT_APP
        if (config.sos.enabled && config.tiles.any { it.kind == TileKind.SOS } && config.sos.contacts.isEmpty()) out += ConfigIssue.SOS_WITHOUT_CONTACTS
        if (config.tiles.size > maxTilesForProfile) out += ConfigIssue.TOO_MANY_TILES_FOR_PROFILE
        return out
    }
}
