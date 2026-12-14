package com.minimalist.wavelauncher.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.ThemeMode
import com.minimalist.wavelauncher.domain.model.ThemePreset

@Composable
fun WaveLauncherTheme(
    settings: LauncherSettings = LauncherSettings(),
    wallpaperPrimaryAccent: Color? = null,
    isBrightWallpaper: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.AUTO -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val context = LocalContext.current
    val dynamicScheme = if (settings.themePreset == ThemePreset.MATERIAL_YOU &&
        settings.dynamicColors &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    val (colorScheme, visualSpec) = remember(
        settings,
        dynamicScheme,
        wallpaperPrimaryAccent,
        isBrightWallpaper,
        useDark
    ) {
        ThemePresets.buildPresetSchemeAndSpec(
            settings = settings,
            dynamicSchemeOrNull = dynamicScheme,
            wallpaperPrimaryAccent = wallpaperPrimaryAccent,
            isBrightWallpaper = isBrightWallpaper,
            systemDark = useDark
        )
    }

    val typography = remember(
        settings.fontChoice,
        settings.customFontFilePath,
        settings.fontScaleFactor
    ) {
        val family = resolveLauncherFontFamily(settings.fontChoice, settings.customFontFilePath)
        buildLauncherTypography(family, settings.fontScaleFactor)
    }

    CompositionLocalProvider(LocalWaveVisualSpec provides visualSpec) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
