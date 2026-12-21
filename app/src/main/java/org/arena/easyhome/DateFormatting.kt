package org.arena.easyhome

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** The three lines of the always-visible "today" header, in the phone's own language. */
data class TodayLabels(val weekday: String, val date: String, val time: String)

/**
 * Formats the current moment for the header. Uses the device locale so that
 * day and month names appear in the user's language (for example Hindi on an
 * Indian phone). Pure function: pass the time in so it can be tested.
 */
fun todayLabels(now: LocalDateTime, locale: Locale = Locale.getDefault()): TodayLabels =
    TodayLabels(
        weekday = now.format(DateTimeFormatter.ofPattern("EEEE", locale)),
        date = now.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)),
        time = now.format(DateTimeFormatter.ofPattern("HH:mm", locale)),
    )
