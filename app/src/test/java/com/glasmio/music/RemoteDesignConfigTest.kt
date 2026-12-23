package com.glasmio.music

import com.glasmio.music.config.RemoteConfig
import com.glasmio.music.design.DesignBounds
import com.glasmio.music.design.DesignConfig
import com.glasmio.music.design.DesignConfigParser
import com.glasmio.music.design.DesignPresetId
import com.glasmio.music.design.DesignPresets
import com.glasmio.music.design.DesignRegistry
import com.glasmio.music.design.FontChoice
import com.glasmio.music.design.SongDisplayStyle
import com.glasmio.music.design.SongInfoLine
import com.glasmio.music.design.parseHexColor
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteDesignConfigTest {

    private val appCode = 101009

    private val legacyConfig = """
        {
          "configVersion": 1,
          "minAppVersionCode": 1,
          "sections": [
            { "id": "appearance", "visible": true, "order": 2 },
            { "id": "about", "visible": false, "order": 1 }
          ],
          "features": { "lyrics": true },
          "texts": { "home_tagline": "Hi" },
          "defaultTheme": "Emerald"
        }
    """.trimIndent()

    private fun v2(extra: String): String = """
        { "configVersion": 2, "minAppVersionCode": 1 $extra }
    """.trimIndent()

    @Test
    fun legacyConfigStillParsesAndKeepsBehavior() {
        val config = RemoteConfig.parse(legacyConfig, 0, appCode)
        assertNotNull(config)
        assertEquals(1, config!!.configVersion)
        val ordered = config.orderedSectionIds(RemoteConfig.SECTION_IDS)
        assertEquals("appearance", ordered.first())
        assertFalse(ordered.contains("about"))
        assertEquals(RemoteConfig.SECTION_IDS.size - 1, ordered.size)
        assertFalse(config.sections!!.first { it.id == "about" }.visible)
        assertTrue(config.featureEnabled("lyrics"))
        assertEquals("Hi", config.texts["home_tagline"])
        // Remote design absent -> local liquid_glass preset + compact list default.
        assertEquals(DesignPresetId.LiquidGlass, config.design.preset)
        assertEquals(SongDisplayStyle.CompactList, config.songDisplay.globalPreset)
        assertEquals(SongDisplayStyle.CompactList, config.songDisplay.styleFor("library"))
    }

    @Test
    fun invalidJsonIsRejected() {
        assertNull(RemoteConfig.parse("{ not json", 0, appCode))
        assertNull(RemoteConfig.parse("[]", 0, appCode))
    }

    @Test
    fun versionRulesAreEnforced() {
        assertNotNull(RemoteConfig.parse(legacyConfig, 1, appCode)) // same version allowed (refresh)
        assertNull(RemoteConfig.parse(legacyConfig, 5, appCode)) // downgrade rejected
        assertNull(RemoteConfig.parse("""{"configVersion": 2, "minAppVersionCode": 999999}""", 0, appCode))
        assertNull(RemoteConfig.parse("""{"configVersion": 0}""", 0, appCode))
        assertNotNull(RemoteConfig.parse(v2(""), 1, appCode))
    }

    @Test
    fun unknownDefaultThemeIsRejectedWholeConfig() {
        assertNull(RemoteConfig.parse(v2(""", "defaultTheme": "Neon" """), 0, appCode))
    }

    @Test
    fun unknownSectionIdIsRejectedWholeConfig() {
        val raw = """
            { "configVersion": 2, "sections": [ { "id": "made_up", "visible": true, "order": 1 } ] }
        """.trimIndent()
        assertNull(RemoteConfig.parse(raw, 0, appCode))
    }

    @Test
    fun presetAppliesCoherentDesignSystem() {
        val raw = v2(""", "design": { "preset": "immersive" } """)
        val config = RemoteConfig.parse(raw, 0, appCode)!!
        assertEquals(DesignPresetId.Immersive, config.design.preset)
        assertEquals(DesignPresets.immersive().spacing, config.design.spacing)
        assertEquals(DesignPresets.immersive().components, config.design.components)
        assertEquals(DesignPresets.immersive().motion, config.design.motion)
        assertEquals(DesignPresets.immersive().shapes, config.design.shapes)
    }

    @Test
    fun allPresetsExistAndAreDistinct() {
        val configs = DesignPresetId.entries.map { DesignPresets.forId(it) }
        assertEquals(5, configs.size)
        assertEquals(5, configs.map { it.spacing }.toSet().size)
        assertEquals(5, configs.map { it.components }.toSet().size)
        assertEquals(5, configs.map { it.shapes }.toSet().size)
    }

    @Test
    fun componentRegistryDefaultsAreSupported() {
        val components = DesignRegistry.components
        assertEquals(13, components.size)
        assertTrue(components.any { it.id == "songItems" && it.variants.containsAll(SongDisplayStyle.entries.map { s -> s.id }) })
        components.forEach { spec ->
            val default = spec.defaults.getValue("variant")
            assertTrue("${spec.id} default $default must be a known variant", spec.variants.contains(default))
        }
        DesignPresetId.entries.forEach { id ->
            val p = DesignPresets.forId(id).components
            val values = mapOf(
                "buttons" to p.buttons, "iconButtons" to p.iconButtons, "songItems" to p.songItems,
                "albumItems" to p.albumItems, "playlistItems" to p.playlistItems,
                "navigationBar" to p.navigationBar, "bottomSheets" to p.bottomSheets,
                "dialogs" to p.dialogs, "searchBars" to p.searchBars, "chips" to p.chips,
                "tabs" to p.tabs, "sectionHeaders" to p.sectionHeaders, "miniPlayer" to p.miniPlayer,
            )
            values.forEach { (key, value) ->
                assertTrue("$id/$key=$value is not registered", DesignRegistry.supports(key, value))
            }
        }
    }

    @Test
    fun invalidValuesAreClampedOrIgnored() {
        val raw = v2(
            """,
            "design": {
              "preset": "minimal",
              "colors": {
                "light": { "primary": "#0E9F6E", "accent": "not-a-color", "text": { "primary": "#112233" }, "bogus": "#FFFFFF" },
                "dark": { "accent": "#34D399" },
                "gradientDirection": "sideways"
              },
              "typography": { "fontFamily": "comic-sans", "scale": 99, "letterSpacing": -99, "titleWeight": 1000, "align": "middle", "overflow": "scroll" },
              "spacing": { "screenPadding": 999, "itemSpacing": -4, "coverSize": 500, "touchTarget": 4, "gridColumns": 9 },
              "shapes": { "cornerRadius": 900, "borderOpacity": -2, "gradientDirection": "diagonal" },
              "motion": { "durationMs": 99999, "easing": "bounce" },
              "components": { "buttons": "neon", "albumItems": "flat", "songItems": "unknown_style", "madeUp": "x" },
              "layout": {
                "screens": { "home": { "sections": [
                  { "id": "favorites", "visible": true },
                  { "id": "made_up", "visible": true },
                  { "id": "albums", "visible": false },
                  { "id": "favorites", "visible": false }
                ] } }
              }
            }
            """.trimIndent(),
        )
        val config = RemoteConfig.parse(raw, 0, appCode)!!
        val d = config.design
        // colors
        assertEquals(0xFF0E9F6EL, d.colors.light.primary)
        assertNull(d.colors.light.accent)
        assertEquals(0xFF112233L, d.colors.light.textPrimary)
        assertEquals(0xFF34D399L, d.colors.dark.accent)
        // typography kept base on invalid enums, clamped numbers
        assertEquals(FontChoice.Default, d.typography.fontFamily)
        assertEquals(DesignBounds.SCALE_MAX, d.typography.scale, 0.0001f)
        assertEquals(DesignBounds.LETTER_SPACING_MIN, d.typography.letterSpacing, 0.0001f)
        assertEquals(DesignBounds.WEIGHT_MAX, d.typography.titleWeight)
        // spacing clamped
        assertEquals(DesignBounds.SCREEN_PADDING_MAX, d.spacing.screenPadding)
        assertEquals(DesignBounds.ITEM_SPACING_MIN, d.spacing.itemSpacing)
        assertEquals(DesignBounds.COVER_SIZE_MAX, d.spacing.coverSize)
        assertEquals(DesignBounds.TOUCH_TARGET_MIN, d.spacing.touchTarget)
        assertEquals(DesignBounds.COLUMNS_MAX, d.spacing.gridColumns)
        // shapes clamped
        assertEquals(DesignBounds.CORNER_RADIUS_MAX, d.shapes.cornerRadius)
        assertEquals(0f, d.shapes.borderOpacity, 0.0001f)
        // motion clamped
        assertEquals(DesignBounds.DURATION_MAX, d.motion.durationMs)
        assertEquals("decelerate", d.motion.easing.id) // invalid -> minimal preset fallback
        // components: invalid ignored (preset value kept), valid applied
        assertEquals("quiet", d.components.buttons)
        assertEquals("flat", d.components.albumItems)
        // layout: order kept, unknown + duplicate ignored, hidden flag kept
        val sections = config.design.layout.screens["home"]!!.sections!!
        assertEquals(listOf("favorites", "albums"), sections.map { it.id })
        assertFalse(sections.first { it.id == "albums" }.visible)
        // songDisplay absent -> defaults
        assertEquals(SongDisplayStyle.CompactList, config.songDisplay.styleFor("home"))
    }

    @Test
    fun homeSectionOrderComesFromRemoteWithMissingAppended() {
        val raw = v2(
            """,
            "design": { "preset": "liquid_glass", "layout": { "screens": { "home": { "sections": [
              { "id": "favorites", "visible": true },
              { "id": "recently_played", "visible": false }
            ] } } } }
            """.trimIndent(),
        )
        val config = RemoteConfig.parse(raw, 0, appCode)!!
        val sections = config.design.layout.screens["home"]!!.sections!!
        assertEquals(listOf("favorites", "recently_played"), sections.map { it.id })
        assertFalse(sections.first { it.id == "recently_played" }.visible)
        assertEquals(7, DesignRegistry.homeSectionIds.size)
    }

    @Test
    fun songDisplaySchemaParsesEveryOption() {
        val raw = v2(
            """,
            "songDisplay": {
              "enabled": true,
              "globalPreset": "grid",
              "applyToAllScreens": false,
              "screens": {
                "home": "compact_list",
                "library": "large_list",
                "albums": "card_list",
                "playlists": "grid",
                "favorites": "compact_list",
                "search": "large_list",
                "recently_played": "compact_list",
                "recently_added": "card_list",
                "most_played": "compact_list",
                "unknown_screen": "grid"
              },
              "appearance": {
                "coverSize": 58,
                "rowHeight": 72,
                "rowSpacing": 14,
                "showArtist": false,
                "showAlbum": true,
                "showMetadata": false,
                "showFavorite": false,
                "showMenu": true,
                "showIndex": true,
                "showItemBackground": true,
                "showItemBorder": true,
                "selectedItemAccent": false,
                "selectedBackgroundAlpha": 0.2,
                "cornerRadius": 14,
                "gridColumns": 3,
                "coverShape": "circle",
                "titleSize": 16.5,
                "artistSize": 13.5,
                "metadataSize": 12.5,
                "titleWeight": 700,
                "artistWeight": 500,
                "titleMaxLines": 2,
                "infoOrder": ["title", "metadata", "artist", "album", "bogus"],
                "itemPaddingH": 6,
                "itemPaddingV": 4
              }
            }
            """.trimIndent(),
        )
        val config = RemoteConfig.parse(raw, 0, appCode)!!
        val s = config.songDisplay
        assertTrue(s.enabled)
        assertEquals(SongDisplayStyle.Grid, s.globalPreset)
        assertFalse(s.applyToAllScreens)
        assertEquals(SongDisplayStyle.CompactList, s.styleFor("home"))
        assertEquals(SongDisplayStyle.LargeList, s.styleFor("library"))
        assertEquals(SongDisplayStyle.CardList, s.styleFor("albums"))
        assertEquals(SongDisplayStyle.Grid, s.styleFor("playlists"))
        assertEquals(SongDisplayStyle.CompactList, s.styleFor("favorites"))
        assertEquals(SongDisplayStyle.LargeList, s.styleFor("search"))
        assertFalse(s.screens.containsKey("unknown_screen"))
        // applyToAllScreens=false: unlisted screen keeps built-in default
        assertEquals(SongDisplayStyle.CompactList, s.styleFor("library".replace("library", "unlisted")))
        val a = s.appearance
        assertEquals(58, a.coverSize)
        assertEquals(72, a.rowHeight)
        assertEquals(14, a.rowSpacing)
        assertFalse(a.showArtist)
        assertTrue(a.showAlbum)
        assertFalse(a.showMetadata)
        assertFalse(a.showFavorite)
        assertTrue(a.showMenu)
        assertTrue(a.showIndex)
        assertTrue(a.showItemBackground)
        assertTrue(a.showItemBorder)
        assertFalse(a.selectedItemAccent)
        assertEquals(0.2f, a.selectedBackgroundAlpha, 0.0001f)
        assertEquals(14, a.cornerRadius)
        assertEquals(3, a.gridColumns)
        assertEquals("circle", a.coverShape)
        assertEquals(16.5f, a.titleSize, 0.0001f)
        assertEquals(13.5f, a.artistSize, 0.0001f)
        assertEquals(12.5f, a.metadataSize, 0.0001f)
        assertEquals(700, a.titleWeight)
        assertEquals(500, a.artistWeight)
        assertEquals(2, a.titleMaxLines)
        assertEquals(listOf(SongInfoLine.Title, SongInfoLine.Metadata, SongInfoLine.Artist, SongInfoLine.Album), a.infoOrder)
        assertEquals(6, a.itemPaddingH)
        assertEquals(4, a.itemPaddingV)
    }

    @Test
    fun songDisplayGlobalPresetAppliesWhenAllowed() {
        val raw = v2(""", "songDisplay": { "globalPreset": "large_list", "applyToAllScreens": true } """)
        val s = RemoteConfig.parse(raw, 0, appCode)!!.songDisplay
        DesignRegistry.songScreenIds.forEach { screen ->
            assertEquals(SongDisplayStyle.LargeList, s.styleFor(screen))
        }
    }

    @Test
    fun songDisplayDisabledFallsBackToBuiltInDefault() {
        val raw = v2(""", "songDisplay": { "enabled": false, "globalPreset": "grid", "screens": { "home": "large_list" } } """)
        val s = RemoteConfig.parse(raw, 0, appCode)!!.songDisplay
        assertEquals(SongDisplayStyle.CompactList, s.styleFor("home"))
        assertEquals(SongDisplayStyle.CompactList, s.styleFor("library"))
    }

    @Test
    fun songDisplayInvalidValuesFallbackAndClamp() {
        val raw = v2(
            """,
            "songDisplay": {
              "enabled": "yes",
              "globalPreset": "masonry",
              "applyToAllScreens": 12,
              "screens": { "home": "carousel", "library": "grid" },
              "appearance": {
                "coverSize": 999, "rowHeight": 1, "rowSpacing": -5, "selectedBackgroundAlpha": 9,
                "cornerRadius": -4, "gridColumns": 99, "coverShape": "star",
                "titleSize": 1, "artistSize": 400, "titleWeight": 50, "titleMaxLines": 99,
                "infoOrder": ["bogus", "title"], "showArtist": "no"
              }
            }
            """.trimIndent(),
        )
        val config = RemoteConfig.parse(raw, 0, appCode)!!
        val s = config.songDisplay
        assertTrue(s.enabled)
        assertEquals(SongDisplayStyle.CompactList, s.globalPreset)
        assertTrue(s.applyToAllScreens)
        assertEquals(SongDisplayStyle.Grid, s.screens["library"])
        assertNull(s.screens["home"])
        val a = s.appearance
        assertEquals(DesignBounds.COVER_SIZE_MAX, a.coverSize)
        assertEquals(DesignBounds.ROW_HEIGHT_MIN, a.rowHeight)
        assertEquals(0, a.rowSpacing)
        assertEquals(0.4f, a.selectedBackgroundAlpha, 0.0001f)
        assertEquals(0, a.cornerRadius)
        assertEquals(4, a.gridColumns)
        assertEquals("rounded", a.coverShape)
        assertEquals(DesignBounds.FONT_SIZE_MIN, a.titleSize, 0.0001f)
        assertEquals(DesignBounds.FONT_SIZE_MAX, a.artistSize, 0.0001f)
        assertEquals(DesignBounds.WEIGHT_MIN, a.titleWeight)
        assertEquals(3, a.titleMaxLines)
        assertEquals(listOf(SongInfoLine.Title), a.infoOrder)
        assertTrue(a.showArtist)
    }

    @Test
    fun colorHexParsing() {
        assertEquals(0xFF0E9F6EL, parseHexColor("#0E9F6E"))
        assertEquals(0x80112233L, parseHexColor("80112233"))
        assertNull(parseHexColor("#12345"))
        assertNull(parseHexColor("#GGGGGG"))
        assertNull(parseHexColor("red"))
    }

    @Test
    fun fullConfigParsesDesignAndSongDisplayTogether() {
        val raw = """
            {
              "configVersion": 2,
              "design": {
                "preset": "liquid_glass",
                "colors": { "light": { "accent": "#0E9F6E" }, "dark": { "accent": "#34D399" } },
                "components": { "sectionHeaders": "accent", "miniPlayer": "solid_bar" }
              },
              "songDisplay": {
                "globalPreset": "compact_list",
                "screens": { "home": "compact_list" }
              }
            }
        """.trimIndent()
        val config = RemoteConfig.parse(raw, 0, appCode)
        assertNotNull(config)
        assertEquals("accent", config!!.design.components.sectionHeaders)
        assertEquals("solid_bar", config.design.components.miniPlayer)
        assertEquals(0xFF0E9F6EL, config.design.colors.light.accent)
        assertEquals(SongDisplayStyle.CompactList, config.songDisplay.styleFor("home"))
        // Blank config resolves the local liquid_glass preset
        assertEquals(DesignPresets.liquidGlass(), DesignConfigParser.parse(JSONObject("{}")))
    }
}
