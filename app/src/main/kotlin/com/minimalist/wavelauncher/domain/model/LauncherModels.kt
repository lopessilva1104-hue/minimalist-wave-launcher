package com.minimalist.wavelauncher.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class ScrollbarSide {
    RIGHT,
    LEFT,
    BOTH,
    HIDDEN
}

@Serializable
enum class SidebarVisibilityMode {
    HIDE_ON_HOME,
    ALWAYS_VISIBLE,
    ALWAYS_HIDDEN
}

@Serializable
enum class SidebarTouchZoneWidth(val widthDp: Int) {
    NARROW(28),
    STANDARD(40),
    WIDE(54)
}

@Serializable
enum class ThemeMode {
    AUTO,
    DARK,
    LIGHT
}

@Serializable
enum class ThemePreset {
    MATERIAL_YOU,
    AMOLED_BLACK,
    GLASSMORPHISM,
    MINIMAL_LIGHT,
    NORD,
    DRACULA,
    SEPIA_WARM,
    HIGH_CONTRAST
}

@Serializable
enum class TextColorMode {
    AUTO_WALLPAPER,
    WHITE,
    BLACK,
    CUSTOM
}

@Serializable
enum class HomeAlignment {
    START,
    CENTER,
    END
}

@Serializable
enum class AnimationSpeed {
    SNAPPY,
    NORMAL,
    RELAXED
}

@Serializable
enum class ClockStyle {
    SPLIT_BASELINE,
    MINIMALIST,
    EDITORIAL_BOLD,
    STACKED,
    CLASSIC,
    HYBRID,
    DOT_MATRIX,
    ANALOG
}

@Serializable
enum class IconStyleMode {
    SYSTEM,
    ANYCONS,
    ICON_PACK,
    TEXT_ONLY
}

@Serializable
enum class AdaptiveIconShape {
    CIRCLE,
    SQUIRCLE,
    ROUNDED_SQUARE,
    TEARDROP
}

@Serializable
enum class FontChoice {
    DEFAULT_SANS,
    SPACE_GEOMETRIC,
    JETBRAINS_MONO,
    EDITORIAL_SERIF,
    CUSTOM_FILE
}

@Serializable
enum class FloatingActionType {
    UNIVERSAL_SEARCH,
    VOICE_ASSISTANT,
    CAMERA,
    WEATHER_AGENDA,
    NOTIFICATION_SUMMARY,
    SETTINGS,
    OPEN_APP,
    OPEN_FOLDER,
    NONE
}

@Serializable
enum class AnyconCategory {
    COMMUNICATION,
    SOCIAL,
    MUSIC_AUDIO,
    CAMERA_PHOTO,
    VIDEO_MEDIA,
    FINANCE,
    BROWSER,
    CALENDAR_TIME,
    MAPS_TRAVEL,
    PRODUCTIVITY,
    GAMING,
    SHOPPING,
    SETTINGS_TOOLS,
    HEALTH,
    GENERIC_APP
}

@Immutable
@Serializable
data class LauncherSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val themePreset: ThemePreset = ThemePreset.MATERIAL_YOU,
    val dynamicColors: Boolean = true,
    val customAccentArgb: Long? = null,
    val textColorMode: TextColorMode = TextColorMode.AUTO_WALLPAPER,
    val customTextArgb: Long? = null,
    val autoWallpaperContrast: Boolean = false,
    val wallpaperScrimAlpha: Float = 0.08f,
    val azListScrimAlpha: Float = 0.35f,
    val blurBackgroundOnOverlays: Boolean = true,
    val enableTextShadow: Boolean = true,
    val cardlessMediaPlayer: Boolean = true,
    val scrollbarSide: ScrollbarSide = ScrollbarSide.RIGHT,
    val sidebarVisibilityMode: SidebarVisibilityMode = SidebarVisibilityMode.HIDE_ON_HOME,
    val sidebarHeightFraction: Float = 0.52f,
    val sidebarVerticalBias: Float = 0.80f,
    val sidebarFontSizeSp: Float = 12.5f,
    val sidebarTouchZoneWidth: SidebarTouchZoneWidth = SidebarTouchZoneWidth.STANDARD,
    val showWaveBubble: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val hideStatusBar: Boolean = false,
    val hideStatusBarOnHome: Boolean = false,
    val hideNavigationBar: Boolean = false,
    val favoritesVerticalBias: Float = 0.24f,
    val itemVerticalSpacingDp: Int = 8,
    val itemAlignment: HomeAlignment = HomeAlignment.START,
    val clockStyle: ClockStyle = ClockStyle.SPLIT_BASELINE,
    val clockScale: Float = 1.0f,
    val clockSizeScale: Float = 1.0f,
    val dateSizeScale: Float = 1.0f,
    val weatherSizeScale: Float = 1.0f,
    val batterySizeScale: Float = 1.0f,
    val networkSizeScale: Float = 1.0f,
    val mobileSignalSizeScale: Float = 1.0f,
    val showClockWidget: Boolean = true,
    val showDateInHeader: Boolean = true,
    val showWeatherInHeader: Boolean = true,
    val showCalendarInHeader: Boolean = true,
    val showBatteryInIsland: Boolean = false,
    val showNetworkInIsland: Boolean = false,
    val showMobileSignalInIsland: Boolean = false,
    val iconStyleMode: IconStyleMode = IconStyleMode.SYSTEM,
    val selectedIconPackPackage: String? = null,
    val iconSizeDp: Int = 44,
    val adaptiveIconShape: AdaptiveIconShape = AdaptiveIconShape.SQUIRCLE,
    val hideAppLabels: Boolean = false,
    val monochromeIcons: Boolean = false,
    val fontChoice: FontChoice = FontChoice.DEFAULT_SANS,
    val fontScaleFactor: Float = 1.0f,
    val customFontFilePath: String? = null,
    val customFontDisplayName: String? = null,
    val showFloatingButton: Boolean = true,
    val floatingTapAction: FloatingActionType = FloatingActionType.UNIVERSAL_SEARCH,
    val floatingTapTargetKey: String? = null,
    val floatingSwipeUpAction: FloatingActionType = FloatingActionType.VOICE_ASSISTANT,
    val floatingSwipeUpTargetKey: String? = null,
    val weatherAutoLocation: Boolean = true,
    val weatherManualCity: String = "São Paulo",
    val weatherLatitude: Double = -23.5505,
    val weatherLongitude: Double = -46.6333,
    val notificationSummaryEnabled: Boolean = true,
    val notificationSummaryHoursCsv: String = "12:00,19:00",
    val contextualSuggestionsEnabled: Boolean = true,
    val usageBreakerEnabled: Boolean = false,
    val usageBreakerLimitMinutes: Int = 30,
    val widgetStackAutoRotate: Boolean = false,
    val widgetStackAutoRotateSeconds: Int = 8,
    val hideWidgetPageIndicator: Boolean = false,
    // Fase 1: Dynamic Alphabet Sidebar & Display Area Bounds
    val hideEmptyLetters: Boolean = true,
    val displayAreaTopFraction: Float = 0.0f,
    val displayAreaBottomFraction: Float = 0.0f,
    val displayAreaStartPaddingDp: Int = 0,
    val displayAreaEndPaddingDp: Int = 0,
    val syncSidebarWithDisplayArea: Boolean = false,
    val displayAreaEdgeFade: Boolean = true,
    val clockIslandOffsetXDp: Float = 0f,
    val clockIslandOffsetYDp: Float = 0f,
    // Fase 2: Global Home Gestures, Smart Search & Biometric Hidden Apps
    val swipeDownExpandNotifications: Boolean = true,
    val doubleTapLockScreen: Boolean = false,
    val autoFocusSearchKeyboard: Boolean = true,
    val searchEnterLaunchFirst: Boolean = true,
    val recentSearchedAppKeys: List<String> = emptyList(),
    val requireBiometricForHiddenApps: Boolean = false,
    val cardlessRedesignMigrated: Boolean = true
)

object DisplayAreaConstraints {
    const val MIN_HEIGHT_FRACTION = 0.30f
    const val MAX_TOP_FRACTION = 0.58f
    const val MAX_BOTTOM_FRACTION = 0.48f
    const val MIN_USABLE_WIDTH_DP = 170

    fun clampVerticalFractions(
        topFraction: Float,
        bottomFraction: Float,
        preferAdjustingTop: Boolean = true
    ): Pair<Float, Float> {
        var top = topFraction.coerceIn(0f, MAX_TOP_FRACTION)
        var bottom = bottomFraction.coerceIn(0f, MAX_BOTTOM_FRACTION)
        val maxCombined = 1f - MIN_HEIGHT_FRACTION
        if (top + bottom > maxCombined) {
            if (preferAdjustingTop) {
                top = (maxCombined - bottom).coerceAtLeast(0f)
            } else {
                bottom = (maxCombined - top).coerceAtLeast(0f)
            }
        }
        return top to bottom
    }

    fun clampHorizontalPaddingDp(
        startDp: Int,
        endDp: Int,
        availableWidthDp: Int = 360,
        preferAdjustingStart: Boolean = true
    ): Pair<Int, Int> {
        val maxCombined = (availableWidthDp - MIN_USABLE_WIDTH_DP).coerceIn(32, 220)
        var s = startDp.coerceIn(0, 110)
        var e = endDp.coerceIn(0, 110)
        if (s + e > maxCombined) {
            if (preferAdjustingStart) {
                s = (maxCombined - e).coerceAtLeast(0)
            } else {
                e = (maxCombined - s).coerceAtLeast(0)
            }
        }
        return s to e
    }
}

@Immutable
data class AppItem(
    val componentKey: String,
    val packageName: String,
    val className: String,
    val userSerial: Long,
    val systemLabel: String,
    val customLabel: String? = null,
    val isFavorite: Boolean = false,
    val favoriteOrder: Int = Int.MAX_VALUE,
    val isHidden: Boolean = false,
    val customIconKey: String? = null,
    val popupWidgetId: Int? = null,
    val isNoisyMuted: Boolean = false,
    val isDistraction: Boolean = false,
    val category: AnyconCategory = AnyconCategory.GENERIC_APP,
    val isWorkProfile: Boolean = false
) {
    val displayName: String
        get() = customLabel?.takeIf { it.isNotBlank() } ?: systemLabel

    val sectionLetter: String
        get() = normalizeSectionLetter(displayName)

    companion object {
        fun normalizeSectionLetter(label: String): String {
            val trimmed = label.trim()
            if (trimmed.isEmpty()) return "#"
            val decomposed = java.text.Normalizer.normalize(trimmed, java.text.Normalizer.Form.NFD)
            val firstChar = decomposed.firstOrNull { ch ->
                !Character.isISOControl(ch) &&
                    !ch.isWhitespace() &&
                    Character.getType(ch) != Character.NON_SPACING_MARK.toInt()
            } ?: return "#"
            val upper = firstChar.uppercaseChar()
            return if (upper in 'A'..'Z') upper.toString() else "#"
        }
    }
}

@Immutable
data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val componentKey: String?,
    val appLabel: String,
    val shortLabel: String,
    val longLabel: String,
    val userSerial: Long,
    val isDynamic: Boolean,
    val rank: Int
)

@Immutable
data class ContactSearchItem(
    val id: Long,
    val displayName: String,
    val lookupKey: String,
    val phoneNumber: String?
)

@Immutable
data class CalculatorResult(
    val expression: String,
    val formattedValue: String
)

@Immutable
data class UniversalSearchState(
    val query: String = "",
    val calculatorResult: CalculatorResult? = null,
    val matchingApps: List<AppItem> = emptyList(),
    val matchingShortcuts: List<AppShortcutItem> = emptyList(),
    val matchingContacts: List<ContactSearchItem> = emptyList()
)
