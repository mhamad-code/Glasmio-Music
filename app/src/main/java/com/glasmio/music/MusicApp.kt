package com.glasmio.music

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.glasmio.music.config.RemoteConfigManager
import com.glasmio.music.data.ArtworkRepository
import com.glasmio.music.data.MusicDatabase
import com.glasmio.music.data.MusicRepository
import com.glasmio.music.data.SettingsStore
import com.glasmio.music.data.Track
import com.glasmio.music.lyrics.LyricsRepository
import com.glasmio.music.update.UpdateManager
import com.glasmio.music.update.UpdateWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MusicApp : Application() {
    lateinit var database: MusicDatabase
        private set
    lateinit var repository: MusicRepository
        private set
    lateinit var artworkRepository: ArtworkRepository
        private set
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var lyricsRepository: LyricsRepository
        private set
    lateinit var updateManager: UpdateManager
        private set
    lateinit var remoteConfigManager: RemoteConfigManager
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Latest library snapshot, shared with the artwork provider and background service. */
    @Volatile
    var tracksById: Map<Long, Track> = emptyMap()
        private set

    override fun onCreate() {
        super.onCreate()
        database = MusicDatabase.getInstance(this)
        repository = MusicRepository(this, database)
        artworkRepository = ArtworkRepository(this)
        settingsStore = SettingsStore(this)
        lyricsRepository = LyricsRepository(this, repository)
        updateManager = UpdateManager(this)
        remoteConfigManager = RemoteConfigManager(this)
        scheduleBackgroundChecks()
        appScope.launch {
            repository.tracks.collect { list ->
                tracksById = list.associateBy(Track::id)
            }
        }
    }

    /** Periodic 24h background check for updates and Remote Config (WorkManager). */
    private fun scheduleBackgroundChecks() {
        runCatching {
            val request = PeriodicWorkRequestBuilder<UpdateWorker>(24, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "glasmio_periodic_update_check",
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
