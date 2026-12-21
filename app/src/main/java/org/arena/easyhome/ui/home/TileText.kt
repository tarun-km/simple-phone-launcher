package org.arena.easyhome.ui.home

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.vector.ImageVector
import org.arena.easyhome.R
import org.arena.easyhome.core.config.TileConfig
import org.arena.easyhome.core.config.TileKind

/** Names and pictures for tiles, in the phone's chosen language. */
object TileText {
    fun label(context: Context, tile: TileConfig): String = tile.label.ifBlank {
        when (tile.kind) {
            TileKind.CALL -> context.getString(R.string.tile_call)
            TileKind.CAMERA -> context.getString(R.string.tile_camera)
            TileKind.PHOTOS -> context.getString(R.string.tile_photos)
            TileKind.APP -> appLabel(context, tile.packageName) ?: context.getString(R.string.tile_app)
            TileKind.SOS -> context.getString(R.string.tile_sos)
        }
    }

    /** What is said when the tile is pressed or armed. */
    fun spoken(context: Context, tile: TileConfig): String = when (tile.kind) {
        TileKind.CALL -> context.getString(R.string.speak_call, label(context, tile))
        TileKind.SOS -> context.getString(R.string.speak_sos)
        else -> label(context, tile)
    }

    fun icon(kind: TileKind): ImageVector = when (kind) {
        TileKind.CALL -> Icons.Filled.Call
        TileKind.CAMERA -> Icons.Filled.PhotoCamera
        TileKind.PHOTOS -> Icons.Filled.PhotoLibrary
        TileKind.APP -> Icons.Filled.Apps
        TileKind.SOS -> Icons.Filled.Warning
    }

    fun appLabel(context: Context, pkg: String): String? = try {
        if (pkg.isBlank()) null
        else context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
}
