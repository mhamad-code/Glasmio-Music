package com.glasmio.music.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Single source of truth for library rows, favorites, playlists, history and lyrics. */
class MusicRepository(
    private val context: Context,
    private val database: MusicDatabase,
) {
    private val trackDao = database.trackDao()
    private val favoriteDao = database.favoriteDao()
    private val statDao = database.playStatDao()
    private val playlistDao = database.playlistDao()
    private val lyricsDao = database.lyricsDao()
    private val excludedDao = database.excludedFolderDao()

    val tracks: Flow<List<Track>> = trackDao.observeAll().map { rows -> rows.map(TrackEntity::toTrack) }
    val favorites: Flow<List<FavoriteEntity>> = favoriteDao.observeAll()
    val playStats: Flow<List<PlayStatEntity>> = statDao.observeAll()
    val playlists: Flow<List<PlaylistEntity>> = playlistDao.observePlaylists()
    val playlistTracks: Flow<List<PlaylistTrackEntity>> = playlistDao.observeAllPlaylistTracks()
    val excludedFolders: Flow<List<ExcludedFolderEntity>> = excludedDao.observeAll()

    /** Re-scans MediaStore, then swaps the cached library in one database transaction. */
    suspend fun scanLibrary(minDurationSec: Int): Int = withContext(Dispatchers.IO) {
        val excluded = excludedDao.getAllOnce().toSet()
        val scanned = MusicScanner.scan(context, minDurationSec, excluded)
        trackDao.replaceAll(scanned.map(Track::toEntity))
        scanned.size
    }

    suspend fun toggleFavorite(trackId: Long): Boolean = withContext(Dispatchers.IO) {
        if (favoriteDao.contains(trackId)) {
            favoriteDao.delete(trackId)
            false
        } else {
            favoriteDao.insert(FavoriteEntity(trackId, System.currentTimeMillis()))
            true
        }
    }

    suspend fun addFavorite(trackId: Long) = withContext(Dispatchers.IO) {
        favoriteDao.insert(FavoriteEntity(trackId, System.currentTimeMillis()))
    }

    suspend fun removeFavorite(trackId: Long) = withContext(Dispatchers.IO) {
        favoriteDao.delete(trackId)
    }

    suspend fun recordPlay(trackId: Long) = withContext(Dispatchers.IO) {
        statDao.recordPlay(trackId, System.currentTimeMillis())
    }

    suspend fun savePlaybackPosition(trackId: Long, positionMs: Long) = withContext(Dispatchers.IO) {
        statDao.updatePosition(trackId, positionMs.coerceAtLeast(0L))
    }

    suspend fun resetPlaybackPosition(trackId: Long) = withContext(Dispatchers.IO) {
        statDao.resetPosition(trackId)
    }

    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        playlistDao.insertPlaylist(PlaylistEntity(name = name.trim(), createdAt = now, updatedAt = now))
    }

    suspend fun renamePlaylist(playlistId: Long, name: String) = withContext(Dispatchers.IO) {
        playlistDao.renamePlaylist(playlistId, name.trim(), System.currentTimeMillis())
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addToPlaylist(playlistId: Long, trackId: Long): Boolean = withContext(Dispatchers.IO) {
        playlistDao.addTrack(playlistId, trackId, System.currentTimeMillis())
    }

    suspend fun removeFromPlaylist(playlistId: Long, trackId: Long) = withContext(Dispatchers.IO) {
        playlistDao.removeTrack(playlistId, trackId, System.currentTimeMillis())
    }

    suspend fun reorderPlaylist(playlistId: Long, orderedTrackIds: List<Long>) = withContext(Dispatchers.IO) {
        playlistDao.reorder(playlistId, orderedTrackIds, System.currentTimeMillis())
    }

    suspend fun playlistTrackIds(playlistId: Long): List<Long> = withContext(Dispatchers.IO) {
        playlistDao.getTrackIds(playlistId)
    }

    suspend fun getPlaylist(playlistId: Long): PlaylistEntity? = withContext(Dispatchers.IO) {
        playlistDao.getPlaylist(playlistId)
    }

    suspend fun lyric(trackId: Long): LyricRecord? = withContext(Dispatchers.IO) {
        lyricsDao.get(trackId)?.let { LyricRecord(it.trackId, it.lrc, it.source, it.updatedAt) }
    }

    suspend fun saveLyrics(trackId: Long, lrc: String, source: String) = withContext(Dispatchers.IO) {
        lyricsDao.upsert(LyricEntity(trackId, lrc, source, System.currentTimeMillis()))
    }

    suspend fun deleteLyrics(trackId: Long) = withContext(Dispatchers.IO) {
        lyricsDao.delete(trackId)
    }

    suspend fun setFolderExcluded(path: String, excluded: Boolean) = withContext(Dispatchers.IO) {
        if (excluded) excludedDao.insert(ExcludedFolderEntity(path)) else excludedDao.delete(path)
    }
}
