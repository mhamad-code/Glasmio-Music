package com.glasmio.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.util.LruCache
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.glasmio.music.MainActivity
import com.glasmio.music.MusicApp
import com.glasmio.music.R
import com.glasmio.music.data.AppSettings
import com.glasmio.music.data.GlassThemePreset
import com.glasmio.music.data.ThemeMode
import com.glasmio.music.data.Track
import com.glasmio.music.ui.formatTime
import com.glasmio.music.ui.theme.ThemePresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max

enum class MusicWidgetSize { Small, Medium, Large }

private data class WidgetSnapshot(
    val active: Boolean,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val shuffle: Boolean,
    val repeatMode: Int,
    val background: Int,
    val accent: Int,
    val onAccent: Int,
    val content: Int,
    val secondary: Int,
    val artwork: Bitmap?,
)

/** Builds and pushes the three home screen widget sizes from the live player state. */
object WidgetUpdater {

    private val providers = mapOf(
        MusicWidgetSize.Small to MusicWidgetSmall::class.java,
        MusicWidgetSize.Medium to MusicWidgetMedium::class.java,
        MusicWidgetSize.Large to MusicWidgetLarge::class.java,
    )

    @Volatile
    private var snapshot: WidgetSnapshot? = null

    private val roundedArtCache = object : LruCache<String, Bitmap>(8) {}

    fun hasWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return providers.values.any { provider ->
            manager.getAppWidgetIds(ComponentName(context, provider)).isNotEmpty()
        }
    }

    suspend fun update(
        context: Context,
        track: Track?,
        title: String,
        artist: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        shuffle: Boolean,
        repeatMode: Int,
        settings: AppSettings,
        active: Boolean,
    ) {
        val snapshot = buildSnapshot(
            context = context,
            track = track,
            title = title,
            artist = artist,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            shuffle = shuffle,
            repeatMode = repeatMode,
            settings = settings,
            active = active,
        )
        this.snapshot = snapshot
        apply(context, snapshot)
    }

    fun markInactive(context: Context) {
        val settings = runCatching {
            val app = context.applicationContext as MusicApp
            runBlocking(Dispatchers.IO) { app.settingsStore.settings.first() }
        }.getOrDefault(AppSettings())
        runBlocking(Dispatchers.IO) {
            update(
                context = context,
                track = null,
                title = context.getString(R.string.widget_idle_title),
                artist = context.getString(R.string.widget_idle_subtitle),
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
                shuffle = false,
                repeatMode = Player.REPEAT_MODE_OFF,
                settings = settings,
                active = false,
            )
        }
    }

    fun refresh(
        context: Context,
        manager: AppWidgetManager,
        widgetIds: IntArray,
        size: MusicWidgetSize,
    ) {
        if (widgetIds.isEmpty()) return
        val current = snapshot ?: placeholderSnapshot(context)
        widgetIds.forEach { id ->
            manager.updateAppWidget(id, buildViews(context, size, current, id))
        }
    }

    private fun placeholderSnapshot(context: Context): WidgetSnapshot {
        val settings = runCatching {
            val app = context.applicationContext as MusicApp
            runBlocking(Dispatchers.IO) { app.settingsStore.settings.first() }
        }.getOrDefault(AppSettings())
        val base = baseColors(context, settings, dynamic = false)
        return WidgetSnapshot(
            active = false,
            title = context.getString(R.string.widget_idle_title),
            artist = context.getString(R.string.widget_idle_subtitle),
            isPlaying = false,
            positionMs = 0L,
            durationMs = 0L,
            shuffle = false,
            repeatMode = Player.REPEAT_MODE_OFF,
            background = base.background,
            accent = base.accent,
            onAccent = base.onAccent,
            content = base.content,
            secondary = base.secondary,
            artwork = null,
        )
    }

    private data class WidgetColors(
        val background: Int,
        val accent: Int,
        val onAccent: Int,
        val content: Int,
        val secondary: Int,
    )

    private fun isSystemDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun resolveDark(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
        ThemeMode.System -> systemDark
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }

    private fun baseColors(context: Context, settings: AppSettings, dynamic: Boolean): WidgetColors {
        val dark = if (dynamic) true else resolveDark(settings.themeMode, isSystemDark(context))
        val palette = ThemePresets.palette(settings.glassTheme, dark)
        val bg = ThemePresets.widgetBackground(settings.glassTheme, dark)
        val content = if (bg.luminanceFloat() > 0.45f) {
            android.graphics.Color.BLACK
        } else {
            android.graphics.Color.WHITE
        }
        val secondary = if (content == android.graphics.Color.BLACK) {
            android.graphics.Color.argb(150, 0, 0, 0)
        } else {
            android.graphics.Color.argb(178, 255, 255, 255)
        }
        val accent = palette.accent
        val onAccent = if (accent.luminanceFloat() > 0.5f) {
            android.graphics.Color.BLACK
        } else {
            android.graphics.Color.WHITE
        }
        return WidgetColors(
            background = bg.copy(alpha = if (dynamic) 0.90f else 0.92f).toArgb(),
            accent = accent.toArgb(),
            onAccent = onAccent,
            content = content,
            secondary = secondary,
        )
    }

    private fun androidx.compose.ui.graphics.Color.luminanceFloat(): Float {
        fun channel(c: Float): Float =
            if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
        return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
    }

    private suspend fun buildSnapshot(
        context: Context,
        track: Track?,
        title: String,
        artist: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        shuffle: Boolean,
        repeatMode: Int,
        settings: AppSettings,
        active: Boolean,
    ): WidgetSnapshot {
        val app = context.applicationContext as MusicApp
        val dynamic = settings.dynamicAlbumColors && track != null
        val base = baseColors(context, settings, dynamic = dynamic)
        var colors = base
        var artwork: Bitmap? = null
        if (track != null) {
            val palette = if (dynamic) {
                withContext(Dispatchers.IO) { app.artworkRepository.loadPalette(track) }
            } else null
            if (palette != null) {
                val bg = ThemePresets.mix(palette.mid, palette.bottom, 0.42f)
                val content = if (bg.luminanceFloat() > 0.45f) {
                    android.graphics.Color.BLACK
                } else {
                    android.graphics.Color.WHITE
                }
                val secondary = if (content == android.graphics.Color.BLACK) {
                    android.graphics.Color.argb(150, 0, 0, 0)
                } else {
                    android.graphics.Color.argb(178, 255, 255, 255)
                }
                val onAccent = if (palette.accent.luminanceFloat() > 0.5f) {
                    android.graphics.Color.BLACK
                } else {
                    android.graphics.Color.WHITE
                }
                colors = WidgetColors(
                    background = bg.copy(alpha = 0.90f).toArgb(),
                    accent = palette.accent.toArgb(),
                    onAccent = onAccent,
                    content = content,
                    secondary = secondary,
                )
            }
            artwork = withContext(Dispatchers.IO) {
                val key = "${track.id}:${track.dateModifiedSec}"
                roundedArtCache.get(key) ?: run {
                    val loaded = app.artworkRepository.load(track, 256)?.asAndroidBitmap()
                    val rounded = loaded?.let { roundBitmap(it, max(it.width, it.height) * 0.22f) }
                    if (rounded != null) roundedArtCache.put(key, rounded)
                    rounded
                }
            }
        }
        val resolvedTitle = title.ifBlank { track?.title.orEmpty() }
        val resolvedArtist = artist.ifBlank { track?.artist.orEmpty() }
        return WidgetSnapshot(
            active = active && track != null,
            title = resolvedTitle.ifBlank { context.getString(R.string.widget_idle_title) },
            artist = resolvedArtist.ifBlank { context.getString(R.string.widget_idle_subtitle) },
            isPlaying = isPlaying,
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            shuffle = shuffle,
            repeatMode = repeatMode,
            background = colors.background,
            accent = colors.accent,
            onAccent = colors.onAccent,
            content = colors.content,
            secondary = colors.secondary,
            artwork = artwork,
        )
    }

    private fun roundBitmap(source: Bitmap, radius: Float): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path().apply {
            addRoundRect(
                RectF(0f, 0f, source.width.toFloat(), source.height.toFloat()),
                radius,
                radius,
                Path.Direction.CW,
            )
        }
        canvas.clipPath(path)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun apply(context: Context, snapshot: WidgetSnapshot) {
        val manager = AppWidgetManager.getInstance(context)
        providers.forEach { (size, provider) ->
            val ids = manager.getAppWidgetIds(ComponentName(context, provider))
            ids.forEach { id ->
                manager.updateAppWidget(id, buildViews(context, size, snapshot, id))
            }
        }
    }

    private fun buildViews(
        context: Context,
        size: MusicWidgetSize,
        snapshot: WidgetSnapshot,
        widgetId: Int,
    ): RemoteViews {
        val layout = when (size) {
            MusicWidgetSize.Small -> R.layout.widget_small
            MusicWidgetSize.Medium -> R.layout.widget_medium
            MusicWidgetSize.Large -> R.layout.widget_large
        }
        val views = RemoteViews(context.packageName, layout)
        views.setColorStateList(
            R.id.widget_root,
            "setBackgroundTintList",
            ColorStateList.valueOf(snapshot.background),
        )
        if (snapshot.artwork != null) {
            views.setImageViewBitmap(R.id.widget_art, snapshot.artwork)
        } else {
            views.setImageViewResource(R.id.widget_art, R.drawable.ic_widget_note)
            views.setColorStateList(
                R.id.widget_art,
                "setImageTintList",
                ColorStateList.valueOf(snapshot.secondary),
            )
        }
        views.setTextViewText(R.id.widget_title, snapshot.title)
        views.setTextColor(R.id.widget_title, snapshot.content)
        views.setTextViewText(R.id.widget_artist, snapshot.artist)
        views.setTextColor(R.id.widget_artist, snapshot.secondary)

        val controls = buildList {
            add(R.id.widget_prev)
            add(R.id.widget_play)
            add(R.id.widget_next)
            if (size == MusicWidgetSize.Large) {
                add(R.id.widget_shuffle)
                add(R.id.widget_repeat)
            }
        }
        val hasProgress = size != MusicWidgetSize.Small
        if (!snapshot.active) {
            controls.forEach { id ->
                views.setViewVisibility(id, View.GONE)
            }
            if (hasProgress) {
                views.setViewVisibility(R.id.widget_progress, View.GONE)
                views.setViewVisibility(R.id.widget_time, View.GONE)
                views.setViewVisibility(R.id.widget_duration, View.GONE)
            }
        } else {
            controls.forEach { views.setViewVisibility(it, View.VISIBLE) }
            if (hasProgress) {
                views.setViewVisibility(R.id.widget_progress, View.VISIBLE)
                views.setViewVisibility(R.id.widget_time, View.VISIBLE)
                views.setViewVisibility(R.id.widget_duration, View.VISIBLE)
            }
            val fraction = if (snapshot.durationMs > 0L) {
                (snapshot.positionMs.toFloat() / snapshot.durationMs).coerceIn(0f, 1f)
            } else 0f
            if (hasProgress) {
                views.setProgressBar(R.id.widget_progress, 1000, (fraction * 1000f).toInt(), false)
                views.setColorStateList(
                    R.id.widget_progress,
                    "setProgressTintList",
                    ColorStateList.valueOf(snapshot.accent),
                )
                views.setColorStateList(
                    R.id.widget_progress,
                    "setProgressBackgroundTintList",
                    ColorStateList.valueOf(
                        android.graphics.Color.argb(
                            56,
                            android.graphics.Color.red(snapshot.content),
                            android.graphics.Color.green(snapshot.content),
                            android.graphics.Color.blue(snapshot.content),
                        ),
                    ),
                )
                views.setTextViewText(R.id.widget_time, formatTime(snapshot.positionMs))
                views.setTextColor(R.id.widget_time, snapshot.secondary)
                views.setTextViewText(R.id.widget_duration, formatTime(snapshot.durationMs))
                views.setTextColor(R.id.widget_duration, snapshot.secondary)
            }

            views.setColorStateList(
                R.id.widget_play,
                "setBackgroundTintList",
                ColorStateList.valueOf(snapshot.accent),
            )
            views.setColorStateList(
                R.id.widget_play,
                "setImageTintList",
                ColorStateList.valueOf(snapshot.onAccent),
            )
            views.setImageViewResource(
                R.id.widget_play,
                if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )
            listOf(R.id.widget_prev, R.id.widget_next).forEach { id ->
                views.setColorStateList(
                    id,
                    "setBackgroundTintList",
                    ColorStateList.valueOf(
                        android.graphics.Color.argb(
                            28,
                            android.graphics.Color.red(snapshot.content),
                            android.graphics.Color.green(snapshot.content),
                            android.graphics.Color.blue(snapshot.content),
                        ),
                    ),
                )
                views.setColorStateList(id, "setImageTintList", ColorStateList.valueOf(snapshot.content))
            }
            if (size == MusicWidgetSize.Large) {
                views.setColorStateList(
                    R.id.widget_shuffle,
                    "setBackgroundTintList",
                    ColorStateList.valueOf(
                        android.graphics.Color.argb(
                            28,
                            android.graphics.Color.red(snapshot.content),
                            android.graphics.Color.green(snapshot.content),
                            android.graphics.Color.blue(snapshot.content),
                        ),
                    ),
                )
                views.setColorStateList(
                    R.id.widget_shuffle,
                    "setImageTintList",
                    ColorStateList.valueOf(if (snapshot.shuffle) snapshot.accent else snapshot.content),
                )
                views.setColorStateList(
                    R.id.widget_repeat,
                    "setBackgroundTintList",
                    ColorStateList.valueOf(
                        android.graphics.Color.argb(
                            28,
                            android.graphics.Color.red(snapshot.content),
                            android.graphics.Color.green(snapshot.content),
                            android.graphics.Color.blue(snapshot.content),
                        ),
                    ),
                )
                views.setColorStateList(
                    R.id.widget_repeat,
                    "setImageTintList",
                    ColorStateList.valueOf(
                        if (snapshot.repeatMode != Player.REPEAT_MODE_OFF) snapshot.accent else snapshot.content,
                    ),
                )
                views.setImageViewResource(
                    R.id.widget_repeat,
                    if (snapshot.repeatMode == Player.REPEAT_MODE_ONE) {
                        R.drawable.ic_widget_repeat_one
                    } else {
                        R.drawable.ic_widget_repeat
                    },
                )
            }
        }

        views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, widgetId))
        if (snapshot.active) {
            views.setOnClickPendingIntent(
                R.id.widget_play,
                actionIntent(context, WidgetActionReceiver.ACTION_TOGGLE, widgetId),
            )
            views.setOnClickPendingIntent(
                R.id.widget_prev,
                actionIntent(context, WidgetActionReceiver.ACTION_PREVIOUS, widgetId),
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                actionIntent(context, WidgetActionReceiver.ACTION_NEXT, widgetId),
            )
            if (size == MusicWidgetSize.Large) {
                views.setOnClickPendingIntent(
                    R.id.widget_shuffle,
                    actionIntent(context, WidgetActionReceiver.ACTION_SHUFFLE, widgetId),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_repeat,
                    actionIntent(context, WidgetActionReceiver.ACTION_REPEAT, widgetId),
                )
            }
        }
        return views
    }

    private fun openAppIntent(context: Context, widgetId: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            widgetId * 10,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun actionIntent(context: Context, action: String, widgetId: Int): PendingIntent {
        val index = when (action) {
            WidgetActionReceiver.ACTION_TOGGLE -> 1
            WidgetActionReceiver.ACTION_PREVIOUS -> 2
            WidgetActionReceiver.ACTION_NEXT -> 3
            WidgetActionReceiver.ACTION_SHUFFLE -> 4
            else -> 5
        }
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            this.action = action
            putExtra(WidgetActionReceiver.EXTRA_WIDGET_ID, widgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            widgetId * 10 + index,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

/** Connects to the MediaSession briefly to run one widget transport action. */
class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pending = goAsync()
        val finished = AtomicBoolean(false)
        fun finish() {
            if (finished.compareAndSet(false, true)) runCatching { pending.finish() }
        }
        val app = context.applicationContext
        val token = SessionToken(app, ComponentName(app, com.glasmio.music.playback.PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener(
            {
                val controller = runCatching { future.get() }.getOrNull()
                try {
                    if (controller != null) {
                        when (action) {
                            ACTION_TOGGLE -> {
                                if (controller.isPlaying) {
                                    controller.pause()
                                } else {
                                    if (controller.playbackState == Player.STATE_IDLE) controller.prepare()
                                    if (controller.playbackState == Player.STATE_ENDED) controller.seekTo(0L)
                                    controller.play()
                                }
                            }
                            ACTION_NEXT -> if (controller.hasNextMediaItem()) controller.seekToNextMediaItem()
                            ACTION_PREVIOUS -> {
                                if (controller.currentPosition > 3_500L) {
                                    controller.seekTo(0L)
                                } else if (controller.hasPreviousMediaItem()) {
                                    controller.seekToPreviousMediaItem()
                                } else {
                                    controller.seekTo(0L)
                                }
                            }
                            ACTION_SHUFFLE -> controller.shuffleModeEnabled = !controller.shuffleModeEnabled
                            ACTION_REPEAT -> {
                                controller.repeatMode = when (controller.repeatMode) {
                                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                    else -> Player.REPEAT_MODE_OFF
                                }
                            }
                        }
                    }
                } finally {
                    runCatching { controller?.release() }
                    finish()
                }
            },
            ContextCompat.getMainExecutor(app),
        )
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            if (finished.compareAndSet(false, true)) {
                runCatching { future.cancel(true) }
                runCatching { pending.finish() }
            }
        }, 5_000L)
    }

    companion object {
        const val ACTION_TOGGLE = "com.glasmio.music.widget.TOGGLE"
        const val ACTION_NEXT = "com.glasmio.music.widget.NEXT"
        const val ACTION_PREVIOUS = "com.glasmio.music.widget.PREVIOUS"
        const val ACTION_SHUFFLE = "com.glasmio.music.widget.SHUFFLE"
        const val ACTION_REPEAT = "com.glasmio.music.widget.REPEAT"
        const val EXTRA_WIDGET_ID = "widget_id"
    }
}

class MusicWidgetSmall : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        WidgetUpdater.refresh(context, appWidgetManager, appWidgetIds, MusicWidgetSize.Small)

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) = WidgetUpdater.refresh(context, appWidgetManager, intArrayOf(appWidgetId), MusicWidgetSize.Small)
}

class MusicWidgetMedium : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        WidgetUpdater.refresh(context, appWidgetManager, appWidgetIds, MusicWidgetSize.Medium)

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) = WidgetUpdater.refresh(context, appWidgetManager, intArrayOf(appWidgetId), MusicWidgetSize.Medium)
}

class MusicWidgetLarge : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) =
        WidgetUpdater.refresh(context, appWidgetManager, appWidgetIds, MusicWidgetSize.Large)

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) = WidgetUpdater.refresh(context, appWidgetManager, intArrayOf(appWidgetId), MusicWidgetSize.Large)
}
