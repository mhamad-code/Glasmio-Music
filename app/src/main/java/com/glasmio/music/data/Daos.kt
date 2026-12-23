package com.glasmio.music.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks")
    suspend fun getAllOnce(): List<TrackEntity>

    @Upsert
    suspend fun upsertAll(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks WHERE id NOT IN (:ids)")
    suspend fun deleteMissing(ids: List<Long>)

    @Query("DELETE FROM tracks")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(tracks: List<TrackEntity>) {
        deleteAll()
        tracks.chunked(200).forEach { upsertAll(it) }
    }
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT trackId FROM favorites")
    fun observeIds(): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE trackId = :trackId)")
    suspend fun contains(trackId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE trackId = :trackId")
    suspend fun delete(trackId: Long)
}

@Dao
interface PlayStatDao {
    @Query("SELECT * FROM play_stats")
    fun observeAll(): Flow<List<PlayStatEntity>>

    @Query(
        "INSERT INTO play_stats(trackId, playCount, lastPlayedAt, lastPositionMs) " +
            "VALUES (:trackId, 1, :now, 0) " +
            "ON CONFLICT(trackId) DO UPDATE SET playCount = playCount + 1, lastPlayedAt = :now"
    )
    suspend fun recordPlay(trackId: Long, now: Long)

    @Query("UPDATE play_stats SET lastPositionMs = :positionMs WHERE trackId = :trackId")
    suspend fun updatePosition(trackId: Long, positionMs: Long)

    @Query("UPDATE play_stats SET lastPositionMs = 0 WHERE trackId = :trackId")
    suspend fun resetPosition(trackId: Long)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC, name COLLATE NOCASE ASC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY playlistId, position ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observePlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    suspend fun getPlaylist(playlistId: Long): PlaylistEntity?

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updatedAt = :now WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String, now: Long)

    @Query("UPDATE playlists SET updatedAt = :now WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, now: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deleteTracksForPlaylist(playlistId: Long)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistRow(playlistId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId)")
    suspend fun containsTrack(playlistId: Long, trackId: Long): Boolean

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun maxPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(entity: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deleteTrack(playlistId: Long, trackId: Long)

    @Query("UPDATE playlist_tracks SET position = :position WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun updateTrackPosition(playlistId: Long, trackId: Long, position: Int)

    @Transaction
    suspend fun addTrack(playlistId: Long, trackId: Long, now: Long): Boolean {
        if (containsTrack(playlistId, trackId)) return false
        insertTrack(PlaylistTrackEntity(playlistId, trackId, maxPosition(playlistId) + 1, now))
        touchPlaylist(playlistId, now)
        return true
    }

    @Transaction
    suspend fun removeTrack(playlistId: Long, trackId: Long, now: Long) {
        deleteTrack(playlistId, trackId)
        renumber(playlistId)
        touchPlaylist(playlistId, now)
    }

    @Transaction
    suspend fun reorder(playlistId: Long, orderedTrackIds: List<Long>, now: Long) {
        orderedTrackIds.forEachIndexed { index, trackId ->
            updateTrackPosition(playlistId, trackId, index)
        }
        touchPlaylist(playlistId, now)
    }

    @Transaction
    suspend fun deletePlaylist(playlistId: Long) {
        deleteTracksForPlaylist(playlistId)
        deletePlaylistRow(playlistId)
    }

    @Query("SELECT trackId FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getTrackIds(playlistId: Long): List<Long>

    @Transaction
    suspend fun renumber(playlistId: Long) {
        val ordered = getTrackIds(playlistId)
        val positions = ordered.withIndex().associate { it.value to it.index }
        ordered.forEach { trackId ->
            positions[trackId]?.let { updateTrackPosition(playlistId, trackId, it) }
        }
    }
}

@Dao
interface LyricsDao {
    @Query("SELECT * FROM lyrics WHERE trackId = :trackId")
    suspend fun get(trackId: Long): LyricEntity?

    @Query("SELECT * FROM lyrics WHERE trackId = :trackId")
    fun observe(trackId: Long): Flow<LyricEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LyricEntity)

    @Query("DELETE FROM lyrics WHERE trackId = :trackId")
    suspend fun delete(trackId: Long)
}

@Dao
interface ExcludedFolderDao {
    @Query("SELECT * FROM excluded_folders ORDER BY path COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ExcludedFolderEntity>>

    @Query("SELECT path FROM excluded_folders")
    suspend fun getAllOnce(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ExcludedFolderEntity)

    @Query("DELETE FROM excluded_folders WHERE path = :path")
    suspend fun delete(path: String)
}
