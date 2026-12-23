package com.glasmio.music.lyrics

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.glasmio.music.data.MusicRepository
import com.glasmio.music.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.Charset

data class LyricLine(
    val timeMs: Long?,
    val text: String,
)

data class ParsedLyrics(
    val lines: List<LyricLine>,
    val synced: Boolean,
    val title: String? = null,
    val artist: String? = null,
) {
    val isEmpty: Boolean get() = lines.isEmpty()

    /** Index of the line that should be highlighted at [positionMs], or -1 for plain lyrics. */
    fun indexAt(positionMs: Long): Int {
        if (!synced || lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var result = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            val time = lines[mid].timeMs
            if (time != null && time <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }
}

enum class LyricsSource(val storageKey: String) {
    Imported("imported"),
    Embedded("embedded"),
    Sidecar("sidecar");

    companion object {
        fun fromKey(key: String): LyricsSource? = entries.firstOrNull { it.storageKey == key }
    }
}

data class LyricsState(
    val trackId: Long? = null,
    val loading: Boolean = false,
    val parsed: ParsedLyrics? = null,
    val source: LyricsSource? = null,
) {
    val available: Boolean get() = parsed?.isEmpty == false
}

/** Parses standard and enhanced LRC files as well as plain-text lyrics. */
object LyricsParser {
    private val timeTag = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val wordTag = Regex("""<\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?>""")
    private val metaTag = Regex("""^\[([A-Za-z#]+):(.*)]$""")

    fun parse(raw: String): ParsedLyrics {
        val offset = Regex("""\[offset:\s*([+-]?\d+)]""", RegexOption.IGNORE_CASE)
            .find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        var title: String? = null
        var artist: String? = null
        val timed = ArrayList<Pair<Long, String>>()
        val plain = ArrayList<String>()

        raw.removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .forEach { sourceLine ->
                val line = sourceLine.trim()
                if (line.isEmpty()) return@forEach
                val meta = metaTag.matchEntire(line)
                if (meta != null) {
                    val key = meta.groupValues[1].lowercase()
                    val value = meta.groupValues[2].trim()
                    when (key) {
                        "ti" -> title = value.ifBlank { null }
                        "ar" -> artist = value.ifBlank { null }
                    }
                    return@forEach
                }
                val stamps = timeTag.findAll(line).toList()
                if (stamps.isNotEmpty()) {
                    val text = wordTag.replace(timeTag.replace(line, ""), "").trim()
                    if (text.isNotEmpty()) {
                        stamps.forEach { match ->
                            val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                            val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                            val fractionRaw = match.groupValues[3]
                            val fractionMs = when (fractionRaw.length) {
                                0 -> 0L
                                1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
                                2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
                                else -> fractionRaw.take(3).toLongOrNull() ?: 0L
                            }
                            val time = (minutes * 60_000L + seconds * 1_000L + fractionMs + offset)
                                .coerceAtLeast(0L)
                            timed += time to text
                        }
                    }
                } else {
                    plain += line
                }
            }

        if (timed.isNotEmpty()) {
            timed.sortBy { it.first }
            return ParsedLyrics(
                lines = timed.map { LyricLine(it.first, it.second) },
                synced = true,
                title = title,
                artist = artist,
            )
        }
        return ParsedLyrics(
            lines = plain.map { LyricLine(null, it) },
            synced = false,
            title = title,
            artist = artist,
        )
    }
}

/** Reads embedded lyrics from ID3v2 USLT/ULT frames and FLAC Vorbis comments. */
object EmbeddedLyricsReader {
    private const val MAX_TAG_BYTES = 4 * 1024 * 1024

    fun read(context: Context, uri: Uri): String? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            readBounded(input, MAX_TAG_BYTES)
        } ?: return null
        when {
            bytes.size >= 10 && bytes[0] == 'I'.code.toByte() &&
                bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte() -> readId3(bytes)
            bytes.size >= 4 && bytes[0] == 'f'.code.toByte() && bytes[1] == 'L'.code.toByte() &&
                bytes[2] == 'a'.code.toByte() && bytes[3] == 'C'.code.toByte() -> readFlac(bytes)
            else -> null
        }
    }.getOrNull()?.trim()?.takeIf { it.isNotBlank() }

    private fun readId3(bytes: ByteArray): String? {
        val version = bytes[3].toInt() and 0xFF
        if (version != 2 && version != 3 && version != 4) return null
        val tagSize = synchsafe(bytes, 6, 4)
        val tagEnd = minOf(bytes.size, 10 + tagSize)
        var pos = 10
        while (pos < tagEnd) {
            if (version == 2) {
                if (pos + 6 > tagEnd) break
                if (bytes[pos] == 0.toByte()) break
                val id = String(bytes, pos, 3, Charsets.ISO_8859_1)
                val size = ((bytes[pos + 3].toInt() and 0xFF) shl 16) or
                    ((bytes[pos + 4].toInt() and 0xFF) shl 8) or
                    (bytes[pos + 5].toInt() and 0xFF)
                val start = pos + 6
                if (size <= 0 || start + size > tagEnd) break
                if (id == "ULT") {
                    decodeUnsynchronised(bytes, start, size)?.let { return it }
                }
                pos = start + size
            } else {
                if (pos + 10 > tagEnd) break
                if (bytes[pos] == 0.toByte()) break
                val id = String(bytes, pos, 4, Charsets.ISO_8859_1)
                val size = if (version == 4) synchsafe(bytes, pos + 4, 4)
                else beInt(bytes, pos + 4)
                val start = pos + 10
                if (size <= 0 || start + size > tagEnd) break
                if (id == "USLT") {
                    decodeUnsynchronised(bytes, start, size)?.let { return it }
                }
                pos = start + size
            }
        }
        return null
    }

    private fun decodeUnsynchronised(bytes: ByteArray, start: Int, size: Int): String? {
        if (size < 5) return null
        val encoding = bytes[start].toInt() and 0xFF
        var pos = start + 4 // encoding byte + 3-byte language
        val end = start + size
        val wide = encoding == 1 || encoding == 2
        // Skip the content descriptor up to its null terminator.
        while (pos < end) {
            if (wide) {
                if (pos + 1 >= end) return null
                if (bytes[pos] == 0.toByte() && bytes[pos + 1] == 0.toByte()) {
                    pos += 2
                    break
                }
                pos += 2
            } else {
                if (bytes[pos] == 0.toByte()) {
                    pos += 1
                    break
                }
                pos += 1
            }
        }
        if (pos >= end) return null
        val charset = when (encoding) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            else -> Charsets.UTF_8
        }
        return String(bytes, pos, end - pos, charset)
            .trim('\u0000', '\uFEFF', ' ', '\n', '\r', '\t')
            .takeIf { it.isNotBlank() }
    }

    private fun readFlac(bytes: ByteArray): String? {
        var pos = 4
        while (pos + 4 <= bytes.size) {
            val header = bytes[pos].toInt() and 0xFF
            val last = header and 0x80 != 0
            val type = header and 0x7F
            val length = ((bytes[pos + 1].toInt() and 0xFF) shl 16) or
                ((bytes[pos + 2].toInt() and 0xFF) shl 8) or
                (bytes[pos + 3].toInt() and 0xFF)
            val start = pos + 4
            val end = start + length
            if (end > bytes.size) break
            if (type == 4) readVorbisComment(bytes, start, end)?.let { return it }
            if (last) break
            pos = end
        }
        return null
    }

    private fun readVorbisComment(bytes: ByteArray, start: Int, end: Int): String? {
        var pos = start
        if (pos + 4 > end) return null
        val vendorLength = leInt(bytes, pos)
        pos += 4 + vendorLength
        if (pos + 4 > end) return null
        val count = leInt(bytes, pos)
        pos += 4
        repeat(count.coerceAtMost(4096)) {
            if (pos + 4 > end) return null
            val length = leInt(bytes, pos)
            pos += 4
            if (length < 0 || pos + length > end) return null
            val entry = String(bytes, pos, length, Charsets.UTF_8)
            pos += length
            val separator = entry.indexOf('=')
            if (separator > 0) {
                val key = entry.substring(0, separator).uppercase()
                if (key == "LYRICS" || key == "UNSYNCEDLYRICS" || key == "SYNCEDLYRICS") {
                    val value = entry.substring(separator + 1)
                        .replace("\\n", "\n")
                        .replace("\\r", "")
                        .trim()
                    if (value.isNotBlank()) return value
                }
            }
        }
        return null
    }

    private fun beInt(bytes: ByteArray, pos: Int): Int =
        ((bytes[pos].toInt() and 0xFF) shl 24) or
            ((bytes[pos + 1].toInt() and 0xFF) shl 16) or
            ((bytes[pos + 2].toInt() and 0xFF) shl 8) or
            (bytes[pos + 3].toInt() and 0xFF)

    private fun leInt(bytes: ByteArray, pos: Int): Int =
        (bytes[pos].toInt() and 0xFF) or
            ((bytes[pos + 1].toInt() and 0xFF) shl 8) or
            ((bytes[pos + 2].toInt() and 0xFF) shl 16) or
            ((bytes[pos + 3].toInt() and 0xFF) shl 24)

    private fun readBounded(input: InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var remaining = limit
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size, remaining))
            if (read <= 0) break
            out.write(buffer, 0, read)
            remaining -= read
        }
        return out.toByteArray()
    }

    private fun synchsafe(bytes: ByteArray, pos: Int, count: Int): Int {
        var value = 0
        for (i in 0 until count) {
            value = (value shl 7) or (bytes[pos + i].toInt() and 0x7F)
        }
        return value
    }
}

/** Resolves lyrics from the database, local .lrc sidecars, embedded tags, or user import. */
class LyricsRepository(
    private val context: Context,
    private val music: MusicRepository,
) {
    suspend fun load(track: Track): LyricsState = withContext(Dispatchers.IO) {
        music.lyric(track.id)?.let { record ->
            val parsed = LyricsParser.parse(record.lrc)
            if (!parsed.isEmpty) {
                return@withContext LyricsState(track.id, false, parsed, LyricsSource.fromKey(record.source))
            }
        }
        readSidecar(track)?.let { text ->
            val parsed = LyricsParser.parse(text)
            if (!parsed.isEmpty) {
                music.saveLyrics(track.id, text, LyricsSource.Sidecar.storageKey)
                return@withContext LyricsState(track.id, false, parsed, LyricsSource.Sidecar)
            }
        }
        EmbeddedLyricsReader.read(context, track.uri)?.let { text ->
            val parsed = LyricsParser.parse(text)
            if (!parsed.isEmpty) {
                music.saveLyrics(track.id, text, LyricsSource.Embedded.storageKey)
                return@withContext LyricsState(track.id, false, parsed, LyricsSource.Embedded)
            }
        }
        LyricsState(track.id, false, null, null)
    }

    suspend fun import(trackId: Long, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                readTextBounded(input, MAX_IMPORT_BYTES)
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@withContext false
        val parsed = LyricsParser.parse(text)
        if (parsed.isEmpty) return@withContext false
        music.saveLyrics(trackId, text, LyricsSource.Imported.storageKey)
        true
    }

    suspend fun remove(trackId: Long) = withContext(Dispatchers.IO) {
        music.deleteLyrics(trackId)
    }

    /** Looks for a same-name .lrc file in the track's MediaStore folder when readable. */
    private fun readSidecar(track: Track): String? = runCatching {
        val resolver = context.contentResolver
        var displayName: String? = null
        var relativePath: String? = null
        resolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Audio.Media.DISPLAY_NAME, MediaStore.Audio.Media.RELATIVE_PATH),
            "${MediaStore.Audio.Media._ID} = ?",
            arrayOf(track.id.toString()),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                displayName = cursor.getString(0)
                relativePath = cursor.getString(1)
            }
        }
        val name = displayName?.takeIf { it.isNotBlank() } ?: return null
        val base = name.substringBeforeLast('.', name)
        if (base.isBlank()) return null
        val expectedName = "$base.lrc"
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(MediaStore.Files.FileColumns._ID)
        val selection = "${MediaStore.Files.FileColumns.RELATIVE_PATH} = ? AND " +
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} = ?"
        // RELATIVE_PATH values in MediaStore end with a slash.
        val folderWithSlash = (relativePath?.takeIf { it.isNotBlank() } ?: track.relativePath).trimEnd('/') + "/"
        val id = resolver.query(
            collection,
            projection,
            selection,
            arrayOf(folderWithSlash, expectedName),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else null
        } ?: return null
        val uri = ContentUris.withAppendedId(collection, id)
        resolver.openInputStream(uri)?.use { input ->
            readTextBounded(input, MAX_IMPORT_BYTES)
        }
    }.getOrNull()

    private fun readTextBounded(input: InputStream, limit: Int): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var remaining = limit
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size, remaining))
            if (read <= 0) break
            out.write(buffer, 0, read)
            remaining -= read
        }
        return out.toString(Charsets.UTF_8.name())
    }

    companion object {
        private const val MAX_IMPORT_BYTES = 1024 * 1024
    }
}
