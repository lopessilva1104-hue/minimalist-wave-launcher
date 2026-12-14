package com.minimalist.wavelauncher.data.system

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class WallpaperContrastState(
    val isBrightWallpaper: Boolean = false,
    val primaryAccent: Color? = null,
    val recommendedScrimAlpha: Float = 0.26f
)

/**
 * Monitors WallpaperManager.getWallpaperColors to automatically tune contrast scrim
 * and legibility across bright and dark wallpapers.
 */
@Singleton
class WallpaperContrastMonitor @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val wallpaperManager = WallpaperManager.getInstance(context)
    private val _contrastState = MutableStateFlow(WallpaperContrastState())
    val contrastState: StateFlow<WallpaperContrastState> = _contrastState.asStateFlow()

    init {
        refreshWallpaperColors()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching {
                wallpaperManager.addOnColorsChangedListener(
                    { colors, which ->
                        if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                            updateFromColors(colors)
                        }
                    },
                    Handler(Looper.getMainLooper())
                )
            }
        }
    }

    fun refreshWallpaperColors() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val colors = runCatching {
                wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            }.getOrNull()
            updateFromColors(colors)
        }
    }

    private fun updateFromColors(colors: WallpaperColors?) {
        if (colors == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            return
        }
        val primary = colors.primaryColor
        val luminance = primary.luminance()
        val supportsDarkText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
        } else {
            luminance > 0.58f
        }
        val isBright = supportsDarkText || luminance > 0.52f
        val recommendedScrim = if (isBright) 0.44f else 0.22f

        _contrastState.value = WallpaperContrastState(
            isBrightWallpaper = isBright,
            primaryAccent = Color(primary.toArgb()),
            recommendedScrimAlpha = recommendedScrim
        )
    }
}
