package org.arena.easyhome.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/**
 * Photos the carer picks are copied, shrunk and turned upright into private storage. So the
 * home screen needs no photo permission, and a deleted gallery picture never breaks a tile.
 */
class PhotoStore(private val context: Context) {
    private val dir = File(context.filesDir, "photos").apply { mkdirs() }
    private val cache = object : LruCache<String, ImageBitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }
    private val _album = MutableStateFlow(listAlbum())

    /** Family album photos, oldest first. */
    val album: StateFlow<List<String>> = _album

    suspend fun import(uri: Uri, prefix: String, maxPx: Int = 1080): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxPx || bounds.outHeight / (sample * 2) >= maxPx) sample *= 2
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@withContext null
            val rotation = resolver.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
            val upright = if (rotation == 0f) decoded else Bitmap.createBitmap(
                decoded, 0, 0, decoded.width, decoded.height, Matrix().apply { postRotate(rotation) }, true,
            )
            val name = "$prefix-${UUID.randomUUID().toString().take(8)}.jpg"
            File(dir, name).outputStream().use { upright.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            _album.value = listAlbum()
            name
        } catch (e: Exception) {
            null
        }
    }

    suspend fun load(name: String): ImageBitmap? {
        if (name.isBlank()) return null
        cache.get(name)?.let { return it }
        return withContext(Dispatchers.IO) {
            val f = File(dir, name)
            if (!f.exists()) return@withContext null
            BitmapFactory.decodeFile(f.path)?.asImageBitmap()?.also { cache.put(name, it) }
        }
    }

    fun delete(name: String) {
        if (name.isBlank()) return
        File(dir, name).delete()
        cache.remove(name)
        _album.value = listAlbum()
    }

    private fun listAlbum(): List<String> =
        dir.listFiles { f -> f.name.startsWith(ALBUM_PREFIX) }?.sortedBy { it.lastModified() }?.map { it.name } ?: emptyList()

    companion object {
        const val ALBUM_PREFIX = "album"
        const val TILE_PREFIX = "tile"
    }
}
