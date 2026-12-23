package com.glasmio.music.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.glasmio.music.MusicApp
import kotlinx.coroutines.flow.first

/** Periodic 24h background check for updates and Remote Config. */
class UpdateWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MusicApp ?: return Result.success()
        runCatching {
            app.remoteConfigManager.refreshIfStale()
            val settings = app.settingsStore.settings.first()
            app.updateManager.checkIfDue(settings.updateChannel)
        }
        return Result.success()
    }
}
