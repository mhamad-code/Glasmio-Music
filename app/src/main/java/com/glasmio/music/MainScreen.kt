package com.glasmio.music

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glasmio.music.data.Track
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.ui.theme.glassThemeAccent
import com.glasmio.music.ui.theme.rememberSystemReduceMotion
import com.glasmio.music.ui.components.MiniPlayer
import com.glasmio.music.ui.screens.FavoritesScreen
import com.glasmio.music.ui.screens.FilterKind
import com.glasmio.music.ui.screens.HomeScreen
import com.glasmio.music.ui.screens.LibraryRequest
import com.glasmio.music.ui.screens.LibraryScreen
import com.glasmio.music.ui.screens.NowPlayingScreen
import com.glasmio.music.ui.screens.PlaylistDetailScreen
import com.glasmio.music.ui.screens.PlaylistNameDialog
import com.glasmio.music.ui.screens.PlaylistsScreen
import com.glasmio.music.ui.screens.SearchScreen
import com.glasmio.music.ui.screens.SettingsScreen
import com.glasmio.music.ui.theme.AppBackground
import com.glasmio.music.ui.theme.DarkAccent
import com.glasmio.music.ui.theme.LightAccent
import com.glasmio.music.ui.theme.LocalArtworkRepository
import com.glasmio.music.ui.theme.LocalDesignSystem
import com.glasmio.music.ui.theme.LocalMusicViewModel
import com.glasmio.music.ui.theme.designEasing
import com.glasmio.music.ui.theme.MusicTheme
import com.glasmio.music.ui.theme.resolveDarkTheme
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioAdaptiveNavigationDefaults
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBarWithTrailingItem
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarBottomMargin
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarStyle
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState
import io.github.neoruaa.glasmio.ui.GlasmioActionSheetContent
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import kotlinx.coroutines.launch

enum class MainTab { Home, Library, Playlists, Favorites, Settings, Search }

private fun hasAudioPermission(context: Context): Boolean {
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

@Composable
fun MusicRoot(vm: MusicViewModel) {
    val storedSettings by vm.settings.collectAsStateWithLifecycle()
    val remoteConfig by vm.remoteConfig.collectAsStateWithLifecycle()
    // Remote Config default theme applies only until the user picks a theme.
    val remoteTheme = remoteConfig.defaultTheme
    val settings = remember(storedSettings, remoteTheme) {
        if (!storedSettings.themeUserSet && remoteTheme != null) {
            storedSettings.copy(glassTheme = remoteTheme)
        } else {
            storedSettings
        }
    }
    val context = LocalContext.current
    val view = LocalView.current
    val dark = resolveDarkTheme(settings.themeMode, isSystemInDarkTheme())
    val accent = glassThemeAccent(settings.glassTheme, dark)
    val rtl = com.glasmio.music.ui.isRtlLayout(settings, com.glasmio.music.ui.isArabicLanguage(settings.language))

    // Keep the launcher alias in sync with the saved icon choice after an update.
    LaunchedEffect(settings.appIcon) {
        if (AppIconManager.isBuiltIn(settings.appIcon)) {
            AppIconManager.apply(context, settings.appIcon)
        }
    }

    SideEffect {
        val window = (context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalMusicViewModel provides vm,
        LocalArtworkRepository provides vm.artworkRepository,
    ) {
        MusicTheme(
            settings = settings,
            design = remoteConfig.design,
            songDisplay = remoteConfig.songDisplay,
            textOverrides = remoteConfig.texts,
        ) {
            GlasmioBackdropHost(
                modifier = Modifier.fillMaxSize(),
                sampledContent = { AppBackground(dark, accent, settings.glassTheme) },
                overlayContent = { AppOverlay(vm, settings) },
            )
        }
    }
}

@Composable
private fun AppOverlay(
    vm: MusicViewModel,
    settings: com.glasmio.music.data.AppSettings,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val reduceMotion = settings.reduceMotion || rememberSystemReduceMotion()
    val designSystem = LocalDesignSystem.current

    var hasPermission by remember { mutableStateOf(hasAudioPermission(context)) }
    val permissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_AUDIO)
                add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val granted = hasAudioPermission(context)
        hasPermission = granted
        if (granted) vm.scanLibrary()
    }

    LaunchedEffect(Unit) {
        if (hasPermission && vm.scanState.value.lastCount == null) vm.scanLibrary()
    }
    LaunchedEffect(Unit) { vm.onAppOpened() }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && hasAudioPermission(context) && !hasPermission) {
                hasPermission = true
                vm.scanLibrary()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tracks by vm.repository.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val trackMap by vm.trackMap.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val stats by vm.playStats.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val excludedFolders by vm.excludedFolders.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val currentTrack by vm.currentTrack.collectAsStateWithLifecycle()
    val positionMs by vm.positionMs.collectAsStateWithLifecycle()

    if (!hasPermission) {
        PermissionView(onGrant = { runCatching { permissionLauncher.launch(permissions) } })
        return
    }

    var selectedTabName by rememberSaveable { mutableStateOf(MainTab.Home.name) }
    val selectedTab = remember(selectedTabName) {
        runCatching { MainTab.valueOf(selectedTabName) }.getOrDefault(MainTab.Home)
    }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var nowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    var playlistDetailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var libraryRequest by remember { mutableStateOf<LibraryRequest?>(null) }
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    var lastActionTrack by remember { mutableStateOf<Track?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    var lastAddTrack by remember { mutableStateOf<Track?>(null) }
    var createPlaylistForTrack by remember { mutableStateOf<Track?>(null) }

    LaunchedEffect(actionTrack) { if (actionTrack != null) lastActionTrack = actionTrack }
    LaunchedEffect(addToPlaylistTrack) { if (addToPlaylistTrack != null) lastAddTrack = addToPlaylistTrack }

    val homeListState = rememberLazyListState()
    val libraryListState = rememberLazyListState()
    val libraryGridState = rememberLazyGridState()
    val playlistsListState = rememberLazyListState()
    val favoritesListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()

    val activeListState = when (selectedTab) {
        MainTab.Home -> homeListState
        MainTab.Library -> libraryListState
        MainTab.Playlists -> playlistsListState
        MainTab.Favorites -> favoritesListState
        MainTab.Settings -> settingsListState
        else -> homeListState
    }
    val navScrollState = rememberGlasmioNavigationScrollState(
        listState = activeListState,
        enabled = !settings.alwaysExpandNavigationBar && !searchOpen && !nowPlayingOpen && playlistDetailId == null,
    )
    val compactProgress = navScrollState.compactProgress
    val scrollHint = navScrollState.scrollHintProgress
    LaunchedEffect(settings.alwaysExpandNavigationBar, searchOpen, nowPlayingOpen, playlistDetailId) {
        if (settings.alwaysExpandNavigationBar || searchOpen || nowPlayingOpen || playlistDetailId != null) {
            navScrollState.expand()
        }
    }

    val navStyle = glasmioNavigationBarStyle()
    val bottomMargin = glasmioNavigationBarBottomMargin()
    val navHeight = if (navStyle == GlasmioNavigationBarStyle.Horizontal) 44.dp else 58.dp
    val navClearance = bottomMargin + navHeight + 12.dp
    val hasMini = currentTrack != null
    val tabBottomPadding = navClearance + if (hasMini) 76.dp else 0.dp
    val detailBottomPadding = bottomMargin + if (hasMini) 78.dp else 12.dp

    val onPlay: (List<Track>, Int) -> Unit = { list, index -> vm.playTracks(list, index) }

    val tabItems: List<GlasmioTabItem<MainTab>> = remember(selectedTab, strings) {
        listOf<GlasmioTabItem<MainTab>>(
            GlasmioTabItem<MainTab>(MainTab.Home, strings.home, if (selectedTab == MainTab.Home) SfSymbol.HouseFilled else SfSymbol.House),
            GlasmioTabItem<MainTab>(MainTab.Library, strings.library, SfSymbol.SquareStack),
            GlasmioTabItem<MainTab>(MainTab.Playlists, strings.playlists, SfSymbol.MusicNoteList),
            GlasmioTabItem<MainTab>(MainTab.Favorites, strings.favorites, SfSymbol.Heart),
            GlasmioTabItem<MainTab>(MainTab.Settings, strings.settings, SfSymbol.Gearshape),
        )
    }

    fun openAlbum(album: String, artist: String) {
        libraryRequest = LibraryRequest(FilterKind.Album, album, artist)
        selectedTabName = MainTab.Library.name
    }

    fun openArtist(artist: String) {
        libraryRequest = LibraryRequest(FilterKind.Artist, artist)
        selectedTabName = MainTab.Library.name
    }

    fun openFolder(folder: String) {
        libraryRequest = LibraryRequest(FilterKind.Folder, folder)
        selectedTabName = MainTab.Library.name
    }

    Box(Modifier.fillMaxSize()) {
        if (playlistDetailId != null) {
            PlaylistDetailScreen(
                vm = vm,
                playlistId = playlistDetailId ?: -1L,
                playlists = playlists,
                trackMap = trackMap,
                bottomPadding = detailBottomPadding,
                onBack = { playlistDetailId = null },
                onPlay = onPlay,
            )
        } else {
            Crossfade(
                targetState = selectedTab,
                animationSpec = if (reduceMotion || !designSystem.design.motion.fade) tween(0) else {
                    designSystem.motionDurationMs.let { ms -> tween(ms, easing = designEasing(designSystem.design.motion.easing)) }
                },
                label = "main-tabs",
            ) { tab ->
                when (tab) {
                    MainTab.Home -> HomeScreen(
                        vm = vm,
                        tracks = tracks,
                        favoriteIds = favoriteIds,
                        stats = stats,
                        playlists = playlists,
                        trackMap = trackMap,
                        listState = homeListState,
                        bottomPadding = tabBottomPadding,
                        onOpenSearch = { searchOpen = true },
                        onOpenPlaylist = { playlistDetailId = it },
                        onOpenAlbum = { album, artist -> openAlbum(album, artist) },
                        onOpenArtist = { artist -> openArtist(artist) },
                        onOpenTrackMenu = { actionTrack = it },
                        onPlay = onPlay,
                        onRescan = { vm.scanLibrary() },
                    )
                    MainTab.Library -> LibraryScreen(
                        vm = vm,
                        tracks = tracks,
                        favoriteIds = favoriteIds,
                        stats = stats,
                        listState = libraryListState,
                        gridState = libraryGridState,
                        request = libraryRequest,
                        onRequestConsumed = { libraryRequest = null },
                        bottomPadding = tabBottomPadding,
                        onOpenSearch = { searchOpen = true },
                        onPlay = onPlay,
                        onOpenTrackMenu = { actionTrack = it },
                        onRescan = { vm.scanLibrary() },
                    )
                    MainTab.Playlists -> PlaylistsScreen(
                        vm = vm,
                        playlists = playlists,
                        trackMap = trackMap,
                        listState = playlistsListState,
                        bottomPadding = tabBottomPadding,
                        onOpenPlaylist = { playlistDetailId = it },
                    )
                    MainTab.Favorites -> FavoritesScreen(
                        vm = vm,
                        trackMap = trackMap,
                        favoriteIds = favoriteIds,
                        listState = favoritesListState,
                        bottomPadding = tabBottomPadding,
                        onPlay = onPlay,
                        onOpenTrackMenu = { actionTrack = it },
                    )
                    MainTab.Settings -> SettingsScreen(
                        vm = vm,
                        settings = settings,
                        tracks = tracks,
                        excludedFolders = excludedFolders,
                        listState = settingsListState,
                        bottomPadding = tabBottomPadding,
                    )
                    else -> Unit
                }
            }
        }

        if (!searchOpen && !nowPlayingOpen) {
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = bottomMargin),
            ) {
                val track = currentTrack
                if (track != null) {
                    MiniPlayer(
                        track = track,
                        player = playerState,
                        positionMs = positionMs,
                        onOpen = { nowPlayingOpen = true },
                        onTogglePlay = { vm.togglePlayPause() },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                    )
                }
                if (playlistDetailId == null) {
                    val horizontalMargin = if (navStyle == GlasmioNavigationBarStyle.Horizontal) {
                        GlasmioAdaptiveNavigationDefaults.HorizontalLayoutSideMargin
                    } else {
                        12.dp
                    }
                    GlasmioNavigationBarWithTrailingItem<MainTab>(
                        items = tabItems,
                        trailingItem = GlasmioTabItem<MainTab>(MainTab.Search, strings.search, SfSymbol.Search),
                        selectedKey = selectedTab,
                        onSelected = { key: MainTab ->
                            if (key == MainTab.Search) {
                                searchOpen = true
                            } else {
                                selectedTabName = key.name
                            }
                        },
                        onReselect = { _: MainTab -> navScrollState.expand() },
                        onExpand = { navScrollState.expand() },
                        compactProgress = compactProgress,
                        style = navStyle,
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = horizontalMargin)
                            .glasmioNavigationScrollHint(scrollHint),
                        detachTrailingItem = settings.separateNavItem && designSystem.design.components.navigationBar != "compact",
                    )
                }
            }
        }

        if (searchOpen) {
            SearchScreen(
                tracks = tracks,
                playlists = playlists,
                trackMap = trackMap,
                favoriteIds = favoriteIds,
                currentTrackId = currentTrack?.id,
                isPlaying = playerState.isPlaying,
                onFavoriteToggle = { track -> vm.toggleFavorite(track.id) },
                onClose = { searchOpen = false },
                onPlay = onPlay,
                onOpenTrackMenu = { actionTrack = it },
                onOpenArtist = { artist ->
                    searchOpen = false
                    openArtist(artist)
                },
                onOpenAlbum = { album, artist ->
                    searchOpen = false
                    openAlbum(album, artist)
                },
                onOpenFolder = { folder ->
                    searchOpen = false
                    openFolder(folder)
                },
                onOpenPlaylist = { id ->
                    searchOpen = false
                    playlistDetailId = id
                },
            )
        }

        AnimatedVisibility(
            visible = nowPlayingOpen && currentTrack != null,
            enter = slideInVertically(animationSpec = tween(320)) { it / 5 } + fadeIn(tween(200)),
            exit = slideOutVertically(animationSpec = tween(260)) { it / 6 } + fadeOut(tween(160)),
        ) {
            NowPlayingScreen(
                vm = vm,
                onClose = { nowPlayingOpen = false },
                onOpenTrackMenu = { actionTrack = it },
            )
        }

        BackHandler(
            enabled = nowPlayingOpen || searchOpen || playlistDetailId != null || selectedTab != MainTab.Home,
        ) {
            when {
                nowPlayingOpen -> nowPlayingOpen = false
                searchOpen -> searchOpen = false
                playlistDetailId != null -> playlistDetailId = null
                selectedTab != MainTab.Home -> selectedTabName = MainTab.Home.name
            }
        }
    }

    // Track actions
    TrackActionsSheet(
        track = lastActionTrack,
        visible = actionTrack != null,
        favorite = lastActionTrack?.id in favoriteIds,
        onDismiss = { actionTrack = null },
        onPlay = { track ->
            vm.playTracks(listOf(track), 0)
            actionTrack = null
        },
        onPlayNext = { track ->
            vm.playNext(track)
            actionTrack = null
        },
        onAddToQueue = { track ->
            vm.addToQueue(track)
            actionTrack = null
            Toast.makeText(context, strings.addedToQueue, Toast.LENGTH_SHORT).show()
        },
        onAddToPlaylist = { track ->
            actionTrack = null
            addToPlaylistTrack = track
        },
        onToggleFavorite = { track ->
            vm.toggleFavorite(track.id)
            actionTrack = null
        },
    )

    val addTrack = addToPlaylistTrack ?: lastAddTrack
    GlasmioBottomSheet(
        onDismissRequest = { addToPlaylistTrack = null },
        visible = addToPlaylistTrack != null,
        fitContent = true,
    ) {
        if (addTrack != null) {
            GlasmioActionSheetContent(
                title = strings.addToPlaylist,
                message = addTrack.title,
                showHandle = true,
            ) {
                if (playlists.isEmpty()) {
                    GlasmioListRow(
                        title = strings.noPlaylists,
                        subtitle = strings.noPlaylistsHint,
                        systemName = "music.note.list",
                        showTopSeparator = false,
                    )
                }
                playlists.forEachIndexed { index, playlist ->
                    GlasmioListRow(
                        title = playlist.name,
                        subtitle = strings.songs(playlist.trackIds.size),
                        systemName = "music.note.list",
                        showTopSeparator = index != 0,
                        onClick = {
                            val target = addTrack
                            scope.launch {
                                val added = vm.repository.addToPlaylist(playlist.id, target.id)
                                Toast.makeText(
                                    context,
                                    if (added) strings.addedToPlaylist else strings.alreadyInPlaylist,
                                    Toast.LENGTH_SHORT,
                                ).show()
                                addToPlaylistTrack = null
                            }
                        },
                    )
                }
                GlasmioListRow(
                    title = strings.newPlaylist,
                    systemName = "plus",
                    showTopSeparator = playlists.isNotEmpty(),
                    onClick = {
                        addToPlaylistTrack = null
                        createPlaylistForTrack = addTrack
                    },
                )
            }
        }
    }

    val creatingTrack = createPlaylistForTrack
    PlaylistNameDialog(
        visible = creatingTrack != null,
        title = strings.newPlaylist,
        initialName = "",
        confirmLabel = strings.create,
        onDismiss = { createPlaylistForTrack = null },
        onConfirm = { name ->
            val target = creatingTrack ?: return@PlaylistNameDialog
            scope.launch {
                val playlistId = vm.repository.createPlaylist(name)
                vm.repository.addToPlaylist(playlistId, target.id)
                Toast.makeText(context, strings.addedToPlaylist, Toast.LENGTH_SHORT).show()
                createPlaylistForTrack = null
            }
        },
    )
}

@Composable
private fun PermissionView(
    onGrant: () -> Unit,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        GlassSurface(
            modifier = Modifier.size(96.dp),
            shape = ContinuousRoundedRectangle(30.dp),
            material = NavigationGlassMaterial.RegularLarge,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                SfIcon("music.note", null, tint = colors.accent, size = 38.dp)
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = strings.permissionTitle,
            style = IosTypography.title2.copy(fontWeight = FontWeight.Bold),
            color = colors.content,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.permissionBody,
            style = IosTypography.body,
            color = colors.secondaryContent,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(26.dp))
        GlasmioButton(
            onClick = onGrant,
            size = GlasmioButtonSize.Large,
            emphasis = GlassEmphasis.Prominent,
        ) {
            SfIcon("folder", null, size = 16.dp)
            Spacer(Modifier.width(8.dp))
            Text(strings.grantPermission)
        }
    }
}

@Composable
private fun TrackActionsSheet(
    track: Track?,
    visible: Boolean,
    favorite: Boolean,
    onDismiss: () -> Unit,
    onPlay: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
) {
    val strings = LocalStrings.current
    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        visible = visible,
        fitContent = true,
    ) {
        if (track != null) {
            GlasmioActionSheetContent(
                title = strings.trackOptions,
                message = track.title,
                showHandle = true,
            ) {
                GlasmioListRow(
                    title = strings.play,
                    systemName = "play.fill",
                    showTopSeparator = false,
                    onClick = { onPlay(track) },
                )
                GlasmioListRow(
                    title = strings.playNext,
                    systemName = "forward.fill",
                    onClick = { onPlayNext(track) },
                )
                GlasmioListRow(
                    title = strings.addToQueue,
                    systemName = "plus.circle",
                    onClick = { onAddToQueue(track) },
                )
                GlasmioListRow(
                    title = strings.addToPlaylist,
                    systemName = "text.badge.plus",
                    onClick = { onAddToPlaylist(track) },
                )
                GlasmioListRow(
                    title = if (favorite) strings.unfavorite else strings.favorite,
                    systemName = if (favorite) "heart.fill" else "heart",
                    onClick = { onToggleFavorite(track) },
                )
            }
        }
    }
}
