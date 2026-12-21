package org.arena.easyhome.core.sos

import java.util.Locale

/** @param ageMinutes how long ago the phone was there; 0 for a fresh fix. */
data class GeoPoint(val lat: Double, val lon: Double, val accuracyMeters: Float? = null, val ageMinutes: Int = 0)

/**
 * The SOS text. The template comes from translated resources and has three slots:
 * %1$s the person's name, %2$s the time, %3$s a map link or "location not available".
 */
object SosMessage {
    fun mapsLink(p: GeoPoint): String = String.format(Locale.ROOT, "https://maps.google.com/?q=%.5f,%.5f", p.lat, p.lon)

    /**
     * @param oldLocation template for a fix that is not fresh: %1$d minutes, %2$s link. Helpers must
     * never be sent to where someone was an hour ago as if they were there now.
     */
    fun compose(template: String, name: String, time: String, location: GeoPoint?, noLocation: String, oldLocation: String = "%2\$s"): String {
        val place = when {
            location == null -> noLocation
            location.ageMinutes >= OLD_AFTER_MINUTES -> String.format(oldLocation, location.ageMinutes, mapsLink(location))
            else -> mapsLink(location)
        }
        return String.format(template, name, time, place)
    }

    const val OLD_AFTER_MINUTES = 5

    /** SMS segments are 160 GSM-7 characters or 70 for Unicode scripts such as Devanagari. */
    fun segmentsNeeded(text: String): Int {
        val unicode = text.any { it.code > 0x7F }
        val per = if (unicode) 67 else 153
        val single = if (unicode) 70 else 160
        return if (text.length <= single) 1 else (text.length + per - 1) / per
    }
}
