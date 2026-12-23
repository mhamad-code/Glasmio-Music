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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasmio.music.MusicViewModel
import com.glasmio.music.data.PlaylistSummary
import com.glasmio.music.data.Track
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.ui.components.TrackArtwork
import com.glasmio.music.ui.components.trackArtist
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableAction
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.ui.GlasmioActionSheetContent
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioAlertFieldGroup
import io.github.neoruaa.glasmio.ui.GlasmioAlertTextField
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioReorderableGroup
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun PlaylistsScreen(
    vm: MusicViewModel,
    playlists: List<PlaylistSummary>,
    trackMap: Map<Long, Track>,
    listState: LazyListState,
    bottomPadding: Dp,
    onOpenPlaylist: (Long) -> Unit,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val scope = rememberCoroutineScope()

    var showCreate by rememberSaveable { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<PlaylistSummary?>(null) }
    var actionsTarget by remember { mutableStateOf<PlaylistSummary?>(null) }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.statusBarsPadding()) {
            GlasmioTopBar(
                title = strings.playlistsTitle,
                actions = {
                    GlasmioIconButton(onClick = { showCreate = true }) {
                        SfIcon("plus", strings.newPlaylist, size = 20.dp)
                    }
                },
            )
        }
        if (playlists.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlasmioContentUnavailableView(
                    configuration = GlasmioContentUnavailableConfiguration.empty(
                        text = strings.noPlaylists,
                        secondaryText = strings.noPlaylistsHint,
                        systemName = "music.note.list",
                    ).copy(
                        button = GlasmioContentUnavailableAction(
                            title = strings.newPlaylist,
                            onClick = { showCreate = true },
                        ),
                    ),
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(playlists, key = { "playlist-tab-${it.id}" }) { playlist ->
                    PlaylistWideCard(
                        playlist = playlist,
                        cover = playlist.trackIds.firstNotNullOfOrNull(trackMap::get),
                        stringsCount = strings.songs(playlist.trackIds.size),
                        dateLabel = formatDate(playlist.updatedAt),
                        onClick = { onOpenPlaylist(playlist.id) },
                        onMenu = { actionsTarget = playlist },
                    )
                }
            }
        }
    }

    PlaylistNameDialog(
        visible = showCreate,
        title = strings.newPlaylist,
        initialName = "",
        confirmLabel = strings.create,
        onDismiss = { showCreate = false },
        onConfirm = { name ->
            showCreate = false
            scope.launch { vm.repository.createPlaylist(name) }
        },
    )

    val renaming = renameTarget
    PlaylistNameDialog(
        visible = renaming != null,
        title = strings.renamePlaylist,
        initialName = renaming?.name.orEmpty(),
        confirmLabel = strings.save,
        onDismiss = { renameTarget = null },
        onConfirm = { name ->
            val target = renaming
            renameTarget = null
            if (target != null) scope.launch { vm.repository.renamePlaylist(target.id, name) }
        },
    )

    val deleting = deleteTarget
    DeletePlaylistDialog(
        visible = deleting != null,
        onDismiss = { deleteTarget = null },
        onConfirm = {
            val target = deleting
            deleteTarget = null
            if (target != null) scope.launch { vm.repository.deletePlaylist(target.id) }
        },
    )

    val acting = actionsTarget
    PlaylistActionsSheet(
        visible = acting != null,
        onDismiss = { actionsTarget = null },
        onPlayAll = {
            val target = acting
            actionsTarget = null
            if (target != null) {
                val tracks = target.trackIds.mapNotNull(trackMap::get)
                if (tracks.isNotEmpty()) vm.playTracks(tracks, 0)
            }
        },
        onRename = {
            renameTarget = acting
            actionsTarget = null
        },
        onDelete = {
            deleteTarget = acting
            actionsTarget = null
        },
    )
}

@Composable
fun PlaylistDetailScreen(
    vm: MusicViewModel,
    playlistId: Long,
    playlists: List<PlaylistSummary>,
    trackMap: Map<Long, Track>,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val scope = rememberCoroutineScope()
    val playlist = playlists.firstOrNull { it.id == playlistId }
    if (playlist == null) {
        // The playlist was deleted or the database is still loading.
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.statusBarsPadding()) {
                GlasmioTopBar(
                    title = strings.playlistsTitle,
                    navigation = {
                        GlasmioIconButton(onClick = onBack) {
                            SfIcon("chevron.left", strings.back, mirrored = true, size = 20.dp)
                        }
                    },
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlasmioContentUnavailableView(
                    configuration = GlasmioContentUnavailableConfiguration.loading(),
                )
            }
        }
        return
    }
    val tracks = remember(playlist.trackIds, trackMap) {
        playlist.trackIds.mapNotNull(trackMap::get)
    }
    var reorderMode by rememberSaveable(playlistId) { mutableStateOf(false) }
    var renameDialog by remember { mutableStateOf(false) }
    var deleteDialog by remember { mutableStateOf(false) }
    var actionsSheet by remember { mutableStateOf(false) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.statusBarsPadding()) {
            GlasmioTopBar(
                title = playlist.name,
                navigation = {
                    GlasmioIconButton(onClick = onBack) {
                        SfIcon("chevron.left", strings.back, mirrored = true, size = 20.dp)
                    }
                },
                actions = {
                    if (tracks.isNotEmpty()) {
                        GlasmioIconButton(onClick = { reorderMode = !reorderMode }) {
                            SfIcon(
                                systemName = if (reorderMode) "checkmark" else "arrow.up.arrow.down",
                                contentDescription = if (reorderMode) strings.finishReorder else strings.reorder,
                                size = 19.dp,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    GlasmioIconButton(onClick = { actionsSheet = true }) {
                        SfIcon("ellipsis", strings.more, size = 20.dp)
                    }
                },
            )
        }

        if (reorderMode && tracks.isNotEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PlaylistHeader(
                    playlist = playlist,
                    tracks = tracks,
                    strings = strings,
                    onPlayAll = { onPlay(tracks, 0) },
                    compact = true,
                )
                Text(
                    text = strings.dragToReorder,
                    style = IosTypography.subheadline,
                    color = colors.secondaryContent,
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
                )
                GlasmioReorderableGroup(
                    items = tracks,
                    onReorder = { reordered ->
                        scope.launch { vm.repository.reorderPlaylist(playlistId, reordered.map { it.id }) }
                    },
                    dragHandleContentDescription = strings.reorder,
                    moveUpLabel = strings.ascending,
                    moveDownLabel = strings.descending,
                    modifier = Modifier.fillMaxWidth(),
                ) { track ->
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrackArtwork(
                            track = track,
                            modifier = Modifier.size(40.dp),
                            bucket = 160,
                            cornerRadius = 9.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = trackArtist(track, strings),
                                style = IosTypography.caption,
                                color = colors.secondaryContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(bottomPadding))
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
            ) {
                item(key = "playlist-header-$playlistId") {
                    PlaylistHeader(
                        playlist = playlist,
                        tracks = tracks,
                        strings = strings,
                        onPlayAll = { onPlay(tracks, 0) },
                    )
                }
                if (tracks.isEmpty()) {
                    item(key = "playlist-empty") {
                        GlasmioContentUnavailableView(
                            configuration = GlasmioContentUnavailableConfiguration.empty(
                                text = strings.playlistEmpty,
                                secondaryText = strings.playlistEmptyHint,
                                systemName = "music.note.list",
                            ),
                            modifier = Modifier.padding(top = 24.dp),
                        )
                    }
                } else {
                    val chunks = tracks.withIndex().toList().chunked(20)
                    items(chunks, key = { chunk -> "plt-${chunk.first().value.id}-${chunk.first().index}" }) { chunk ->
                        GlasmioGroupedList {
                            chunk.forEachIndexed { position, indexed ->
                                val track = indexed.value
                                GlasmioListRow(
                                    title = track.title,
                                    subtitle = "${trackArtist(track, strings)} · ${indexed.index + 1}",
                                    leading = {
                                        TrackArtwork(
                                            track = track,
                                            modifier = Modifier.size(44.dp),
                                            bucket = 160,
                                            cornerRadius = 10.dp,
                                        )
                                    },
                                    trailing = {
                                        GlasmioIconButton(
                                            onClick = {
                                                scope.launch {
                                                    vm.repository.removeFromPlaylist(playlistId, track.id)
                                                }
                                            },
                                            size = 36.dp,
                                        ) {
                                            SfIcon(
                                                systemName = "minus.circle",
                                                contentDescription = strings.removeFromPlaylist,
                                                size = 19.dp,
                                            )
                                        }
                                    },
                                    onClick = { onPlay(tracks, indexed.index) },
                                    showTopSeparator = position != 0,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    PlaylistNameDialog(
        visible = renameDialog,
        title = strings.renamePlaylist,
        initialName = playlist.name,
        confirmLabel = strings.save,
        onDismiss = { renameDialog = false },
        onConfirm = { name ->
            renameDialog = false
            scope.launch { vm.repository.renamePlaylist(playlistId, name) }
        },
    )

    DeletePlaylistDialog(
        visible = deleteDialog,
        onDismiss = { deleteDialog = false },
        onConfirm = {
            deleteDialog = false
            scope.launch {
                vm.repository.deletePlaylist(playlistId)
                onBack()
            }
        },
    )

    PlaylistActionsSheet(
        visible = actionsSheet,
        onDismiss = { actionsSheet = false },
        onPlayAll = {
            actionsSheet = false
            if (tracks.isNotEmpty()) onPlay(tracks, 0)
        },
        onRename = {
            actionsSheet = false
            renameDialog = true
        },
        onDelete = {
            actionsSheet = false
            deleteDialog = true
        },
    )
}

@Composable
private fun PlaylistHeader(
    playlist: PlaylistSummary,
    tracks: List<Track>,
    strings: com.glasmio.music.ui.AppStrings,
    onPlayAll: () -> Unit,
    compact: Boolean = false,
) {
    val colors = GlasmioTheme.colors
    val totalMs = remember(tracks) { tracks.sumOf { it.durationMs } }
    Column(
        Modifier.fillMaxWidth().padding(top = if (compact) 8.dp else 12.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TrackArtwork(
            track = tracks.firstOrNull(),
            modifier = Modifier.size(if (compact) 128.dp else 172.dp),
            bucket = 768,
            cornerRadius = if (compact) 24.dp else 28.dp,
            contentDescription = strings.playlistCover,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = playlist.name,
            style = IosTypography.title2.copy(fontWeight = FontWeight.Bold),
            color = colors.content,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${strings.songs(tracks.size)} · ${com.glasmio.music.ui.formatTime(totalMs)}",
            style = IosTypography.subheadline,
            color = colors.secondaryContent,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp),
        )
        if (tracks.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            GlasmioButton(
                onClick = onPlayAll,
                emphasis = GlassEmphasis.Prominent,
                size = GlasmioButtonSize.Medium,
            ) {
                SfIcon("play.fill", null, size = 14.dp, tint = colors.content)
                Spacer(Modifier.width(6.dp))
                Text(strings.playAll, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PlaylistWideCard(
    playlist: PlaylistSummary,
    cover: Track?,
    stringsCount: String,
    dateLabel: String,
    onClick: () -> Unit,
    onMenu: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    GlasmioCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtwork(
                track = cover,
                modifier = Modifier.size(76.dp),
                bucket = 252,
                cornerRadius = 16.dp,
                contentDescription = null,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = IosTypography.headline.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$stringsCount · $dateLabel",
                    style = IosTypography.subheadline,
                    color = colors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            GlasmioIconButton(onClick = onMenu, size = 36.dp) {
                SfIcon("ellipsis", LocalStrings.current.more, size = 18.dp)
            }
        }
    }
}

@Composable
fun PlaylistNameDialog(
    visible: Boolean,
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val strings = LocalStrings.current
    var name by remember(visible, initialName) { mutableStateOf(TextFieldValue(initialName)) }
    GlasmioAlertDialog(
        onDismissRequest = onDismiss,
        visible = visible,
        title = title,
        buttons = listOf(
            GlasmioAlertButtonSpec(
                label = strings.cancel,
                onClick = onDismiss,
                role = GlasmioAlertButtonRole.Cancel,
            ),
            GlasmioAlertButtonSpec(
                label = confirmLabel,
                onClick = { if (name.text.isNotBlank()) onConfirm(name.text.trim()) },
                enabled = name.text.isNotBlank(),
            ),
        ),
    ) {
        GlasmioAlertFieldGroup {
            GlasmioAlertTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = strings.playlistName,
            )
        }
    }
}

@Composable
private fun DeletePlaylistDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val strings = LocalStrings.current
    GlasmioAlertDialog(
        onDismissRequest = onDismiss,
        visible = visible,
        title = strings.deletePlaylist,
        message = strings.deletePlaylistBody,
        buttons = listOf(
            GlasmioAlertButtonSpec(
                label = strings.cancel,
                onClick = onDismiss,
                role = GlasmioAlertButtonRole.Cancel,
            ),
            GlasmioAlertButtonSpec(
                label = strings.delete,
                onClick = onConfirm,
                role = GlasmioAlertButtonRole.Destructive,
            ),
        ),
    )
}

@Composable
private fun PlaylistActionsSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onPlayAll: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = LocalStrings.current
    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        visible = visible,
        fitContent = true,
    ) {
        GlasmioActionSheetContent(title = strings.playlistsTitle) {
            GlasmioListRow(
                title = strings.playAll,
                systemName = "play.fill",
                showTopSeparator = false,
                onClick = onPlayAll,
            )
            GlasmioListRow(
                title = strings.rename,
                systemName = "pencil",
                onClick = onRename,
            )
            GlasmioListRow(
                title = strings.delete,
                systemName = "trash",
                titleColor = GlasmioTheme.colors.destructive,
                onClick = onDelete,
            )
        }
    }
}

private fun formatDate(timestamp: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(timestamp))
