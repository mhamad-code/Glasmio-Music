package com.glasmio.music.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.glasmio.music.MusicApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.FileNotFoundException

/**
 * Serves cached album artwork to MediaSession notifications, the lock screen and
 * widgets. The artwork is extracted on demand from the audio file tags or the
 * MediaStore album thumbnail.
 */
class ArtworkProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String = "image/*"

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val context = context ?: throw FileNotFoundException("No context")
        val trackId = uri.lastPathSegment?.toLongOrNull()
            ?: throw FileNotFoundException("Unknown artwork: $uri")
        val app = context.applicationContext as? MusicApp
            ?: throw FileNotFoundException("No application")
        var track = app.tracksById[trackId]
        if (track == null) {
            track = runBlocking(Dispatchers.IO) {
                app.repository.tracks.first().firstOrNull { it.id == trackId }
            }
        }
        if (track == null) throw FileNotFoundException("No track: $trackId")
        val file = runBlocking(Dispatchers.IO) { app.artworkRepository.artworkFile(track) }
            ?: throw FileNotFoundException("No artwork for track: $trackId")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
