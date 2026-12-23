package com.glasmio.music.ui.screens

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.glasmio.music.MusicViewModel
import com.glasmio.music.PlayerUiState
import com.glasmio.music.data.AlbumPalette
import com.glasmio.music.data.AppSettings
import com.glasmio.music.data.Track
import com.glasmio.music.lyrics.LyricLine
import com.glasmio.music.lyrics.LyricsSource
import com.glasmio.music.lyrics.LyricsState
import com.glasmio.music.lyrics.ParsedLyrics
import com.glasmio.music.ui.AppStrings
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.ui.components.TrackArtwork
import com.glasmio.music.ui.components.trackAlbum
import com.glasmio.music.ui.components.trackArtist
import com.glasmio.music.ui.formatTime
import com.glasmio.music.ui.theme.DynamicBackdrop
import com.glasmio.music.ui.theme.HeartRed
import com.glasmio.music.ui.theme.LocalAnimationEffects
import com.glasmio.music.ui.theme.LocalAppSpacing
import com.glasmio.music.ui.theme.LocalGlassFrost
import com.glasmio.music.ui.theme.LocalReduceMotion
import com.glasmio.music.ui.theme.MusicTheme
import com.glasmio.music.ui.theme.glassThemePalette
import com.glasmio.music.ui.theme.rememberSystemReduceMotion
import com.glasmio.music.ui.theme.rememberSmoothAlbumPalette
import com.glasmio.music.ui.theme.resolveDarkTheme
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioMotion
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioListRowText
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import io.github.neoruaa.glasmio.ui.GlasmioVolumeSlider
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Absorbs touches on empty areas of the player so they never fall through to a
 * screen below the overlay (which would start another song). Child controls keep
 * their own handlers because they receive the event first.
 */
private fun Modifier.consumeTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            event.changes.forEach { change -> change.consume() }
        }
    }
}

@Composable
fun NowPlayingScreen(
    vm: MusicViewModel,
    onClose: () -> Unit,
    onOpenTrackMenu: (Track) -> Unit = {},
) {
    val track by vm.currentTrack.collectAsStateWithLifecycle()
    val player by vm.playerState.collectAsStateWithLifecycle()
    val position by vm.positionMs.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val lyrics by vm.lyricsState.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val queue by vm.queueTracks.collectAsStateWithLifecycle()
    val remoteConfig by vm.remoteConfig.collectAsStateWithLifecycle()
    val current = track
    if (current == null) {
        val strings = LocalStrings.current
        Column(Modifier.fillMaxSize().statusBarsPadding().consumeTouches()) {
            GlasmioTopBar(
                title = strings.nowPlaying,
                navigation = {
                    GlasmioIconButton(onClick = onClose) {
                        SfIcon("chevron.down", strings.collapsePlayer, size = 20.dp)
                    }
                },
            )
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlasmioContentUnavailableView(
                    configuration = GlasmioContentUnavailableConfiguration.empty(
                        text = strings.queueEmpty,
                        secondaryText = strings.queueEmptyHint,
                        systemName = "music.note",
                    ),
                )
            }
        }
        return
    }

    // Dynamic Album Colors: on, the backdrop follows the current cover. Off, it
    // follows the selected base theme so the player matches the rest of the app.
    val dynamicColors = settings.dynamicAlbumColors
    val nowDark = if (dynamicColors) true else resolveDarkTheme(settings.themeMode, isSystemInDarkTheme())
    val targetPalette = if (dynamicColors) {
        rememberSmoothAlbumPalette(current)
    } else {
        remember(settings.glassTheme, nowDark) { glassThemePalette(settings.glassTheme, nowDark) }
    }
    val reduceMotion = settings.reduceMotion || rememberSystemReduceMotion()
    val colorSpec = if (reduceMotion) tween<Color>(0) else tween<Color>(900)
    val top by animateColorAsState(targetPalette.top, colorSpec, label = "np-top")
    val mid by animateColorAsState(targetPalette.mid, colorSpec, label = "np-mid")
    val bottom by animateColorAsState(targetPalette.bottom, colorSpec, label = "np-bottom")
    val accent by animateColorAsState(targetPalette.accent, colorSpec, label = "np-accent")
    val animatedPalette = AlbumPalette(top, mid, bottom, accent)

    MusicTheme(
        settings = settings,
        design = remoteConfig.design,
        songDisplay = remoteConfig.songDisplay,
        darkOverride = nowDark,
        accentOverride = accent,
    ) {
        GlasmioBackdropHost(
            modifier = Modifier.fillMaxSize(),
            sampledContent = {
                DynamicBackdrop(animatedPalette, Modifier.fillMaxSize())
            },
            overlayContent = {
                NowPlayingBody(
                    vm = vm,
                    track = current,
                    player = player,
                    position = position,
                    favoriteIds = favoriteIds,
                    lyrics = lyrics,
                    settings = settings,
                    queue = queue,
                    onClose = onClose,
                    onOpenTrackMenu = onOpenTrackMenu,
                )
            },
        )
    }
}

@Composable
private fun NowPlayingBody(
    vm: MusicViewModel,
    track: Track,
    player: PlayerUiState,
    position: Long,
    favoriteIds: Set<Long>,
    lyrics: LyricsState,
    settings: AppSettings,
    queue: List<Track>,
    onClose: () -> Unit,
    onOpenTrackMenu: (Track) -> Unit,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var expandedLyrics by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var showAudio by rememberSaveable { mutableStateOf(false) }
    var importTargetId by remember { mutableStateOf(track.id) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.importLyrics(importTargetId, uri) { ok ->
                Toast.makeText(
                    context,
                    if (ok) strings.lyricsImported else strings.lyricsImportFailed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    val requestImport: () -> Unit = {
        importTargetId = track.id
        runCatching { importLauncher.launch(arrayOf("*/*")) }
    }
    val remoteConfig by vm.remoteConfig.collectAsStateWithLifecycle()
    val lyricsEnabled = remoteConfig.featureEnabled("lyrics")
    LaunchedEffect(lyricsEnabled) {
        if (!lyricsEnabled) {
            tab = 0
            expandedLyrics = false
        }
    }

    Box(Modifier.fillMaxSize().consumeTouches()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            if (expandedLyrics && lyricsEnabled) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlasmioIconButton(onClick = { expandedLyrics = false }, size = 48.dp) {
                        SfIcon("chevron.down", strings.collapseLyrics, size = 20.dp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.lyrics,
                        style = IosTypography.headline.copy(fontWeight = FontWeight.SemiBold),
                        color = GlasmioTheme.colors.content,
                    )
                }
                ExpandedLyrics(
                    vm = vm,
                    track = track,
                    lyrics = lyrics,
                    position = position,
                    onImport = requestImport,
                    onCollapse = { expandedLyrics = false },
                )
            } else {
                Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
                    GlasmioSegmentedControl(
                        items = if (lyricsEnabled) listOf(0 to strings.tabPlayer, 1 to strings.lyrics) else listOf(0 to strings.tabPlayer),
                        selected = tab,
                        onSelected = { tab = it },
                        modifier = Modifier.align(Alignment.Center).width(208.dp),
                        height = 36.dp,
                    )
                    GlasmioIconButton(
                        onClick = onClose,
                        size = 48.dp,
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) {
                        SfIcon("chevron.down", strings.collapsePlayer, size = 20.dp)
                    }
                    GlasmioIconButton(
                        onClick = { onOpenTrackMenu(track) },
                        size = 48.dp,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        SfIcon(
                            systemName = "ellipsis",
                            contentDescription = strings.more,
                            size = 20.dp,
                            modifier = Modifier.rotate(90f),
                        )
                    }
                }
                if (tab == 0 || !lyricsEnabled) {
                    PlayerTab(
                        vm = vm,
                        track = track,
                        player = player,
                        position = position,
                        favorite = track.id in favoriteIds,
                        lyrics = lyrics,
                        settings = settings,
                        onOpenLyrics = { tab = 1 },
                        onOpenTrackMenu = onOpenTrackMenu,
                        onOpenQueue = { showQueue = true },
                        onOpenAudio = { showAudio = true },
                    )
                } else {
                    LyricsTab(
                        vm = vm,
                        track = track,
                        lyrics = lyrics,
                        position = position,
                        onImport = requestImport,
                        onExpand = { expandedLyrics = true },
                    )
                }
            }
        }
        QueueSheet(
            visible = showQueue,
            onDismiss = { showQueue = false },
            vm = vm,
            queue = queue,
            player = player,
            strings = strings,
        )
        AudioSheet(
            visible = showAudio,
            onDismiss = { showAudio = false },
            vm = vm,
            player = player,
            settings = settings,
            strings = strings,
        )
    }
}

@Composable
private fun PlayerTab(
    vm: MusicViewModel,
    track: Track,
    player: PlayerUiState,
    position: Long,
    favorite: Boolean,
    lyrics: LyricsState,
    settings: AppSettings,
    onOpenLyrics: () -> Unit,
    onOpenTrackMenu: (Track) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenAudio: () -> Unit,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val spacing = LocalAppSpacing.current
    val reduceMotion = LocalReduceMotion.current
    val animationEffects = LocalAnimationEffects.current
    val frost = LocalGlassFrost.current
    val duration = if (player.durationMs > 0L) player.durationMs else track.durationMs
    var scrub by remember(track.id) { mutableStateOf<Float?>(null) }
    val progress = scrub ?: if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val displayPosition = scrub?.let { (it * duration).toLong() } ?: position
    val motion = animationEffects && !reduceMotion

    // The cover fades in with Glasmio's spring when a new track starts, unless
    // the user turned decorative motion off.
    var appeared by remember(track.id) { mutableStateOf(!motion) }
    LaunchedEffect(track.id) { appeared = true }
    val artScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.94f,
        animationSpec = if (motion) GlasmioMotion.spring() else tween<Float>(0),
        label = "np-art-scale",
    )
    val artworkSpec = if (reduceMotion) tween<Float>(0) else tween<Float>(420)

    BoxWithConstraints(
        Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = spacing.screenPadding),
    ) {
        // The cover is the main element: square, as wide as possible, and smaller only
        // when a short screen needs room for the controls below it.
        val coverSize = minOf(maxWidth, maxHeight * 0.43f)
        val narrow = maxWidth < 340.dp
        val playSize = if (narrow) 66.dp else 74.dp
        val sideControl = if (narrow) 42.dp else 46.dp
        val skipControl = if (narrow) 48.dp else 54.dp
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(6.dp))

            Box(
                modifier = Modifier.size(coverSize).graphicsLayer {
                    scaleX = artScale
                    scaleY = artScale
                },
            ) {
                Crossfade(
                    targetState = track,
                    modifier = Modifier.matchParentSize(),
                    animationSpec = artworkSpec,
                    label = "artwork",
                ) { shown ->
                    TrackArtwork(
                        track = shown,
                        modifier = Modifier.fillMaxSize(),
                        bucket = 1024,
                        cornerRadius = 30.dp,
                        contentDescription = strings.albumArtwork,
                    )
                }
            }

            Spacer(Modifier.height(spacing.buttonGap + 4.dp))

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = IosTypography.title2.copy(fontWeight = FontWeight.Bold),
                        color = colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = trackArtist(track, strings),
                        style = IosTypography.subheadline,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(spacing.compactGap))
                FavoriteButton(
                    favorite = favorite,
                    strings = strings,
                    onToggle = { vm.toggleFavorite(track.id) },
                )
            }

            // Non-interactive breathing room between the track info and the progress bar.
            // The player root consumes touches here, so taps do nothing at all.
            Spacer(Modifier.weight(1f))

            GlasmioSlider(
                value = progress,
                onValueChange = { scrub = it },
                onValueChangeFinished = {
                    scrub?.let(vm::seekToFraction)
                    scrub = null
                },
                minimumTrackTintColor = colors.accent,
                maximumTrackTintColor = colors.content.copy(alpha = 0.18f),
                thumbTintColor = colors.accent,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatTime(displayPosition),
                    style = IosTypography.caption,
                    color = colors.accent,
                )
                Text(
                    text = formatTime(duration),
                    style = IosTypography.caption,
                    color = colors.secondaryContent,
                )
            }

            Spacer(Modifier.height(spacing.buttonGap))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlasmioIconButton(onClick = { vm.toggleShuffle() }, size = sideControl) {
                    SfIcon(
                        systemName = "shuffle",
                        contentDescription = if (player.shuffle) "${strings.shuffle}: ${strings.done}" else strings.shuffle,
                        tint = if (player.shuffle) colors.accent else colors.content,
                        size = 18.dp,
                    )
                }
                GlasmioIconButton(onClick = { vm.skipPrevious() }, size = skipControl) {
                    SfIcon("backward.fill", strings.previous, size = 24.dp)
                }
                GlasmioIconButton(
                    onClick = { vm.togglePlayPause() },
                    size = playSize,
                    emphasis = GlassEmphasis.Prominent,
                ) {
                    SfIcon(
                        systemName = if (player.isPlaying) "pause.fill" else "play.fill",
                        contentDescription = if (player.isPlaying) strings.pause else strings.play,
                        size = 30.dp,
                    )
                }
                GlasmioIconButton(
                    onClick = { vm.skipNext() },
                    enabled = player.hasNext,
                    size = skipControl,
                ) {
                    SfIcon("forward.fill", strings.next, size = 24.dp)
                }
                GlasmioIconButton(onClick = { vm.cycleRepeatMode() }, size = sideControl) {
                    SfIcon(
                        systemName = if (player.repeatMode == Player.REPEAT_MODE_ONE) "repeat.1" else "repeat",
                        contentDescription = when (player.repeatMode) {
                            Player.REPEAT_MODE_ONE -> strings.repeatOne
                            Player.REPEAT_MODE_ALL -> strings.repeatAll
                            else -> strings.repeatOff
                        },
                        tint = if (player.repeatMode != Player.REPEAT_MODE_OFF) colors.accent else colors.content,
                        size = 18.dp,
                    )
                }
            }

            Spacer(Modifier.height(spacing.groupGap))

            // Bottom glass bar: audio quality · track position · queue.
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = ContinuousRoundedRectangle(30.dp),
                material = NavigationGlassMaterial.RegularLarge,
                frostRadius = frost,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlasmioButton(
                        onClick = onOpenAudio,
                        size = GlasmioButtonSize.Small,
                        sampleBackdrop = false,
                    ) {
                        SfIcon("slider.vertical.3", strings.equalizer, size = 14.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.audioQuality,
                            style = IosTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val queueIndex = player.currentIndex
                        val total = player.queueIds.size
                        Text(
                            text = if (queueIndex >= 0 && total > 0) {
                                strings.trackCounter(queueIndex + 1, total)
                            } else {
                                "—"
                            },
                            style = IosTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.content,
                            maxLines = 1,
                        )
                        Text(
                            text = strings.trackWord,
                            style = IosTypography.caption,
                            color = colors.secondaryContent,
                            maxLines = 1,
                        )
                    }
                    GlasmioButton(
                        onClick = onOpenQueue,
                        size = GlasmioButtonSize.Small,
                        sampleBackdrop = false,
                    ) {
                        SfIcon("list.bullet", strings.openQueue, size = 14.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.queueLabel,
                            style = IosTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(spacing.compactGap))
        }
    }
}

/**
 * Favorite heart with its real state from the database. Adding a song makes the heart
 * red, pops it with Glasmio's spring and releases three small Glasmio hearts upward.
 * Removing a song returns the color with a short shrink. Rapid taps are ignored.
 */
@Composable
private fun FavoriteButton(
    favorite: Boolean,
    strings: AppStrings,
    onToggle: () -> Unit,
) {
    val spacing = LocalAppSpacing.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val animationEffects = LocalAnimationEffects.current
    val decorative = animationEffects && !reduceMotion
    val heartScale = remember { Animatable(1f) }
    var lastToggleAt by remember { mutableLongStateOf(0L) }
    var burstId by remember { mutableIntStateOf(0) }
    var bursting by remember { mutableStateOf(false) }
    val heartTint by animateColorAsState(
        targetValue = if (favorite) HeartRed else GlasmioTheme.colors.content,
        animationSpec = if (reduceMotion) tween(0) else GlasmioMotion.spring(),
        label = "favorite-tint",
    )

    LaunchedEffect(burstId) {
        if (burstId > 0) {
            delay(700L)
            bursting = false
        }
    }

    val clusterSize = spacing.touchTarget
    Box(modifier = Modifier.size(clusterSize), contentAlignment = Alignment.Center) {
        GlasmioIconButton(
            onClick = {
                val now = SystemClock.elapsedRealtime()
                if (now - lastToggleAt < 260L) return@GlasmioIconButton
                lastToggleAt = now
                val adding = !favorite
                onToggle()
                if (decorative) {
                    scope.launch {
                        heartScale.stop()
                        if (adding) {
                            bursting = true
                            burstId++
                            heartScale.snapTo(0.88f)
                            heartScale.animateTo(1.3f, tween(130, easing = FastOutSlowInEasing))
                            heartScale.animateTo(1f, GlasmioMotion.spring())
                        } else {
                            heartScale.snapTo(1f)
                            heartScale.animateTo(0.84f, tween(90))
                            heartScale.animateTo(1f, GlasmioMotion.spring())
                        }
                    }
                }
            },
            size = spacing.touchTarget,
        ) {
            SfIcon(
                systemName = if (favorite) "heart.fill" else "heart",
                contentDescription = if (favorite) strings.unfavorite else strings.favorite,
                tint = heartTint,
                size = 21.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = heartScale.value
                    scaleY = heartScale.value
                },
            )
        }
        if (bursting) {
            val burstKey = burstId
            val travel = with(density) { 30.dp.toPx() }
            // Three Glasmio hearts on separate arcs: up-left, up, up-right.
            val directions = remember(burstKey) {
                listOf(
                    Offset(-1.05f, -1.2f),
                    Offset(0.05f, -1.5f),
                    Offset(1.1f, -1.15f),
                )
            }
            directions.forEachIndexed { index, direction ->
                val progress = remember(burstKey, index) { Animatable(0f) }
                LaunchedEffect(burstKey, index) {
                    progress.snapTo(0f)
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 560 + index * 40,
                            easing = FastOutSlowInEasing,
                        ),
                    )
                }
                val t = progress.value
                SfIcon(
                    systemName = "heart.fill",
                    contentDescription = null,
                    tint = HeartRed,
                    size = 10.dp,
                    modifier = Modifier.graphicsLayer {
                        translationX = direction.x * travel * t
                        translationY = direction.y * travel * t
                        val scale = 0.7f + 0.5f * t
                        scaleX = scale
                        scaleY = scale
                        alpha = ((1f - t) * (t * 4f).coerceAtMost(1f)).coerceIn(0f, 1f)
                    },
                )
            }
        }
    }
}

@Composable
private fun AudioSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    vm: MusicViewModel,
    player: PlayerUiState,
    settings: AppSettings,
    strings: AppStrings,
) {
    val colors = GlasmioTheme.colors
    val audioState by vm.audioEffectState.collectAsStateWithLifecycle()
    var speedDraft by remember(player.speed) { mutableFloatStateOf(player.speed) }
    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        visible = visible,
        title = strings.audio,
        topBar = {
            GlasmioSheetTopToolbar(
                title = strings.audio,
                actions = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) {
                        SfIcon("xmark", strings.close, size = 19.dp)
                    }
                },
            )
        },
    ) {
        val chrome = LocalGlasmioSheetContentPadding.current
        val spacing = LocalAppSpacing.current
        Column(
            Modifier.fillMaxWidth().padding(chrome),
            verticalArrangement = Arrangement.spacedBy(spacing.buttonGap),
        ) {
            GlasmioGroupedList {
                GlasmioSwitchPreference(
                    title = { GlasmioListRowText(strings.equalizer) },
                    description = when {
                        !audioState.attached -> strings.audioStartsOnPlayback
                        !audioState.equalizerSupported -> strings.audioUnavailable
                        else -> strings.equalizerDesc
                    },
                    checked = settings.equalizerEnabled,
                    onCheckedChange = { enabled ->
                        vm.updateSettings { it.copy(equalizerEnabled = enabled) }
                    },
                    rowClickable = true,
                    isEnabled = audioState.equalizerSupported,
                    showTopSeparator = false,
                )
            }
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = ContinuousRoundedRectangle(24.dp),
                material = NavigationGlassMaterial.RegularMedium,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SfIcon(
                        systemName = "speaker.wave.2.fill",
                        contentDescription = null,
                        tint = colors.secondaryContent,
                        size = 17.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    GlasmioVolumeSlider(
                        value = player.volume,
                        onValueChange = { vm.setVolume(it) },
                        modifier = Modifier.weight(1f).semantics { contentDescription = strings.volume },
                    )
                }
            }
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = ContinuousRoundedRectangle(24.dp),
                material = NavigationGlassMaterial.RegularMedium,
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        SfIcon(
                            systemName = "speedometer",
                            contentDescription = null,
                            tint = colors.secondaryContent,
                            size = 17.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.speed,
                            style = IosTypography.subheadline,
                            color = colors.content,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "%.2fx".format(Locale.US, speedDraft),
                            style = IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.content,
                        )
                    }
                    GlasmioSlider(
                        value = speedDraft,
                        onValueChange = { next ->
                            speedDraft = next
                            vm.previewSpeed(next)
                        },
                        onValueChangeFinished = { vm.commitSpeed(speedDraft) },
                        valueRange = 0.5f..2f,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsTab(
    vm: MusicViewModel,
    track: Track,
    lyrics: LyricsState,
    position: Long,
    onImport: () -> Unit,
    onExpand: () -> Unit,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val loading = lyrics.loading || (lyrics.trackId != track.id)
    val parsed = lyrics.parsed?.takeIf { lyrics.trackId == track.id && !it.isEmpty }

    Column(Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = when {
                        loading -> strings.lyricsLoading
                        parsed == null -> strings.noLyrics
                        parsed.synced -> strings.syncedLyrics
                        else -> strings.plainLyrics
                    },
                    style = IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (parsed != null) {
                    Text(
                        text = sourceLabel(lyrics.source, strings),
                        style = IosTypography.caption,
                        color = colors.secondaryContent,
                        maxLines = 1,
                    )
                }
            }
            GlasmioIconButton(onClick = onImport, size = 44.dp) {
                SfIcon("square.and.arrow.down", strings.importLyrics, size = 18.dp)
            }
            if (parsed != null) {
                Spacer(Modifier.width(LocalAppSpacing.current.compactGap))
                GlasmioIconButton(onClick = onExpand, size = 44.dp) {
                    SfIcon("arrow.up.left.and.arrow.down.right", strings.expandLyrics, size = 17.dp)
                }
                if (lyrics.source != null) {
                    Spacer(Modifier.width(LocalAppSpacing.current.compactGap))
                    GlasmioIconButton(onClick = { vm.removeLyrics(track.id) }, size = 44.dp) {
                        SfIcon("trash", strings.removeLyrics, size = 18.dp)
                    }
                }
            }
        }
        when {
            loading -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlasmioContentUnavailableView(
                        configuration = GlasmioContentUnavailableConfiguration.loading(strings.lyricsLoading),
                    )
                }
            }
            parsed == null -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlasmioContentUnavailableView(
                            configuration = GlasmioContentUnavailableConfiguration.empty(
                                text = strings.noLyrics,
                                secondaryText = strings.noLyricsHint,
                                systemName = "quote.bubble",
                            ),
                        )
                        GlasmioButton(
                            onClick = onImport,
                            emphasis = GlassEmphasis.Prominent,
                            size = GlasmioButtonSize.Medium,
                        ) {
                            SfIcon("square.and.arrow.down", null, size = 15.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.importLyrics)
                        }
                    }
                }
            }
            else -> {
                LyricsPanel(
                    parsed = parsed,
                    position = position,
                    onSeek = { time -> vm.seekTo(time) },
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 12.dp),
                    expanded = false,
                )
            }
        }
    }
}

@Composable
private fun ExpandedLyrics(
    vm: MusicViewModel,
    track: Track,
    lyrics: LyricsState,
    position: Long,
    onImport: () -> Unit,
    onCollapse: () -> Unit,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val loading = lyrics.loading || (lyrics.trackId != track.id)
    val parsed = lyrics.parsed?.takeIf { lyrics.trackId == track.id && !it.isEmpty }

    Column(
        Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = track.title,
            style = IosTypography.headline.copy(fontWeight = FontWeight.SemiBold),
            color = colors.content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = trackArtist(track, strings),
            style = IosTypography.subheadline,
            color = colors.secondaryContent,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlasmioIconButton(onClick = onImport, size = 44.dp) {
                SfIcon("square.and.arrow.down", strings.importLyrics, size = 18.dp)
            }
            if (lyrics.source != null && parsed != null) {
                Spacer(Modifier.width(LocalAppSpacing.current.compactGap))
                GlasmioIconButton(onClick = { vm.removeLyrics(track.id) }, size = 44.dp) {
                    SfIcon("trash", strings.removeLyrics, size = 18.dp)
                }
            }
        }
        when {
            loading -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlasmioContentUnavailableView(
                        configuration = GlasmioContentUnavailableConfiguration.loading(strings.lyricsLoading),
                    )
                }
            }
            parsed == null -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlasmioContentUnavailableView(
                            configuration = GlasmioContentUnavailableConfiguration.empty(
                                text = strings.noLyrics,
                                secondaryText = strings.noLyricsHint,
                                systemName = "quote.bubble",
                            ),
                        )
                        GlasmioButton(
                            onClick = onImport,
                            emphasis = GlassEmphasis.Prominent,
                            size = GlasmioButtonSize.Medium,
                        ) {
                            Text(strings.importLyrics)
                        }
                    }
                }
            }
            else -> {
                LyricsPanel(
                    parsed = parsed,
                    position = position,
                    onSeek = { time -> vm.seekTo(time) },
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 12.dp),
                    expanded = true,
                )
            }
        }
    }
}

@Composable
private fun LyricsPanel(
    parsed: ParsedLyrics,
    position: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val currentIndex = parsed.indexAt(position)
    val listState = rememberLazyListState()
    LaunchedEffect(currentIndex, parsed) {
        if (currentIndex >= 0) {
            listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0))
        }
    }
    GlassSurface(
        modifier = modifier,
        shape = ContinuousRoundedRectangle(if (expanded) 30.dp else 28.dp),
        material = NavigationGlassMaterial.RegularLarge,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (expanded) 18.dp else 12.dp),
        ) {
            if (parsed.synced) {
                item(key = "lyrics-hint") {
                    Text(
                        text = strings.tapLineToSeek,
                        style = IosTypography.caption,
                        color = colors.tertiaryContent,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
            itemsIndexed(
                items = parsed.lines,
                key = { index, line -> "$index-${line.timeMs ?: "p"}" },
            ) { index, line ->
                LyricLineRow(
                    line = line,
                    current = index == currentIndex,
                    synced = parsed.synced,
                    expanded = expanded,
                    onSeek = { line.timeMs?.let(onSeek) },
                )
            }
        }
    }
}

@Composable
private fun LyricLineRow(
    line: LyricLine,
    current: Boolean,
    synced: Boolean,
    expanded: Boolean,
    onSeek: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val animatedColor by animateColorAsState(
        targetValue = when {
            current -> colors.content
            synced -> colors.secondaryContent.copy(alpha = 0.62f)
            else -> colors.content.copy(alpha = 0.86f)
        },
        animationSpec = tween(260),
        label = "lyric-color",
    )
    val style = when {
        expanded && current -> IosTypography.title2.copy(fontWeight = FontWeight.Bold)
        expanded -> IosTypography.title3
        current -> IosTypography.title3.copy(fontWeight = FontWeight.Bold)
        else -> IosTypography.body
    }
    val clickableModifier = if (synced && line.timeMs != null) {
        Modifier.clickable(onClick = onSeek)
    } else Modifier
    Text(
        text = line.text,
        style = style,
        color = animatedColor,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().then(clickableModifier).padding(vertical = if (expanded) 6.dp else 3.dp),
    )
}

@Composable
private fun QueueSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    vm: MusicViewModel,
    queue: List<Track>,
    player: PlayerUiState,
    strings: AppStrings,
) {
    val colors = GlasmioTheme.colors
    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        visible = visible,
        title = strings.queue,
        topBar = {
            GlasmioSheetTopToolbar(
                title = strings.queue,
                actions = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) {
                        SfIcon("xmark", strings.close, size = 19.dp)
                    }
                },
            )
        },
    ) {
        val chrome = LocalGlasmioSheetContentPadding.current
        Column(Modifier.fillMaxWidth().padding(chrome)) {
            if (queue.isEmpty()) {
                GlasmioContentUnavailableView(
                    configuration = GlasmioContentUnavailableConfiguration.empty(
                        text = strings.queueEmpty,
                        secondaryText = strings.queueEmptyHint,
                        systemName = "list.bullet",
                    ),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val chunks = queue.withIndex().toList().chunked(20)
                    items(chunks, key = { chunk -> "queue-${chunk.first().index}-${chunk.first().value.id}" }) { chunk ->
                        GlasmioGroupedList {
                            chunk.forEachIndexed { position, indexed ->
                                val track = indexed.value
                                GlasmioListRow(
                                    title = track.title,
                                    subtitle = trackArtist(track, strings),
                                    titleColor = if (indexed.index == player.currentIndex) colors.accent else Color.Unspecified,
                                    leading = {
                                        TrackArtwork(
                                            track = track,
                                            modifier = Modifier.size(44.dp),
                                            bucket = 160,
                                            cornerRadius = 10.dp,
                                        )
                                    },
                                                        trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(LocalAppSpacing.current.compactGap / 2),
                        ) {
                            GlasmioIconButton(
                                onClick = { vm.moveQueueItem(indexed.index, indexed.index - 1) },
                                enabled = indexed.index > 0,
                                size = 36.dp,
                            ) {
                                                SfIcon("chevron.up", strings.moveUp, size = 14.dp)
                                            }
                                                                        GlasmioIconButton(
                                onClick = { vm.moveQueueItem(indexed.index, indexed.index + 1) },
                                enabled = indexed.index < queue.lastIndex,
                                size = 36.dp,
                            ) {
                                                SfIcon("chevron.down", strings.moveDown, size = 14.dp)
                                            }
                                                                        GlasmioIconButton(
                                onClick = { vm.removeQueueItem(indexed.index) },
                                size = 36.dp,
                            ) {
                                                SfIcon("minus.circle", strings.remove, size = 18.dp)
                                            }
                                        }
                                    },
                                    showTopSeparator = position != 0,
                                    onClick = {
                                        vm.playQueueIndex(indexed.index)
                                        onDismiss()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun sourceLabel(source: LyricsSource?, strings: AppStrings): String = when (source) {
    LyricsSource.Imported -> strings.lyricsImportedSource
    LyricsSource.Embedded -> strings.lyricsEmbedded
    LyricsSource.Sidecar -> strings.lyricsSidecar
    null -> ""
}
