package com.glasmio.music.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasmio.music.MusicViewModel
import com.glasmio.music.data.AlbumPalette
import com.glasmio.music.data.AppSettings
import com.glasmio.music.data.ArtworkRepository
import com.glasmio.music.data.GlassThemePreset
import com.glasmio.music.data.ThemeMode
import com.glasmio.music.data.Track
import com.glasmio.music.design.DesignConfig
import com.glasmio.music.design.GradientDirection
import com.glasmio.music.design.SongDisplayConfig
import com.glasmio.music.ui.AppStrings
import com.glasmio.music.ui.LocalStrings
import com.glasmio.music.ui.isArabicLanguage
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider

val LocalMusicViewModel = staticCompositionLocalOf<MusicViewModel> {
    error("MusicViewModel is not provided")
}
val LocalArtworkRepository = staticCompositionLocalOf<ArtworkRepository> {
    error("ArtworkRepository is not provided")
}

/** True when the user or the system asks for reduced motion. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** True when decorative animations are enabled. */
val LocalAnimationEffects = staticCompositionLocalOf { true }

/**
 * Blur radius override for GlassSurface calls owned by the app. Null means the
 * library material default (5 dp frost).
 */
val LocalGlassFrost = staticCompositionLocalOf<Dp?> { null }

val LightAccent = Color(0xFF007AFF)
val DarkAccent = Color(0xFF0A84FF)
val HeartRed = Color(0xFFFF3B30)

fun glassThemeAccent(theme: GlassThemePreset, dark: Boolean): Color =
    ThemePresets.accent(theme, dark)

fun glassThemePalette(theme: GlassThemePreset, dark: Boolean): AlbumPalette =
    ThemePresets.palette(theme, dark)

/** Converts the stored 0f..1f blur intensity into a GlassSurface frost radius. */
fun blurFrostRadius(intensity: Float): Dp? {
    val value = intensity.coerceIn(0f, 1f)
    if (kotlin.math.abs(value - 0.5f) < 0.01f) return null
    return ((value * 10f).coerceAtLeast(0.5f)).dp
}

@Composable
fun rememberSystemReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * One spacing scale for the whole app. Screens read these values instead of
 * hard-coded gaps, so buttons, cards and sections stay consistent.
 */
@Immutable
data class AppSpacing(
    /** Between independent buttons such as Heart and More. */
    val buttonGap: Dp = 12.dp,
    /** Between groups of controls (for example the transport row and the tools row). */
    val groupGap: Dp = 20.dp,
    /** Inside cards and glass rows. */
    val cardPadding: Dp = 14.dp,
    /** Between page sections. */
    val sectionGap: Dp = 24.dp,
    /** Between grid cards and list cards. */
    val gridGap: Dp = 12.dp,
    /** Small inline gap. */
    val compactGap: Dp = 8.dp,
    /** Horizontal page margin. */
    val screenPadding: Dp = 16.dp,
    /** Minimum touch side for icon buttons. */
    val touchTarget: Dp = 48.dp,
)

val LocalAppSpacing = staticCompositionLocalOf { AppSpacing() }

fun appSpacingForWidth(widthDp: Int): AppSpacing = when {
    widthDp >= 600 -> AppSpacing(
        buttonGap = 16.dp,
        groupGap = 24.dp,
        cardPadding = 16.dp,
        sectionGap = 32.dp,
        gridGap = 16.dp,
        compactGap = 10.dp,
    )
    widthDp < 360 -> AppSpacing(
        cardPadding = 12.dp,
        sectionGap = 24.dp,
        screenPadding = 12.dp,
    )
    else -> AppSpacing()
}

fun resolveDarkTheme(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.System -> systemDark
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

@Composable
fun MusicTheme(
    settings: AppSettings,
    design: DesignConfig = DesignConfig(),
    songDisplay: SongDisplayConfig = SongDisplayConfig(),
    darkOverride: Boolean? = null,
    accentOverride: Color? = null,
    textOverrides: Map<String, String> = emptyMap(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = darkOverride ?: resolveDarkTheme(settings.themeMode, systemDark)
    val arabic = isArabicLanguage(settings.language)
    val strings = remember(arabic, textOverrides) { AppStrings(arabic, textOverrides) }

    // Priority: system reduce-motion > user settings > Remote Config > local defaults.
    val systemReduceMotion = rememberSystemReduceMotion()
    val reduceMotion = settings.reduceMotion || systemReduceMotion

    val semantic = resolveDesignColors(design, dark, settings.glassTheme, settings.themeUserSet)
    val accent = accentOverride ?: semantic.accent
    val effectiveSemantic = if (accentOverride != null) {
        semantic.copy(accent = accentOverride, active = accentOverride, selected = accentOverride)
    } else semantic
    val colors = remember(dark, effectiveSemantic) { defaultGlassColors(dark, effectiveSemantic.accent).withSemantic(effectiveSemantic) }
    val colorScheme = remember(dark, effectiveSemantic.accent) { glasmioColorScheme(dark, effectiveSemantic.accent) }
    val typography = remember(design.typography) { resolveTypography(design.typography) }
    val shapes = remember(design.shapes) { resolveShapes(design) }
    val dimensions = remember(design.shapes, design.spacing.buttonHeight, design.spacing.touchTarget) {
        resolveDimensions(design)
    }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val spacing = remember(screenWidthDp, design.spacing) { appSpacingForDesign(design, screenWidthDp) }

    // User values that differ from the local default win; otherwise Remote Config picks the material.
    val userDiffusion = kotlin.math.abs(settings.glassDiffusion - 0.5f) > 0.01f
    val diffusion = if (userDiffusion || settings.themeUserSet) settings.glassDiffusion else design.shapes.glassTransparency
    val userBlur = kotlin.math.abs(settings.blurIntensity - 0.5f) > 0.01f
    val frost = when {
        userBlur || settings.themeUserSet -> blurFrostRadius(settings.blurIntensity)
        kotlin.math.abs(design.shapes.blur - 0.5f) > 0.01f -> (design.shapes.blur * 10f).coerceIn(0.5f, 10f).dp
        else -> null
    }
    val appearance = remember(
        settings.liquidGlassEnabled,
        settings.reduceTransparency,
        settings.adaptiveColorScheme,
        diffusion,
    ) {
        GlassAppearance(
            liquidGlassEnabled = settings.liquidGlassEnabled,
            reduceTransparency = settings.reduceTransparency,
            adaptiveColorScheme = settings.adaptiveColorScheme,
            glassDiffusion = diffusion,
        )
    }
    val resolvedDesign = remember(design, songDisplay, semantic, settings.songStylePreference, reduceMotion) {
        ResolvedDesignSystem(
            design = design,
            songDisplay = songDisplay,
            colors = effectiveSemantic,
            songStylePreference = settings.songStylePreference,
            reducedMotion = reduceMotion,
        )
    }
    GlasmioTheme(
        isDark = dark,
        colorScheme = colorScheme,
        typography = typography,
        colors = colors,
        appearance = appearance,
        dimensions = dimensions,
        shapes = shapes,
    ) {
        GlasmioIconProvider {
            CompositionLocalProvider(
                LocalStrings provides strings,
                LocalAppSpacing provides spacing,
                LocalDesignSystem provides resolvedDesign,
                LocalReduceMotion provides reduceMotion,
                LocalAnimationEffects provides settings.animationEffects,
                LocalGlassFrost provides frost,
            ) {
                content()
            }
        }
    }
}

/** A calm tonal gradient sampled by every Glasmio glass surface. */
@Composable
fun AppBackground(
    dark: Boolean,
    accent: Color,
    theme: GlassThemePreset = GlassThemePreset.Emerald,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalDesignSystem.current.colors
    val top = semantic.backgroundTop
    val mid = semantic.backgroundMid
    val bottom = semantic.backgroundBottom
    val brush = when (semantic.gradientDirection) {
        GradientDirection.Vertical -> Brush.verticalGradient(listOf(top, mid, bottom))
        GradientDirection.Horizontal -> Brush.horizontalGradient(listOf(top, mid, bottom))
        GradientDirection.Diagonal -> Brush.linearGradient(listOf(top, mid, bottom))
        GradientDirection.Radial -> Brush.radialGradient(listOf(top, mid, bottom))
    }
    Box(modifier.fillMaxSize().background(brush))
}

@Composable
fun DynamicBackdrop(palette: AlbumPalette, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(palette.top, palette.mid, palette.bottom))
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(palette.accent.copy(alpha = 0.24f), Color.Transparent),
                )
            )
        )
    }
}

/** Loads embedded album art with memory and disk caching. Buckets are pixel sizes. */
@Composable
fun rememberTrackArtwork(track: Track?, bucket: Int = 384): ImageBitmap? {
    val repository = LocalArtworkRepository.current
    // Keep the requested decode size in pixels and bounded, so dense screens do not
    // decode full-resolution covers into the memory cache.
    val px = bucket.coerceIn(64, 1024)
    var image by remember(track?.id, track?.dateModifiedSec, px) {
        mutableStateOf(track?.let { repository.peek(it, px) })
    }
    LaunchedEffect(track?.id, track?.dateModifiedSec, px) {
        if (track == null) {
            image = null
        } else if (image == null) {
            image = repository.load(track, px)
        }
    }
    return image
}

/** Extracts and caches the album palette. Falls back to neutral colors when art is absent. */
@Composable
fun rememberAlbumPalette(track: Track?): AlbumPalette {
    val repository = LocalArtworkRepository.current
    var palette by remember(track?.id, track?.dateModifiedSec) {
        mutableStateOf(track?.let(repository::peekPalette))
    }
    LaunchedEffect(track?.id, track?.dateModifiedSec) {
        if (track == null) {
            palette = null
        } else if (palette == null) {
            palette = repository.loadPalette(track)
        }
    }
    return palette ?: AlbumPalette.Default
}

/**
 * Like [rememberAlbumPalette], but keeps the last loaded palette on screen while the next
 * track's colors load, so the Now Playing backdrop never flashes an unrelated color.
 */
@Composable
fun rememberSmoothAlbumPalette(track: Track?): AlbumPalette {
    val repository = LocalArtworkRepository.current
    var palette by remember { mutableStateOf(track?.let(repository::peekPalette)) }
    LaunchedEffect(track?.id, track?.dateModifiedSec) {
        if (track != null) {
            val cached = repository.peekPalette(track)
            if (cached != null) palette = cached else palette = repository.loadPalette(track) ?: palette
        }
    }
    return palette ?: AlbumPalette.Default
}

fun AppSettings.isArabic(): Boolean = isArabicLanguage(language)
