package com.minimalist.wavelauncher.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.TextColorMode
import com.minimalist.wavelauncher.domain.model.ThemePreset

@Immutable
data class WaveVisualSpec(
    val preset: ThemePreset = ThemePreset.MATERIAL_YOU,
    val accentColor: Color = WaveCyan,
    val resolvedHomeTextColor: Color = Color.White,
    val cardBackgroundColor: Color = Color(0xCC121A26),
    val cardBorderColor: Color = Color(0x28FFFFFF),
    val overlayBackgroundColor: Color = Color(0xF00B121E),
    val isLightPreset: Boolean = false,
    val isGlassmorphism: Boolean = false,
    val isAmoledBlack: Boolean = false
)

val LocalWaveVisualSpec = staticCompositionLocalOf { WaveVisualSpec() }

object ThemePresets {

    val ACCENT_SWATCHES: List<Pair<String, Long>> = listOf(
        "Wave Cyan" to 0xFF7CE8FF,
        "Ocean Blue" to 0xFF38BDF8,
        "Emerald" to 0xFF34D399,
        "Violet" to 0xFFA78BFA,
        "Dracula Pink" to 0xFFFF79C6,
        "Amber Gold" to 0xFFFBBF24,
        "Coral" to 0xFFFB7185,
        "Nord Frost" to 0xFF88C0D0,
        "Pure White" to 0xFFFFFFFF
    )

    val TEXT_SWATCHES: List<Pair<String, Long>> = listOf(
        "Branco Puro" to 0xFFFFFFFF,
        "Gelo Suave" to 0xFFE2E8F0,
        "Creme Sépia" to 0xFFF5EBE0,
        "Amarelo Alto Contraste" to 0xFFFFD60A,
        "Ardósia Escuro" to 0xFF0F172A
    )

    fun labelFor(preset: ThemePreset): String = when (preset) {
        ThemePreset.MATERIAL_YOU -> "Material You Dinâmico"
        ThemePreset.AMOLED_BLACK -> "AMOLED Pure Black"
        ThemePreset.GLASSMORPHISM -> "Glassmorphism / Fosco"
        ThemePreset.MINIMAL_LIGHT -> "Minimalista Claro"
        ThemePreset.NORD -> "Nord"
        ThemePreset.DRACULA -> "Dracula"
        ThemePreset.SEPIA_WARM -> "Sepia / Warm"
        ThemePreset.HIGH_CONTRAST -> "High Contrast"
    }

    fun buildPresetSchemeAndSpec(
        settings: LauncherSettings,
        dynamicSchemeOrNull: ColorScheme?,
        wallpaperPrimaryAccent: Color?,
        isBrightWallpaper: Boolean,
        systemDark: Boolean
    ): Pair<ColorScheme, WaveVisualSpec> {
        val customAccent = settings.customAccentArgb?.let { Color(it.toInt()) }

        val (baseScheme, baseSpec) = when (settings.themePreset) {
            ThemePreset.MATERIAL_YOU -> {
                val fallbackAccent = wallpaperPrimaryAccent ?: WaveCyan
                val scheme = dynamicSchemeOrNull ?: if (systemDark) {
                    darkColorScheme(
                        primary = fallbackAccent,
                        secondary = WaveOcean,
                        background = WaveDeepNavy,
                        surface = WaveSurfaceDark,
                        onBackground = WaveTextLight,
                        onSurface = WaveTextLight
                    )
                } else {
                    lightColorScheme(
                        primary = WaveOcean,
                        secondary = WaveDeepNavy,
                        background = WaveSurfaceLight,
                        surface = WaveSurfaceLight,
                        onBackground = WaveTextDark,
                        onSurface = WaveTextDark
                    )
                }
                scheme to WaveVisualSpec(
                    preset = ThemePreset.MATERIAL_YOU,
                    accentColor = customAccent ?: scheme.primary,
                    resolvedHomeTextColor = Color.White,
                    cardBackgroundColor = Color(0xC2121A26),
                    cardBorderColor = Color.White.copy(alpha = 0.15f),
                    overlayBackgroundColor = Color(0xF00B121E),
                    isLightPreset = !systemDark
                )
            }

            ThemePreset.AMOLED_BLACK -> {
                val accent = customAccent ?: Color(0xFF00F5D4)
                val scheme = darkColorScheme(
                    primary = accent,
                    secondary = accent,
                    background = Color.Black,
                    surface = Color(0xFF050505),
                    onPrimary = Color.Black,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
                scheme to WaveVisualSpec(
                    preset = ThemePreset.AMOLED_BLACK,
                    accentColor = accent,
                    resolvedHomeTextColor = Color.White,
                    cardBackgroundColor = Color(0xEB000000),
                    cardBorderColor = Color.White.copy(alpha = 0.22f),
                    overlayBackgroundColor = Color(0xFA000000),
                    isAmoledBlack = true
                )
            }

            ThemePreset.GLASSMORPHISM -> {
                val accent = customAccent ?: Color(0xFF93E9FF)
                val scheme = darkColorScheme(
                    primary = accent,
                    secondary = Color(0xFFC4B5FD),
                    background = Color(0xFF0F172A),
                    surface = Color(0xCC162133),
                    onPrimary = Color(0xFF09111E),
                    onBackground = Color.White,
                    onSurface = Color.White
                )
                scheme to WaveVisualSpec(
                    preset = ThemePreset.GLASSMORPHISM,
                    accentColor = accent,
                    resolvedHomeTextColor = Color.White,
                    cardBackgroundColor = Color(0x591E293B),
                    cardBorderColor = Color.White.copy(alpha = 0.30f),
                    overlayBackgroundColor = Color(0xD90F172A),
                    isGlassmorphism = true
                )
            }

            ThemePreset.MINIMAL_LIGHT -> {
                val accent = customAccent ?: Color(0xFF0284C7)
                val scheme = lightColorScheme(
                    primary = accent,
                    secondary = Color(0xFF0F172A),
                    background = Color(0xFFF8FAFC),
                    surface = Color(0xF2FFFFFF),
                    onPrimary = Color.White,
                    onBackground = Color(0xFF0F172A),
                    onSurface = Color(0xFF0F172A)
                )
                scheme to WaveVisualSpec(
                    preset = ThemePreset.MINIMAL_LIGHT,
                    accentColor = accent,
                    resolvedHomeTextColor = Color(0xFF0F172A),
                    cardBackgroundColor = Color(0xD9FFFFFF),
                    cardBorderColor = Color(0x260F172A),
                    overlayBackgroundColor = Color(0xF5F8FAFC),
                    isLightPreset = true
                )
            }

            ThemePreset.NORD -> {
                val accent = customAccent ?: Color(0xFF88C0D0)
                val scheme = darkColorScheme(
                    primary = accent,
                    secondary = Color(0xFF81A1C1),
                    background = Color(0xFF2E3440),
                    surface = Color(0xEB3B4252),
                    onPrimary = Color(0xFF2E3440),
                    onBackground = Color(0xFFECEFF4),
                    onSurface = Color(0xFFECEFF4)
                )
                scheme to WaveVisualSpec(
                    preset = ThemePreset.NORD,
                    accentColor = accent,
                    resolvedHomeTextColor = Color(0xFFECEFF4),
                    cardBackgroundColor = Color(0xD63B4252),
                    cardBorderColor = Color(0x33D8DEE9),
                    overlayBackgroundColor = Color(0xF22E3440)
                )
            }

            ThemePreset.DRACULA -> {
                val accent = customAccent ?: Color(0xFFBD93F9)
                val scheme = darkColorScheme(
                    primary = accent,
                    secondary = Color(0xFFFF79C6),
                    background = Color(0xFF282A36),
                    surface = Color(0xEB282A36),
                    onPrimary = Color(0xFF191A21),
                    onBackground = Color(0xFFF8F8F2),
                    onSurface = Color(0xFFF8F8F2)
                )
                scheme to WaveVisualSpec(
                    preset = ThemePreset.DRACULA,
                    accentColor = accent,
                    resolvedHomeTextColor = Color(0xFFF8F8F2),
                    cardBackgroundColor = Color(0xD9282A36),
                    cardBorderColor = Color(0x40BD93F9),
                    overlayBackgroundColor = Color(0xF51E1F29)
                )
            }

            ThemePreset.SEPIA_WARM -> {
                val accent = customAccent ?: Color(0xFFE09F3E)
                val scheme = darkColorScheme(
                    primary = accent,
                    secondary = Color(0xFFD4A373),
                    background = Color(0xFF1F1A17),
                    surface = Color(0xEB28211D),
                    onPrimary = Color(0xFF1F1A17),
                    onBackground = Color(0xFFF5EBE0),
                    onSurface = Color(0xFFF5EBE0)
                )
                scheme to WaveVisualSpec(
                    preset = ThemePreset.SEPIA_WARM,
                    accentColor = accent,
                    resolvedHomeTextColor = Color(0xFFF5EBE0),
                    cardBackgroundColor = Color(0xD62A221D),
                    cardBorderColor = Color(0x38E09F3E),
                    overlayBackgroundColor = Color(0xF51F1A17)
                )
            }

            ThemePreset.HIGH_CONTRAST -> {
                val accent = customAccent ?: Color(0xFFFFD60A)
                val scheme = darkColorScheme(
                    primary = accent,
                    secondary = Color.White,
                    background = Color.Black,
                    surface = Color.Black,
                    onPrimary = Color.Black,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
                scheme to WaveVisualSpec(
                    preset = ThemePreset.HIGH_CONTRAST,
                    accentColor = accent,
                    resolvedHomeTextColor = Color.White,
                    cardBackgroundColor = Color(0xF5000000),
                    cardBorderColor = accent,
                    overlayBackgroundColor = Color(0xFC000000),
                    isAmoledBlack = true
                )
            }
        }

        val finalScheme = if (customAccent != null) {
            baseScheme.copy(primary = customAccent)
        } else {
            baseScheme
        }

        val resolvedText = when (settings.textColorMode) {
            TextColorMode.WHITE -> Color.White
            TextColorMode.BLACK -> Color(0xFF0F172A)
            TextColorMode.CUSTOM -> settings.customTextArgb?.let { Color(it.toInt()) } ?: baseSpec.resolvedHomeTextColor
            TextColorMode.AUTO_WALLPAPER -> {
                if (settings.themePreset == ThemePreset.MINIMAL_LIGHT) {
                    Color(0xFF0F172A)
                } else if (isBrightWallpaper && !settings.autoWallpaperContrast && settings.wallpaperScrimAlpha < 0.16f) {
                    Color(0xFF0F172A)
                } else {
                    baseSpec.resolvedHomeTextColor
                }
            }
        }

        return finalScheme to baseSpec.copy(
            accentColor = finalScheme.primary,
            resolvedHomeTextColor = resolvedText
        )
    }
}
