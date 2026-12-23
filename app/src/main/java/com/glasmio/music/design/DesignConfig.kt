package com.glasmio.music.design

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * Remote-driven design system model.
 *
 * This file only describes data (tokens, component variants, layout, motion,
 * song display). It contains no dynamic code execution: every value is
 * validated against [DesignRegistry] and clamped to [DesignBounds]. Unknown
 * keys, unknown variants, wrong types and out-of-range numbers are ignored.
 */

// ---------------------------------------------------------------------------
// Enums (stable ids used in JSON)
// ---------------------------------------------------------------------------

enum class SongDisplayStyle(val id: String) {
    CompactList("compact_list"),
    CardList("card_list"),
    Grid("grid"),
    LargeList("large_list");

    companion object {
        fun fromId(value: String?): SongDisplayStyle? =
            entries.firstOrNull { it.id.equals(value?.trim(), ignoreCase = true) }
    }
}

enum class SongInfoLine(val id: String) {
    Title("title"), Artist("artist"), Album("album"), Metadata("metadata");

    companion object {
        fun fromId(value: String?): SongInfoLine? =
            entries.firstOrNull { it.id.equals(value?.trim(), ignoreCase = true) }
    }
}

enum class DesignPresetId(val id: String) {
    LiquidGlass("liquid_glass"),
    Minimal("minimal"),
    Compact("compact"),
    Immersive("immersive"),
    Classic("classic");

    companion object {
        fun fromId(value: String?): DesignPresetId? =
            entries.firstOrNull { it.id.equals(value?.trim(), ignoreCase = true) }
    }
}

enum class GradientDirection(val id: String) {
    Vertical("vertical"), Horizontal("horizontal"), Diagonal("diagonal"), Radial("radial");

    companion object {
        fun fromId(value: String?): GradientDirection? =
            entries.firstOrNull { it.id.equals(value?.trim(), ignoreCase = true) }
    }
}

enum class FontChoice(val id: String) {
    Default("default"), Sans("sans"), Serif("serif"), Monospace("monospace");

    companion object {
        fun fromId(value: String?): FontChoice? =
            entries.firstOrNull { it.id.equals(value?.trim(), ignoreCase = true) }
    }
}

enum class TextOverflowChoice(val id: String) {
    Ellipsis("ellipsis"), Clip("clip"), Visible("visible");

    companion object {
        fun fromId(value: String?): TextOverflowChoice? =
            entries.firstOrNull { it.id.equals(value?.trim(), ignoreCase = true) }
    }
}

enum class TextAlignChoice(val id: String) {
    Start("start"), Center("center"), End("end");

    companion object {
        fun fromId(value: String?): TextAlignChoice? =
            entries.firstOrNull { it.id.equals(value?.trim(), ignoreCase = true) }
    }
}

enum class EasingChoice(val id: String) {
    Standard("standard"), Decelerate("decelerate"), Accelerate("accelerate"), Spring("spring");

    companion object {
        fun fromId(value: String?): EasingChoice? =
            entries.firstOrNull { it.id.equals(value?.trim(), ignoreCase = true) }
    }
}

// ---------------------------------------------------------------------------
// Bounds
// ---------------------------------------------------------------------------

object DesignBounds {
    const val SCALE_MIN = 0.8f; const val SCALE_MAX = 1.3f
    const val LETTER_SPACING_MIN = -1.0f; const val LETTER_SPACING_MAX = 2.0f
    const val LINE_HEIGHT_MIN = 0.85f; const val LINE_HEIGHT_MAX = 1.6f
    const val WEIGHT_MIN = 400; const val WEIGHT_MAX = 800

    const val SCREEN_PADDING_MIN = 8; const val SCREEN_PADDING_MAX = 32
    const val SECTION_GAP_MIN = 8; const val SECTION_GAP_MAX = 48
    const val ITEM_SPACING_MIN = 0; const val ITEM_SPACING_MAX = 32
    const val CARD_PADDING_MIN = 6; const val CARD_PADDING_MAX = 24
    const val COMPACT_GAP_MIN = 2; const val COMPACT_GAP_MAX = 20
    const val ICON_SIZE_MIN = 14; const val ICON_SIZE_MAX = 32
    const val COVER_SIZE_MIN = 32; const val COVER_SIZE_MAX = 120
    const val ROW_HEIGHT_MIN = 40; const val ROW_HEIGHT_MAX = 160
    const val BUTTON_HEIGHT_MIN = 32; const val BUTTON_HEIGHT_MAX = 64
    const val TOUCH_TARGET_MIN = 44; const val TOUCH_TARGET_MAX = 64
    const val COLUMNS_MIN = 1; const val COLUMNS_MAX = 4

    const val CORNER_RADIUS_MIN = 0; const val CORNER_RADIUS_MAX = 36
    const val SHEET_RADIUS_MIN = 16; const val SHEET_RADIUS_MAX = 48
    const val BORDER_WIDTH_MIN = 0f; const val BORDER_WIDTH_MAX = 4f
    const val OPACITY_MIN = 0f; const val OPACITY_MAX = 1f
    const val SHADOW_ELEVATION_MIN = 0; const val SHADOW_ELEVATION_MAX = 24
    const val SHADOW_OPACITY_MAX = 0.6f

    const val DURATION_MIN = 0; const val DURATION_MAX = 800
    const val MAX_LINES_MIN = 1; const val MAX_LINES_MAX = 3
    const val ROW_SPACING_MIN = 0; const val ROW_SPACING_MAX = 40
    const val FONT_SIZE_MIN = 10f; const val FONT_SIZE_MAX = 28f
}

// ---------------------------------------------------------------------------
// Color tokens (ARGB longs parsed from JSON so parsing stays unit-testable)
// ---------------------------------------------------------------------------

data class ColorPalette(
    val primary: Long? = null,
    val secondary: Long? = null,
    val accent: Long? = null,
    val backgroundTop: Long? = null,
    val backgroundMid: Long? = null,
    val backgroundBottom: Long? = null,
    val surface: Long? = null,
    val surfaceElevated: Long? = null,
    val textPrimary: Long? = null,
    val textSecondary: Long? = null,
    val textTertiary: Long? = null,
    val icon: Long? = null,
    val border: Long? = null,
    val separator: Long? = null,
    val active: Long? = null,
    val selected: Long? = null,
    val success: Long? = null,
    val error: Long? = null,
    val gradientStart: Long? = null,
    val gradientEnd: Long? = null,
)

data class DesignColors(
    val light: ColorPalette = ColorPalette(),
    val dark: ColorPalette = ColorPalette(),
    val gradientDirection: GradientDirection = GradientDirection.Vertical,
) {
    fun palette(dark: Boolean): ColorPalette = if (dark) this.dark else light
    val isEmpty: Boolean get() = light == ColorPalette() && dark == ColorPalette()
}

// ---------------------------------------------------------------------------
// Typography
// ---------------------------------------------------------------------------

data class TypographyConfig(
    val fontFamily: FontChoice = FontChoice.Default,
    val scale: Float = 1f,
    val lineHeightScale: Float = 1f,
    /** Extra letter spacing in sp (delta added to the base style). */
    val letterSpacing: Float = 0f,
    val titleWeight: Int = 700,
    val bodyWeight: Int = 400,
    val captionWeight: Int = 400,
    val align: TextAlignChoice = TextAlignChoice.Start,
    val maxLines: Int = 2,
    val overflow: TextOverflowChoice = TextOverflowChoice.Ellipsis,
)

// ---------------------------------------------------------------------------
// Spacing and dimensions
// ---------------------------------------------------------------------------

data class SpacingConfig(
    val screenPadding: Int = 16,
    val sectionGap: Int = 24,
    val itemSpacing: Int = 12,
    val cardPadding: Int = 14,
    val buttonGap: Int = 12,
    val groupGap: Int = 20,
    val compactGap: Int = 8,
    val iconSize: Int = 20,
    val coverSize: Int = 52,
    val rowHeight: Int = 64,
    val buttonHeight: Int = 48,
    val touchTarget: Int = 48,
    val gridColumns: Int = 2,
)

// ---------------------------------------------------------------------------
// Shapes and materials
// ---------------------------------------------------------------------------

data class ShapeConfig(
    val cornerRadius: Int = 16,
    val cardRadius: Int = 18,
    val sheetRadius: Int = 38,
    val borderWidth: Float = 1f,
    val borderOpacity: Float = 0.2f,
    val backgroundOpacity: Float = 0.6f,
    val glassTransparency: Float = 0.5f,
    val blur: Float = 0.5f,
    val shadowElevation: Int = 8,
    val shadowOpacity: Float = 0.2f,
    val gradientDirection: GradientDirection = GradientDirection.Vertical,
)

// ---------------------------------------------------------------------------
// Motion
// ---------------------------------------------------------------------------

data class MotionConfig(
    val durationMs: Int = 220,
    val easing: EasingChoice = EasingChoice.Standard,
    val fade: Boolean = true,
    val scale: Boolean = true,
    val slide: Boolean = true,
    val blurTransition: Boolean = false,
)

// ---------------------------------------------------------------------------
// Components, layout and screens
// ---------------------------------------------------------------------------

data class ComponentsConfig(
    val buttons: String = "prominent",
    val iconButtons: String = "glass",
    val songItems: String = "compact_list",
    val albumItems: String = "glass",
    val playlistItems: String = "glass",
    val navigationBar: String = "floating",
    val bottomSheets: String = "glass",
    val dialogs: String = "glass",
    val searchBars: String = "glass",
    val chips: String = "prominent",
    val tabs: String = "segmented",
    val sectionHeaders: String = "standard",
    val miniPlayer: String = "glass_capsule",
)

data class ScreenSection(val id: String, val visible: Boolean, val order: Int)

data class HomeScreenConfig(val sections: List<ScreenSection>? = null)

data class LayoutConfig(
    val alignment: TextAlignChoice = TextAlignChoice.Start,
    val showSectionSubtitles: Boolean = true,
    val screens: Map<String, HomeScreenConfig> = emptyMap(),
)

// ---------------------------------------------------------------------------
// Song display
// ---------------------------------------------------------------------------

data class SongAppearance(
    val coverSize: Int = 52,
    val rowHeight: Int = 64,
    val rowSpacing: Int = 16,
    val showArtist: Boolean = true,
    val showAlbum: Boolean = false,
    val showMetadata: Boolean = true,
    val showFavorite: Boolean = true,
    val showMenu: Boolean = true,
    val showIndex: Boolean = false,
    val showItemBackground: Boolean = false,
    val showItemBorder: Boolean = false,
    val selectedItemAccent: Boolean = true,
    val selectedBackgroundAlpha: Float = 0.10f,
    val cornerRadius: Int = 12,
    val gridColumns: Int = 2,
    val coverShape: String = "rounded",
    val titleSize: Float = 15f,
    val artistSize: Float = 13f,
    val metadataSize: Float = 12f,
    val titleWeight: Int = 600,
    val artistWeight: Int = 400,
    val titleMaxLines: Int = 1,
    val infoOrder: List<SongInfoLine> = listOf(SongInfoLine.Title, SongInfoLine.Artist, SongInfoLine.Album, SongInfoLine.Metadata),
    val itemPaddingH: Int = 4,
    val itemPaddingV: Int = 6,
)

data class SongDisplayConfig(
    val enabled: Boolean = true,
    val globalPreset: SongDisplayStyle = SongDisplayStyle.CompactList,
    val applyToAllScreens: Boolean = true,
    val screens: Map<String, SongDisplayStyle> = emptyMap(),
    val appearance: SongAppearance = SongAppearance(),
) {
    /** Per-screen style. [builtinDefault] is the screen style when Remote Config is off. */
    fun styleFor(screen: String, builtinDefault: SongDisplayStyle = SongDisplayStyle.CompactList): SongDisplayStyle {
        if (!enabled) return builtinDefault
        screens[screen]?.let { return it }
        return if (applyToAllScreens) globalPreset else builtinDefault
    }
}

// ---------------------------------------------------------------------------
// Root design config
// ---------------------------------------------------------------------------

data class DesignConfig(
    val preset: DesignPresetId? = null,
    val colors: DesignColors = DesignColors(),
    val typography: TypographyConfig = TypographyConfig(),
    val spacing: SpacingConfig = SpacingConfig(),
    val shapes: ShapeConfig = ShapeConfig(),
    val motion: MotionConfig = MotionConfig(),
    val components: ComponentsConfig = ComponentsConfig(),
    val layout: LayoutConfig = LayoutConfig(),
) {
    /** Applies non-null values from [overlay] on top of this config. */
    fun mergedWith(overlay: DesignConfig): DesignConfig = DesignConfig(
        preset = overlay.preset ?: preset,
        colors = DesignColors(
            light = mergePalette(colors.light, overlay.colors.light),
            dark = mergePalette(colors.dark, overlay.colors.dark),
            gradientDirection = overlay.colors.gradientDirection.takeIf { it != GradientDirection.Vertical } ?: colors.gradientDirection,
        ),
        typography = overlay.typography,
        spacing = overlay.spacing,
        shapes = overlay.shapes,
        motion = overlay.motion,
        components = overlay.components,
        layout = overlay.layout,
    )
}

private fun mergePalette(base: ColorPalette, top: ColorPalette): ColorPalette {
    fun pick(a: Long?, b: Long?): Long? = if (b != null) b else a
    return ColorPalette(
        primary = pick(base.primary, top.primary),
        secondary = pick(base.secondary, top.secondary),
        accent = pick(base.accent, top.accent),
        backgroundTop = pick(base.backgroundTop, top.backgroundTop),
        backgroundMid = pick(base.backgroundMid, top.backgroundMid),
        backgroundBottom = pick(base.backgroundBottom, top.backgroundBottom),
        surface = pick(base.surface, top.surface),
        surfaceElevated = pick(base.surfaceElevated, top.surfaceElevated),
        textPrimary = pick(base.textPrimary, top.textPrimary),
        textSecondary = pick(base.textSecondary, top.textSecondary),
        textTertiary = pick(base.textTertiary, top.textTertiary),
        icon = pick(base.icon, top.icon),
        border = pick(base.border, top.border),
        separator = pick(base.separator, top.separator),
        active = pick(base.active, top.active),
        selected = pick(base.selected, top.selected),
        success = pick(base.success, top.success),
        error = pick(base.error, top.error),
        gradientStart = pick(base.gradientStart, top.gradientStart),
        gradientEnd = pick(base.gradientEnd, top.gradientEnd),
    )
}

// ---------------------------------------------------------------------------
// Component Registry
// ---------------------------------------------------------------------------

/**
 * Central catalogue of the components the app can render from Remote Config.
 * JSON values must match one of the listed [variants]. New components still
 * need a new APK; JSON can only select what exists here.
 */
data class ComponentSpec(
    val id: String,
    val variants: List<String>,
    val properties: List<String>,
    val defaults: Map<String, String>,
    val bounds: Map<String, String>,
    val rtlSupported: Boolean = true,
)

object DesignRegistry {
    const val SCREEN_HOME = "home"
    const val SCREEN_LIBRARY = "library"
    const val SCREEN_ALBUMS = "albums"
    const val SCREEN_PLAYLISTS = "playlists"
    const val SCREEN_FAVORITES = "favorites"
    const val SCREEN_SEARCH = "search"
    const val SCREEN_RECENTLY_PLAYED = "recently_played"
    const val SCREEN_RECENTLY_ADDED = "recently_added"
    const val SCREEN_MOST_PLAYED = "most_played"

    val songScreenIds: List<String> = listOf(
        SCREEN_HOME, SCREEN_LIBRARY, SCREEN_ALBUMS, SCREEN_PLAYLISTS, SCREEN_FAVORITES,
        SCREEN_SEARCH, SCREEN_RECENTLY_PLAYED, SCREEN_RECENTLY_ADDED, SCREEN_MOST_PLAYED,
    )

    val homeSectionIds: List<String> = listOf(
        "recently_played", "recently_added", "most_played", "albums", "artists", "playlists", "favorites",
    )

    val presets: List<DesignPresetId> = DesignPresetId.entries

    val components: List<ComponentSpec> = listOf(
        ComponentSpec(
            id = "buttons",
            variants = listOf("prominent", "glass", "quiet"),
            properties = listOf("emphasis", "height", "cornerRadius", "contentColor"),
            defaults = mapOf("variant" to "prominent"),
            bounds = mapOf("height" to "${DesignBounds.BUTTON_HEIGHT_MIN}..${DesignBounds.BUTTON_HEIGHT_MAX}dp"),
        ),
        ComponentSpec(
            id = "iconButtons",
            variants = listOf("glass", "soft"),
            properties = listOf("size", "tint", "touchTarget"),
            defaults = mapOf("variant" to "glass", "touchTarget" to "48dp"),
            bounds = mapOf("touchTarget" to "${DesignBounds.TOUCH_TARGET_MIN}..${DesignBounds.TOUCH_TARGET_MAX}dp"),
        ),
        ComponentSpec(
            id = "songItems",
            variants = SongDisplayStyle.entries.map { it.id },
            properties = listOf(
                "coverSize", "rowHeight", "rowSpacing", "showArtist", "showAlbum", "showMetadata",
                "showFavorite", "showMenu", "showIndex", "showItemBackground", "showItemBorder",
                "selectedItemAccent", "cornerRadius", "gridColumns", "coverShape", "titleSize",
                "artistSize", "metadataSize", "titleWeight", "artistWeight", "titleMaxLines",
                "infoOrder", "itemPaddingH", "itemPaddingV",
            ),
            defaults = mapOf(
                "variant" to "compact_list", "coverSize" to "52dp", "rowHeight" to "64dp",
                "rowSpacing" to "16dp", "cornerRadius" to "12dp", "gridColumns" to "2",
            ),
            bounds = mapOf(
                "coverSize" to "${DesignBounds.COVER_SIZE_MIN}..${DesignBounds.COVER_SIZE_MAX}dp",
                "rowHeight" to "${DesignBounds.ROW_HEIGHT_MIN}..${DesignBounds.ROW_HEIGHT_MAX}dp",
                "rowSpacing" to "${DesignBounds.ROW_SPACING_MIN}..${DesignBounds.ROW_SPACING_MAX}dp",
                "cornerRadius" to "${DesignBounds.CORNER_RADIUS_MIN}..${DesignBounds.CORNER_RADIUS_MAX}dp",
                "gridColumns" to "${DesignBounds.COLUMNS_MIN}..${DesignBounds.COLUMNS_MAX}",
            ),
        ),
        ComponentSpec(
            id = "albumItems",
            variants = listOf("glass", "flat", "outlined"),
            properties = listOf("cardRadius", "showItemBackground", "borderWidth", "borderOpacity"),
            defaults = mapOf("variant" to "glass"),
            bounds = mapOf("cardRadius" to "${DesignBounds.CORNER_RADIUS_MIN}..${DesignBounds.CORNER_RADIUS_MAX}dp"),
        ),
        ComponentSpec(
            id = "playlistItems",
            variants = listOf("glass", "flat", "outlined"),
            properties = listOf("cardRadius", "showItemBackground", "borderWidth", "borderOpacity"),
            defaults = mapOf("variant" to "glass"),
            bounds = mapOf("cardRadius" to "${DesignBounds.CORNER_RADIUS_MIN}..${DesignBounds.CORNER_RADIUS_MAX}dp"),
        ),
        ComponentSpec(
            id = "navigationBar",
            variants = listOf("floating", "compact"),
            properties = listOf("detachTrailingItem", "alwaysExpanded"),
            defaults = mapOf("variant" to "floating"),
            bounds = mapOf("detachTrailingItem" to "boolean"),
        ),
        ComponentSpec(
            id = "bottomSheets",
            variants = listOf("glass"),
            properties = listOf("sheetRadius"),
            defaults = mapOf("variant" to "glass", "sheetRadius" to "38dp"),
            bounds = mapOf("sheetRadius" to "${DesignBounds.SHEET_RADIUS_MIN}..${DesignBounds.SHEET_RADIUS_MAX}dp"),
        ),
        ComponentSpec(
            id = "dialogs",
            variants = listOf("glass"),
            properties = listOf("sheetRadius", "destructiveColor"),
            defaults = mapOf("variant" to "glass"),
            bounds = mapOf("sheetRadius" to "${DesignBounds.SHEET_RADIUS_MIN}..${DesignBounds.SHEET_RADIUS_MAX}dp"),
        ),
        ComponentSpec(
            id = "searchBars",
            variants = listOf("glass"),
            properties = listOf("cornerRadius", "contentColor", "placeholderColor"),
            defaults = mapOf("variant" to "glass", "cornerRadius" to "16dp"),
            bounds = mapOf("cornerRadius" to "${DesignBounds.CORNER_RADIUS_MIN}..${DesignBounds.CORNER_RADIUS_MAX}dp"),
        ),
        ComponentSpec(
            id = "chips",
            variants = listOf("prominent", "glass", "quiet"),
            properties = listOf("primaryColor", "contentColor", "buttonHeight", "cornerRadius"),
            defaults = mapOf("variant" to "prominent"),
            bounds = mapOf("buttonHeight" to "${DesignBounds.BUTTON_HEIGHT_MIN}..${DesignBounds.BUTTON_HEIGHT_MAX}dp"),
        ),
        ComponentSpec(
            id = "tabs",
            variants = listOf("segmented", "filled"),
            properties = listOf("primaryColor", "selectedForeground", "buttonHeight"),
            defaults = mapOf("variant" to "segmented"),
            bounds = mapOf("buttonHeight" to "${DesignBounds.BUTTON_HEIGHT_MIN}..${DesignBounds.BUTTON_HEIGHT_MAX}dp"),
        ),
        ComponentSpec(
            id = "sectionHeaders",
            variants = listOf("standard", "minimal", "accent"),
            properties = listOf("titleSize", "titleWeight", "alignment", "sectionGap", "showSubtitle"),
            defaults = mapOf("variant" to "standard"),
            bounds = mapOf("sectionGap" to "${DesignBounds.SECTION_GAP_MIN}..${DesignBounds.SECTION_GAP_MAX}dp"),
        ),
        ComponentSpec(
            id = "miniPlayer",
            variants = listOf("glass_capsule", "solid_bar"),
            properties = listOf("cornerRadius", "backgroundOpacity", "coverSize", "showProgress"),
            defaults = mapOf("variant" to "glass_capsule"),
            bounds = mapOf("cornerRadius" to "${DesignBounds.CORNER_RADIUS_MIN}..${DesignBounds.CORNER_RADIUS_MAX}dp"),
        ),
    )

    private val byId: Map<String, ComponentSpec> = components.associateBy { it.id }

    fun component(id: String): ComponentSpec? = byId[id]
    fun variants(id: String): List<String> = byId[id]?.variants.orEmpty()
    fun supports(id: String, variant: String): Boolean = variant in variants(id)
}

// ---------------------------------------------------------------------------
// Parser
// ---------------------------------------------------------------------------

object DesignConfigParser {

    /** Reads design tokens from the JSON root. Invalid values fall back to defaults. */
    fun parse(root: JSONObject): DesignConfig {
        val obj = root.optJSONObject("design")
        val presetId = DesignPresetId.fromId(obj?.optString("preset"))
            ?: DesignPresetId.fromId(root.optString("designPreset"))
        // Configs from older app versions have no design block: keep the
        // existing Glasmio look by resolving the liquid_glass preset.
        if (obj == null && presetId == null) return DesignPresets.liquidGlass()
        val base = presetId?.let { DesignPresets.forId(it) } ?: DesignPresets.liquidGlass()
        if (obj == null) return base
        return base.mergedWith(
            DesignConfig(
                preset = presetId,
                colors = parseColors(obj.optJSONObject("colors")),
                typography = parseTypography(obj.optJSONObject("typography"), base.typography),
                spacing = parseSpacing(obj.optJSONObject("spacing"), base.spacing),
                shapes = parseShapes(obj.optJSONObject("shapes"), base.shapes),
                motion = parseMotion(obj.optJSONObject("motion"), base.motion),
                components = parseComponents(obj.optJSONObject("components"), base.components),
                layout = parseLayout(obj.optJSONObject("layout"), base.layout),
            ),
        )
    }

    fun parseSongDisplay(root: JSONObject): SongDisplayConfig {
        val o = root.optJSONObject("songDisplay") ?: return SongDisplayConfig()
        val enabled = o.optBool("enabled", true)
        val global = SongDisplayStyle.fromId(o.optString("globalPreset")) ?: SongDisplayStyle.CompactList
        val applyAll = o.optBool("applyToAllScreens", true)
        val screens = HashMap<String, SongDisplayStyle>()
        o.optJSONObject("screens")?.let { s ->
            val keys = s.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key in DesignRegistry.songScreenIds) {
                    SongDisplayStyle.fromId(s.optString(key))?.let { screens[key] = it }
                }
            }
        }
        val appearance = parseSongAppearance(o.optJSONObject("appearance"))
        return SongDisplayConfig(enabled, global, applyAll, screens, appearance)
    }

    private fun parseSongAppearance(o: JSONObject?): SongAppearance {
        val d = SongAppearance()
        if (o == null) return d
        val order = ArrayList<SongInfoLine>()
        o.optJSONArray("infoOrder")?.let { arr ->
            for (i in 0 until arr.length()) {
                SongInfoLine.fromId(arr.optString(i))?.let { if (it !in order) order += it }
            }
        }
        return SongAppearance(
            coverSize = o.optClampedInt("coverSize", d.coverSize, DesignBounds.COVER_SIZE_MIN, DesignBounds.COVER_SIZE_MAX),
            rowHeight = o.optClampedInt("rowHeight", d.rowHeight, DesignBounds.ROW_HEIGHT_MIN, DesignBounds.ROW_HEIGHT_MAX),
            rowSpacing = o.optClampedInt("rowSpacing", d.rowSpacing, DesignBounds.ROW_SPACING_MIN, DesignBounds.ROW_SPACING_MAX),
            showArtist = o.optBool("showArtist", d.showArtist),
            showAlbum = o.optBool("showAlbum", d.showAlbum),
            showMetadata = o.optBool("showMetadata", d.showMetadata),
            showFavorite = o.optBool("showFavorite", d.showFavorite),
            showMenu = o.optBool("showMenu", d.showMenu),
            showIndex = o.optBool("showIndex", d.showIndex),
            showItemBackground = o.optBool("showItemBackground", d.showItemBackground),
            showItemBorder = o.optBool("showItemBorder", d.showItemBorder),
            selectedItemAccent = o.optBool("selectedItemAccent", d.selectedItemAccent),
            selectedBackgroundAlpha = o.optClampedFloat("selectedBackgroundAlpha", d.selectedBackgroundAlpha, 0f, 0.4f),
            cornerRadius = o.optClampedInt("cornerRadius", d.cornerRadius, DesignBounds.CORNER_RADIUS_MIN, DesignBounds.CORNER_RADIUS_MAX),
            gridColumns = o.optClampedInt("gridColumns", d.gridColumns, DesignBounds.COLUMNS_MIN, DesignBounds.COLUMNS_MAX),
            coverShape = o.opt("coverShape") { it.lowercase() }.let { if (it == "circle") "circle" else "rounded" },
            titleSize = o.optClampedFloat("titleSize", d.titleSize, DesignBounds.FONT_SIZE_MIN, DesignBounds.FONT_SIZE_MAX),
            artistSize = o.optClampedFloat("artistSize", d.artistSize, DesignBounds.FONT_SIZE_MIN, DesignBounds.FONT_SIZE_MAX),
            metadataSize = o.optClampedFloat("metadataSize", d.metadataSize, DesignBounds.FONT_SIZE_MIN, DesignBounds.FONT_SIZE_MAX),
            titleWeight = o.optClampedInt("titleWeight", d.titleWeight, DesignBounds.WEIGHT_MIN, DesignBounds.WEIGHT_MAX),
            artistWeight = o.optClampedInt("artistWeight", d.artistWeight, DesignBounds.WEIGHT_MIN, DesignBounds.WEIGHT_MAX),
            titleMaxLines = o.optClampedInt("titleMaxLines", d.titleMaxLines, DesignBounds.MAX_LINES_MIN, DesignBounds.MAX_LINES_MAX),
            infoOrder = order.takeIf { it.isNotEmpty() } ?: d.infoOrder,
            itemPaddingH = o.optClampedInt("itemPaddingH", d.itemPaddingH, 0, 24),
            itemPaddingV = o.optClampedInt("itemPaddingV", d.itemPaddingV, 0, 24),
        )
    }

    private fun parseColors(o: JSONObject?): DesignColors {
        if (o == null) return DesignColors()
        return DesignColors(
            light = parsePalette(o.optJSONObject("light")),
            dark = parsePalette(o.optJSONObject("dark")),
            gradientDirection = GradientDirection.fromId(o.optString("gradientDirection")) ?: GradientDirection.Vertical,
        )
    }

    private fun parsePalette(o: JSONObject?): ColorPalette {
        if (o == null) return ColorPalette()
        val bg = o.optJSONObject("background")
        val text = o.optJSONObject("text")
        val gradient = o.optJSONObject("gradient")
        return ColorPalette(
            primary = o.optHex("primary"),
            secondary = o.optHex("secondary"),
            accent = o.optHex("accent"),
            backgroundTop = bg?.optHex("top"),
            backgroundMid = bg?.optHex("mid") ?: bg?.optHex("middle"),
            backgroundBottom = bg?.optHex("bottom"),
            surface = o.optHex("surface"),
            surfaceElevated = o.optHex("surfaceElevated"),
            textPrimary = text?.optHex("primary"),
            textSecondary = text?.optHex("secondary"),
            textTertiary = text?.optHex("tertiary"),
            icon = o.optHex("icon"),
            border = o.optHex("border"),
            separator = o.optHex("separator"),
            active = o.optHex("active"),
            selected = o.optHex("selected"),
            success = o.optHex("success"),
            error = o.optHex("error"),
            gradientStart = gradient?.optHex("start"),
            gradientEnd = gradient?.optHex("end"),
        )
    }

    private fun parseTypography(o: JSONObject?, base: TypographyConfig): TypographyConfig {
        if (o == null) return base
        val d = TypographyConfig()
        return TypographyConfig(
            fontFamily = FontChoice.fromId(o.optString("fontFamily")) ?: base.fontFamily,
            scale = o.optClampedFloat("scale", base.scale, DesignBounds.SCALE_MIN, DesignBounds.SCALE_MAX),
            lineHeightScale = o.optClampedFloat("lineHeightScale", base.lineHeightScale, DesignBounds.LINE_HEIGHT_MIN, DesignBounds.LINE_HEIGHT_MAX),
            letterSpacing = o.optClampedFloat("letterSpacing", base.letterSpacing, DesignBounds.LETTER_SPACING_MIN, DesignBounds.LETTER_SPACING_MAX),
            titleWeight = o.optClampedInt("titleWeight", base.titleWeight, DesignBounds.WEIGHT_MIN, DesignBounds.WEIGHT_MAX),
            bodyWeight = o.optClampedInt("bodyWeight", base.bodyWeight, DesignBounds.WEIGHT_MIN, DesignBounds.WEIGHT_MAX),
            captionWeight = o.optClampedInt("captionWeight", base.captionWeight, DesignBounds.WEIGHT_MIN, DesignBounds.WEIGHT_MAX),
            align = TextAlignChoice.fromId(o.optString("align")) ?: base.align,
            maxLines = o.optClampedInt("maxLines", base.maxLines, DesignBounds.MAX_LINES_MIN, DesignBounds.MAX_LINES_MAX),
            overflow = TextOverflowChoice.fromId(o.optString("overflow")) ?: base.overflow,
        )
    }

    private fun parseSpacing(o: JSONObject?, base: SpacingConfig): SpacingConfig {
        if (o == null) return base
        return SpacingConfig(
            screenPadding = o.optClampedInt("screenPadding", base.screenPadding, DesignBounds.SCREEN_PADDING_MIN, DesignBounds.SCREEN_PADDING_MAX),
            sectionGap = o.optClampedInt("sectionGap", base.sectionGap, DesignBounds.SECTION_GAP_MIN, DesignBounds.SECTION_GAP_MAX),
            itemSpacing = o.optClampedInt("itemSpacing", base.itemSpacing, DesignBounds.ITEM_SPACING_MIN, DesignBounds.ITEM_SPACING_MAX),
            cardPadding = o.optClampedInt("cardPadding", base.cardPadding, DesignBounds.CARD_PADDING_MIN, DesignBounds.CARD_PADDING_MAX),
            buttonGap = o.optClampedInt("buttonGap", base.buttonGap, 4, 24),
            groupGap = o.optClampedInt("groupGap", base.groupGap, 8, 36),
            compactGap = o.optClampedInt("compactGap", base.compactGap, DesignBounds.COMPACT_GAP_MIN, DesignBounds.COMPACT_GAP_MAX),
            iconSize = o.optClampedInt("iconSize", base.iconSize, DesignBounds.ICON_SIZE_MIN, DesignBounds.ICON_SIZE_MAX),
            coverSize = o.optClampedInt("coverSize", base.coverSize, DesignBounds.COVER_SIZE_MIN, DesignBounds.COVER_SIZE_MAX),
            rowHeight = o.optClampedInt("rowHeight", base.rowHeight, DesignBounds.ROW_HEIGHT_MIN, DesignBounds.ROW_HEIGHT_MAX),
            buttonHeight = o.optClampedInt("buttonHeight", base.buttonHeight, DesignBounds.BUTTON_HEIGHT_MIN, DesignBounds.BUTTON_HEIGHT_MAX),
            touchTarget = o.optClampedInt("touchTarget", base.touchTarget, DesignBounds.TOUCH_TARGET_MIN, DesignBounds.TOUCH_TARGET_MAX),
            gridColumns = o.optClampedInt("gridColumns", base.gridColumns, DesignBounds.COLUMNS_MIN, DesignBounds.COLUMNS_MAX),
        )
    }

    private fun parseShapes(o: JSONObject?, base: ShapeConfig): ShapeConfig {
        if (o == null) return base
        return ShapeConfig(
            cornerRadius = o.optClampedInt("cornerRadius", base.cornerRadius, DesignBounds.CORNER_RADIUS_MIN, DesignBounds.CORNER_RADIUS_MAX),
            cardRadius = o.optClampedInt("cardRadius", base.cardRadius, DesignBounds.CORNER_RADIUS_MIN, DesignBounds.CORNER_RADIUS_MAX),
            sheetRadius = o.optClampedInt("sheetRadius", base.sheetRadius, DesignBounds.SHEET_RADIUS_MIN, DesignBounds.SHEET_RADIUS_MAX),
            borderWidth = o.optClampedFloat("borderWidth", base.borderWidth, DesignBounds.BORDER_WIDTH_MIN, DesignBounds.BORDER_WIDTH_MAX),
            borderOpacity = o.optClampedFloat("borderOpacity", base.borderOpacity, DesignBounds.OPACITY_MIN, DesignBounds.OPACITY_MAX),
            backgroundOpacity = o.optClampedFloat("backgroundOpacity", base.backgroundOpacity, DesignBounds.OPACITY_MIN, DesignBounds.OPACITY_MAX),
            glassTransparency = o.optClampedFloat("glassTransparency", base.glassTransparency, DesignBounds.OPACITY_MIN, DesignBounds.OPACITY_MAX),
            blur = o.optClampedFloat("blur", base.blur, DesignBounds.OPACITY_MIN, DesignBounds.OPACITY_MAX),
            shadowElevation = o.optClampedInt("shadowElevation", base.shadowElevation, DesignBounds.SHADOW_ELEVATION_MIN, DesignBounds.SHADOW_ELEVATION_MAX),
            shadowOpacity = o.optClampedFloat("shadowOpacity", base.shadowOpacity, 0f, DesignBounds.SHADOW_OPACITY_MAX),
            gradientDirection = GradientDirection.fromId(o.optString("gradientDirection")) ?: base.gradientDirection,
        )
    }

    private fun parseMotion(o: JSONObject?, base: MotionConfig): MotionConfig {
        if (o == null) return base
        return MotionConfig(
            durationMs = o.optClampedInt("durationMs", base.durationMs, DesignBounds.DURATION_MIN, DesignBounds.DURATION_MAX),
            easing = EasingChoice.fromId(o.optString("easing")) ?: base.easing,
            fade = o.optBool("fade", base.fade),
            scale = o.optBool("scale", base.scale),
            slide = o.optBool("slide", base.slide),
            blurTransition = o.optBool("blurTransition", base.blurTransition),
        )
    }

    private fun parseComponents(o: JSONObject?, base: ComponentsConfig): ComponentsConfig {
        if (o == null) return base
        fun pick(key: String, fallback: String): String {
            val value = o.opt("$key") { it.trim().lowercase() } ?: return fallback
            return if (DesignRegistry.supports(key, value)) value else fallback
        }
        return ComponentsConfig(
            buttons = pick("buttons", base.buttons),
            iconButtons = pick("iconButtons", base.iconButtons),
            songItems = pick("songItems", base.songItems),
            albumItems = pick("albumItems", base.albumItems),
            playlistItems = pick("playlistItems", base.playlistItems),
            navigationBar = pick("navigationBar", base.navigationBar),
            bottomSheets = pick("bottomSheets", base.bottomSheets),
            dialogs = pick("dialogs", base.dialogs),
            searchBars = pick("searchBars", base.searchBars),
            chips = pick("chips", base.chips),
            tabs = pick("tabs", base.tabs),
            sectionHeaders = pick("sectionHeaders", base.sectionHeaders),
            miniPlayer = pick("miniPlayer", base.miniPlayer),
        )
    }

    private fun parseLayout(o: JSONObject?, base: LayoutConfig): LayoutConfig {
        if (o == null) return base
        val screens = HashMap<String, HomeScreenConfig>()
        o.optJSONObject("screens")?.optJSONObject("home")?.let { home ->
            val sections = ArrayList<ScreenSection>()
            val seen = HashSet<String>()
            home.optJSONArray("sections")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    if (id in DesignRegistry.homeSectionIds && seen.add(id)) {
                        sections += ScreenSection(id, item.optBool("visible", true), i)
                    }
                }
            }
            screens["home"] = HomeScreenConfig(sections.takeIf { it.isNotEmpty() })
        }
        return LayoutConfig(
            alignment = TextAlignChoice.fromId(o.optString("alignment")) ?: base.alignment,
            showSectionSubtitles = o.optBool("showSectionSubtitles", base.showSectionSubtitles),
            screens = screens,
        )
    }

    // ---- typed JSON helpers -------------------------------------------------

    private fun JSONObject.optBool(key: String, fallback: Boolean): Boolean =
        if (has(key) && !isNull(key) && opt(key) is Boolean) optBoolean(key) else fallback

    private fun JSONObject.optClampedInt(key: String, fallback: Int, min: Int, max: Int): Int {
        if (!has(key) || isNull(key)) return fallback
        val value = when (val raw = opt(key)) {
            is Number -> raw.toDouble()
            is String -> raw.trim().toDoubleOrNull()
            else -> null
        } ?: return fallback
        if (!value.isFinite()) return fallback
        return value.roundToInt().coerceIn(min, max)
    }

    private fun JSONObject.optClampedFloat(key: String, fallback: Float, min: Float, max: Float): Float {
        if (!has(key) || isNull(key)) return fallback
        val value = when (val raw = opt(key)) {
            is Number -> raw.toDouble()
            is String -> raw.trim().toDoubleOrNull()
            else -> null
        } ?: return fallback
        if (!value.isFinite()) return fallback
        return value.toFloat().coerceIn(min, max)
    }

    private inline fun <T> JSONObject.opt(key: String, transform: (String) -> T): T? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) as? String ?: return null
        return transform(raw)
    }

    private fun JSONObject.optHex(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) as? String ?: return null
        return parseHexColor(raw)
    }
}

/** Parses "#RRGGBB" or "#AARRGGBB" into an ARGB long. Returns null when invalid. */
fun parseHexColor(raw: String): Long? {
    val value = raw.trim().removePrefix("#")
    if (value.length != 6 && value.length != 8) return null
    if (!value.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    val argb = if (value.length == 6) "FF$value" else value
    return argb.toLongOrNull(16)
}

// ---------------------------------------------------------------------------
// Design Presets
// ---------------------------------------------------------------------------

object DesignPresets {

    fun forId(id: DesignPresetId): DesignConfig = when (id) {
        DesignPresetId.LiquidGlass -> liquidGlass()
        DesignPresetId.Minimal -> minimal()
        DesignPresetId.Compact -> compact()
        DesignPresetId.Immersive -> immersive()
        DesignPresetId.Classic -> classic()
    }

    /** Existing Glasmio look: glass surfaces, 16dp page padding, capsule rows. */
    fun liquidGlass(): DesignConfig = DesignConfig(
        preset = DesignPresetId.LiquidGlass,
        typography = TypographyConfig(scale = 1f, titleWeight = 700, bodyWeight = 400),
        spacing = SpacingConfig(
            screenPadding = 16, sectionGap = 24, itemSpacing = 12, cardPadding = 14,
            iconSize = 20, coverSize = 52, rowHeight = 64, buttonHeight = 48, touchTarget = 48, gridColumns = 2,
        ),
        shapes = ShapeConfig(
            cornerRadius = 16, cardRadius = 18, sheetRadius = 38, borderWidth = 1f,
            borderOpacity = 0.2f, backgroundOpacity = 0.6f, glassTransparency = 0.5f, blur = 0.5f,
        ),
        motion = MotionConfig(durationMs = 220, easing = EasingChoice.Standard),
        components = ComponentsConfig(
            buttons = "prominent", chips = "prominent", sectionHeaders = "standard",
            albumItems = "glass", playlistItems = "glass", miniPlayer = "glass_capsule",
        ),
    )

    fun minimal(): DesignConfig = liquidGlass().copy(
        preset = DesignPresetId.Minimal,
        typography = TypographyConfig(scale = 0.97f, titleWeight = 600, bodyWeight = 400, letterSpacing = 0f),
        spacing = SpacingConfig(
            screenPadding = 20, sectionGap = 28, itemSpacing = 8, cardPadding = 12,
            iconSize = 20, coverSize = 48, rowHeight = 60, buttonHeight = 44, touchTarget = 48, gridColumns = 2,
        ),
        shapes = ShapeConfig(
            cornerRadius = 12, cardRadius = 14, sheetRadius = 28, borderWidth = 1f,
            borderOpacity = 0.12f, backgroundOpacity = 0.78f, glassTransparency = 0.25f, blur = 0.35f,
            shadowElevation = 2, shadowOpacity = 0.08f,
        ),
        motion = MotionConfig(durationMs = 180, easing = EasingChoice.Decelerate, fade = true, scale = false, slide = true),
        components = ComponentsConfig(
            buttons = "quiet", chips = "quiet", sectionHeaders = "minimal",
            albumItems = "flat", playlistItems = "flat", miniPlayer = "solid_bar",
        ),
    )

    fun compact(): DesignConfig = liquidGlass().copy(
        preset = DesignPresetId.Compact,
        typography = TypographyConfig(scale = 0.92f, lineHeightScale = 0.95f, titleWeight = 600, bodyWeight = 400),
        spacing = SpacingConfig(
            screenPadding = 12, sectionGap = 16, itemSpacing = 6, cardPadding = 10,
            buttonGap = 8, groupGap = 14, compactGap = 4, iconSize = 18, coverSize = 44,
            rowHeight = 54, buttonHeight = 40, touchTarget = 48, gridColumns = 3,
        ),
        shapes = ShapeConfig(
            cornerRadius = 12, cardRadius = 14, sheetRadius = 28, borderWidth = 0.5f,
            borderOpacity = 0.16f, backgroundOpacity = 0.68f, glassTransparency = 0.4f, blur = 0.45f,
        ),
        motion = MotionConfig(durationMs = 160, easing = EasingChoice.Decelerate, fade = true, scale = false, slide = false),
        components = ComponentsConfig(
            buttons = "glass", chips = "glass", sectionHeaders = "minimal",
            albumItems = "flat", playlistItems = "flat", miniPlayer = "solid_bar",
        ),
    )

    fun immersive(): DesignConfig = liquidGlass().copy(
        preset = DesignPresetId.Immersive,
        typography = TypographyConfig(scale = 1.06f, lineHeightScale = 1.05f, titleWeight = 800, bodyWeight = 400, letterSpacing = 0.1f),
        spacing = SpacingConfig(
            screenPadding = 20, sectionGap = 32, itemSpacing = 16, cardPadding = 18,
            groupGap = 24, iconSize = 22, coverSize = 64, rowHeight = 80, buttonHeight = 52,
            touchTarget = 52, gridColumns = 2,
        ),
        shapes = ShapeConfig(
            cornerRadius = 22, cardRadius = 26, sheetRadius = 44, borderWidth = 1.2f,
            borderOpacity = 0.28f, backgroundOpacity = 0.46f, glassTransparency = 0.35f, blur = 0.7f,
            shadowElevation = 14, shadowOpacity = 0.28f,
        ),
        motion = MotionConfig(durationMs = 320, easing = EasingChoice.Spring, fade = true, scale = true, slide = true, blurTransition = true),
        components = ComponentsConfig(
            buttons = "prominent", chips = "prominent", sectionHeaders = "accent",
            albumItems = "glass", playlistItems = "glass", miniPlayer = "glass_capsule",
        ),
    )

    fun classic(): DesignConfig = liquidGlass().copy(
        preset = DesignPresetId.Classic,
        typography = TypographyConfig(fontFamily = FontChoice.Default, scale = 1f, titleWeight = 700, bodyWeight = 400),
        spacing = SpacingConfig(
            screenPadding = 16, sectionGap = 24, itemSpacing = 12, cardPadding = 14,
            iconSize = 20, coverSize = 56, rowHeight = 72, buttonHeight = 48, touchTarget = 48, gridColumns = 2,
        ),
        shapes = ShapeConfig(
            cornerRadius = 14, cardRadius = 16, sheetRadius = 32, borderWidth = 1f,
            borderOpacity = 0.24f, backgroundOpacity = 0.7f, glassTransparency = 0.55f, blur = 0.5f,
        ),
        motion = MotionConfig(durationMs = 240, easing = EasingChoice.Standard),
        components = ComponentsConfig(
            buttons = "glass", chips = "glass", sectionHeaders = "standard",
            albumItems = "outlined", playlistItems = "outlined", miniPlayer = "solid_bar",
        ),
    )
}
