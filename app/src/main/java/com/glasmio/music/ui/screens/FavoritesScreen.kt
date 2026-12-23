package com.glasmio.music.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glasmio.music.MusicViewModel
import com.glasmio.music.data.Track
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.ui.components.rememberSongListTokens
import com.glasmio.music.ui.components.songList
import com.glasmio.music.ui.theme.LocalAppSpacing
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioTopBar

@Composable
fun FavoritesScreen(
    vm: MusicViewModel,
    trackMap: Map<Long, Track>,
    favoriteIds: Set<Long>,
    listState: LazyListState,
    bottomPadding: Dp,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenTrackMenu: (Track) -> Unit,
) {
    val strings = LocalStrings.current
    val spacing = LocalAppSpacing.current
    val tokens = rememberSongListTokens("favorites")
    val favoriteRows by vm.repository.favorites.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentTrack by vm.currentTrack.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val tracks = remember(favoriteRows, trackMap) {
        favoriteRows.mapNotNull { row -> trackMap[row.trackId] }
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.statusBarsPadding()) {
            GlasmioTopBar(
                title = strings.favorites,
                actions = {
                    if (tracks.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        GlasmioIconButton(onClick = { onPlay(tracks, 0) }) {
                            SfIcon("play.fill", strings.favoritesPlayAll, size = 18.dp)
                        }
                    }
                },
            )
        }
        if (tracks.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlasmioContentUnavailableView(
                    configuration = GlasmioContentUnavailableConfiguration.empty(
                        text = strings.noFavorites,
                        secondaryText = strings.noFavoritesHint,
                        systemName = "heart",
                    ),
                )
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
                songList(
                    tracks = tracks,
                    tokens = tokens,
                    strings = strings,
                    keyPrefix = "favorites",
                    currentId = currentTrack?.id,
                    isPlaying = playerState.isPlaying,
                    onPlay = onPlay,
                    favoriteIds = favoriteIds,
                    onMenu = onOpenTrackMenu,
                    onFavoriteToggle = { track -> vm.toggleFavorite(track.id) },
                )
            }
        }
    }
}
