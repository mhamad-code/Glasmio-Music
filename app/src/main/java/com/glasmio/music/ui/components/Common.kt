package com.glasmio.music.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasmio.music.data.SongDisplaySize
import com.glasmio.music.data.Track
import com.glasmio.music.ui.AppStrings
import com.glasmio.music.ui.formatTime
import com.glasmio.music.ui.theme.LocalAppSpacing
import com.glasmio.music.ui.theme.rememberTrackArtwork
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow

fun trackArtist(track: Track, strings: AppStrings): String =
    track.artist.ifBlank { strings.unknownArtist }

fun trackAlbum(track: Track, strings: AppStrings): String =
    track.album.ifBlank { strings.unknownAlbum }

fun trackGenre(track: Track, strings: AppStrings): String =
    track.genre.ifBlank { strings.unknownGenre }

fun folderLabel(path: String, strings: AppStrings): String =
    if (path == "/" || path.isBlank()) strings.rootFolder else path

/** Album art, or a Glasmio symbol placeholder when the file has no embedded picture. */
@Composable
fun TrackArtwork(
    track: Track?,
    modifier: Modifier = Modifier,
    bucket: Int = 384,
    cornerRadius: Dp = 16.dp,
    contentDescription: String? = null,
    shape: Shape = ContinuousRoundedRectangle(cornerRadius),
) {
    val image = rememberTrackArtwork(track, bucket)
    val colors = GlasmioTheme.colors
    val clipped = modifier.clip(shape)
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = contentDescription,
            modifier = clipped,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            clipped.background(colors.accent.copy(alpha = if (colors.isDark) 0.24f else 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            SfIcon(
                systemName = if (track == null) "music.note.list" else "music.note",
                contentDescription = null,
                size = 30.dp,
                tint = colors.content.copy(alpha = 0.82f),
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    val spacing = LocalAppSpacing.current
    Row(
        modifier.fillMaxWidth().padding(top = spacing.sectionGap, bottom = spacing.buttonGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = IosTypography.title2.copy(fontWeight = FontWeight.Bold),
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = IosTypography.subheadline,
                    color = colors.secondaryContent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.width(8.dp))
            GlasmioButton(onClick = onAction, size = GlasmioButtonSize.Small) {
                Text(actionLabel, style = IosTypography.subheadline)
            }
        }
    }
}

/** Glass song card. Used in horizontal rows and in the Large two-column grid. */
@Composable
fun TrackCard(
    track: Track,
    strings: AppStrings,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp? = 148.dp,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    large: Boolean = false,
    onMenu: (() -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    val spacing = LocalAppSpacing.current
    val sized = if (cardWidth != null) modifier.width(cardWidth) else modifier
    GlasmioCard(modifier = sized, onClick = onPlay) {
        Column(Modifier.fillMaxWidth().padding(spacing.cardPadding)) {
            Box {
                TrackArtwork(
                    track = track,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    bucket = 384,
                    cornerRadius = if (large) 20.dp else 18.dp,
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp)
                            .clip(CircleShape).background(colors.accent),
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
            Spacer(Modifier.height(if (large) spacing.compactGap + 2.dp else spacing.compactGap))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = if (large) {
                            IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold)
                        } else {
                            IosTypography.caption.copy(fontWeight = FontWeight.SemiBold)
                        },
                        color = colors.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = trackArtist(track, strings),
                        style = IosTypography.caption,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (onMenu != null) {
                    Spacer(Modifier.width(4.dp))
                    GlasmioIconButton(
                        onClick = onMenu,
                        size = if (large) 40.dp else 36.dp,
                    ) {
                        SfIcon(
                            systemName = "ellipsis",
                            contentDescription = strings.more,
                            size = 16.dp,
                        )
                    }
                }
            }
        }
    }
}

/**
 * One song in a vertical list. Small = compact row, Medium = comfortable row with
 * artist, album and duration when available. Both keep an independent menu button.
 */
@Composable
fun SongListItem(
    track: Track,
    strings: AppStrings,
    size: SongDisplaySize,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    onMenu: (() -> Unit)? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    val colors = GlasmioTheme.colors
    val spacing = LocalAppSpacing.current
    val compact = size == SongDisplaySize.Small
    GlasmioCard(modifier = modifier.fillMaxWidth(), onClick = onPlay) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(
                horizontal = if (compact) spacing.cardPadding - 2.dp else spacing.cardPadding,
                vertical = if (compact) spacing.compactGap else spacing.cardPadding - 2.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                TrackArtwork(
                    track = track,
                    modifier = Modifier.size(if (compact) 40.dp else 56.dp),
                    bucket = if (compact) 160 else 256,
                    cornerRadius = if (compact) 10.dp else 14.dp,
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier.align(Alignment.BottomEnd).size(16.dp)
                            .clip(CircleShape).background(colors.accent),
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
                    style = if (compact) {
                        IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        IosTypography.body.copy(fontWeight = FontWeight.SemiBold)
                    },
                    color = colors.content,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = trackArtist(track, strings),
                    style = if (compact) IosTypography.caption else IosTypography.subheadline,
                    color = colors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!compact) {
                    val extra = buildString {
                        append(trackAlbum(track, strings))
                        if (track.durationMs > 0L) append(" · ").append(formatTime(track.durationMs))
                    }
                    Text(
                        text = extra,
                        style = IosTypography.caption,
                        color = colors.tertiaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onMenu != null) {
                Spacer(Modifier.width(spacing.compactGap))
                GlasmioIconButton(
                    onClick = onMenu,
                    size = if (compact) 40.dp else spacing.touchTarget,
                ) {
                    SfIcon(
                        systemName = "ellipsis",
                        contentDescription = strings.trackOptions,
                        size = 16.dp,
                    )
                }
            }
        }
    }
}

@Composable
fun AlbumCard(
    album: String,
    artist: String,
    coverTrack: Track?,
    trackCount: Int,
    strings: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp? = 148.dp,
) {
    val colors = GlasmioTheme.colors
    val sized = if (cardWidth != null) modifier.width(cardWidth) else modifier
    GlasmioCard(modifier = sized, onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(8.dp)) {
            TrackArtwork(
                track = coverTrack,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                bucket = 384,
                cornerRadius = 18.dp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = album,
                style = IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${artist.ifBlank { strings.unknownArtist }} · ${strings.songs(trackCount)}",
                style = IosTypography.caption,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
fun ArtistCard(
    artist: String,
    coverTrack: Track?,
    trackCount: Int,
    strings: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    GlasmioCard(modifier = modifier.width(112.dp), onClick = onClick) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TrackArtwork(
                track = coverTrack,
                modifier = Modifier.size(84.dp),
                bucket = 252,
                shape = CircleShape,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = artist.ifBlank { strings.unknownArtist },
                style = IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = strings.songs(trackCount),
                style = IosTypography.caption,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
fun TrackTrailingActions(
    track: Track,
    favorite: Boolean,
    strings: AppStrings,
    onMenu: () -> Unit,
    onFavoriteToggle: (() -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (onFavoriteToggle != null) {
            GlasmioIconButton(onClick = onFavoriteToggle, size = 36.dp) {
                SfIcon(
                    systemName = if (favorite) "heart.fill" else "heart",
                    contentDescription = if (favorite) strings.unfavorite else strings.favorite,
                    size = 18.dp,
                    tint = if (favorite) colors.accent else colors.content,
                )
            }
        } else if (favorite) {
            SfIcon(
                systemName = "heart.fill",
                contentDescription = strings.favorite,
                size = 16.dp,
                tint = colors.accent,
            )
        }
        GlasmioIconButton(
            onClick = onMenu,
            size = 36.dp,
        ) {
            SfIcon(
                systemName = "ellipsis",
                contentDescription = strings.trackOptions,
                size = 18.dp,
            )
        }
    }
}

/**
 * Lazy, chunked track groups. Each chunk is one GlasmioGroupedList so long libraries stay lazy
 * while every row still uses Glasmio's native grouped-list material and separators.
 */
fun LazyListScope.trackRows(
    tracks: List<Track>,
    favoriteIds: Set<Long>,
    strings: AppStrings,
    keyPrefix: String,
    onPlay: (List<Track>, Int) -> Unit,
    onMenu: (Track) -> Unit,
    chunkSize: Int = 20,
    onFavoriteToggle: ((Track) -> Unit)? = null,
) {
    val chunks = tracks.withIndex().toList().chunked(chunkSize)
    items(chunks, key = { chunk -> "$keyPrefix-${chunk.first().value.id}-${chunk.first().index}" }) { chunk ->
        GlasmioGroupedList {
            chunk.forEachIndexed { position, indexed ->
                val track = indexed.value
                GlasmioListRow(
                    title = track.title,
                    subtitle = "${trackArtist(track, strings)} · ${trackAlbum(track, strings)}",
                    leading = {
                        TrackArtwork(
                            track = track,
                            modifier = Modifier.size(44.dp),
                            bucket = 160,
                            cornerRadius = 10.dp,
                        )
                    },
                    trailing = {
                        TrackTrailingActions(
                            track = track,
                            favorite = track.id in favoriteIds,
                            strings = strings,
                            onMenu = { onMenu(track) },
                            onFavoriteToggle = onFavoriteToggle?.let { toggle -> { toggle(track) } },
                        )
                    },
                    onClick = { onPlay(tracks, indexed.index) },
                    showTopSeparator = position != 0,
                )
            }
        }
    }
}

