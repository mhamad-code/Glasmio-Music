package com.glasmio.music.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.glasmio.music.PlayerUiState
import com.glasmio.music.data.Track
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.ui.theme.LocalAppSpacing
import com.glasmio.music.ui.theme.LocalDesignSystem
import com.glasmio.music.ui.theme.LocalGlassFrost
import com.glasmio.music.ui.theme.LocalReduceMotion
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioIconButton

/**
 * Floating mini player above the navigation bar.
 * Variants (Remote Config `components.miniPlayer`):
 *  - glass_capsule (default): native Glasmio glass capsule.
 *  - solid_bar: opaque design-surface bar with a hairline border, for
 *    high-contrast / minimal presets.
 */
@Composable
fun MiniPlayer(
    track: Track,
    player: PlayerUiState,
    positionMs: Long,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val colors = GlasmioTheme.colors
    val ds = LocalDesignSystem.current
    val spacing = LocalAppSpacing.current
    val frost = LocalGlassFrost.current
    val reduceMotion = LocalReduceMotion.current
    val solid = ds.design.components.miniPlayer == "solid_bar"
    val fadeSpec = if (reduceMotion) tween<Float>(0) else tween<Float>(260)
    val duration = if (player.durationMs > 0L) player.durationMs else track.durationMs
    val rawProgress = if (duration > 0L) (positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val progress by animateFloatAsState(rawProgress, tween(320), label = "mini-progress")
    val shape = ContinuousRoundedRectangle(if (solid) ds.design.shapes.cardRadius.dp else 26.dp)

    val body: @Composable () -> Unit = {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().weight(1f).padding(start = spacing.buttonGap, end = spacing.compactGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Crossfade(targetState = track, animationSpec = fadeSpec, label = "mini-artwork") { shown ->
                    TrackArtwork(
                        track = shown,
                        modifier = Modifier.size(46.dp),
                        bucket = 160,
                        cornerRadius = ds.design.shapes.cornerRadius.dp,
                        contentDescription = strings.albumArtwork,
                    )
                }
                Spacer(Modifier.width(spacing.buttonGap))
                Column(Modifier.weight(1f)) {
                    Crossfade(targetState = track.id, animationSpec = fadeSpec, label = "mini-title") {
                        Column {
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
                Spacer(Modifier.width(spacing.compactGap))
                GlasmioIconButton(onClick = onTogglePlay, size = spacing.touchTarget) {
                    SfIcon(
                        systemName = if (player.isPlaying) "pause.fill" else "play.fill",
                        contentDescription = if (player.isPlaying) strings.pause else strings.play,
                        size = ds.design.spacing.iconSize.dp,
                    )
                }
            }
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 7.dp)
                    .height(3.dp).clip(Capsule())
                    .background(colors.content.copy(alpha = 0.16f)),
            ) {
                Box(
                    Modifier.fillMaxHeight().fillMaxWidth(progress)
                        .clip(Capsule())
                        .background(ds.colors.active),
                )
            }
        }
    }

    if (solid) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(shape)
                .background(ds.colors.surfaceElevated.copy(alpha = 0.94f))
                .border(
                    width = ds.design.shapes.borderWidth.dp.coerceAtLeast(0.5.dp),
                    color = ds.colors.border,
                    shape = shape,
                )
                .clickable(onClick = onOpen),
        ) {
            body()
        }
    } else {
        GlassSurface(
            onClick = onOpen,
            modifier = modifier.fillMaxWidth().height(66.dp),
            shape = shape,
            material = NavigationGlassMaterial.RegularLarge,
            frostRadius = frost,
        ) {
            body()
        }
    }
}
