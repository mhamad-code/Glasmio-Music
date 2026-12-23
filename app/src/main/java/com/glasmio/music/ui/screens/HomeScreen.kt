package com.glasmio.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glasmio.music.MusicViewModel
import com.glasmio.music.data.PlayStatEntity
import com.glasmio.music.data.PlaylistSummary
import com.glasmio.music.data.Track
import com.glasmio.music.ui.AppStrings
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.ui.components.AlbumCard
import com.glasmio.music.ui.components.ArtistCard
import com.glasmio.music.ui.components.DesignCard
import com.glasmio.music.ui.components.SectionHeader
import com.glasmio.music.ui.components.SongListTokens
import com.glasmio.music.ui.components.TrackArtwork
import com.glasmio.music.ui.components.songList
import com.glasmio.music.ui.components.songListTokens
import com.glasmio.music.ui.components.trackAlbum
import com.glasmio.music.ui.components.trackArtist
import com.glasmio.music.ui.theme.LocalAppSpacing
import com.glasmio.music.ui.theme.LocalDesignSystem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableAction
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import java.util.Calendar

private const val HOME_SECTION_LIMIT = 8

private data class AlbumGroup(
    val key: String,
    val album: String,
    val artist: String,
    val cover: Track,
    val tracks: List<Track>,
    val latestAdded: Long,
)

private data class ArtistGroup(
    val key: String,
    val artist: String,
    val cover: Track,
    val tracks: List<Track>,
)

/**
 * The three home song sections after duplicate removal. Priority is
 * Recently Played → Recently Added → Most Played. An excluded duplicate is
 * replaced by the next eligible song from the same section's own source.
 */
private data class HomeSongSections(
    val recentlyPlayed: List<Track>,
    val recentlyAdded: List<Track>,
    val mostPlayed: List<Track>,
)

private fun buildHomeSongSections(
    tracks: List<Track>,
    stats: Map<Long, PlayStatEntity>,
    trackMap: Map<Long, Track>,
): HomeSongSections {
    val playedSource = stats.values
        .asSequence()
        .filter { it.playCount > 0 && it.trackId in trackMap }
        .sortedByDescending { it.lastPlayedAt }
        .mapNotNull { trackMap[it.trackId] }
        .distinctBy { it.identityKey }

    val addedSource = tracks
        .asSequence()
        .sortedByDescending { it.dateAddedSec }
        .distinctBy { it.identityKey }

    val mostSource = stats.values
        .asSequence()
        .filter { it.playCount > 0 && it.trackId in trackMap }
        .sortedWith(compareByDescending<PlayStatEntity> { it.playCount }.thenByDescending { it.lastPlayedAt })
        .mapNotNull { trackMap[it.trackId] }
        .distinctBy { it.identityKey }

    val seen = HashSet<String>()
    fun takeUnique(source: Sequence<Track>): List<Track> =
        source.filter { seen.add(it.identityKey) }.take(HOME_SECTION_LIMIT).toList()

    val recentlyPlayed = takeUnique(playedSource)
    val recentlyAdded = takeUnique(addedSource)
    val mostPlayed = takeUnique(mostSource)
    return HomeSongSections(recentlyPlayed, recentlyAdded, mostPlayed)
}

@Composable
fun HomeScreen(
    vm: MusicViewModel,
    tracks: List<Track>,
    favoriteIds: Set<Long>,
    stats: Map<Long, PlayStatEntity>,
    playlists: List<PlaylistSummary>,
    trackMap: Map<Long, Track>,
    listState: LazyListState,
    bottomPadding: Dp,
    onOpenSearch: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenTrackMenu: (Track) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onRescan: () -> Unit,
) {
    val strings = LocalStrings.current
    val spacing = LocalAppSpacing.current
    val ds = LocalDesignSystem.current
    val scanState by vm.scanState.collectAsStateWithLifecycle()
    val currentTrack by vm.currentTrack.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val playingId = currentTrack?.id
    val isPlaying = playerState.isPlaying

    // One token bundle per logical screen; all of them use the same renderer.
    val recentTokens = ds.songListTokens("recently_played")
    val addedTokens = ds.songListTokens("recently_added")
    val mostTokens = ds.songListTokens("most_played")
    val favoritesTokens = ds.songListTokens("favorites")

    val songSections = remember(tracks, stats, trackMap) {
        buildHomeSongSections(tracks, stats, trackMap)
    }
    val recentlyPlayed = songSections.recentlyPlayed
    val recentlyAdded = songSections.recentlyAdded
    val mostPlayed = songSections.mostPlayed

    val albums = remember(tracks, strings.arabic) {
        tracks.groupBy { it.albumKey }
            .map { (key, list) ->
                val cover = list.maxByOrNull { it.dateModifiedSec } ?: list.first()
                AlbumGroup(
                    key = key,
                    album = trackAlbum(cover, strings),
                    artist = trackArtist(cover, strings),
                    cover = cover,
                    tracks = list.sortedWith(
                        compareBy<Track> { it.trackNumber.takeIf { n -> n > 0 } ?: Int.MAX_VALUE }
                            .thenBy { it.title.lowercase() },
                    ),
                    latestAdded = list.maxOf { it.dateAddedSec },
                )
            }
            .sortedByDescending { it.latestAdded }
            .take(15)
    }
    val artists = remember(tracks, strings.arabic) {
        tracks.groupBy { it.artist.ifBlank { strings.unknownArtist } }
            .map { (artist, list) ->
                ArtistGroup(
                    key = artist,
                    artist = artist,
                    cover = list.maxByOrNull { it.dateModifiedSec } ?: list.first(),
                    tracks = list,
                )
            }
            .sortedWith(compareByDescending<ArtistGroup> { it.tracks.size }.thenBy { it.artist.lowercase() })
            .take(15)
    }
    val favorites = remember(tracks, favoriteIds) {
        tracks.filter { it.id in favoriteIds }
            .sortedWith(compareByDescending<Track> { it.dateAddedSec }.thenBy { it.title.lowercase() })
            .take(HOME_SECTION_LIMIT)
    }

    // Remote Config controls section order and visibility.
    val orderedSections = ds.homeSections.filter { it.visible }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.statusBarsPadding()) {
            GlasmioTopBar(
                title = strings.home,
                actions = {
                    GlasmioIconButton(onClick = onOpenSearch) {
                        SfIcon("magnifyingglass", strings.search, size = ds.design.spacing.iconSize.dp)
                    }
                },
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = spacing.screenPadding,
                end = spacing.screenPadding,
                top = 4.dp,
                bottom = bottomPadding,
            ),
        ) {
            item(key = "welcome") {
                WelcomeHeader(tracks.size, strings)
            }
            if (tracks.isEmpty()) {
                item(key = "empty-library") {
                    GlasmioContentUnavailableView(
                        configuration = GlasmioContentUnavailableConfiguration.empty(
                            text = strings.noSongs,
                            secondaryText = strings.noSongsHint,
                            systemName = "music.note.list",
                        ).copy(
                            button = GlasmioContentUnavailableAction(
                                title = if (scanState.scanning) strings.scanning else strings.rescan,
                                onClick = onRescan,
                            ),
                        ),
                        modifier = Modifier.padding(top = 48.dp),
                    )
                }
                return@LazyColumn
            }

            orderedSections.forEach { section ->
                when (section.id) {
                    "recently_played" -> homeTrackSection(
                        keyPrefix = "recently-played",
                        title = strings.recentlyPlayed,
                        tracks = recentlyPlayed,
                        emptyTitle = strings.nothingPlayedYet,
                        emptyHint = strings.nothingPlayedHint,
                        emptySymbol = "clock",
                        tokens = recentTokens,
                        strings = strings,
                        playingId = playingId,
                        isPlaying = isPlaying,
                        favoriteIds = favoriteIds,
                        onPlay = onPlay,
                        onMenu = onOpenTrackMenu,
                    )
                    "recently_added" -> homeTrackSection(
                        keyPrefix = "recently-added",
                        title = strings.recentlyAdded,
                        tracks = recentlyAdded,
                        emptyTitle = strings.noMoreSongs,
                        emptyHint = strings.noSongsHint,
                        emptySymbol = "music.note.list",
                        tokens = addedTokens,
                        strings = strings,
                        playingId = playingId,
                        isPlaying = isPlaying,
                        favoriteIds = favoriteIds,
                        onPlay = onPlay,
                        onMenu = onOpenTrackMenu,
                    )
                    "most_played" -> homeTrackSection(
                        keyPrefix = "most-played",
                        title = strings.mostPlayed,
                        tracks = mostPlayed,
                        emptyTitle = strings.nothingPlayedYet,
                        emptyHint = strings.nothingPlayedHint,
                        emptySymbol = "chart.bar.fill",
                        tokens = mostTokens,
                        strings = strings,
                        playingId = playingId,
                        isPlaying = isPlaying,
                        favoriteIds = favoriteIds,
                        onPlay = onPlay,
                        onMenu = onOpenTrackMenu,
                    )
                    "albums" -> item(key = "albums") {
                        SectionHeader(title = strings.albums)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.gridGap),
                            contentPadding = PaddingValues(vertical = 2.dp),
                        ) {
                            items(albums, key = { "al-${it.key}" }) { group ->
                                AlbumCard(
                                    album = group.album,
                                    artist = group.artist,
                                    coverTrack = group.cover,
                                    trackCount = group.tracks.size,
                                    strings = strings,
                                    onClick = { onOpenAlbum(group.cover.album, group.cover.artist) },
                                )
                            }
                        }
                    }
                    "artists" -> item(key = "artists") {
                        SectionHeader(title = strings.artists)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.gridGap),
                            contentPadding = PaddingValues(vertical = 2.dp),
                        ) {
                            items(artists, key = { "ar-${it.key}" }) { group ->
                                ArtistCard(
                                    artist = group.artist,
                                    coverTrack = group.cover,
                                    trackCount = group.tracks.size,
                                    strings = strings,
                                    onClick = { onOpenArtist(group.cover.artist) },
                                )
                            }
                        }
                    }
                    "playlists" -> item(key = "playlists") {
                        SectionHeader(title = strings.playlistsTitle)
                        if (playlists.isEmpty()) {
                            HomeEmptyCard(strings.noPlaylists, strings.noPlaylistsHint, "music.note.list")
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(spacing.gridGap),
                                contentPadding = PaddingValues(vertical = 2.dp),
                            ) {
                                items(playlists.take(12), key = { "pl-home-${it.id}" }) { playlist ->
                                    val cover = playlist.trackIds.firstNotNullOfOrNull(trackMap::get)
                                    HomePlaylistCard(
                                        playlist = playlist,
                                        cover = cover,
                                        strings = strings,
                                        onClick = { onOpenPlaylist(playlist.id) },
                                    )
                                }
                            }
                        }
                    }
                    "favorites" -> homeTrackSection(
                        keyPrefix = "favorites",
                        title = strings.favorites,
                        tracks = favorites,
                        emptyTitle = strings.noFavorites,
                        emptyHint = strings.noFavoritesHint,
                        emptySymbol = "heart",
                        tokens = favoritesTokens,
                        strings = strings,
                        playingId = playingId,
                        isPlaying = isPlaying,
                        favoriteIds = favoriteIds,
                        onPlay = onPlay,
                        onMenu = onOpenTrackMenu,
                        onFavoriteToggle = { track -> vm.toggleFavorite(track.id) },
                    )
                }
            }

            item(key = "bottom-space") { Spacer(Modifier.height(spacing.sectionGap / 2)) }
        }
    }
}

/** A home song section that uses the shared renderer and its resolved style. */
private fun LazyListScope.homeTrackSection(
    keyPrefix: String,
    title: String,
    tracks: List<Track>,
    emptyTitle: String,
    emptyHint: String,
    emptySymbol: String,
    tokens: SongListTokens,
    strings: AppStrings,
    playingId: Long?,
    isPlaying: Boolean,
    favoriteIds: Set<Long>,
    onPlay: (List<Track>, Int) -> Unit,
    onMenu: (Track) -> Unit,
    onFavoriteToggle: ((Track) -> Unit)? = null,
) {
    item(key = "$keyPrefix-header") {
        SectionHeader(title = title)
        if (tracks.isEmpty()) {
            HomeEmptyCard(emptyTitle, emptyHint, emptySymbol)
        }
    }
    if (tracks.isNotEmpty()) {
        songList(
            tracks = tracks,
            tokens = tokens,
            strings = strings,
            keyPrefix = keyPrefix,
            currentId = playingId,
            isPlaying = isPlaying,
            onPlay = onPlay,
            favoriteIds = favoriteIds,
            onMenu = onMenu,
            onFavoriteToggle = onFavoriteToggle,
        )
        item(key = "$keyPrefix-space") { Spacer(Modifier.height(2.dp)) }
    }
}

@Composable
private fun WelcomeHeader(trackCount: Int, strings: AppStrings) {
    val colors = GlasmioTheme.colors
    val spacing = LocalAppSpacing.current
    val ds = LocalDesignSystem.current
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour in 5..11 -> strings.greetingMorning
        hour in 12..16 -> strings.greetingAfternoon
        else -> strings.greetingEvening
    }
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = spacing.compactGap)) {
        Text(
            text = greeting,
            style = IosTypography.headline,
            color = ds.colors.accent,
            textAlign = ds.homeAlignment,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = strings.homeTagline,
            style = IosTypography.title2.copy(fontWeight = FontWeight.Bold),
            color = colors.content,
            textAlign = ds.homeAlignment,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
        if (trackCount > 0) {
            Text(
                text = "${strings.appName} · ${strings.songs(trackCount)}",
                style = IosTypography.subheadline,
                color = colors.secondaryContent,
                textAlign = ds.homeAlignment,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun HomeEmptyCard(title: String, subtitle: String, symbol: String) {
    GlasmioGroupedList {
        GlasmioListRow(
            title = title,
            subtitle = subtitle,
            systemName = symbol,
            showTopSeparator = false,
        )
    }
}

@Composable
private fun HomePlaylistCard(
    playlist: PlaylistSummary,
    cover: Track?,
    strings: AppStrings,
    onClick: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val spacing = LocalAppSpacing.current
    val ds = LocalDesignSystem.current
    DesignCard(
        variant = ds.design.components.playlistItems,
        onClick = onClick,
        modifier = Modifier.width(148.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(spacing.cardPadding - 4.dp)) {
            TrackArtwork(
                track = cover,
                modifier = Modifier.fillMaxWidth().height(132.dp),
                bucket = 384,
                cornerRadius = ds.design.shapes.cardRadius.dp,
            )
            Spacer(Modifier.height(spacing.compactGap))
            Text(
                text = playlist.name,
                style = IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = strings.songs(playlist.trackIds.size),
                style = IosTypography.caption,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}
