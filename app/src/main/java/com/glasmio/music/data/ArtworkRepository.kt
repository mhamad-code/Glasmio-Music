package com.glasmio.music.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

@Immutable
data class AlbumPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val accent: Color,
) {
    companion object {
        val Default = AlbumPalette(
            top = Color(0xFF1A2440),
            mid = Color(0xFF101827),
            bottom = Color(0xFF060912),
            accent = Color(0xFF6EA8FF),
        )
    }
}

/**
 * Loads embedded album art with a two-level cache (memory LRU + app cache files)
 * and extracts a dark, readable color palette for the Now Playing background.
 */
class ArtworkRepository(private val context: Context) {

    private val memory = object : LruCache<String, ImageBitmap>(memoryBudget()) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }
    private val paletteCache = HashMap<String, AlbumPalette>()
    private val lock = Mutex()
    private val artworkDir = File(context.cacheDir, "artwork").apply { mkdirs() }

    private val _cacheVersion = MutableStateFlow(0)
    val cacheVersion: StateFlow<Int> = _cacheVersion.asStateFlow()

    fun peek(track: Track, bucket: Int): ImageBitmap? = memory.get(memoryKey(track, bucket))

    fun peekPalette(track: Track): AlbumPalette? = synchronized(paletteCache) {
        paletteCache[paletteKey(track)]
    }

    suspend fun load(track: Track, bucket: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = memoryKey(track, bucket)
        memory.get(key)?.let { return@withContext it }
        lock.withLock {
            memory.get(key)?.let { return@withLock it }
            var bitmap: Bitmap? = null
            val file = ensureArtworkFile(track)
            if (file != null) {
                bitmap = decodeSampled(file, bucket)
                if (bitmap == null) {
                    // A corrupt cached file makes every later load fail; drop it once and retry.
                    file.delete()
                    bitmap = ensureArtworkFile(track)?.let { decodeSampled(it, bucket) }
                }
            }
            val decoded = bitmap ?: return@withLock null
            val image = decoded.asImageBitmap()
            memory.put(key, image)
            image
        }
    }

    suspend fun loadPalette(track: Track): AlbumPalette? = withContext(Dispatchers.IO) {
        val key = paletteKey(track)
        synchronized(paletteCache) { paletteCache[key] }?.let { return@withContext it }
        val file = lock.withLock { ensureArtworkFile(track) } ?: return@withContext null
        val small = decodeSampled(file, 96) ?: return@withContext null
        val palette = extractPalette(small)
        small.recycle()
        synchronized(paletteCache) { paletteCache[key] = palette }
        palette
    }

    /**
     * Content URI that the system (lock screen, notification) and widgets can read.
     * The provider extracts the artwork lazily, so metadata stays valid before the
     * first decode.
     */
    fun artworkUri(track: Track): Uri = Uri.parse(
        "content://${context.packageName}.artwork/track/${track.id}?v=${track.dateModifiedSec}",
    )

    /** Returns the cached artwork file for [track], extracting it when needed. */
    suspend fun artworkFile(track: Track): File? = withContext(Dispatchers.IO) {
        lock.withLock { ensureArtworkFile(track) }
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        memory.evictAll()
        synchronized(paletteCache) { paletteCache.clear() }
        artworkDir.listFiles()?.forEach { it.delete() }
        _cacheVersion.value = _cacheVersion.value + 1
    }

    fun cacheStats(): Pair<Int, Long> {
        val files = artworkDir.listFiles() ?: return 0 to 0L
        return files.size to files.sumOf { it.length() }
    }

    private fun ensureArtworkFile(track: Track): File? {
        val file = File(artworkDir, "art_${track.id}_${track.dateModifiedSec}.img")
        if (file.exists() && file.length() > 0L) return file
        val bytes = embeddedArtwork(track)
        if (bytes != null) {
            writeAtomically(file, bytes)
            return file
        }
        val thumbnail = albumThumbnail(track) ?: return null
        val temp = File(artworkDir, "${file.name}.tmp")
        try {
            FileOutputStream(temp).use { out ->
                thumbnail.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            thumbnail.recycle()
            if (temp.length() > 0L) {
                temp.renameTo(file)
                return file.takeIf { it.exists() }
            }
        } catch (_: Exception) {
            thumbnail.recycle()
        } finally {
            temp.delete()
        }
        return null
    }

    private fun embeddedArtwork(track: Track): ByteArray? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, track.uri)
            retriever.embeddedPicture
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    @Suppress("DEPRECATION")
    private fun albumThumbnail(track: Track): Bitmap? {
        if (track.albumId <= 0L) return null
        return try {
            val uri = ContentUris.withAppendedId(
                Uri.parse("content://media/external/audio/albumart"),
                track.albumId,
            )
            context.contentResolver.loadThumbnail(uri, Size(512, 512), null)
        } catch (_: Exception) {
            null
        }
    }

    private fun writeAtomically(file: File, bytes: ByteArray) {
        val temp = File(artworkDir, "${file.name}.tmp")
        try {
            FileOutputStream(temp).use { it.write(bytes) }
            if (!temp.renameTo(file)) {
                file.delete()
                temp.renameTo(file)
            }
        } finally {
            temp.delete()
        }
    }

    private fun decodeSampled(file: File, targetPx: Int): Bitmap? {
        return try {
            val target = targetPx.coerceIn(64, 1280)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            val longest = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            while (longest / (sample * 2) >= target) sample *= 2
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, options)
        } catch (_: Exception) {
            null
        }
    }

    private fun extractPalette(bitmap: Bitmap): AlbumPalette {
        val palette = Palette.from(bitmap)
            .clearFilters()
            .maximumColorCount(24)
            .generate()
        val vibrant = palette.vibrantSwatch?.rgb
            ?: palette.lightVibrantSwatch?.rgb
            ?: palette.dominantSwatch?.rgb
            ?: 0xFF3F51B5.toInt()
        val dark = palette.darkVibrantSwatch?.rgb
            ?: palette.darkMutedSwatch?.rgb
            ?: palette.mutedSwatch?.rgb
            ?: palette.dominantSwatch?.rgb
            ?: vibrant
        val muted = palette.mutedSwatch?.rgb
            ?: palette.darkMutedSwatch?.rgb
            ?: dark
        return AlbumPalette(
            top = tuneDark(Color(dark), 0.20f),
            mid = tuneDark(Color(muted), 0.10f),
            bottom = tuneDark(Color(dark), 0.025f),
            accent = tuneBright(Color(vibrant), 0.34f),
        )
    }

    private fun memoryKey(track: Track, bucket: Int): String =
        "${track.id}:${track.dateModifiedSec}:$bucket"

    private fun paletteKey(track: Track): String =
        "${track.id}:${track.dateModifiedSec}"

    companion object {
        private const val MB = 1024L * 1024L

        private fun memoryBudget(): Int {
            val max = Runtime.getRuntime().maxMemory()
            return min(32L * MB, max(max / 8L, 8L * MB)).toInt()
        }

        /** Mixes a color toward black until its relative luminance fits [maxLuminance]. */
        fun tuneDark(color: Color, maxLuminance: Float): Color {
            if (color.luminance() <= maxLuminance) return color
            var low = 0f
            var high = 1f
            repeat(14) {
                val mid = (low + high) / 2f
                val candidate = lerpColor(color, Color.Black, mid)
                if (candidate.luminance() <= maxLuminance) high = mid else low = mid
            }
            return lerpColor(color, Color.Black, high)
        }

        /** Mixes a color toward white until its relative luminance reaches [minLuminance]. */
        fun tuneBright(color: Color, minLuminance: Float): Color {
            if (color.luminance() >= minLuminance) return color
            var low = 0f
            var high = 1f
            repeat(14) {
                val mid = (low + high) / 2f
                val candidate = lerpColor(color, Color.White, mid)
                if (candidate.luminance() >= minLuminance) high = mid else low = mid
            }
            return lerpColor(color, Color.White, high)
        }

        private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
            val f = fraction.coerceIn(0f, 1f)
            return Color(
                red = start.red + (end.red - start.red) * f,
                green = start.green + (end.green - start.green) * f,
                blue = start.blue + (end.blue - start.blue) * f,
                alpha = 1f,
            )
        }
    }
}
