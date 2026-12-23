package com.glasmio.music.data

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.provider.MediaStore

/** Reads the device audio library from MediaStore. Runs on an IO dispatcher. */
object MusicScanner {

    fun scan(
        context: Context,
        minDurationSec: Int,
        excludedFolders: Set<String>,
    ): List<Track> {
        val resolver = context.contentResolver
        val genres = readGenres(context)
        val tracks = ArrayList<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ALBUM_ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
        )
        val minDurationMs = minDurationSec.coerceAtLeast(0) * 1000L
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND " +
            "${MediaStore.Audio.Media.DURATION} >= ?"
        resolver.query(
            collection,
            projection,
            selection,
            arrayOf(minDurationMs.toString()),
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val albumArtistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ARTIST)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val modifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val pathCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val relative = cursor.getString(pathCol).orEmpty().trimEnd('/').ifBlank { "/" }
                if (isExcluded(relative, excludedFolders)) continue
                val rawTitle = cursor.getString(titleCol).clean()
                val displayName = cursor.getString(nameCol).orEmpty()
                val title = rawTitle.ifBlank { displayName.substringBeforeLast('.').ifBlank { "Track $id" } }
                val uri = ContentUris.withAppendedId(collection, id).toString()
                tracks += Track(
                    id = id,
                    title = title,
                    artist = cursor.getString(artistCol).clean(),
                    album = cursor.getString(albumCol).clean(),
                    albumArtist = cursor.getString(albumArtistCol).clean(),
                    albumId = cursor.getLong(albumIdCol),
                    durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                    trackNumber = cursor.getInt(trackCol) % 1000,
                    year = cursor.getInt(yearCol),
                    dateAddedSec = cursor.getLong(addedCol),
                    dateModifiedSec = cursor.getLong(modifiedCol),
                    relativePath = relative,
                    folder = relative,
                    genre = genres[id].orEmpty(),
                    mimeType = cursor.getString(mimeCol).orEmpty(),
                    size = cursor.getLong(sizeCol),
                    uriString = uri,
                )
            }
        }
        return tracks
    }

    private fun isExcluded(folder: String, excluded: Set<String>): Boolean {
        if (excluded.isEmpty()) return false
        return excluded.any { blocked ->
            folder == blocked || folder.startsWith("$blocked/")
        }
    }

    /** Maps audio IDs to genre names. A file can belong to several genres. */
    private fun readGenres(context: Context): Map<Long, String> {
        val resolver = context.contentResolver
        val result = HashMap<Long, MutableList<String>>()
        try {
            resolver.query(
                MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
                null,
                null,
                null,
            )?.use { genreCursor ->
                val idCol = genreCursor.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
                val nameCol = genreCursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
                while (genreCursor.moveToNext()) {
                    val genreId = genreCursor.getLong(idCol)
                    val name = genreCursor.getString(nameCol).clean()
                    if (name.isBlank()) continue
                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri(
                        MediaStore.VOLUME_EXTERNAL,
                        genreId,
                    )
                    resolver.query(
                        membersUri,
                        arrayOf(MediaStore.Audio.Media._ID),
                        null,
                        null,
                        null,
                    )?.use { memberCursor ->
                        val audioCol = memberCursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                        while (memberCursor.moveToNext()) {
                            val audioId = memberCursor.getLong(audioCol)
                            val list = result.getOrPut(audioId) { ArrayList(2) }
                            if (name !in list) list += name
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Genre metadata is optional. The rest of the library still scans.
        }
        return result.mapValues { (_, names) -> names.joinToString(" / ") }
    }

    private fun String?.clean(): String {
        val value = this?.trim().orEmpty()
        return if (value.equals("<unknown>", ignoreCase = true)) "" else value
    }

    @Suppress("unused")
    private fun Cursor.stringOrEmpty(column: Int): String =
        if (isNull(column)) "" else getString(column).orEmpty()
}
