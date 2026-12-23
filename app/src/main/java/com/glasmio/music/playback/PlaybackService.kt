package com.glasmio.music.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.glasmio.music.MainActivity
import com.glasmio.music.MusicApp
import com.glasmio.music.data.AppSettings
import com.glasmio.music.widget.WidgetUpdater
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

/**
 * Hosts the ExoPlayer instance inside a MediaSessionService so playback continues
 * in the background and responds to lock-screen, headset and Bluetooth controls.
 * It also keeps the home screen widgets in sync with the player.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val widgetMutex = Mutex()
    private var widgetJob: Job? = null

    @Volatile
    private var currentSettings = AppSettings()

    override fun onCreate() {
        super.onCreate()
        val app = application as MusicApp
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        exoPlayer.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                _audioSessionId.value = exoPlayer.audioSessionId
                pushWidgetUpdate()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                pushWidgetUpdate()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                pushWidgetUpdate()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                pushWidgetUpdate()
            }
        })
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(sessionActivity)
            .setCallback(object : MediaSession.Callback {
                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>,
                ): ListenableFuture<MutableList<MediaItem>> {
                    // Every item already carries a local content URI.
                    return Futures.immediateFuture(mediaItems)
                }
            })
            .build()
        player = exoPlayer

        serviceScope.launch {
            app.settingsStore.settings.collect { settings ->
                currentSettings = settings
                pushWidgetUpdate()
            }
        }
        serviceScope.launch {
            while (isActive) {
                delay(1_000L)
                val current = player ?: continue
                if (current.isPlaying && WidgetUpdater.hasWidgets(this@PlaybackService)) {
                    updateWidgets(current)
                }
            }
        }
    }

    private fun pushWidgetUpdate() {
        val exo = player ?: return
        widgetJob?.cancel()
        widgetJob = serviceScope.launch {
            delay(60L)
            updateWidgets(exo)
        }
    }

    private suspend fun updateWidgets(exo: ExoPlayer) {
        if (!widgetMutex.tryLock()) return
        try {
            // Keep the snapshot current even without a widget, so a widget added
            // while playback is paused opens with real track data.
            val app = application as MusicApp
            val mediaItem = exo.currentMediaItem
            val trackId = mediaItem?.mediaId?.toLongOrNull()
            val track = trackId?.let { app.tracksById[it] }
            val metadata = mediaItem?.mediaMetadata
            val title = metadata?.title?.toString().orEmpty().ifBlank { track?.title.orEmpty() }
            val artist = metadata?.artist?.toString().orEmpty().ifBlank { track?.artist.orEmpty() }
            val rawDuration = exo.duration
            val duration = if (rawDuration != C.TIME_UNSET && rawDuration > 0L) {
                rawDuration
            } else {
                track?.durationMs ?: 0L
            }
            WidgetUpdater.update(
                context = this,
                track = track,
                title = title,
                artist = artist,
                isPlaying = exo.isPlaying,
                positionMs = exo.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffle = exo.shuffleModeEnabled,
                repeatMode = exo.repeatMode,
                settings = currentSettings,
                active = mediaItem != null,
            )
        } finally {
            widgetMutex.unlock()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val exoPlayer = player
        if (exoPlayer == null || !exoPlayer.playWhenReady || exoPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        widgetJob?.cancel()
        runCatching { WidgetUpdater.markInactive(this) }
        serviceScope.cancel()
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        _audioSessionId.value = 0
        super.onDestroy()
    }

    companion object {
        private val _audioSessionId = MutableStateFlow(0)
        val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()
    }
}
