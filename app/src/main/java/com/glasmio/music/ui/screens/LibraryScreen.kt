package com.glasmio.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glasmio.music.MusicViewModel
import com.glasmio.music.data.PlayStatEntity
import com.glasmio.music.data.SongDisplaySize
import com.glasmio.music.data.SortField
import com.glasmio.music.data.Track
import com.glasmio.music.ui.AppStrings
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.ui.components.AlbumCard
import com.glasmio.music.ui.components.SongListItem
import com.glasmio.music.ui.components.TrackArtwork
import com.glasmio.music.ui.components.TrackCard
import com.glasmio.music.ui.components.folderLabel
import com.glasmio.music.ui.components.trackAlbum
import com.glasmio.music.ui.components.trackArtist
import com.glasmio.music.ui.components.trackGenre
import com.glasmio.music.ui.theme.LocalAppSpacing
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.ui.GlasmioActionSheetContent
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import io.github.neoruaa.glasmio.glass.GlassEmphasis

enum class LibraryCategory { AllSongs, Albums, Artists, Folders, Genres, RecentlyAdded, MostPlayed }
enum class FilterKind { Album, Artist, Folder, Genre }

data class LibraryRequest(
    val filterKind: FilterKind? = null,
    val filterValue: String? = null,
    val filterSecondary: String? = null,
)

private data class AlbumListGroup(
    val key: String,
    val rawAlbum: String,
    val rawArtist: String,
    val album: String,
    val artist: String,
    val cover: Track,
    val count: Int,
)

private data class ArtistListGroup(
    val rawArtist: String,
    val artist: String,
    val cover: Track,
    val count: Int,
)

private data class FolderListGroup(val path: String, val count: Int)
private data class GenreListGroup(val rawGenre: String, val genre: String, val count: Int)

private data class RowGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    val cover: Track?,
    val leadingCircle: Boolean = false,
    val symbol: String? = null,
    val onClick: () -> Unit,
)

@Composable
fun LibraryScreen(
    vm: MusicViewModel,
    tracks: List<Track>,
    favoriteIds: Set<Long>,
    stats: Map<Long, PlayStatEntity>,
    listState: LazyListState,
    gridState: LazyGridState,
    request: LibraryRequest?,
    onRequestConsumed: () -> Unit,
    bottomPadding: Dp,
    onOpenSearch: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenTrackMenu: (Track) -> Unit,
    onRescan: () -> Unit,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val spacing = LocalAppSpacing.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val sizeMode = settings.songDisplaySize
    val grid = sizeMode == SongDisplaySize.Large

    var categoryName by rememberSaveable { mutableStateOf(LibraryCategory.AllSongs.name) }
    var filterKindName by rememberSaveable { mutableStateOf<String?>(null) }
    var filterValue by rememberSaveable { mutableStateOf<String?>(null) }
    var filterSecondary by rememberSaveable { mutableStateOf<String?>(null) }
    var sortName by rememberSaveable { mutableStateOf(SortField.Name.name) }
    var ascending by rememberSaveable { mutableStateOf(true) }
    var query by rememberSaveable { mutableStateOf("") }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }

    val category = LibraryCategory.valueOf(categoryName)
    val filterKind = filterKindName?.let { runCatching { FilterKind.valueOf(it) }.getOrNull() }
    val sortField = SortField.valueOf(sortName)
    val scanState by vm.scanState.collectAsStateWithLifecycle()

    LaunchedEffect(request) {
        if (request != null) {
            if (request.filterKind != null) {
                categoryName = LibraryCategory.AllSongs.name
                filterKindName = request.filterKind.name
                filterValue = request.filterValue
                filterSecondary = request.filterSecondary
                query = ""
            }
            onRequestConsumed()
        }
    }

    fun clearFilter() {
        filterKindName = null
        filterValue = null
        filterSecondary = null
    }

    val sortLabel = when (sortField) {
        SortField.Name -> strings.sortName
        SortField.Artist -> strings.sortArtist
        SortField.Duration -> strings.sortDuration
        SortField.DateAdded -> strings.sortDateAdded
    }

    val filterActive = filterKind != null
    val trackList: List<Track>? = remember(tracks, stats, category, filterKind, filterValue, filterSecondary, sortField, ascending, query, strings.arabic) {
        val base = if (filterActive) {
            tracks.filter { matchesFilter(it, filterKind, filterValue, filterSecondary) }
        } else {
            when (category) {
                LibraryCategory.RecentlyAdded -> tracks.sortedByDescending { it.dateAddedSec }
                LibraryCategory.MostPlayed -> {
                    val byId = tracks.associateBy(Track::id)
                    stats.values
                        .filter { it.playCount > 0 }
                        .sortedWith(compareByDescending<PlayStatEntity> { it.playCount }.thenByDescending { it.lastPlayedAt })
                        .mapNotNull { stat -> byId[stat.trackId] }
                }
                else -> tracks
            }
        }
        when {
            filterActive -> sortTracks(base, sortField, ascending, strings)
            category == LibraryCategory.AllSongs -> sortTracks(base, sortField, ascending, strings)
            else -> base
        }.let { list -> filterByQuery(list, query, strings) }
    }

    val albums = remember(tracks, query, strings.arabic) {
        val needle = query.trim()
        tracks.groupBy { it.albumKey }
            .map { (key, list) ->
                val cover = list.maxByOrNull { it.dateModifiedSec } ?: list.first()
                val album = trackAlbum(cover, strings)
                val artist = trackArtist(cover, strings)
                AlbumListGroup(
                    key = key,
                    rawAlbum = cover.album,
                    rawArtist = cover.artist,
                    album = album,
                    artist = artist,
                    cover = cover,
                    count = list.size,
                )
            }
            .filter { needle.isBlank() || it.album.contains(needle, true) || it.artist.contains(needle, true) }
            .sortedWith(compareBy<AlbumListGroup> { it.album.lowercase() }.thenBy { it.artist.lowercase() })
    }

    val artists = remember(tracks, query, strings.arabic) {
        val needle = query.trim()
        tracks.groupBy { it.artist }
            .map { (rawArtist, list) ->
                val cover = list.maxByOrNull { it.dateModifiedSec } ?: list.first()
                val name = rawArtist.ifBlank { strings.unknownArtist }
                ArtistListGroup(rawArtist, name, cover, list.size)
            }
            .filter { needle.isBlank() || it.artist.contains(needle, true) }
            .sortedBy { it.artist.lowercase() }
    }

    val folders = remember(tracks, query, strings.arabic) {
        val needle = query.trim()
        tracks.groupBy { it.folder }
            .map { (path, list) -> FolderListGroup(path, list.size) }
            .filter { needle.isBlank() || folderLabel(it.path, strings).contains(needle, true) }
            .sortedBy { folderLabel(it.path, strings).lowercase() }
    }

    val genres = remember(tracks, query, strings.arabic) {
        val needle = query.trim()
        val counts = LinkedHashMap<String, Int>()
        tracks.forEach { track ->
            val names = genreParts(track.genre).ifEmpty { listOf("") }
            names.forEach { raw -> counts[raw] = (counts[raw] ?: 0) + 1 }
        }
        counts.map { (raw, count) ->
            GenreListGroup(raw, raw.ifBlank { strings.unknownGenre }, count)
        }.filter { needle.isBlank() || it.genre.contains(needle, true) }
            .sortedBy { it.genre.lowercase() }
    }

    val sortEnabled = filterActive || category == LibraryCategory.AllSongs

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.statusBarsPadding()) {
            GlasmioTopBar(
                title = strings.library,
                actions = {
                    GlasmioIconButton(onClick = onOpenSearch) {
                        SfIcon("magnifyingglass", strings.search, size = 20.dp)
                    }
                },
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = spacing.screenPadding, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.buttonGap),
        ) {
            items(LibraryCategory.entries, key = { it.name }) { item ->
                GlasmioButton(
                    onClick = {
                        categoryName = item.name
                        clearFilter()
                    },
                    size = GlasmioButtonSize.Small,
                    emphasis = if (!filterActive && category == item) GlassEmphasis.Prominent else GlassEmphasis.Regular,
                ) {
                    Text(categoryLabel(item, strings), maxLines = 1)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenPadding, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlasmioTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                placeholder = strings.searchLibrary,
                trailing = if (query.isNotEmpty()) {
                    {
                        GlasmioIconButton(onClick = { query = "" }, size = 32.dp) {
                            SfIcon("xmark.circle.fill", strings.close, size = 16.dp)
                        }
                    }
                } else null,
            )
            Spacer(Modifier.width(spacing.buttonGap))
            GlasmioButton(
                onClick = { showSortSheet = true },
                enabled = sortEnabled,
                size = GlasmioButtonSize.Small,
            ) {
                SfIcon("arrow.up.arrow.down", null, size = 13.dp)
                Text("$sortLabel ${if (ascending) "↑" else "↓"}", maxLines = 1)
            }
        }

        if (filterActive) {
            FilterHeader(
                title = filterTitle(strings, filterKind, filterValue, filterSecondary, tracks),
                count = trackList?.size ?: 0,
                clearLabel = strings.clearFilter,
                onClear = { clearFilter() },
            )
        }

        when {
            tracks.isEmpty() -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlasmioContentUnavailableView(
                        configuration = GlasmioContentUnavailableConfiguration.empty(
                            text = strings.noSongs,
                            secondaryText = strings.noSongsHint,
                            systemName = "music.note.list",
                        ).copy(
                            button = io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableAction(
                                title = if (scanState.scanning) strings.scanning else strings.rescan,
                                onClick = onRescan,
                            ),
                        ),
                    )
                }
            }

            trackList != null -> {
                if (trackList.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        GlasmioContentUnavailableView(
                            configuration = GlasmioContentUnavailableConfiguration.search(
                                text = strings.noResultsInFilter,
                                secondaryText = strings.searchNoResultsHint,
                            ),
                        )
                    }
                } else if (grid) {
                    // Large: exactly two cards per row.
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        state = gridState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = spacing.screenPadding,
                            end = spacing.screenPadding,
                            top = spacing.compactGap,
                            bottom = bottomPadding,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(spacing.gridGap),
                        verticalArrangement = Arrangement.spacedBy(spacing.gridGap),
                    ) {
                        gridItemsIndexed(trackList, key = { _, item -> "lib-g-${item.identityKey}" }) { index, track ->
                            TrackCard(
                                track = track,
                                strings = strings,
                                onPlay = { onPlay(trackList, index) },
                                modifier = Modifier.fillMaxWidth(),
                                cardWidth = null,
                                large = true,
                                onMenu = { onOpenTrackMenu(track) },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = spacing.screenPadding,
                            end = spacing.screenPadding,
                            top = spacing.compactGap,
                            bottom = bottomPadding,
                        ),
                    ) {
                        itemsIndexed(
                            items = trackList,
                            key = { _, item -> "lib-${category.name}-${item.identityKey}" },
                        ) { index, track ->
                            SongListItem(
                                track = track,
                                strings = strings,
                                size = sizeMode,
                                onPlay = { onPlay(trackList, index) },
                                onMenu = { onOpenTrackMenu(track) },
                            )
                            if (index != trackList.lastIndex) {
                                Spacer(Modifier.height(spacing.gridGap))
                            }
                        }
                    }
                }
            }

            category == LibraryCategory.Albums -> {
                if (albums.isEmpty()) {
                    EmptyGroupBox(strings)
                } else if (grid) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        state = gridState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = spacing.screenPadding,
                            end = spacing.screenPadding,
                            top = spacing.compactGap,
                            bottom = bottomPadding,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(spacing.gridGap),
                        verticalArrangement = Arrangement.spacedBy(spacing.gridGap),
                    ) {
                        gridItems(albums, key = { "lib-alb-${it.key}" }) { group ->
                            AlbumCard(
                                album = group.album,
                                artist = group.artist,
                                coverTrack = group.cover,
                                trackCount = group.count,
                                strings = strings,
                                onClick = {
                                    filterKindName = FilterKind.Album.name
                                    filterValue = group.rawAlbum
                                    filterSecondary = group.rawArtist
                                },
                                modifier = Modifier.fillMaxWidth(),
                                cardWidth = null,
                            )
                        }
                    }
                } else {
                    val rows = albums.map {
                        RowGroup(
                            key = it.key,
                            title = it.album,
                            subtitle = "${it.artist} · ${strings.songs(it.count)}",
                            cover = it.cover,
                            onClick = {
                                filterKindName = FilterKind.Album.name
                                filterValue = it.rawAlbum
                                filterSecondary = it.rawArtist
                            },
                        )
                    }
                    GroupRowsList(rows, listState, bottomPadding)
                }
            }

            category == LibraryCategory.Artists -> {
                if (artists.isEmpty()) {
                    EmptyGroupBox(strings)
                } else {
                    val rows = artists.map {
                        RowGroup(
                            key = it.rawArtist,
                            title = it.artist,
                            subtitle = strings.songs(it.count),
                            cover = it.cover,
                            leadingCircle = true,
                            onClick = {
                                filterKindName = FilterKind.Artist.name
                                filterValue = it.rawArtist
                                filterSecondary = null
                            },
                        )
                    }
                    GroupRowsList(rows, listState, bottomPadding)
                }
            }

            category == LibraryCategory.Folders -> {
                if (folders.isEmpty()) {
                    EmptyGroupBox(strings)
                } else {
                    val rows = folders.map {
                        RowGroup(
                            key = it.path,
                            title = folderLabel(it.path, strings),
                            subtitle = strings.songs(it.count),
                            cover = null,
                            symbol = "folder.fill",
                            onClick = {
                                filterKindName = FilterKind.Folder.name
                                filterValue = it.path
                                filterSecondary = null
                            },
                        )
                    }
                    GroupRowsList(rows, listState, bottomPadding)
                }
            }

            category == LibraryCategory.Genres -> {
                if (genres.isEmpty()) {
                    EmptyGroupBox(strings)
                } else {
                    val rows = genres.map {
                        RowGroup(
                            key = it.rawGenre.ifBlank { "__unknown__" },
                            title = it.genre,
                            subtitle = strings.songs(it.count),
                            cover = null,
                            symbol = "guitars",
                            onClick = {
                                filterKindName = FilterKind.Genre.name
                                filterValue = it.rawGenre
                                filterSecondary = null
                            },
                        )
                    }
                    GroupRowsList(rows, listState, bottomPadding)
                }
            }

            else -> EmptyGroupBox(strings)
        }
    }

    GlasmioBottomSheet(
        onDismissRequest = { showSortSheet = false },
        visible = showSortSheet,
        fitContent = true,
    ) {
        GlasmioActionSheetContent(title = strings.sortBy) {
            val options = listOf(
                SortField.Name to strings.sortName,
                SortField.Artist to strings.sortArtist,
                SortField.Duration to strings.sortDuration,
                SortField.DateAdded to strings.sortDateAdded,
            )
            options.forEachIndexed { index, (field, label) ->
                GlasmioListRow(
                    title = label,
                    systemName = if (sortField == field) "checkmark" else null,
                    showTopSeparator = index != 0,
                    onClick = {
                        sortName = field.name
                        showSortSheet = false
                    },
                    trailing = if (sortField == field) {
                        { Text("↑", color = colors.accent, style = IosTypography.subheadline) }
                    } else null,
                )
            }
            GlasmioListRow(
                title = if (ascending) strings.ascending else strings.descending,
                systemName = "arrow.up.arrow.down",
                onClick = {
                    ascending = !ascending
                    showSortSheet = false
                },
            )
        }
    }
}

@Composable
private fun FilterHeader(title: String, count: Int, clearLabel: String, onClear: () -> Unit) {
    val colors = GlasmioTheme.colors
    GlasmioGroupedList(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
        GlasmioListRow(
            title = title,
            subtitle = "${count.coerceAtLeast(0)}",
            systemName = "line.3.horizontal.decrease.circle.fill",
            showTopSeparator = false,
            trailing = {
                GlasmioButton(onClick = onClear, size = GlasmioButtonSize.Small) {
                    Text(clearLabel, maxLines = 1)
                }
            },
        )
    }
}

@Composable
private fun EmptyGroupBox(strings: AppStrings) {
    Box(Modifier.fillMaxWidth().padding(top = 72.dp), contentAlignment = Alignment.Center) {
        GlasmioContentUnavailableView(
            configuration = GlasmioContentUnavailableConfiguration.search(
                text = strings.noResultsInFilter,
                secondaryText = strings.searchNoResultsHint,
            ),
        )
    }
}

@Composable
private fun ColumnScope.GroupRowsList(
    rows: List<RowGroup>,
    listState: LazyListState,
    bottomPadding: Dp,
) {
    val spacing = LocalAppSpacing.current
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentPadding = PaddingValues(
            start = spacing.screenPadding,
            end = spacing.screenPadding,
            top = spacing.compactGap,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.gridGap),
    ) {
        val chunks = rows.chunked(25)
        items(chunks, key = { chunk -> "grp-${chunk.first().key.hashCode()}-${chunks.indexOf(chunk)}" }) { chunk ->
            GlasmioGroupedList {
                chunk.forEachIndexed { position, row ->
                    GlasmioListRow(
                        title = row.title,
                        subtitle = row.subtitle,
                        leading = row.cover?.let { cover ->
                            {
                                TrackArtwork(
                                    track = cover,
                                    modifier = Modifier.size(44.dp),
                                    bucket = 160,
                                    shape = if (row.leadingCircle) CircleShape else com.kyant.capsule.ContinuousRoundedRectangle(10.dp),
                                )
                            }
                        },
                        systemName = row.symbol,
                        onClick = row.onClick,
                        showTopSeparator = position != 0,
                    )
                }
            }
        }
    }
}

private fun categoryLabel(category: LibraryCategory, strings: AppStrings): String = when (category) {
    LibraryCategory.AllSongs -> strings.allSongs
    LibraryCategory.Albums -> strings.albums
    LibraryCategory.Artists -> strings.artists
    LibraryCategory.Folders -> strings.folders
    LibraryCategory.Genres -> strings.genres
    LibraryCategory.RecentlyAdded -> strings.recentlyAdded
    LibraryCategory.MostPlayed -> strings.mostPlayed
}

private fun genreParts(raw: String): List<String> =
    raw.split(" / ").map { it.trim() }.filter { it.isNotBlank() }

private fun matchesFilter(
    track: Track,
    kind: FilterKind,
    value: String?,
    secondary: String?,
): Boolean = when (kind) {
    FilterKind.Album -> track.album == value.orEmpty() &&
        (secondary == null || track.artist == secondary)
    FilterKind.Artist -> track.artist == value.orEmpty()
    FilterKind.Folder -> track.folder == value.orEmpty()
    FilterKind.Genre -> {
        val wanted = value.orEmpty()
        if (wanted.isBlank()) track.genre.isBlank() else genreParts(track.genre).any { it == wanted }
    }
}

private fun filterByQuery(tracks: List<Track>, query: String, strings: AppStrings): List<Track> {
    val needle = query.trim()
    if (needle.isBlank()) return tracks
    return tracks.filter { track ->
        track.title.contains(needle, true) ||
            trackArtist(track, strings).contains(needle, true) ||
            trackAlbum(track, strings).contains(needle, true) ||
            trackGenre(track, strings).contains(needle, true) ||
            folderLabel(track.folder, strings).contains(needle, true)
    }
}

private fun filterTitle(
    strings: AppStrings,
    kind: FilterKind?,
    value: String?,
    secondary: String?,
    tracks: List<Track>,
): String = when (kind) {
    FilterKind.Album -> {
        val album = value.orEmpty().ifBlank { strings.unknownAlbum }
        val artist = secondary.orEmpty().ifBlank { strings.unknownArtist }
        "${strings.albumFilter} · $album — $artist"
    }
    FilterKind.Artist -> "${strings.artistFilter} · ${value.orEmpty().ifBlank { strings.unknownArtist }}"
    FilterKind.Folder -> "${strings.folderFilter} · ${folderLabel(value.orEmpty(), strings)}"
    FilterKind.Genre -> "${strings.genreFilter} · ${value.orEmpty().ifBlank { strings.unknownGenre }}"
    null -> strings.allSongs
}

private fun sortTracks(
    tracks: List<Track>,
    field: SortField,
    ascending: Boolean,
    strings: AppStrings,
): List<Track> {
    val comparator: Comparator<Track> = when (field) {
        SortField.Name -> compareBy<Track> { it.title.lowercase() }.thenBy { it.artist.lowercase() }
        SortField.Artist -> compareBy<Track> { trackArtist(it, strings).lowercase() }.thenBy { it.title.lowercase() }
        SortField.Duration -> compareBy<Track> { it.durationMs }.thenBy { it.title.lowercase() }
        SortField.DateAdded -> compareBy<Track> { it.dateAddedSec }.thenBy { it.title.lowercase() }
    }
    return tracks.sortedWith(if (ascending) comparator else comparator.reversed())
}
