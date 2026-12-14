package com.minimalist.wavelauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.IconStyleMode
import com.minimalist.wavelauncher.domain.model.LauncherSettings

@Composable
fun AppIconImage(
    app: AppItem,
    settings: LauncherSettings,
    getCachedIcon: (AppItem, LauncherSettings) -> ImageBitmap?,
    loadIconAsync: suspend (AppItem, LauncherSettings) -> ImageBitmap?,
    foregroundTint: Color,
    modifier: Modifier = Modifier
) {
    if (settings.iconStyleMode == IconStyleMode.TEXT_ONLY) {
        return
    }

    val accentColor = MaterialTheme.colorScheme.primary
    val vectorTint = if (settings.monochromeIcons) accentColor else foregroundTint
    val sizeDp = settings.iconSizeDp.dp

    val customAnycon = remember(app.customIconKey) {
        app.customIconKey
            ?.takeIf { it.startsWith("anycon:") }
            ?.removePrefix("anycon:")
            ?.let { raw -> runCatching { AnyconCategory.valueOf(raw) }.getOrNull() }
    }

    if (customAnycon != null) {
        AnyconVectorBadge(
            category = customAnycon,
            sizeDp = sizeDp,
            adaptiveShape = settings.adaptiveIconShape,
            tintColor = vectorTint,
            modifier = modifier
        )
        return
    }

    if (settings.iconStyleMode == IconStyleMode.ANYCONS && app.customIconKey == null) {
        AnyconVectorBadge(
            category = app.category,
            sizeDp = sizeDp,
            adaptiveShape = settings.adaptiveIconShape,
            tintColor = vectorTint,
            modifier = modifier
        )
        return
    }

    val cacheIdentity = remember(
        app.componentKey,
        app.customIconKey,
        settings.iconStyleMode,
        settings.selectedIconPackPackage,
        settings.adaptiveIconShape,
        settings.iconSizeDp
    ) {
        "${app.componentKey}|${app.customIconKey}|${settings.iconStyleMode}|${settings.selectedIconPackPackage}|${settings.adaptiveIconShape}|${settings.iconSizeDp}"
    }

    var bitmap by remember(cacheIdentity) {
        mutableStateOf(getCachedIcon(app, settings))
    }

    LaunchedEffect(cacheIdentity) {
        if (bitmap == null) {
            bitmap = loadIconAsync(app, settings)
        }
    }

    // Monochrome / Thematic color matrix: desaturates icon luminance and multiplies by active Accent color
    val monochromeFilter = remember(settings.monochromeIcons, accentColor) {
        if (!settings.monochromeIcons) {
            null
        } else {
            val r = accentColor.red
            val g = accentColor.green
            val b = accentColor.blue
            val matrix = ColorMatrix(
                floatArrayOf(
                    0.299f * r, 0.587f * r, 0.114f * r, 0f, 18f * r,
                    0.299f * g, 0.587f * g, 0.114f * g, 0f, 18f * g,
                    0.299f * b, 0.587f * b, 0.114f * b, 0f, 18f * b,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorFilter.colorMatrix(matrix)
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = app.displayName,
            contentScale = ContentScale.Fit,
            colorFilter = monochromeFilter,
            modifier = modifier.size(sizeDp)
        )
    } else {
        AnyconVectorBadge(
            category = app.category,
            sizeDp = sizeDp,
            adaptiveShape = settings.adaptiveIconShape,
            tintColor = vectorTint,
            modifier = modifier
        )
    }
}
