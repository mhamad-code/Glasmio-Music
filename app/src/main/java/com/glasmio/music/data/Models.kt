package com.glasmio.music.data

import android.net.Uri

/** A playable audio file discovered in MediaStore. */
data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String,
    val albumId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val year: Int,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val relativePath: String,
    val folder: String,
    val genre: String,
    val mimeType: String,
    val size: Long,
    val uriString: String,
) {
    val uri: Uri get() = Uri.parse(uriString)
    val albumKey: String get() = "$album\u0000$artist"

    /**
     * Stable identity for one audio file. Path, size and duration match the same file even
     * when MediaStore exposes it through a different row id. Falls back to the URI.
     */
    val identityKey: String
        get() {
            val path = relativePath.trim().trimEnd('/').lowercase()
            return if (path.isNotBlank() && path != "/" && size > 0L) {
                "file:$path|$size|$durationMs"
            } else {
                val uriKey = uriString.trim().lowercase().substringAfter("://", "").substringAfter('/', "")
                "uri:${uriKey.ifBlank { id.toString() }}"
            }
        }
}

enum class SortField { Name, Artist, Duration, DateAdded }

data class FolderInfo(
    val path: String,
    val trackCount: Int,
    val excluded: Boolean,
)

data class PlaylistSummary(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val trackIds: List<Long>,
)

data class LyricRecord(
    val trackId: Long,
    val lrc: String,
    val source: String,
    val updatedAt: Long,
)

fun TrackEntity.toTrack(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    album = album,
    albumArtist = albumArtist,
    albumId = albumId,
    durationMs = durationMs,
    trackNumber = trackNumber,
    year = year,
    dateAddedSec = dateAdded,
    dateModifiedSec = dateModified,
    relativePath = relativePath,
    folder = folder,
    genre = genre,
    mimeType = mimeType,
    size = size,
    uriString = uri,
)

fun Track.toEntity(): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    albumArtist = albumArtist,
    albumId = albumId,
    durationMs = durationMs,
    trackNumber = trackNumber,
    year = year,
    dateAdded = dateAddedSec,
    dateModified = dateModifiedSec,
    relativePath = relativePath,
    folder = folder,
    genre = genre,
    mimeType = mimeType,
    size = size,
    uri = uriString,
)
