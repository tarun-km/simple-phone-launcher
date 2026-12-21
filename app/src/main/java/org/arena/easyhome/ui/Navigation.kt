package org.arena.easyhome.ui

import org.arena.easyhome.core.config.HomeConfig

/** Every place the app can be. The person only ever sees Home, Album and Sos. */
sealed interface Screen {
    data object Home : Screen
    data object Album : Screen
    data object Sos : Screen
    /** Carer PIN check, then [then]. */
    data class Gate(val then: Screen) : Screen
    data class Carer(val section: CarerSection = CarerSection.MENU) : Screen
    data class Setup(val startStep: Int = 0) : Screen
    data class Import(val config: HomeConfig) : Screen

    val isCarerSide: Boolean get() = this is Gate || this is Carer || this is Setup || this is Import
}

enum class CarerSection { MENU, PROFILE, TILES, SOS, PLAN, ALBUM, INSIGHTS, DESIGN, TRIAL, SHARE, SAFETY, LANGUAGE }
