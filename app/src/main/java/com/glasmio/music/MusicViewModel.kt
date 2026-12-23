package com.glasmio.music

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.glasmio.music.data.AppSettings
import com.glasmio.music.data.FavoriteEntity
import com.glasmio.music.data.LayoutOverride
import com.glasmio.music.data.PlayStatEntity
import com.glasmio.music.data.PlaylistSummary
import com.glasmio.music.config.RemoteConfig
import com.glasmio.music.data.Track
import com.glasmio.music.data.UpdateChannel
import com.glasmio.music.lyrics.LyricsRepository
import com.glasmio.music.lyrics.LyricsState
import com.glasmio.music.playback.AudioEffectState
import com.glasmio.music.playback.AudioEffectsController
import com.glasmio.music.playback.PlaybackService
import com.glasmio.music.update.UpdateUiState
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ScanState(
    val scanning: Boolean = false,
    val lastCount: Int? = null,
    val error: String? = null,
)

data class PlayerUiState(
    val connected: Boolean = false,
    val currentTrackId: Long? = null,
    val isPlaying: Boolean = false,
    val playWhenReady: Boolean = false,
    val playbackState: Int = Player.STATE_IDLE,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val volume: Float = 1f,
    val speed: Float = 1f,
    val queueIds: List<Long> = emptyList(),
    val currentIndex: Int = -1,
)

data class SleepTimerState(
    val active: Boolean = false,
    val remainingMs: Long? = null,
    val endOfTrack: Boolean = false,
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MusicApp
    val repository = app.repository
    val artworkRepository = app.artworkRepository
    val lyricsRepository: LyricsRepository = app.lyricsRepository
    val updateManager = app.updateManager
    val remoteConfigManager = app.remoteConfigManager
    val updateState: StateFlow<UpdateUiState> = updateManager.state
    val remoteConfig: StateFlow<RemoteConfig> = remoteConfigManager.state
    private val audioEffects = AudioEffectsController()
    private val sessionPrefs = application.getSharedPreferences("playback_session", Context.MODE_PRIVATE)

    val settings: StateFlow<AppSettings> = app.settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _trackMap = MutableStateFlow<Map<Long, Track>>(emptyMap())
    val trackMap: StateFlow<Map<Long, Track>> = _trackMap.asStateFlow()

    val favoriteIds: StateFlow<Set<Long>> = repository.favorites
        .map { rows -> rows.map(FavoriteEntity::trackId).toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val playStats: StateFlow<Map<Long, PlayStatEntity>> = repository.playStats
        .map { rows -> rows.associateBy(PlayStatEntity::trackId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val playlists: StateFlow<List<PlaylistSummary>> = combine(
        repository.playlists,
        repository.playlistTracks,
    ) { lists, entries ->
        val grouped = entries.groupBy { it.playlistId }
        lists.map { playlist ->
            PlaylistSummary(
                id = playlist.id,
                name = playlist.name,
                createdAt = playlist.createdAt,
                updatedAt = playlist.updatedAt,
                trackIds = grouped[playlist.id].orEmpty()
                    .sortedBy { it.position }
                    .map { it.trackId },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val excludedFolders: StateFlow<Set<String>> = repository.excludedFolders
        .map { rows -> rows.map { it.path }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _scanState = MutableStateFlow(ScanState())
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    val currentTrack: StateFlow<Track?> = combine(_playerState, _trackMap) { state, map ->
        state.currentTrackId?.let(map::get)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val queueTracks: StateFlow<List<Track>> = combine(
        _playerState.map { it.queueIds }.distinctUntilChanged(),
        _trackMap,
    ) { ids, map -> ids.mapNotNull(map::get) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _lyricsState = MutableStateFlow(LyricsState())
    val lyricsState: StateFlow<LyricsState> = _lyricsState.asStateFlow()

    private val _sleepTimer = MutableStateFlow(SleepTimerState())
    val sleepTimer: StateFlow<SleepTimerState> = _sleepTimer.asStateFlow()

    val audioEffectState: StateFlow<AudioEffectState> = audioEffects.state

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var tracksLoaded = false
    private var restoreAttempted = false
    private var lastKnownTrackId: Long? = null
    private var lyricsJob: Job? = null
    private var sleepJob: Job? = null
    private var sleepEndTrackId: Long? = null
    private var scanJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromController()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId?.toLongOrNull()
            if (id != null && controller?.playWhenReady == true &&
                reason != Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED
            ) {
                recordPlay(id)
            }
            if (_sleepTimer.value.endOfTrack && sleepEndTrackId != null &&
                reason != Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED
            ) {
                controller?.pause()
                clearSleepTimer()
            }
            syncFromController()
            saveSession()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
            saveSession()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromController()
            saveSession()
        }
    }

    init {
        viewModelScope.launch {
            repository.tracks.collect { list ->
                _trackMap.value = list.associateBy(Track::id)
                tracksLoaded = true
                maybeRestore()
            }
        }
        viewModelScope.launch {
            settings.collect { audioEffects.apply(it) }
        }
        viewModelScope.launch {
            PlaybackService.audioSessionId.collect { sessionId ->
                audioEffects.attach(sessionId, settings.value)
            }
        }
        viewModelScope.launch { ticker() }
        connectController()
    }

    private fun connectController() {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(playerListener)
                    syncFromController()
                    maybeRestore()
                }
            },
            ContextCompat.getMainExecutor(app),
        )
    }

    private fun maybeRestore() {
        if (restoreAttempted || !tracksLoaded) return
        val mediaController = controller ?: return
        restoreAttempted = true
        viewModelScope.launch {
            // Wait for persisted settings so the restored session uses the user's defaults.
            val defaults = app.settingsStore.settings.first()
            val savedIds = sessionPrefs.getString(KEY_QUEUE, null)
                ?.split(',')
                ?.mapNotNull { it.trim().toLongOrNull() }
                .orEmpty()
            if (savedIds.isEmpty()) return@launch
            val map = _trackMap.value
            val savedTracks = savedIds.mapNotNull(map::get)
            if (savedTracks.isEmpty()) return@launch
            val savedCurrentId = sessionPrefs.getLong(KEY_CURRENT_ID, -1L)
            val startIndex = savedTracks.indexOfFirst { it.id == savedCurrentId }.let { if (it >= 0) it else 0 }
            val savedPosition = sessionPrefs.getLong(KEY_POSITION, 0L)
                .coerceIn(0L, savedTracks[startIndex].durationMs.coerceAtLeast(0L))
            val savedShuffle = sessionPrefs.getBoolean(KEY_SHUFFLE, defaults.shuffleByDefault)
            val savedRepeat = sessionPrefs.getInt(
                KEY_REPEAT,
                if (defaults.repeatAllByDefault) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF,
            )
            mediaController.shuffleModeEnabled = savedShuffle
            mediaController.repeatMode = savedRepeat
            mediaController.setMediaItems(savedTracks.map(::toMediaItem), startIndex, savedPosition)
            mediaController.setPlaybackSpeed(defaults.playbackSpeed)
            mediaController.prepare()
            if (defaults.autoplayOnOpen) mediaController.play()
            syncFromController()
        }
    }

    private suspend fun ticker() {
        var ticks = 0
        while (viewModelScope.isActive) {
            delay(250L)
            val mediaController = controller ?: continue
            ticks++
            val position = mediaController.currentPosition.coerceAtLeast(0L)
            if (_positionMs.value != position) _positionMs.value = position
            val duration = resolveDuration(mediaController)
            if (_playerState.value.durationMs != duration) {
                _playerState.value = _playerState.value.copy(durationMs = duration)
            }
            val sleep = _sleepTimer.value
            if (sleep.endOfTrack) {
                val currentId = mediaController.currentMediaItem?.mediaId?.toLongOrNull()
                if (sleepEndTrackId != null && currentId != sleepEndTrackId) {
                    mediaController.pause()
                    clearSleepTimer()
                }
            }
            if (ticks % 8 == 0) saveSession()
        }
    }

    private fun syncFromController() {
        val mediaController = controller ?: return
        val queueIds = ArrayList<Long>(mediaController.mediaItemCount)
        for (index in 0 until mediaController.mediaItemCount) {
            mediaController.getMediaItemAt(index).mediaId.toLongOrNull()?.let(queueIds::add)
        }
        val currentId = mediaController.currentMediaItem?.mediaId?.toLongOrNull()
        val duration = resolveDuration(mediaController)
        val next = PlayerUiState(
            connected = true,
            currentTrackId = currentId,
            isPlaying = mediaController.isPlaying,
            playWhenReady = mediaController.playWhenReady,
            playbackState = mediaController.playbackState,
            durationMs = duration,
            shuffle = mediaController.shuffleModeEnabled,
            repeatMode = mediaController.repeatMode,
            hasNext = mediaController.hasNextMediaItem(),
            hasPrevious = mediaController.hasPreviousMediaItem(),
            volume = mediaController.volume,
            speed = mediaController.playbackParameters.speed,
            queueIds = queueIds,
            currentIndex = if (queueIds.isEmpty()) -1 else mediaController.currentMediaItemIndex,
        )
        if (next != _playerState.value) _playerState.value = next
        if (currentId != lastKnownTrackId) {
            lastKnownTrackId = currentId
            _positionMs.value = mediaController.currentPosition.coerceAtLeast(0L)
            refreshLyricsFor(currentId)
            // Warm the artwork (and palette when used) so the player, notification
            // and widgets show the new cover without waiting for a decode.
            currentId?.let { id ->
                _trackMap.value[id]?.let(::preloadArtwork)
            }
            val nextIndex = mediaController.currentMediaItemIndex + 1
            if (nextIndex in 0 until mediaController.mediaItemCount) {
                mediaController.getMediaItemAt(nextIndex).mediaId.toLongOrNull()
                    ?.let(_trackMap.value::get)
                    ?.let(::preloadArtwork)
            }
        }
    }

    /** Warms the cover (and palette) so a track change never shows a stale or empty cover. */
    private fun preloadArtwork(track: Track) {
        if (artworkRepository.peek(track, 1024) != null) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            artworkRepository.load(track, 1024)
            if (settings.value.dynamicAlbumColors) artworkRepository.loadPalette(track)
        }
    }

    private fun resolveDuration(mediaController: MediaController): Long {
        val raw = mediaController.duration
        if (raw != C.TIME_UNSET && raw > 0L) return raw
        return _playerState.value.currentTrackId?.let { _trackMap.value[it]?.durationMs } ?: 0L
    }

    // region Library

    fun scanLibrary() = startScan(settings.value.minDurationSec)

    private fun startScan(minDurationSec: Int) {
        if (scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            _scanState.value = ScanState(scanning = true, lastCount = _scanState.value.lastCount)
            val result = runCatching { repository.scanLibrary(minDurationSec) }
            _scanState.value = result.fold(
                onSuccess = { count -> ScanState(scanning = false, lastCount = count) },
                onFailure = { error ->
                    ScanState(scanning = false, lastCount = _scanState.value.lastCount, error = error.message ?: "Scan failed")
                },
            )
        }
    }

    private val favoriteTogglesInFlight = mutableSetOf<Long>()

    /** Toggles once per press; rapid repeated taps for the same song are ignored. */
    fun toggleFavorite(trackId: Long) {
        if (!favoriteTogglesInFlight.add(trackId)) return
        viewModelScope.launch {
            try {
                repository.toggleFavorite(trackId)
            } finally {
                favoriteTogglesInFlight.remove(trackId)
            }
        }
    }

    fun setMinDuration(seconds: Int) {
        viewModelScope.launch {
            app.settingsStore.update { it.copy(minDurationSec = seconds) }
            startScan(seconds)
        }
    }

    fun setFolderExcluded(path: String, excluded: Boolean) {
        viewModelScope.launch {
            repository.setFolderExcluded(path, excluded)
            startScan(settings.value.minDurationSec)
        }
    }

    // endregion

    // region Settings

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { app.settingsStore.update(transform) }
    }

    // endregion

    // region Updates & Remote Config

    /** Called once when the app opens: refreshes Remote Config and checks updates when due. */
    fun onAppOpened() {
        viewModelScope.launch {
            app.remoteConfigManager.refreshIfStale()
            updateManager.checkIfDue(app.settingsStore.settings.first().updateChannel)
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            updateManager.check(app.settingsStore.settings.first().updateChannel, manual = true)
        }
    }

    fun setUpdateChannel(channel: UpdateChannel) {
        viewModelScope.launch {
            app.settingsStore.update { it.copy(updateChannel = channel) }
            updateManager.check(channel, manual = false)
        }
    }

    fun downloadUpdate() {
        viewModelScope.launch { updateManager.downloadCurrent() }
    }

    fun installUpdate(context: Context): Boolean = updateManager.install(context)

    // endregion

    // region Playback

    private fun toMediaItem(track: Track): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist.ifBlank { null })
            .setAlbumTitle(track.album.ifBlank { null })
            .setAlbumArtist(track.albumArtist.ifBlank { null })
            .setGenre(track.genre.ifBlank { null })
            .setTrackNumber(track.trackNumber.takeIf { it > 0 })
            .setArtworkUri(artworkRepository.artworkUri(track))
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(track.uri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val mediaController = controller ?: return
        val index = startIndex.coerceIn(tracks.indices)
        val defaults = settings.value
        mediaController.shuffleModeEnabled = defaults.shuffleByDefault
        mediaController.repeatMode = if (defaults.repeatAllByDefault) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
        mediaController.setMediaItems(tracks.map(::toMediaItem), index, 0L)
        mediaController.setPlaybackSpeed(defaults.playbackSpeed)
        mediaController.prepare()
        mediaController.play()
        val id = mediaController.currentMediaItem?.mediaId?.toLongOrNull() ?: tracks[index].id
        recordPlay(id)
        _positionMs.value = 0L
        syncFromController()
        saveSession()
    }

    fun togglePlayPause() {
        val mediaController = controller ?: return
        if (mediaController.isPlaying) {
            mediaController.pause()
        } else {
            if (mediaController.playbackState == Player.STATE_IDLE) mediaController.prepare()
            if (mediaController.playbackState == Player.STATE_ENDED) mediaController.seekTo(0L)
            mediaController.play()
        }
    }

    fun skipNext() {
        val mediaController = controller ?: return
        if (mediaController.hasNextMediaItem()) {
            mediaController.seekToNextMediaItem()
            syncFromController()
        }
    }

    fun skipPrevious() {
        val mediaController = controller ?: return
        if (mediaController.currentPosition > 3_500L) {
            mediaController.seekTo(0L)
            _positionMs.value = 0L
        } else if (mediaController.hasPreviousMediaItem()) {
            mediaController.seekToPreviousMediaItem()
            syncFromController()
        } else {
            mediaController.seekTo(0L)
            _positionMs.value = 0L
        }
    }

    fun seekTo(positionMs: Long) {
        val mediaController = controller ?: return
        val duration = _playerState.value.durationMs
        val target = if (duration > 0) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        mediaController.seekTo(target)
        _positionMs.value = target
    }

    fun seekToFraction(fraction: Float) {
        val duration = _playerState.value.durationMs
        if (duration > 0) seekTo((fraction.coerceIn(0f, 1f) * duration).toLong())
    }

    fun toggleShuffle() {
        val mediaController = controller ?: return
        mediaController.shuffleModeEnabled = !mediaController.shuffleModeEnabled
        syncFromController()
        saveSession()
    }

    fun cycleRepeatMode() {
        val mediaController = controller ?: return
        mediaController.repeatMode = when (mediaController.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncFromController()
        saveSession()
    }

    fun setVolume(value: Float) {
        val mediaController = controller ?: return
        val clamped = value.coerceIn(0f, 1f)
        mediaController.volume = clamped
        _playerState.value = _playerState.value.copy(volume = clamped)
    }

    /** Applies speed immediately while a slider is dragged. */
    fun previewSpeed(value: Float) {
        val clamped = value.coerceIn(0.5f, 2f)
        val mediaController = controller
        if (mediaController != null) {
            mediaController.setPlaybackSpeed(clamped)
            _playerState.value = _playerState.value.copy(speed = clamped)
        } else {
            _playerState.value = _playerState.value.copy(speed = clamped)
        }
    }

    /** Stores the selected playback speed as the persisted default. */
    fun commitSpeed(value: Float) {
        val clamped = value.coerceIn(0.5f, 2f)
        previewSpeed(clamped)
        updateSettings { it.copy(playbackSpeed = clamped) }
    }

    fun playNext(track: Track) {
        val mediaController = controller ?: return
        if (mediaController.mediaItemCount == 0) {
            playTracks(listOf(track), 0)
            return
        }
        val at = (mediaController.currentMediaItemIndex + 1).coerceIn(0, mediaController.mediaItemCount)
        mediaController.addMediaItem(at, toMediaItem(track))
        syncFromController()
        saveSession()
    }

    fun addToQueue(track: Track) {
        val mediaController = controller ?: return
        if (mediaController.mediaItemCount == 0) {
            mediaController.setMediaItems(listOf(toMediaItem(track)), 0, 0L)
            mediaController.prepare()
            syncFromController()
            saveSession()
        } else {
            mediaController.addMediaItem(toMediaItem(track))
            syncFromController()
            saveSession()
        }
    }

    fun playQueueIndex(index: Int) {
        val mediaController = controller ?: return
        if (index !in 0 until mediaController.mediaItemCount) return
        mediaController.seekToDefaultPosition(index)
        mediaController.play()
        mediaController.currentMediaItem?.mediaId?.toLongOrNull()?.let(::recordPlay)
        syncFromController()
        saveSession()
    }

    fun removeQueueItem(index: Int) {
        val mediaController = controller ?: return
        if (index !in 0 until mediaController.mediaItemCount) return
        mediaController.removeMediaItem(index)
        syncFromController()
        saveSession()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val mediaController = controller ?: return
        if (fromIndex !in 0 until mediaController.mediaItemCount ||
            toIndex !in 0 until mediaController.mediaItemCount ||
            fromIndex == toIndex
        ) return
        mediaController.moveMediaItem(fromIndex, toIndex)
        syncFromController()
        saveSession()
    }

    private fun recordPlay(trackId: Long) {
        viewModelScope.launch { repository.recordPlay(trackId) }
    }

    private fun saveSession() {
        val state = _playerState.value
        if (state.queueIds.isEmpty()) return
        val position = _positionMs.value
        sessionPrefs.edit()
            .putString(KEY_QUEUE, state.queueIds.joinToString(","))
            .putLong(KEY_CURRENT_ID, state.currentTrackId ?: -1L)
            .putLong(KEY_POSITION, position.coerceAtLeast(0L))
            .putBoolean(KEY_SHUFFLE, state.shuffle)
            .putInt(KEY_REPEAT, state.repeatMode)
            .apply()
    }

    // endregion

    // region Sleep timer

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        val totalMs = minutes.coerceAtLeast(1) * 60_000L
        val target = SystemClock.elapsedRealtime() + totalMs
        sleepEndTrackId = null
        sleepJob = viewModelScope.launch {
            while (isActive) {
                val remaining = target - SystemClock.elapsedRealtime()
                if (remaining <= 0L) {
                    controller?.pause()
                    clearSleepTimer()
                    break
                }
                _sleepTimer.value = SleepTimerState(active = true, remainingMs = remaining, endOfTrack = false)
                delay(500L)
            }
        }
    }

    fun setSleepAtEndOfTrack() {
        sleepJob?.cancel()
        sleepEndTrackId = _playerState.value.currentTrackId
        if (sleepEndTrackId == null) return
        _sleepTimer.value = SleepTimerState(active = true, remainingMs = null, endOfTrack = true)
    }

    fun cancelSleepTimer() = clearSleepTimer()

    private fun clearSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        sleepEndTrackId = null
        _sleepTimer.value = SleepTimerState()
    }

    // endregion

    // region Lyrics

    private fun refreshLyricsFor(trackId: Long?) {
        lyricsJob?.cancel()
        if (trackId == null) {
            _lyricsState.value = LyricsState()
            return
        }
        _lyricsState.value = LyricsState(trackId = trackId, loading = true)
        lyricsJob = viewModelScope.launch {
            val track = _trackMap.value[trackId]
                ?: repository.tracks.first().firstOrNull { it.id == trackId }
            if (track == null) {
                _lyricsState.value = LyricsState(trackId = trackId)
                return@launch
            }
            _lyricsState.value = lyricsRepository.load(track)
        }
    }

    fun importLyrics(trackId: Long, uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = lyricsRepository.import(trackId, uri)
            if (ok) refreshLyricsFor(trackId)
            onResult(ok)
        }
    }

    fun removeLyrics(trackId: Long) {
        viewModelScope.launch {
            lyricsRepository.remove(trackId)
            refreshLyricsFor(trackId)
        }
    }

    // endregion

    override fun onCleared() {
        saveSession()
        lyricsJob?.cancel()
        sleepJob?.cancel()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        controllerFuture?.cancel(true)
        controllerFuture = null
        audioEffects.release()
        super.onCleared()
    }

    companion object {
        private const val KEY_QUEUE = "queue_ids"
        private const val KEY_CURRENT_ID = "current_id"
        private const val KEY_POSITION = "position_ms"
        private const val KEY_SHUFFLE = "shuffle"
        private const val KEY_REPEAT = "repeat"
    }
}
