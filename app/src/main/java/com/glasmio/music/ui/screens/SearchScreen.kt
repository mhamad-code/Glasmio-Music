package com.glasmio.music.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.glasmio.music.data.PlaylistSummary
import com.glasmio.music.data.Track
import com.glasmio.music.ui.AppStrings
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.ui.components.SectionHeader
import com.glasmio.music.ui.components.TrackArtwork
import com.glasmio.music.ui.components.folderLabel
import com.glasmio.music.ui.components.trackAlbum
import com.glasmio.music.ui.components.trackArtist
import com.glasmio.music.ui.components.rememberSongListTokens
import com.glasmio.music.ui.components.songList
import com.glasmio.music.ui.theme.AppBackground
import com.glasmio.music.ui.theme.LocalAppSpacing
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSearchBar
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import kotlinx.coroutines.delay

private data class SearchArtist(val raw: String, val name: String, val cover: Track, val count: Int)
private data class SearchAlbum(
    val key: String,
    val rawAlbum: String,
    val rawArtist: String,
    val name: String,
    val artist: String,
    val cover: Track,
    val count: Int,
)

@Composable
fun SearchScreen(
    tracks: List<Track>,
    playlists: List<PlaylistSummary>,
    trackMap: Map<Long, Track>,
    favoriteIds: Set<Long>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    onFavoriteToggle: (Track) -> Unit,
    onClose: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenTrackMenu: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
) {
    val colors = GlasmioTheme.colors
    val strings = LocalStrings.current
    GlasmioBackdropHost(
        modifier = Modifier.fillMaxSize(),
        sampledContent = {
            AppBackground(dark = colors.isDark, accent = colors.accent)
        },
        overlayContent = {
            SearchContent(
                tracks = tracks,
                playlists = playlists,
                trackMap = trackMap,
                favoriteIds = favoriteIds,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                onFavoriteToggle = onFavoriteToggle,
                strings = strings,
                onClose = onClose,
                onPlay = onPlay,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenArtist = onOpenArtist,
                onOpenAlbum = onOpenAlbum,
                onOpenFolder = onOpenFolder,
                onOpenPlaylist = onOpenPlaylist,
            )
        },
    )
}

@Composable
private fun SearchContent(
    tracks: List<Track>,
    playlists: List<PlaylistSummary>,
    trackMap: Map<Long, Track>,
    favoriteIds: Set<Long>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    onFavoriteToggle: (Track) -> Unit,
    strings: AppStrings,
    onClose: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenTrackMenu: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
) {
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    val spacing = LocalAppSpacing.current
    val songTokens = rememberSongListTokens("search")
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(300)
        runCatching { focusRequester.requestFocus() }
    }

    val needle = query.text.trim()
    val songMatches = remember(needle, tracks, strings.arabic) {
        if (needle.isBlank()) emptyList() else tracks.filter { track ->
            track.title.contains(needle, true) ||
                trackArtist(track, strings).contains(needle, true) ||
                trackAlbum(track, strings).contains(needle, true)
        }.take(30)
    }
    val artistMatches = remember(needle, tracks, strings.arabic) {
        if (needle.isBlank()) emptyList() else tracks.groupBy { it.artist }
            .map { (raw, list) ->
                val cover = list.maxByOrNull { it.dateModifiedSec } ?: list.first()
                SearchArtist(raw, raw.ifBlank { strings.unknownArtist }, cover, list.size)
            }
            .filter { it.name.contains(needle, true) }
            .sortedBy { it.name.lowercase() }
            .take(8)
    }
    val albumMatches = remember(needle, tracks, strings.arabic) {
        if (needle.isBlank()) emptyList() else tracks.groupBy { it.albumKey }
            .map { (key, list) ->
                val cover = list.maxByOrNull { it.dateModifiedSec } ?: list.first()
                SearchAlbum(
                    key = key,
                    rawAlbum = cover.album,
                    rawArtist = cover.artist,
                    name = trackAlbum(cover, strings),
                    artist = trackArtist(cover, strings),
                    cover = cover,
                    count = list.size,
                )
            }
            .filter { it.name.contains(needle, true) || it.artist.contains(needle, true) }
            .sortedBy { it.name.lowercase() }
            .take(8)
    }
    val playlistMatches = remember(needle, playlists) {
        if (needle.isBlank()) emptyList() else playlists.filter { it.name.contains(needle, true) }.take(8)
    }
    val folderMatches = remember(needle, tracks, strings.arabic) {
        if (needle.isBlank()) emptyList() else tracks.groupBy { it.folder }
            .map { (path, list) -> path to list.size }
            .filter { (path, _) -> folderLabel(path, strings).contains(needle, true) }
            .sortedBy { folderLabel(it.first, strings).lowercase() }
            .take(8)
    }
    val noResults = needle.isNotBlank() && songMatches.isEmpty() && artistMatches.isEmpty() &&
        albumMatches.isEmpty() && playlistMatches.isEmpty() && folderMatches.isEmpty()

    Column(
        Modifier.fillMaxSize().statusBarsPadding().imePadding().navigationBarsPadding(),
    ) {
        GlasmioTopBar(
            title = strings.search,
            navigation = {
                GlasmioIconButton(onClick = onClose) {
                    SfIcon("chevron.down", strings.close, size = 20.dp)
                }
            },
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            GlasmioSearchBar(
                query = query,
                onQueryChange = { query = it },
                active = true,
                onActiveChange = { active -> if (!active) onClose() },
                onClose = onClose,
                placeholder = strings.searchPlaceholder,
                closeContentDescription = strings.close,
                modifier = Modifier.fillMaxWidth(),
                focusRequester = focusRequester,
            )
        }
        when {
            needle.isBlank() -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlasmioContentUnavailableView(
                        configuration = GlasmioContentUnavailableConfiguration.empty(
                            text = strings.searchStartTitle,
                            secondaryText = strings.searchStartHint,
                            systemName = "magnifyingglass",
                        ),
                    )
                }
            }
            noResults -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlasmioContentUnavailableView(
                        configuration = GlasmioContentUnavailableConfiguration.search(
                            text = strings.searchNoResults,
                            secondaryText = strings.searchNoResultsHint,
                        ),
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = spacing.screenPadding,
                        end = spacing.screenPadding,
                        top = 2.dp,
                        bottom = 28.dp,
                    ),
                ) {
                    if (songMatches.isNotEmpty()) {
                        item(key = "search-songs-header") {
                            SectionHeader(title = strings.searchSongs, subtitle = strings.songs(songMatches.size))
                        }
                        songList(
                            tracks = songMatches,
                            tokens = songTokens,
                            strings = strings,
                            keyPrefix = "search-songs",
                            currentId = currentTrackId,
                            isPlaying = isPlaying,
                            onPlay = onPlay,
                            favoriteIds = favoriteIds,
                            onMenu = onOpenTrackMenu,
                            onFavoriteToggle = onFavoriteToggle,
                        )
                    }
                    if (artistMatches.isNotEmpty()) {
                        item(key = "search-artists-header") {
                            SectionHeader(title = strings.searchArtists)
                        }
                        item(key = "search-artists-list") {
                            GlasmioGroupedList {
                                artistMatches.forEachIndexed { index, artist ->
                                    GlasmioListRow(
                                        title = artist.name,
                                        subtitle = strings.songs(artist.count),
                                        leading = {
                                            TrackArtwork(
                                                track = artist.cover,
                                                modifier = Modifier.size(44.dp),
                                                bucket = 160,
                                                shape = CircleShape,
                                            )
                                        },
                                        showTopSeparator = index != 0,
                                        onClick = { onOpenArtist(artist.raw) },
                                    )
                                }
                            }
                        }
                    }
                    if (albumMatches.isNotEmpty()) {
                        item(key = "search-albums-header") {
                            SectionHeader(title = strings.searchAlbums)
                        }
                        item(key = "search-albums-list") {
                            GlasmioGroupedList {
                                albumMatches.forEachIndexed { index, album ->
                                    GlasmioListRow(
                                        title = album.name,
                                        subtitle = "${album.artist} · ${strings.songs(album.count)}",
                                        leading = {
                                            TrackArtwork(
                                                track = album.cover,
                                                modifier = Modifier.size(44.dp),
                                                bucket = 160,
                                                cornerRadius = 10.dp,
                                            )
                                        },
                                        showTopSeparator = index != 0,
                                        onClick = { onOpenAlbum(album.rawAlbum, album.rawArtist) },
                                    )
                                }
                            }
                        }
                    }
                    if (playlistMatches.isNotEmpty()) {
                        item(key = "search-playlists-header") {
                            SectionHeader(title = strings.searchPlaylists)
                        }
                        item(key = "search-playlists-list") {
                            GlasmioGroupedList {
                                playlistMatches.forEachIndexed { index, playlist ->
                                    val cover = playlist.trackIds.firstNotNullOfOrNull(trackMap::get)
                                    GlasmioListRow(
                                        title = playlist.name,
                                        subtitle = strings.songs(playlist.trackIds.size),
                                        leading = {
                                            TrackArtwork(
                                                track = cover,
                                                modifier = Modifier.size(44.dp),
                                                bucket = 160,
                                                cornerRadius = 10.dp,
                                            )
                                        },
                                        showTopSeparator = index != 0,
                                        onClick = { onOpenPlaylist(playlist.id) },
                                    )
                                }
                            }
                        }
                    }
                    if (folderMatches.isNotEmpty()) {
                        item(key = "search-folders-header") {
                            SectionHeader(title = strings.searchFolders)
                        }
                        item(key = "search-folders-list") {
                            GlasmioGroupedList {
                                folderMatches.forEachIndexed { index, (path, count) ->
                                    GlasmioListRow(
                                        title = folderLabel(path, strings),
                                        subtitle = strings.songs(count),
                                        systemName = "folder.fill",
                                        showTopSeparator = index != 0,
                                        onClick = { onOpenFolder(path) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
