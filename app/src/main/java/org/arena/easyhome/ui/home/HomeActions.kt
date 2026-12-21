package org.arena.easyhome.ui.home

import org.arena.easyhome.core.config.TileConfig

/** What the home screen can report. [HomeController] acts on it; a preview ignores it. */
interface HomeActions {
    /** False for previews: no gestures are attached, so a preview can sit inside a button. */
    val interactive: Boolean get() = false
    val armedTile: String? get() = null
    val calling: TileConfig? get() = null
    val flashTick: Int get() = 0
    fun onPress(tile: TileConfig) {}
    fun onTap(tile: TileConfig) {}
    fun onConfirmExpired(tileId: String) {}
    fun onHoldComplete(tile: TileConfig) {}
    fun onHoldCancelled(tile: TileConfig) {}
    fun onAccessibilityClick(tile: TileConfig) {}
    fun onDeadTap() {}
    fun cancelCall() {}
}
