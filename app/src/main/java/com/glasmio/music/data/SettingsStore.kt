package com.glasmio.music.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.neoruaa.glasmio.core.DefaultGlassDiffusion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "glasmio_music_settings")

enum class ThemeMode { System, Light, Dark }
enum class AppLanguage { System, Arabic, English }
enum class LayoutOverride { Auto, Rtl, Ltr }
enum class SongDisplaySize { Small, Medium, Large }

/** User choice for song rows. Auto follows Remote Config (priority: user > remote > default). */
enum class SongStylePreference { Auto, CompactList, CardList, Grid, LargeList }
enum class GlassThemePreset { Emerald, Midnight, Frost, Rose }
enum class UpdateChannel { Stable, Beta }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val language: AppLanguage = AppLanguage.System,
    val layoutOverride: LayoutOverride = LayoutOverride.Auto,
    // Theme Studio
    val glassTheme: GlassThemePreset = GlassThemePreset.Emerald,
    val dynamicAlbumColors: Boolean = true,
    // Appearance
    val liquidGlassEnabled: Boolean = true,
    val reduceTransparency: Boolean = false,
    val adaptiveColorScheme: Boolean = false,
    /** Clear-to-tinted glass transparency (library diffusion). */
    val glassDiffusion: Float = DefaultGlassDiffusion,
    /** 0f..1f, 0.5f matches the library default frost radius. */
    val blurIntensity: Float = 0.5f,
    val animationEffects: Boolean = true,
    val reduceMotion: Boolean = false,
    // Appearance — song lists
    val songDisplaySize: SongDisplaySize = SongDisplaySize.Medium,
    val songStylePreference: SongStylePreference = SongStylePreference.Auto,
    // App Icon Studio
    val appIcon: String = "default",
    // Layout
    val separateNavItem: Boolean = true,
    val alwaysExpandNavigationBar: Boolean = false,
    // Playback
    val autoplayOnOpen: Boolean = false,
    val shuffleByDefault: Boolean = false,
    val repeatAllByDefault: Boolean = false,
    val playbackSpeed: Float = 1f,
    // Audio
    val equalizerEnabled: Boolean = false,
    val equalizerPreset: Int = -1,
    val bassBoostEnabled: Boolean = false,
    val bassBoostStrength: Float = 0.35f,
    // Library
    val minDurationSec: Int = 0,
    // Theme chosen explicitly by the user (Remote Config default no longer applies).
    val themeUserSet: Boolean = false,
    // GitHub update channel.
    val updateChannel: UpdateChannel = UpdateChannel.Stable,
)

/** Persists every user setting with DataStore. */
class SettingsStore(private val context: Context) {

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val language = stringPreferencesKey("language")
        val layoutOverride = stringPreferencesKey("layout_override")
        val glassTheme = stringPreferencesKey("glass_theme")
        val dynamicAlbumColors = booleanPreferencesKey("dynamic_album_colors")
        val liquidGlass = booleanPreferencesKey("liquid_glass_enabled")
        val reduceTransparency = booleanPreferencesKey("reduce_transparency")
        val adaptiveColor = booleanPreferencesKey("adaptive_color_scheme")
        val diffusion = floatPreferencesKey("glass_diffusion")
        val blurIntensity = floatPreferencesKey("blur_intensity")
        val animationEffects = booleanPreferencesKey("animation_effects")
        val reduceMotion = booleanPreferencesKey("reduce_motion")
        val songDisplaySize = stringPreferencesKey("song_display_size")
        val songStylePreference = stringPreferencesKey("song_style_preference")
        val appIcon = stringPreferencesKey("app_icon")
        val separateNav = booleanPreferencesKey("separate_nav_item")
        val alwaysExpand = booleanPreferencesKey("always_expand_nav")
        val autoplay = booleanPreferencesKey("autoplay_on_open")
        val shuffleDefault = booleanPreferencesKey("shuffle_default")
        val repeatDefault = booleanPreferencesKey("repeat_default")
        val speed = floatPreferencesKey("playback_speed")
        val eqEnabled = booleanPreferencesKey("equalizer_enabled")
        val eqPreset = intPreferencesKey("equalizer_preset")
        val bassEnabled = booleanPreferencesKey("bass_boost_enabled")
        val bassStrength = floatPreferencesKey("bass_boost_strength")
        val minDuration = intPreferencesKey("min_duration_sec")
        val themeUserSet = booleanPreferencesKey("theme_user_set")
        val updateChannel = stringPreferencesKey("update_channel")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val defaults = AppSettings()
        AppSettings(
            themeMode = prefs[Keys.themeMode].toEnum(ThemeMode.entries, defaults.themeMode),
            language = prefs[Keys.language].toEnum(AppLanguage.entries, defaults.language),
            layoutOverride = prefs[Keys.layoutOverride].toEnum(LayoutOverride.entries, defaults.layoutOverride),
            glassTheme = prefs[Keys.glassTheme].toEnum(GlassThemePreset.entries, defaults.glassTheme),
            dynamicAlbumColors = prefs[Keys.dynamicAlbumColors] ?: defaults.dynamicAlbumColors,
            liquidGlassEnabled = prefs[Keys.liquidGlass] ?: defaults.liquidGlassEnabled,
            reduceTransparency = prefs[Keys.reduceTransparency] ?: defaults.reduceTransparency,
            adaptiveColorScheme = prefs[Keys.adaptiveColor] ?: defaults.adaptiveColorScheme,
            glassDiffusion = prefs[Keys.diffusion] ?: defaults.glassDiffusion,
            blurIntensity = (prefs[Keys.blurIntensity] ?: defaults.blurIntensity).coerceIn(0f, 1f),
            animationEffects = prefs[Keys.animationEffects] ?: defaults.animationEffects,
            reduceMotion = prefs[Keys.reduceMotion] ?: defaults.reduceMotion,
            songDisplaySize = prefs[Keys.songDisplaySize].toEnum(SongDisplaySize.entries, defaults.songDisplaySize),
            songStylePreference = prefs[Keys.songStylePreference].toEnum(SongStylePreference.entries, defaults.songStylePreference),
            appIcon = prefs[Keys.appIcon] ?: defaults.appIcon,
            separateNavItem = prefs[Keys.separateNav] ?: defaults.separateNavItem,
            alwaysExpandNavigationBar = prefs[Keys.alwaysExpand] ?: defaults.alwaysExpandNavigationBar,
            autoplayOnOpen = prefs[Keys.autoplay] ?: defaults.autoplayOnOpen,
            shuffleByDefault = prefs[Keys.shuffleDefault] ?: defaults.shuffleByDefault,
            repeatAllByDefault = prefs[Keys.repeatDefault] ?: defaults.repeatAllByDefault,
            playbackSpeed = (prefs[Keys.speed] ?: defaults.playbackSpeed).coerceIn(0.5f, 2f),
            equalizerEnabled = prefs[Keys.eqEnabled] ?: defaults.equalizerEnabled,
            equalizerPreset = prefs[Keys.eqPreset] ?: defaults.equalizerPreset,
            bassBoostEnabled = prefs[Keys.bassEnabled] ?: defaults.bassBoostEnabled,
            bassBoostStrength = (prefs[Keys.bassStrength] ?: defaults.bassBoostStrength).coerceIn(0f, 1f),
            minDurationSec = prefs[Keys.minDuration] ?: defaults.minDurationSec,
            themeUserSet = prefs[Keys.themeUserSet] ?: defaults.themeUserSet,
            updateChannel = prefs[Keys.updateChannel].toEnum(UpdateChannel.entries, defaults.updateChannel),
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val current = AppSettings(
                themeMode = prefs[Keys.themeMode].toEnum(ThemeMode.entries, ThemeMode.System),
                language = prefs[Keys.language].toEnum(AppLanguage.entries, AppLanguage.System),
                layoutOverride = prefs[Keys.layoutOverride].toEnum(LayoutOverride.entries, LayoutOverride.Auto),
                glassTheme = prefs[Keys.glassTheme].toEnum(GlassThemePreset.entries, GlassThemePreset.Emerald),
                dynamicAlbumColors = prefs[Keys.dynamicAlbumColors] ?: true,
                liquidGlassEnabled = prefs[Keys.liquidGlass] ?: true,
                reduceTransparency = prefs[Keys.reduceTransparency] ?: false,
                adaptiveColorScheme = prefs[Keys.adaptiveColor] ?: false,
                glassDiffusion = prefs[Keys.diffusion] ?: DefaultGlassDiffusion,
                blurIntensity = prefs[Keys.blurIntensity] ?: 0.5f,
                animationEffects = prefs[Keys.animationEffects] ?: true,
                reduceMotion = prefs[Keys.reduceMotion] ?: false,
                songDisplaySize = prefs[Keys.songDisplaySize].toEnum(SongDisplaySize.entries, SongDisplaySize.Medium),
                songStylePreference = prefs[Keys.songStylePreference].toEnum(SongStylePreference.entries, SongStylePreference.Auto),
                appIcon = prefs[Keys.appIcon] ?: "default",
                separateNavItem = prefs[Keys.separateNav] ?: true,
                alwaysExpandNavigationBar = prefs[Keys.alwaysExpand] ?: false,
                autoplayOnOpen = prefs[Keys.autoplay] ?: false,
                shuffleByDefault = prefs[Keys.shuffleDefault] ?: false,
                repeatAllByDefault = prefs[Keys.repeatDefault] ?: false,
                playbackSpeed = prefs[Keys.speed] ?: 1f,
                equalizerEnabled = prefs[Keys.eqEnabled] ?: false,
                equalizerPreset = prefs[Keys.eqPreset] ?: -1,
                bassBoostEnabled = prefs[Keys.bassEnabled] ?: false,
                bassBoostStrength = prefs[Keys.bassStrength] ?: 0.35f,
                minDurationSec = prefs[Keys.minDuration] ?: 0,
                themeUserSet = prefs[Keys.themeUserSet] ?: false,
                updateChannel = prefs[Keys.updateChannel].toEnum(UpdateChannel.entries, UpdateChannel.Stable),
            )
            val next = transform(current)
            prefs[Keys.themeMode] = next.themeMode.name
            prefs[Keys.language] = next.language.name
            prefs[Keys.layoutOverride] = next.layoutOverride.name
            prefs[Keys.glassTheme] = next.glassTheme.name
            prefs[Keys.dynamicAlbumColors] = next.dynamicAlbumColors
            prefs[Keys.liquidGlass] = next.liquidGlassEnabled
            prefs[Keys.reduceTransparency] = next.reduceTransparency
            prefs[Keys.adaptiveColor] = next.adaptiveColorScheme
            prefs[Keys.diffusion] = next.glassDiffusion.coerceIn(0f, 1f)
            prefs[Keys.blurIntensity] = next.blurIntensity.coerceIn(0f, 1f)
            prefs[Keys.animationEffects] = next.animationEffects
            prefs[Keys.reduceMotion] = next.reduceMotion
            prefs[Keys.songDisplaySize] = next.songDisplaySize.name
            prefs[Keys.songStylePreference] = next.songStylePreference.name
            prefs[Keys.appIcon] = next.appIcon
            prefs[Keys.separateNav] = next.separateNavItem
            prefs[Keys.alwaysExpand] = next.alwaysExpandNavigationBar
            prefs[Keys.autoplay] = next.autoplayOnOpen
            prefs[Keys.shuffleDefault] = next.shuffleByDefault
            prefs[Keys.repeatDefault] = next.repeatAllByDefault
            prefs[Keys.speed] = next.playbackSpeed.coerceIn(0.5f, 2f)
            prefs[Keys.eqEnabled] = next.equalizerEnabled
            prefs[Keys.eqPreset] = next.equalizerPreset
            prefs[Keys.bassEnabled] = next.bassBoostEnabled
            prefs[Keys.bassStrength] = next.bassBoostStrength.coerceIn(0f, 1f)
            prefs[Keys.minDuration] = next.minDurationSec
            prefs[Keys.themeUserSet] = next.themeUserSet
            prefs[Keys.updateChannel] = next.updateChannel.name
        }
    }

    private fun <T : Enum<T>> String?.toEnum(values: List<T>, fallback: T): T =
        values.firstOrNull { it.name == this } ?: fallback
}
