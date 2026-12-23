package com.glasmio.music.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasmio.music.AppIconManager
import com.glasmio.music.MusicViewModel
import com.glasmio.music.R
import com.glasmio.music.data.AppSettings
import com.glasmio.music.ui.AppStrings
import com.glasmio.music.ui.LocalStrings
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

private data class BuiltInIconChoice(
    val key: String,
    val label: String,
    val drawable: Int,
)

/**
 * App Icon Studio: ready-made icons switch the launcher alias instantly, and a
 * gallery photo opens a pan/zoom crop editor. The cropped photo becomes a pinned
 * home screen shortcut, because a launcher icon cannot be replaced by a runtime
 * bitmap on Android.
 */
@Composable
fun AppIconSection(
    vm: MusicViewModel,
    settings: AppSettings,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var customVersion by remember { mutableIntStateOf(0) }
    var cropSource by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(false) }

    val choices = remember(strings) {
        listOf(
            BuiltInIconChoice("default", strings.iconDefault, R.mipmap.ic_launcher_default),
            BuiltInIconChoice("emerald", strings.iconEmerald, R.mipmap.ic_launcher_emerald),
            BuiltInIconChoice("rose", strings.iconRose, R.mipmap.ic_launcher_rose),
            BuiltInIconChoice("midnight", strings.iconMidnight, R.mipmap.ic_launcher_midnight),
        )
    }
    val customIcon by produceState<ImageBitmap?>(initialValue = null, key1 = customVersion) {
        value = withContext(Dispatchers.IO) {
            AppIconManager.loadCustomIcon(context)?.asImageBitmap()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            loading = true
            val bitmap = withContext(Dispatchers.IO) { AppIconManager.decodeSampled(context, uri) }
            loading = false
            if (bitmap == null) {
                Toast.makeText(context, strings.imageLoadFailed, Toast.LENGTH_SHORT).show()
            } else {
                cropSource = bitmap
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            choices.forEach { choice ->
                IconChoiceCard(
                    label = choice.label,
                    selected = settings.appIcon == choice.key,
                    currentLabel = strings.currentIcon,
                    onClick = {
                        vm.updateSettings { it.copy(appIcon = choice.key) }
                        val applied = AppIconManager.apply(context, choice.key)
                        Toast.makeText(
                            context,
                            if (applied) strings.iconApplied else strings.iconApplyFailed,
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Box(
                        Modifier.size(54.dp).clip(ContinuousRoundedRectangle(15.dp))
                            .background(iconPreviewBackground(choice.key)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(iconPreviewForeground(choice.key)),
                            contentDescription = choice.label,
                            modifier = Modifier.size(40.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                }
            }
            IconChoiceCard(
                label = strings.iconCustom,
                selected = settings.appIcon == AppIconManager.CUSTOM_KEY,
                currentLabel = strings.currentIcon,
                onClick = {
                    val existing = if (AppIconManager.hasCustomIcon(context)) {
                        AppIconManager.loadCustomIcon(context)
                    } else null
                    if (existing != null) {
                        AppIconManager.pinCustomShortcut(context, existing)
                        vm.updateSettings { it.copy(appIcon = AppIconManager.CUSTOM_KEY) }
                        Toast.makeText(context, strings.customIconSavedNoPin, Toast.LENGTH_SHORT).show()
                    } else {
                        picker.launch("image/*")
                    }
                },
            ) {
                if (customIcon != null) {
                    Image(
                        bitmap = customIcon!!,
                        contentDescription = strings.iconCustom,
                        modifier = Modifier.size(54.dp).clip(ContinuousRoundedRectangle(15.dp)),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(
                        Modifier.size(54.dp).clip(ContinuousRoundedRectangle(15.dp))
                            .background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        SfIcon("photo", strings.chooseImage, size = 22.dp, tint = colors.accent)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = strings.customIconNote,
            style = IosTypography.caption,
            color = colors.secondaryContent,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(10.dp))
        GlasmioGroupedList {
            GlasmioListRow(
                title = strings.chooseImage,
                subtitle = if (loading) strings.lyricsLoading else strings.appIconDesc,
                systemName = "photo.on.rectangle",
                showTopSeparator = false,
                onClick = { if (!loading) picker.launch("image/*") },
            )
            if (AppIconManager.hasCustomIcon(context)) {
                GlasmioListRow(
                    title = strings.removeCustomIcon,
                    systemName = "trash",
                    onClick = {
                        AppIconManager.deleteCustomIcon(context)
                        AppIconManager.removePinnedShortcut(context)
                        if (settings.appIcon == AppIconManager.CUSTOM_KEY) {
                            vm.updateSettings { it.copy(appIcon = "default") }
                            AppIconManager.apply(context, "default")
                        }
                        customVersion++
                        Toast.makeText(context, strings.customIconRemoved, Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }
    }

    val source = cropSource
    IconCropSheet(
        visible = source != null,
        source = source,
        strings = strings,
        onDismiss = { cropSource = null },
        onSave = { bitmap ->
            val saved = AppIconManager.saveCustomIcon(context, bitmap)
            if (saved) {
                val pinned = AppIconManager.pinCustomShortcut(context, bitmap)
                vm.updateSettings { it.copy(appIcon = AppIconManager.CUSTOM_KEY) }
                customVersion++
                Toast.makeText(
                    context,
                    if (pinned) strings.customIconSaved else strings.customIconSavedNoPin,
                    Toast.LENGTH_LONG,
                ).show()
            } else {
                Toast.makeText(context, strings.imageLoadFailed, Toast.LENGTH_SHORT).show()
            }
            cropSource = null
        },
    )
}

@Composable
private fun IconChoiceCard(
    label: String,
    selected: Boolean,
    currentLabel: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = GlasmioTheme.colors
    GlasmioCard(
        modifier = Modifier.width(80.dp),
        onClick = onClick,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) { content() }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = IosTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) colors.accent else colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (selected) currentLabel else " ",
                style = IosTypography.caption,
                color = colors.secondaryContent,
                maxLines = 1,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun IconCropSheet(
    visible: Boolean,
    source: Bitmap?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (Bitmap) -> Unit,
) {
    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        visible = visible,
        title = strings.cropTitle,
        topBar = {
            GlasmioSheetTopToolbar(
                title = strings.cropTitle,
                actions = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) {
                        SfIcon("xmark", strings.close, size = 19.dp)
                    }
                },
            )
        },
    ) {
        if (source != null) {
            IconCropEditor(source = source, strings = strings, onCancel = onDismiss, onSave = onSave)
        }
    }
}

@Composable
private fun IconCropEditor(
    source: Bitmap,
    strings: AppStrings,
    onCancel: () -> Unit,
    onSave: (Bitmap) -> Unit,
) {
    val colors = GlasmioTheme.colors
    val chrome = LocalGlasmioSheetContentPadding.current
    val image = remember(source) { source.asImageBitmap() }
    var zoom by remember(source) { mutableFloatStateOf(1f) }
    var offset by remember(source) { mutableStateOf(Offset.Zero) }
    var boxSize by remember(source) { mutableStateOf(IntSize.Zero) }

    fun clamp(candidate: Offset, nextZoom: Float): Offset {
        if (boxSize.width == 0 || boxSize.height == 0) return Offset.Zero
        val base = max(boxSize.width / source.width.toFloat(), boxSize.height / source.height.toFloat())
        val total = base * nextZoom
        val maxX = ((source.width * total - boxSize.width) / 2f).coerceAtLeast(0f)
        val maxY = ((source.height * total - boxSize.height) / 2f).coerceAtLeast(0f)
        return Offset(candidate.x.coerceIn(-maxX, maxX), candidate.y.coerceIn(-maxY, maxY))
    }

    Column(
        Modifier.fillMaxWidth().padding(chrome).padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = strings.cropHint,
            style = IosTypography.caption,
            color = colors.secondaryContent,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .clip(ContinuousRoundedRectangle(30.dp))
                .background(Color.Black.copy(alpha = 0.18f))
                .onSizeChanged { boxSize = it }
                .pointerInput(source) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                        zoom = nextZoom
                        offset = clamp(offset + pan, nextZoom)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = image,
                contentDescription = strings.cropTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = offset.x
                    translationY = offset.y
                },
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = strings.zoom,
                style = IosTypography.subheadline,
                color = colors.secondaryContent,
            )
            Spacer(Modifier.width(12.dp))
            GlasmioSlider(
                value = zoom,
                onValueChange = { next ->
                    val clamped = next.coerceIn(1f, 4f)
                    zoom = clamped
                    offset = clamp(offset, clamped)
                },
                valueRange = 1f..4f,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlasmioButton(onClick = onCancel, size = GlasmioButtonSize.Medium, modifier = Modifier.weight(1f)) {
                Text(strings.cancel)
            }
            GlasmioButton(
                onClick = {
                    val width = boxSize.width.toFloat()
                    val height = boxSize.height.toFloat()
                    val cropped = AppIconManager.cropSquare(
                        source = source,
                        viewWidth = width,
                        viewHeight = height,
                        zoom = zoom,
                        offsetX = offset.x,
                        offsetY = offset.y,
                    )
                    onSave(cropped)
                },
                size = GlasmioButtonSize.Medium,
                modifier = Modifier.weight(1f),
            ) {
                Text(strings.applyIcon)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}


private fun iconPreviewForeground(key: String): Int = when (key) {
    "emerald" -> com.glasmio.music.R.drawable.ic_launcher_fg_emerald
    "rose" -> com.glasmio.music.R.drawable.ic_launcher_fg_rose
    "midnight" -> com.glasmio.music.R.drawable.ic_launcher_fg_midnight
    else -> com.glasmio.music.R.drawable.ic_launcher_fg_default
}

private fun iconPreviewBackground(key: String): Color = when (key) {
    "emerald" -> Color(0xFF06130F)
    "rose" -> Color(0xFF1A0A12)
    "midnight" -> Color(0xFF07080D)
    else -> Color(0xFF0B1222)
}
