package com.glasmio.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasmio.music.data.Track
import com.glasmio.music.design.SongDisplayStyle
import com.glasmio.music.design.SongInfoLine
import com.glasmio.music.ui.AppStrings
import com.glasmio.music.ui.formatTime
import com.glasmio.music.ui.theme.LocalAppSpacing
import com.glasmio.music.ui.theme.LocalDesignSystem
import com.glasmio.music.ui.theme.rememberTrackArtwork
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioIconButton

/**
 * One shared song renderer for every screen (Home, Library, Albums, Playlists,
 * Favorites, Search, Recently Played/Added, Most Played).
 *
 * Variants:
 *  - compact_list (default): Lark-style rows directly on the page background.
 *    No boxes, no heavy separators. Cover at the logical start (right in RTL),
 *    title + artist beside it, optional secondary metadata, current track in
 *    the theme accent with a playing badge.
 *  - card_list: the previous Glasmio glass card row (kept for compatibility).
 *  - grid: glass cards in N columns (default 2) with square artwork.
 *  - large_list: roomy rows with a larger cover and more metadata.
 *
 * Every value (cover size, row height, spacing, colors, info order, visibility,
 * background, border, grid columns, font sizes) comes from the resolved design
 * system, so Remote Config changes it without a new APK.
 */
@Composable
fun SongRow(
    track: Track,
    index: Int,
    style: SongDisplayStyle,
    strings: AppStrings,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    favorite: Boolean = false,
    onMenu: (() -> Unit)? = null,
    onFavoriteToggle: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    when (style) {
        SongDisplayStyle.Grid -> SongGridCard(
            track = track,
            style = style,
            strings = strings,
            isCurrent = isCurrent,
            isPlaying = isPlaying,
            onPlay = onPlay,
            onMenu = onMenu,
            onFavoriteToggle = onFavoriteToggle,
            modifier = modifier,
        )
        SongDisplayStyle.CardList -> SongCardListRow(
            track = track,
            style = style,
            strings = strings,
            isCurrent = isCurrent,
            isPlaying = isPlaying,
            favorite = favorite,
            onPlay = onPlay,
            onMenu = onMenu,
            onFavoriteToggle = onFavoriteToggle,
            modifier = modifier,
        )
        SongDisplayStyle.CompactList, SongDisplayStyle.LargeList -> SongLarkRow(
            track = track,
            index = index,
            style = style,
            strings = strings,
            isCurrent = isCurrent,
            isPlaying = isPlaying,
            favorite = favorite,
            onPlay = onPlay,
            onMenu = onMenu,
            onFavoriteToggle = onFavoriteToggle,
            onRemove = onRemove,
            modifier = modifier,
        )
    }
}

/** Token bundle resolved once per screen from the design system. */
data class SongListTokens(
    val style: SongDisplayStyle,
    val gridColumns: Int,
    val gridGap: Dp,
    val rowSpacing: Dp,
)

/** Resolves tokens for one screen without composition (usable before LazyColumn). */
fun com.glasmio.music.ui.theme.ResolvedDesignSystem.songListTokens(screen: String): SongListTokens = SongListTokens(
    style = songStyleFor(screen),
    gridColumns = songDisplay.appearance.gridColumns.coerceIn(1, 4),
    gridGap = design.spacing.itemSpacing.coerceIn(0, 32).dp,
    rowSpacing = songDisplay.appearance.rowSpacing.coerceIn(0, 40).dp,
)

/** Resolves the user/remote style for [screen] once, in composition. */
@Composable
fun rememberSongListTokens(screen: String): SongListTokens = LocalDesignSystem.current.songListTokens(screen)

/** Emits the whole song list with the shared renderer and the resolved tokens. */
fun LazyListScope.songList(
    tracks: List<Track>,
    tokens: SongListTokens,
    strings: AppStrings,
    keyPrefix: String,
    currentId: Long?,
    isPlaying: Boolean,
    onPlay: (List<Track>, Int) -> Unit,
    favoriteIds: Set<Long> = emptySet(),
    onMenu: ((Track) -> Unit)? = null,
    onFavoriteToggle: ((Track) -> Unit)? = null,
    onRemove: ((Track) -> Unit)? = null,
    indexOffset: Int = 0,
) {
    val style = tokens.style
    if (style == SongDisplayStyle.Grid) {
        val columns = tokens.gridColumns
        val rows = tracks.withIndex().toList().chunked(columns)
        itemsIndexed(
            items = rows,
            key = { rowIndex, row -> "$keyPrefix-g-${row.first().index}-${row.first().value.id}-$rowIndex" },
        ) { _, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tokens.gridGap),
            ) {
                row.forEach { indexed ->
                    val track = indexed.value
                    SongRow(
                        track = track,
                        index = indexed.index + indexOffset,
                        style = style,
                        strings = strings,
                        isCurrent = track.id == currentId,
                        isPlaying = isPlaying,
                        favorite = track.id in favoriteIds,
                        onPlay = { onPlay(tracks, indexed.index) },
                        onMenu = onMenu?.let { menu -> { menu(track) } },
                        onFavoriteToggle = onFavoriteToggle?.let { toggle -> { toggle(track) } },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(tokens.gridGap))
        }
        return
    }

    itemsIndexed(
        items = tracks,
        key = { index, track -> "$keyPrefix-${track.identityKey}-$index" },
    ) { index, track ->
        SongRow(
            track = track,
            index = index + indexOffset,
            style = style,
            strings = strings,
            isCurrent = track.id == currentId,
            isPlaying = isPlaying,
            favorite = track.id in favoriteIds,
            onPlay = { onPlay(tracks, index) },
            onMenu = onMenu?.let { menu -> { menu(track) } },
            onFavoriteToggle = onFavoriteToggle?.let { toggle -> { toggle(track) } },
            onRemove = onRemove?.let { remove -> { remove(track) } },
        )
        if (index != tracks.lastIndex) {
            Spacer(Modifier.height(tokens.rowSpacing))
        }
    }
}

/** Lark-style transparent row (compact_list and large_list). */
@Composable
private fun SongLarkRow(
    track: Track,
    index: Int,
    style: SongDisplayStyle,
    strings: AppStrings,
    isCurrent: Boolean,
    isPlaying: Boolean,
    favorite: Boolean,
    onPlay: () -> Unit,
    onMenu: (() -> Unit)?,
    onFavoriteToggle: (() -> Unit)?,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val ds = LocalDesignSystem.current
    val appearance = ds.songDisplay.appearance
    val colors = GlasmioTheme.colors
    val semantic = ds.colors
    val spacing = LocalAppSpacing.current
    val large = style == SongDisplayStyle.LargeList
    val coverSize = (if (large) maxOf(appearance.coverSize, 68) else appearance.coverSize).dp
    val corner = appearance.cornerRadius.dp
    val coverShape: Shape = if (appearance.coverShape == "circle") CircleShape else ContinuousRoundedRectangle(corner)
    val accentCurrent = isCurrent && appearance.selectedItemAccent
    val shape = ContinuousRoundedRectangle(corner)
    val backgroundColor = when {
        isCurrent && appearance.showItemBackground -> semantic.selected.copy(alpha = appearance.selectedBackgroundAlpha.coerceIn(0f, 0.4f))
        appearance.showItemBackground -> semantic.surface.copy(alpha = if (colors.isDark) 0.35f else 0.5f)
        else -> Color.Transparent
    }
    val textAlign = ds.textAlign
    val titleColor = if (accentCurrent) semantic.selected else colors.content
    val artistColor = colors.secondaryContent
    val tertiaryColor = colors.tertiaryContent
    val titleStyle = TextStyle(
        fontSize = appearance.titleSize.sp,
        lineHeight = (appearance.titleSize * 1.28f).sp,
        fontWeight = FontWeight(appearance.titleWeight.coerceIn(400, 800)),
    )
    val artistStyle = TextStyle(
        fontSize = appearance.artistSize.sp,
        lineHeight = (appearance.artistSize * 1.3f).sp,
        fontWeight = FontWeight(appearance.artistWeight.coerceIn(400, 800)),
    )
    val metaStyle = TextStyle(
        fontSize = appearance.metadataSize.sp,
        lineHeight = (appearance.metadataSize * 1.35f).sp,
    )

    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = appearance.rowHeight.dp)
                .clip(shape)
                .background(backgroundColor)
                .then(
                    if (appearance.showItemBorder) {
                        Modifier.border(ds.design.shapes.borderWidth.dp.coerceAtLeast(0.5.dp), semantic.border, shape)
                    } else Modifier
                )
                .clickable(onClick = onPlay)
                .padding(horizontal = appearance.itemPaddingH.dp, vertical = appearance.itemPaddingV.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (appearance.showIndex) {
                Text(
                    text = "${index + 1}",
                    style = metaStyle,
                    color = if (accentCurrent) semantic.selected else tertiaryColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(28.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Box(contentAlignment = Alignment.Center) {
                TrackArtwork(
                    track = track,
                    modifier = Modifier.size(coverSize),
                    bucket = if (coverSize >= 64.dp) 256 else 192,
                    shape = coverShape,
                    contentDescription = strings.albumArtwork,
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(if (large) 22.dp else 20.dp)
                            .clip(CircleShape)
                            .background(semantic.selected),
                        contentAlignment = Alignment.Center,
                    ) {
                        SfIcon(
                            systemName = if (isPlaying) "speaker.wave.2.fill" else "pause.fill",
                            contentDescription = strings.nowPlaying,
                            size = if (large) 11.dp else 10.dp,
                            tint = Color.White,
                        )
                    }
                }
            }
            Spacer(Modifier.width(spacing.buttonGap.coerceAtLeast(10.dp)))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                val albumText = track.album.ifBlank { strings.unknownAlbum }
                val durationText = if (track.durationMs > 0L) formatTime(track.durationMs) else ""
                appearance.infoOrder.forEach { line ->
                    when (line) {
                        SongInfoLine.Title -> Text(
                            text = track.title,
                            style = titleStyle,
                            color = titleColor,
                            maxLines = appearance.titleMaxLines.coerceIn(1, 3),
                            overflow = ds.textOverflow,
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SongInfoLine.Artist -> if (appearance.showArtist) {
                            Text(
                                text = trackArtist(track, strings),
                                style = artistStyle,
                                color = if (accentCurrent) semantic.selected.copy(alpha = 0.85f) else artistColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        SongInfoLine.Album -> if (appearance.showAlbum) {
                            Text(
                                text = albumText,
                                style = metaStyle,
                                color = tertiaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        SongInfoLine.Metadata -> if (appearance.showMetadata) {
                            val meta = buildList {
                                if (durationText.isNotEmpty()) add(durationText)
                                if (track.trackNumber > 0) add("#${track.trackNumber}")
                                if (appearance.showAlbum) add(albumText)
                            }.joinToString(" · ")
                            if (meta.isNotEmpty()) {
                                Text(
                                    text = meta,
                                    style = metaStyle,
                                    color = if (accentCurrent) semantic.selected.copy(alpha = 0.8f) else tertiaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
            if (onFavoriteToggle != null && appearance.showFavorite) {
                GlasmioIconButton(onClick = onFavoriteToggle, size = spacing.touchTarget) {
                    SfIcon(
                        systemName = if (favorite) "heart.fill" else "heart",
                        contentDescription = if (favorite) strings.unfavorite else strings.favorite,
                        size = 18.dp,
                        tint = if (favorite) semantic.error else colors.secondaryContent,
                    )
                }
            } else if (favorite && appearance.showFavorite) {
                SfIcon(
                    systemName = "heart.fill",
                    contentDescription = strings.favorite,
                    size = 14.dp,
                    tint = semantic.error,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            if (onRemove != null) {
                GlasmioIconButton(onClick = onRemove, size = spacing.touchTarget) {
                    SfIcon(
                        systemName = "minus.circle",
                        contentDescription = strings.removeFromPlaylist,
                        size = 19.dp,
                        tint = colors.secondaryContent,
                    )
                }
            }
            if (onMenu != null && appearance.showMenu) {
                GlasmioIconButton(onClick = onMenu, size = spacing.touchTarget) {
                    SfIcon(
                        systemName = "ellipsis",
                        contentDescription = strings.more,
                        size = 18.dp,
                        tint = if (accentCurrent) semantic.selected else colors.secondaryContent,
                    )
                }
            }
        }
    }
}

/** Previous Glasmio glass card row, kept as the card_list variant. */
@Composable
private fun SongCardListRow(
    track: Track,
    style: SongDisplayStyle,
    strings: AppStrings,
    isCurrent: Boolean,
    isPlaying: Boolean,
    favorite: Boolean,
    onPlay: () -> Unit,
    onMenu: (() -> Unit)?,
    onFavoriteToggle: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val ds = LocalDesignSystem.current
    val appearance = ds.songDisplay.appearance
    val colors = GlasmioTheme.colors
    val semantic = ds.colors
    val spacing = LocalAppSpacing.current
    val cover = appearance.coverSize.coerceAtLeast(48).dp
    val accentCurrent = isCurrent && appearance.selectedItemAccent
    GlasmioCard(modifier = modifier.fillMaxWidth(), onClick = onPlay) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(
                horizontal = spacing.cardPadding,
                vertical = spacing.cardPadding - 4.dp,
            ).heightIn(min = (appearance.rowHeight - 16).coerceAtLeast(40).dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                TrackArtwork(
                    track = track,
                    modifier = Modifier.size(cover),
                    bucket = 256,
                    cornerRadius = appearance.cornerRadius.dp,
                    contentDescription = strings.albumArtwork,
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier.align(Alignment.BottomEnd).size(16.dp)
                            .clip(CircleShape).background(semantic.selected),
                        contentAlignment = Alignment.Center,
                    ) {
                        SfIcon(
                            systemName = if (isPlaying) "speaker.wave.2.fill" else "pause.fill",
                            contentDescription = strings.nowPlaying,
                            size = 8.dp,
                            tint = Color.White,
                        )
                    }
                }
            }
            Spacer(Modifier.width(spacing.buttonGap))
            Column(Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = IosTypography.subheadline.copy(fontWeight = FontWeight(appearance.titleWeight.coerceIn(400, 800))),
                    color = if (accentCurrent) semantic.selected else colors.content,
                    maxLines = appearance.titleMaxLines.coerceIn(1, 3),
                    overflow = ds.textOverflow,
                )
                if (appearance.showArtist) {
                    Text(
                        text = trackArtist(track, strings),
                        style = IosTypography.caption,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (appearance.showAlbum || appearance.showMetadata) {
                    val extra = buildString {
                        if (appearance.showAlbum) append(trackAlbumSafe(track, strings))
                        if (appearance.showMetadata && track.durationMs > 0L) {
                            if (isNotEmpty()) append(" · ")
                            append(formatTime(track.durationMs))
                        }
                    }
                    if (extra.isNotEmpty()) {
                        Text(
                            text = extra,
                            style = IosTypography.caption,
                            color = colors.tertiaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (onFavoriteToggle != null && appearance.showFavorite) {
                GlasmioIconButton(onClick = onFavoriteToggle, size = spacing.touchTarget) {
                    SfIcon(
                        systemName = if (favorite) "heart.fill" else "heart",
                        contentDescription = if (favorite) strings.unfavorite else strings.favorite,
                        size = 17.dp,
                        tint = if (favorite) semantic.error else colors.content,
                    )
                }
            }
            if (onMenu != null && appearance.showMenu) {
                GlasmioIconButton(onClick = onMenu, size = spacing.touchTarget) {
                    SfIcon(
                        systemName = "ellipsis",
                        contentDescription = strings.trackOptions,
                        size = 17.dp,
                    )
                }
            }
        }
    }
}

/** N-column glass card grid variant. */
@Composable
private fun SongGridCard(
    track: Track,
    style: SongDisplayStyle,
    strings: AppStrings,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onMenu: (() -> Unit)?,
    onFavoriteToggle: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val ds = LocalDesignSystem.current
    val appearance = ds.songDisplay.appearance
    val colors = GlasmioTheme.colors
    val semantic = ds.colors
    val spacing = LocalAppSpacing.current
    val accentCurrent = isCurrent && appearance.selectedItemAccent
    GlasmioCard(modifier = modifier.fillMaxWidth(), onClick = onPlay) {
        Column(Modifier.fillMaxWidth().padding(spacing.cardPadding - 4.dp)) {
            Box {
                TrackArtwork(
                    track = track,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    bucket = 384,
                    cornerRadius = appearance.cornerRadius.dp,
                    contentDescription = strings.albumArtwork,
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp)
                            .clip(CircleShape).background(semantic.selected),
                        contentAlignment = Alignment.Center,
                    ) {
                        SfIcon(
                            systemName = if (isPlaying) "speaker.wave.2.fill" else "pause.fill",
                            contentDescription = strings.nowPlaying,
                            size = 12.dp,
                            tint = Color.White,
                        )
                    }
                }
            }
            Spacer(Modifier.height(spacing.compactGap))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = IosTypography.subheadline.copy(fontWeight = FontWeight(appearance.titleWeight.coerceIn(400, 800))),
                        color = if (accentCurrent) semantic.selected else colors.content,
                        maxLines = appearance.titleMaxLines.coerceIn(1, 3),
                        overflow = ds.textOverflow,
                    )
                    if (appearance.showArtist) {
                        Text(
                            text = trackArtist(track, strings),
                            style = IosTypography.caption,
                            color = colors.secondaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (appearance.showMetadata && track.durationMs > 0L) {
                        Text(
                            text = formatTime(track.durationMs),
                            style = IosTypography.caption,
                            color = colors.tertiaryContent,
                            maxLines = 1,
                        )
                    }
                }
                if (onFavoriteToggle != null && appearance.showFavorite) {
                    GlasmioIconButton(onClick = onFavoriteToggle, size = 36.dp) {
                        SfIcon(
                            systemName = "heart",
                            contentDescription = strings.favorite,
                            size = 15.dp,
                        )
                    }
                }
                if (onMenu != null && appearance.showMenu) {
                    GlasmioIconButton(onClick = onMenu, size = 36.dp) {
                        SfIcon("ellipsis", strings.more, size = 15.dp)
                    }
                }
            }
        }
    }
}

private fun trackAlbumSafe(track: Track, strings: AppStrings): String =
    track.album.ifBlank { strings.unknownAlbum }
