package com.glasmio.music.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.glasmio.music.data.Track
import com.glasmio.music.ui.AppStrings
import com.glasmio.music.ui.theme.LocalAppSpacing
import com.glasmio.music.ui.theme.LocalDesignSystem
import com.glasmio.music.ui.theme.rememberTrackArtwork
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioIconButton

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

/**
 * Section header driven by the design system. Variants:
 * standard (title + optional action), minimal (smaller, lighter), accent
 * (accent title with a short leading accent bar).
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val ds = LocalDesignSystem.current
    val colors = GlasmioTheme.colors
    val spacing = LocalAppSpacing.current
    val variant = ds.sectionHeaderVariant
    val showSubtitle = ds.design.layout.showSectionSubtitles
    val titleColor = if (variant == "accent") ds.colors.accent else colors.content
    val topPadding = if (variant == "minimal") spacing.sectionGap * 0.65f else spacing.sectionGap
    val titleStyle = when (variant) {
        "minimal" -> IosTypography.headline.copy(fontWeight = FontWeight.SemiBold)
        else -> IosTypography.title2.copy(fontWeight = FontWeight.Bold)
    }
    Row(
        modifier.fillMaxWidth().padding(top = topPadding, bottom = spacing.buttonGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (variant == "accent") {
            Box(
                Modifier
                    .padding(end = spacing.compactGap)
                    .width(3.dp)
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(ds.colors.accent),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = titleStyle,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null && showSubtitle) {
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
            GlasmioButton(
                onClick = onAction,
                size = GlasmioButtonSize.Small,
                emphasis = when (ds.buttonVariant) {
                    "prominent" -> GlassEmphasis.Prominent
                    else -> GlassEmphasis.Regular
                },
            ) {
                Text(actionLabel, style = IosTypography.subheadline)
            }
        }
    }
}

/**
 * Card container with remote-selectable variants for album / playlist items:
 * "glass" keeps the native Glasmio glass card, "flat" removes the container,
 * "outlined" draws a hairline border from the design tokens.
 */
@Composable
fun DesignCard(
    variant: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val ds = LocalDesignSystem.current
    val shapes = ds.design.shapes
    val shape = ContinuousRoundedRectangle(shapes.cardRadius.dp)
    if (variant == "glass") {
        GlasmioCard(modifier = modifier, onClick = onClick) { content() }
        return
    }
    val colors = GlasmioTheme.colors
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (variant == "outlined") {
                    Modifier.border(
                        width = shapes.borderWidth.dp.coerceAtLeast(0.5.dp),
                        color = ds.colors.border,
                        shape = shape,
                    )
                } else Modifier
            )
            .clickable(onClick = onClick),
    ) {
        content()
    }
}

/** Glass song card. Kept for album/artist-style horizontal rails and legacy callers. */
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
    val ds = LocalDesignSystem.current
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
                            .clip(CircleShape).background(ds.colors.selected),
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
                        color = if (isCurrent) ds.colors.selected else colors.content,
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
    val ds = LocalDesignSystem.current
    val spacing = LocalAppSpacing.current
    val sized = if (cardWidth != null) modifier.width(cardWidth) else modifier
    DesignCard(variant = ds.design.components.albumItems, onClick = onClick, modifier = sized) {
        Column(Modifier.fillMaxWidth().padding(spacing.cardPadding - 4.dp)) {
            TrackArtwork(
                track = coverTrack,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                bucket = 384,
                cornerRadius = ds.design.shapes.cardRadius.dp,
            )
            Spacer(Modifier.height(spacing.compactGap))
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
            Spacer(Modifier.height(2.dp))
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
    cardWidth: Dp = 112.dp,
) {
    val colors = GlasmioTheme.colors
    val ds = LocalDesignSystem.current
    DesignCard(variant = ds.design.components.albumItems, onClick = onClick, modifier = modifier.width(cardWidth)) {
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
