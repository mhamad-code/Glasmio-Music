package com.glasmio.music.ui.theme

import androidx.compose.ui.graphics.Color
import com.glasmio.music.data.AlbumPalette
import com.glasmio.music.data.GlassThemePreset

/**
 * Base colors for each Glasmio glass theme. Used by the app chrome, by Now Playing
 * when dynamic album colors are off, and by the home screen widgets.
 */
object ThemePresets {

    fun accent(theme: GlassThemePreset, dark: Boolean): Color = when (theme) {
        GlassThemePreset.Emerald -> if (dark) Color(0xFF34D399) else Color(0xFF0E9F6E)
        GlassThemePreset.Midnight -> if (dark) Color(0xFF60A5FA) else Color(0xFF2563EB)
        GlassThemePreset.Frost -> if (dark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
        GlassThemePreset.Rose -> if (dark) Color(0xFFFB7185) else Color(0xFFE11D48)
    }

    /** Top, middle and bottom backdrop colors for the main app background. */
    fun background(theme: GlassThemePreset, dark: Boolean): List<Color> {
        val top: Color
        val mid: Color
        val bottom: Color
        if (dark) {
            when (theme) {
                GlassThemePreset.Emerald -> {
                    top = Color(0xFF07130F); mid = Color(0xFF0C1F18); bottom = Color(0xFF050B09)
                }
                GlassThemePreset.Midnight -> {
                    top = Color(0xFF06070B); mid = Color(0xFF0D1220); bottom = Color(0xFF04050A)
                }
                GlassThemePreset.Frost -> {
                    top = Color(0xFF08111A); mid = Color(0xFF0E1D2B); bottom = Color(0xFF050B11)
                }
                GlassThemePreset.Rose -> {
                    top = Color(0xFF15090E); mid = Color(0xFF25121B); bottom = Color(0xFF0B0508)
                }
            }
        } else {
            when (theme) {
                GlassThemePreset.Emerald -> {
                    top = Color(0xFFF4FBF7); mid = Color(0xFFE3F4EA); bottom = Color(0xFFD2EBDD)
                }
                GlassThemePreset.Midnight -> {
                    top = Color(0xFFF5F6FA); mid = Color(0xFFE7EAF3); bottom = Color(0xFFD8DDEB)
                }
                GlassThemePreset.Frost -> {
                    top = Color(0xFFF7FBFF); mid = Color(0xFFE6F1FB); bottom = Color(0xFFD5E7F6)
                }
                GlassThemePreset.Rose -> {
                    top = Color(0xFFFFF7F9); mid = Color(0xFFFBE6ED); bottom = Color(0xFFF4D5E0)
                }
            }
        }
        return listOf(top, mid, bottom)
    }

    /** Backdrop palette for Now Playing and widgets when dynamic album colors are off. */
    fun palette(theme: GlassThemePreset, dark: Boolean): AlbumPalette {
        val bg = background(theme, dark)
        return AlbumPalette(
            top = bg[0],
            mid = bg[1],
            bottom = bg[2],
            accent = accent(theme, dark),
        )
    }

    /** Opaque widget glass surface color tuned to the theme. */
    fun widgetBackground(theme: GlassThemePreset, dark: Boolean): Color {
        val bg = background(theme, dark)
        return if (dark) mix(bg[1], bg[2], 0.45f) else mix(bg[0], bg[1], 0.35f)
    }

    fun mix(a: Color, b: Color, fraction: Float): Color {
        val f = fraction.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * f,
            green = a.green + (b.green - a.green) * f,
            blue = a.blue + (b.blue - a.blue) * f,
            alpha = 1f,
        )
    }
}
