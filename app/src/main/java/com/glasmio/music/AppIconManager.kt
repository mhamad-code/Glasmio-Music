package com.glasmio.music

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Built-in launcher icon switching with activity aliases, plus a custom photo
 * icon that is applied as a pinned home screen shortcut (Android does not allow
 * changing a launcher icon to a runtime bitmap).
 */
object AppIconManager {

    const val CUSTOM_KEY = "custom"
    private const val CUSTOM_FILE = "custom_icon.png"
    private const val SHORTCUT_ID = "glasmio_custom_icon"

    val builtInKeys = listOf("default", "emerald", "rose", "midnight")

    private val aliases = mapOf(
        "default" to ".IconDefault",
        "emerald" to ".IconEmerald",
        "rose" to ".IconRose",
        "midnight" to ".IconMidnight",
    )

    fun isBuiltIn(key: String): Boolean = aliases.containsKey(key)

    /** Enables [key]'s alias first, then disables the other aliases. */
    fun apply(context: Context, key: String): Boolean {
        val targetAlias = aliases[key] ?: return false
        val manager = context.packageManager
        val pkg = context.packageName
        val components = aliases.mapValues { (_, alias) -> ComponentName(pkg, pkg + alias) }
        fun isEnabled(aliasKey: String): Boolean {
            val state = runCatching {
                manager.getComponentEnabledSetting(components.getValue(aliasKey))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            return when (state) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
                else -> aliasKey == "default"
            }
        }
        runCatching {
            if (!isEnabled(key)) {
                manager.setComponentEnabledSetting(
                    components.getValue(key),
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
            aliases.keys.filter { it != key }.forEach { other ->
                if (isEnabled(other)) {
                    manager.setComponentEnabledSetting(
                        components.getValue(other),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        }.onFailure { return false }
        return isEnabled(key) && targetAlias.isNotBlank()
    }

    fun customIconFile(context: Context): File = File(context.filesDir, CUSTOM_FILE)

    fun hasCustomIcon(context: Context): Boolean = customIconFile(context).let { it.exists() && it.length() > 0L }

    fun loadCustomIcon(context: Context): Bitmap? = runCatching {
        val file = customIconFile(context)
        if (!file.exists()) null else BitmapFactory.decodeFile(file.absolutePath)
    }.getOrNull()

    fun saveCustomIcon(context: Context, bitmap: Bitmap): Boolean = runCatching {
        val file = customIconFile(context)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        file.length() > 0L
    }.getOrDefault(false)

    fun deleteCustomIcon(context: Context) {
        runCatching { customIconFile(context).delete() }
    }

    /** Pins a shortcut that carries the cropped photo as its icon. */
    fun pinCustomShortcut(context: Context, bitmap: Bitmap): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val shortcut = ShortcutInfoCompat.Builder(context, SHORTCUT_ID)
            .setShortLabel(context.getString(R.string.app_name))
            .setLongLabel(context.getString(R.string.app_name))
            .setIcon(IconCompat.createWithBitmap(bitmap))
            .setIntent(intent)
            .build()
        return runCatching { ShortcutManagerCompat.requestPinShortcut(context, shortcut, null) }
            .getOrDefault(false)
    }

    fun removePinnedShortcut(context: Context) {
        // Pinned shortcuts belong to the launcher; Android gives apps no API to
        // remove them. Deleting the icon file drops the customization.
    }

    /** Decodes a gallery image with a bounded size so the crop editor stays light. */
    fun decodeSampled(context: Context, uri: Uri, maxDimension: Int = 1600): Bitmap? {
        return runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / (sample * 2) >= maxDimension) sample *= 2
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull()
    }

    /**
     * Crops the visible square of the preview into a square icon bitmap.
     * [viewWidth]/[viewHeight] are the preview size in pixels, [offset] is the
     * user's drag in preview pixels, and [zoom] is the pinch/slider factor.
     */
    fun cropSquare(
        source: Bitmap,
        viewWidth: Float,
        viewHeight: Float,
        zoom: Float,
        offsetX: Float,
        offsetY: Float,
        outSize: Int = 432,
    ): Bitmap {
        if (viewWidth <= 0f || viewHeight <= 0f) {
            return Bitmap.createScaledBitmap(source, outSize, outSize, true)
        }
        val baseScale = max(viewWidth / source.width, viewHeight / source.height)
        val totalScale = baseScale * zoom.coerceIn(1f, 8f)
        val centerX = source.width / 2f - offsetX / totalScale
        val centerY = source.height / 2f - offsetY / totalScale
        var side = min(viewWidth, viewHeight) / totalScale
        side = min(side, min(source.width.toFloat(), source.height.toFloat()))
        val left = (centerX - side / 2f).coerceIn(0f, (source.width - side).coerceAtLeast(0f))
        val top = (centerY - side / 2f).coerceIn(0f, (source.height - side).coerceAtLeast(0f))
        val sideInt = side.roundToIntAtLeastOne()
        val cropped = Bitmap.createBitmap(
            source,
            left.roundToIntAtLeastOne().coerceAtMost(source.width - 1),
            top.roundToIntAtLeastOne().coerceAtMost(source.height - 1),
            sideInt.coerceAtMost(source.width),
            sideInt.coerceAtMost(source.height),
        )
        val scaled = Bitmap.createScaledBitmap(cropped, outSize, outSize, true)
        if (scaled !== cropped) cropped.recycle()
        return scaled
    }

    private fun Float.roundToIntAtLeastOne(): Int = kotlin.math.round(this).toInt().coerceAtLeast(1)
}
