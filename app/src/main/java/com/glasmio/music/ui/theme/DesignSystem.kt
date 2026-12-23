package com.glasmio.music.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasmio.music.data.GlassThemePreset
import com.glasmio.music.data.SongStylePreference
import com.glasmio.music.design.ColorPalette
import com.glasmio.music.design.DesignConfig
import com.glasmio.music.design.DesignRegistry
import com.glasmio.music.design.DesignColors
import com.glasmio.music.design.EasingChoice
import com.glasmio.music.design.FontChoice
import com.glasmio.music.design.GradientDirection
import com.glasmio.music.design.ScreenSection
import com.glasmio.music.design.SongDisplayConfig
import com.glasmio.music.design.SongDisplayStyle
import com.glasmio.music.design.TextAlignChoice
import com.glasmio.music.design.TextOverflowChoice
import com.glasmio.music.design.TypographyConfig
import com.glasmio.music.design.DesignPresets
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlassColors
import io.github.neoruaa.glasmio.core.GlassDimensions
import io.github.neoruaa.glasmio.core.GlasmioShapes
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioTypography

/**
 * Semantic colors after merging: system dark/light > user settings > Remote
 * Config design tokens > local defaults.
 */
@Immutable
data class DesignSemanticColors(
    val dark: Boolean,
    val accent: Color,
    val primary: Color,
    val secondary: Color,
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val content: Color,
    val secondaryContent: Color,
    val tertiaryContent: Color,
    val icon: Color,
    val border: Color,
    val separator: Color,
    val active: Color,
    val selected: Color,
    val success: Color,
    val error: Color,
    val gradientDirection: GradientDirection,
)

@Immutable
data class ResolvedDesignSystem(
    val design: DesignConfig = DesignConfig(),
    val songDisplay: SongDisplayConfig = SongDisplayConfig(),
    val colors: DesignSemanticColors = defaultSemanticColors(DesignConfig(), false, GlassThemePreset.Emerald),
    /** User choice from Settings. Null = follow Remote Config / defaults. */
    val songStylePreference: SongStylePreference = SongStylePreference.Auto,
    val reducedMotion: Boolean = false,
) {
    /** Priority: user choice > Remote Config screen / global preset > compact list default. */
    fun songStyleFor(screen: String): SongDisplayStyle {
        val user = songStylePreference.toStyle()
        if (user != null) return user
        return songDisplay.styleFor(screen)
    }

    val motionDurationMs: Int get() = if (reducedMotion) 0 else design.motion.durationMs

    /** Remote home sections in their configured order; missing ones are appended visible. */
    val homeSections: List<ScreenSection>
        get() {
            val configured = design.layout.screens[DesignRegistry.SCREEN_HOME]?.sections
            if (configured.isNullOrEmpty()) {
                return DesignRegistry.homeSectionIds.mapIndexed { index, id -> ScreenSection(id, true, index) }
            }
            val ordered = configured.sortedBy { it.order }
            val seen = ordered.map { it.id }.toSet()
            return ordered + DesignRegistry.homeSectionIds.filter { it !in seen }
                .mapIndexed { index, id -> ScreenSection(id, true, ordered.size + index) }
        }

    fun homeSectionVisible(id: String): Boolean = homeSections.firstOrNull { it.id == id }?.visible ?: true

    val textAlign: TextAlign get() = when (design.typography.align) {
        TextAlignChoice.Start -> TextAlign.Start
        TextAlignChoice.Center -> TextAlign.Center
        TextAlignChoice.End -> TextAlign.End
    }

    val textOverflow: TextOverflow get() = when (design.typography.overflow) {
        TextOverflowChoice.Ellipsis -> TextOverflow.Ellipsis
        TextOverflowChoice.Clip -> TextOverflow.Clip
        TextOverflowChoice.Visible -> TextOverflow.Visible
    }

    val buttonVariant: String get() = design.components.buttons
    val sectionHeaderVariant: String get() = design.components.sectionHeaders
    val homeAlignment: TextAlign get() = when (design.layout.alignment) {
        TextAlignChoice.Start -> TextAlign.Start
        TextAlignChoice.Center -> TextAlign.Center
        TextAlignChoice.End -> TextAlign.End
    }
}

val LocalDesignSystem = staticCompositionLocalOf { ResolvedDesignSystem() }

fun SongStylePreference.toStyle(): SongDisplayStyle? = when (this) {
    SongStylePreference.Auto -> null
    SongStylePreference.CompactList -> SongDisplayStyle.CompactList
    SongStylePreference.CardList -> SongDisplayStyle.CardList
    SongStylePreference.Grid -> SongDisplayStyle.Grid
    SongStylePreference.LargeList -> SongDisplayStyle.LargeList
}

fun SongDisplayStyle.toPreference(): SongStylePreference = when (this) {
    SongDisplayStyle.CompactList -> SongStylePreference.CompactList
    SongDisplayStyle.CardList -> SongStylePreference.CardList
    SongDisplayStyle.Grid -> SongStylePreference.Grid
    SongDisplayStyle.LargeList -> SongStylePreference.LargeList
}

fun defaultSemanticColors(
    design: DesignConfig = DesignConfig(),
    dark: Boolean,
    theme: GlassThemePreset,
): DesignSemanticColors {
    val accent = ThemePresets.accent(theme, dark)
    val base = defaultGlassColors(dark, accent)
    return DesignSemanticColors(
        dark = dark,
        accent = accent,
        primary = accent,
        secondary = accent,
        backgroundTop = ThemePresets.background(theme, dark)[0],
        backgroundMid = ThemePresets.background(theme, dark)[1],
        backgroundBottom = ThemePresets.background(theme, dark)[2],
        surface = base.container,
        surfaceElevated = base.elevatedBackground,
        content = base.content,
        secondaryContent = base.secondaryContent,
        tertiaryContent = base.tertiaryContent,
        icon = base.content,
        border = base.subtleStroke,
        separator = base.separator,
        active = accent,
        selected = accent,
        success = Color(0xFF34C759),
        error = base.destructive,
        gradientDirection = design.colors.gradientDirection,
    )
}

/**
 * Resolves semantic colors:
 * 1. System dark/light is already resolved by the caller.
 * 2. A user-selected theme ([themeUserSet]) keeps the user's accent and backdrop.
 * 3. Remote Config design colors apply to everything not fixed by the user.
 * 4. Defaults come from the local Glasmio theme presets.
 */
@Composable
fun resolveDesignColors(
    design: DesignConfig,
    dark: Boolean,
    theme: GlassThemePreset,
    themeUserSet: Boolean,
): DesignSemanticColors {
    val defaults = defaultSemanticColors(design, dark, theme)
    if (themeUserSet || design.colors.isEmpty) return defaults
    val palette: ColorPalette = design.colors.palette(dark)
    fun pick(remote: Long?, fallback: Color): Color = remote?.let { Color(it) } ?: fallback
    val surfaceColor = pick(palette.surface, defaults.surface)
    val background = run {
        if (palette.backgroundTop == null && palette.backgroundMid == null && palette.backgroundBottom == null &&
            palette.gradientStart == null && palette.gradientEnd == null
        ) {
            listOf(defaults.backgroundTop, defaults.backgroundMid, defaults.backgroundBottom)
        } else {
            val top = pick(palette.backgroundTop ?: palette.gradientStart, defaults.backgroundTop)
            val mid = pick(palette.backgroundMid, lerpColor(top, defaults.backgroundBottom, 0.5f))
            val bottom = pick(palette.backgroundBottom ?: palette.gradientEnd, defaults.backgroundBottom)
            if (palette.backgroundMid == null && palette.gradientEnd != null) {
                listOf(top, lerpColor(top, bottom, 0.5f), bottom)
            } else {
                listOf(top, mid, bottom)
            }
        }
    }
    val accent = pick(palette.accent ?: palette.primary, defaults.accent)
    val border = pick(palette.border, defaults.border)
        .copy(alpha = (if (palette.border != null) design.shapes.borderOpacity else defaults.border.alpha).coerceIn(0f, 1f))
    return DesignSemanticColors(
        dark = dark,
        accent = accent,
        primary = pick(palette.primary, accent),
        secondary = pick(palette.secondary, accent),
        backgroundTop = background[0],
        backgroundMid = background[1],
        backgroundBottom = background[2],
        surface = if (palette.surface != null) surfaceColor.copy(alpha = design.shapes.backgroundOpacity.coerceIn(0f, 1f)) else defaults.surface,
        surfaceElevated = pick(palette.surfaceElevated, defaults.surfaceElevated),
        content = pick(palette.textPrimary, defaults.content),
        secondaryContent = pick(palette.textSecondary, defaults.secondaryContent),
        tertiaryContent = pick(palette.textTertiary, defaults.tertiaryContent),
        icon = pick(palette.icon, defaults.icon),
        border = border,
        separator = pick(palette.separator, defaults.separator),
        active = pick(palette.active, accent),
        selected = pick(palette.selected, accent),
        success = pick(palette.success, defaults.success),
        error = pick(palette.error, defaults.error),
        gradientDirection = design.colors.gradientDirection,
    )
}

private fun lerpColor(a: Color, b: Color, f: Float): Color = androidx.compose.ui.graphics.lerp(a, b, f.coerceIn(0f, 1f))

/** Applies typography tokens (family, scale, leading, tracking, weight) to the Glasmio type ladder. */
fun resolveTypography(config: TypographyConfig): Typography {
    val family = when (config.fontFamily) {
        FontChoice.Default, FontChoice.Sans -> FontFamily.SansSerif
        FontChoice.Serif -> FontFamily.Serif
        FontChoice.Monospace -> FontFamily.Monospace
    }
    val base = glasmioTypography(family)
    fun TextStyle.tuned(title: Boolean = false, caption: Boolean = false): TextStyle {
        val size = (fontSize.value * config.scale).coerceAtLeast(9f)
        val leading = (lineHeight.value * config.scale * config.lineHeightScale).coerceAtLeast(10f)
        val weight = when {
            title -> config.titleWeight
            caption -> config.captionWeight
            else -> config.bodyWeight
        }.coerceIn(400, 800)
        return copy(
            fontFamily = family,
            fontSize = size.sp,
            lineHeight = leading.sp,
            letterSpacing = (letterSpacing.value + config.letterSpacing).sp,
            fontWeight = FontWeight(weight),
        )
    }
    return base.copy(
        displayLarge = base.displayLarge.tuned(title = true),
        displayMedium = base.displayMedium.tuned(title = true),
        displaySmall = base.displaySmall.tuned(title = true),
        headlineLarge = base.headlineLarge.tuned(title = true),
        headlineMedium = base.headlineMedium.tuned(title = true),
        headlineSmall = base.headlineSmall.tuned(title = true),
        titleLarge = base.titleLarge.tuned(title = true),
        titleMedium = base.titleMedium.tuned(title = true),
        titleSmall = base.titleSmall.tuned(title = true),
        bodyLarge = base.bodyLarge.tuned(),
        bodyMedium = base.bodyMedium.tuned(),
        bodySmall = base.bodySmall.tuned(caption = true),
        labelLarge = base.labelLarge.tuned(),
        labelMedium = base.labelMedium.tuned(caption = true),
        labelSmall = base.labelSmall.tuned(caption = true),
    )
}

fun resolveShapes(design: DesignConfig): GlasmioShapes {
    val r = design.shapes.cornerRadius
    val card = design.shapes.cardRadius.coerceAtLeast(r)
    val sheet = design.shapes.sheetRadius.coerceAtLeast(card)
    return GlasmioShapes(
        extraSmall = ContinuousRoundedRectangle((r * 0.5f).dp),
        small = ContinuousRoundedRectangle(r.dp),
        medium = ContinuousRoundedRectangle(card.dp),
        large = ContinuousRoundedRectangle(sheet.dp),
        extraLarge = ContinuousRoundedRectangle(sheet.dp),
    )
}

fun resolveDimensions(design: DesignConfig): GlassDimensions = GlassDimensions(
    compactCornerRadius = design.shapes.cornerRadius.dp,
    regularCornerRadius = design.shapes.cardRadius.dp,
    sheetCornerRadius = design.shapes.sheetRadius.dp,
    controlHeight = design.spacing.buttonHeight.dp,
    iconButtonSize = design.spacing.touchTarget.dp,
    bottomBarHeight = 64.dp,
)

/** Applies remote spacing tokens on top of the responsive defaults. */
fun appSpacingForDesign(design: DesignConfig, widthDp: Int): AppSpacing {
    val base = if (design.spacing == com.glasmio.music.design.SpacingConfig()) appSpacingForWidth(widthDp) else AppSpacing(
        buttonGap = design.spacing.buttonGap.dp,
        groupGap = design.spacing.groupGap.dp,
        cardPadding = design.spacing.cardPadding.dp,
        sectionGap = design.spacing.sectionGap.dp,
        gridGap = design.spacing.itemSpacing.dp,
        compactGap = design.spacing.compactGap.dp,
        screenPadding = design.spacing.screenPadding.dp,
        touchTarget = design.spacing.touchTarget.dp,
    )
    return if (widthDp >= 600 && design.spacing == com.glasmio.music.design.SpacingConfig()) {
        base.copy(
            buttonGap = base.buttonGap + 4.dp,
            groupGap = base.groupGap + 4.dp,
            sectionGap = base.sectionGap + 8.dp,
            gridGap = base.gridGap + 4.dp,
            screenPadding = base.screenPadding + 8.dp,
        )
    } else {
        base
    }
}

/** Builds Glasmio's [GlassColors] from the resolved semantic tokens. */
fun GlassColors.withSemantic(colors: DesignSemanticColors): GlassColors = copy(
    accent = colors.accent,
    content = colors.content,
    secondaryContent = colors.secondaryContent,
    container = colors.surface,
    prominentContainer = colors.primary.copy(alpha = if (colors.dark) 0.76f else 0.84f),
    subtleStroke = colors.border,
    groupedBackground = colors.surfaceElevated,
    elevatedBackground = colors.surfaceElevated,
    separator = colors.separator,
    tertiaryContent = colors.tertiaryContent,
    destructive = colors.error,
)

fun designEasing(choice: EasingChoice): Easing = when (choice) {
    EasingChoice.Standard -> FastOutSlowInEasing
    EasingChoice.Decelerate -> LinearOutSlowInEasing
    EasingChoice.Accelerate -> FastOutLinearInEasing
    EasingChoice.Spring -> CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
}

fun <T> designTween(durationMs: Int, choice: EasingChoice): TweenSpec<T> =
    tween(durationMillis = durationMs.coerceAtLeast(0), easing = designEasing(choice))

/** Default design used before Remote Config arrives (same as local preset). */
fun defaultDesign(): DesignConfig = DesignPresets.liquidGlass()
