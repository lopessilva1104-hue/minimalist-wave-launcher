package com.minimalist.wavelauncher

import com.minimalist.wavelauncher.data.local.db.AppMetadataEntity
import com.minimalist.wavelauncher.data.remote.OpenMeteoApi
import com.minimalist.wavelauncher.data.system.ClockMonitor
import com.minimalist.wavelauncher.data.system.SystemStatusMonitor
import com.minimalist.wavelauncher.data.system.WaveLauncherBackupPayload
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.BuiltInWidgetType
import com.minimalist.wavelauncher.domain.model.ClockStyle
import com.minimalist.wavelauncher.domain.model.DisplayAreaConstraints
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.ThemePreset
import com.minimalist.wavelauncher.domain.model.WeatherForecast
import com.minimalist.wavelauncher.domain.usecase.InlineCalculatorUseCase
import com.minimalist.wavelauncher.domain.usecase.UniversalSearchUseCase
import com.minimalist.wavelauncher.domain.usecase.WavePhysicsCalculator
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DomainCoreTest {

    private val calculator = InlineCalculatorUseCase()

    private fun sampleApp(
        pkg: String,
        systemLabel: String,
        customLabel: String? = null,
        isWork: Boolean = false
    ) = AppItem(
        componentKey = if (isWork) "$pkg/.Main#u10" else "$pkg/.Main",
        packageName = pkg,
        className = "$pkg.Main",
        userSerial = if (isWork) 10L else 0L,
        systemLabel = systemLabel,
        customLabel = customLabel,
        isWorkProfile = isWork
    )

    @Test
    fun `inline calculator evaluates arithmetic and parentheses`() {
        val r1 = calculator.evaluateOrNull("25*4")
        assertNotNull(r1)
        assertEquals("100", r1?.formattedValue)

        val r2 = calculator.evaluateOrNull("(120 + 30) / 3")
        assertNotNull(r2)
        assertEquals("50", r2?.formattedValue)

        val r3 = calculator.evaluateOrNull("2^10")
        assertNotNull(r3)
        assertEquals("1024", r3?.formattedValue)

        assertNull(calculator.evaluateOrNull("whatsapp"))
    }

    @Test
    fun `wave physics computes smooth peak and zero-allocation FloatArray matches scalar math`() {
        val transforms = WavePhysicsCalculator.computeTransforms(
            touchFraction = 0.5f,
            waveProgress = 1f,
            selectedSymbol = "★"
        )
        val activeIdx = WavePhysicsCalculator.activeIndexForFraction(0.5f, transforms.size)
        assertTrue(transforms[activeIdx].outwardOffsetFraction > 0.95f)
        assertTrue(transforms[activeIdx].scale > 1.55f)
        assertTrue(transforms[activeIdx - 1].scale > 1.25f)
        assertEquals(0f, transforms.first().outwardOffsetFraction, 0.001f)
        assertEquals(0f, transforms.last().outwardOffsetFraction, 0.001f)

        val buffer = FloatArray(transforms.size)
        WavePhysicsCalculator.fillWaveFactors(
            outFactors = buffer,
            count = transforms.size,
            touchFraction = 0.5f,
            waveProgress = 1f
        )
        for (i in transforms.indices) {
            assertEquals(transforms[i].outwardOffsetFraction, buffer[i], 0.0001f)
        }
    }

    @Test
    fun `dynamic alphabet symbols omit empty letters and follow star hash A-Z dot structure`() {
        val visibleApps = listOf(
            sampleApp("com.audio", "Áudio"), // NFD -> A
            sampleApp("com.spotify", "Spotify"), // S
            sampleApp("com.whatsapp", "WhatsApp", customLabel = "Mensagens") // Renamed -> M (not W!)
        )

        val dynamicSymbols = WavePhysicsCalculator.buildActiveSymbols(
            visibleApps = visibleApps,
            hideEmptyLetters = true
        )
        assertEquals(listOf("☆", "A", "M", "S", "•"), dynamicSymbols)
        assertFalse(dynamicSymbols.contains("#"))
        assertFalse(dynamicSymbols.contains("W"))

        val withNumeric = visibleApps + sampleApp("com.99", "99 Pop")
        val symbolsWithHash = WavePhysicsCalculator.buildActiveSymbols(
            visibleApps = withNumeric,
            hideEmptyLetters = true
        )
        assertEquals(listOf("☆", "#", "A", "M", "S", "•"), symbolsWithHash)
    }

    @Test
    fun `display area constraints enforce minimum 30 percent usable height`() {
        val (clampedTop, clampedBottom) = DisplayAreaConstraints.clampVerticalFractions(
            topFraction = 0.55f,
            bottomFraction = 0.40f,
            preferAdjustingTop = true
        )
        assertTrue((1f - clampedTop - clampedBottom) >= 0.299f)

        val (padStart, padEnd) = DisplayAreaConstraints.clampHorizontalPaddingDp(
            startDp = 100,
            endDp = 100,
            availableWidthDp = 300,
            preferAdjustingStart = false
        )
        assertTrue((300 - padStart - padEnd) >= DisplayAreaConstraints.MIN_USABLE_WIDTH_DP)
    }

    @Test
    fun `smart search handles NFD accents abbreviations and fuzzy typos`() {
        val musicApp = sampleApp("com.player", "Música")
        val whatsapp = sampleApp("com.whatsapp", "WhatsApp")
        val youtube = sampleApp("com.google.android.youtube", "YouTube")
        val spotify = sampleApp("com.spotify.music", "Spotify")

        // NFD accent normalization: "musica" -> "Música"
        assertTrue(UniversalSearchUseCase.scoreAppMatch(musicApp, UniversalSearchUseCase.normalize("musica")) >= 88)

        // Popular & CamelCase abbreviations: "wpp", "wa" -> WhatsApp; "yt" -> YouTube
        assertTrue(UniversalSearchUseCase.scoreAppMatch(whatsapp, "wpp") >= 70)
        assertTrue(UniversalSearchUseCase.scoreAppMatch(whatsapp, "wa") >= 70)
        assertTrue(UniversalSearchUseCase.scoreAppMatch(youtube, "yt") >= 70)

        // Typo-tolerant fuzzy matching: "spotfy" -> Spotify, "watsapp" -> WhatsApp
        assertTrue(UniversalSearchUseCase.scoreAppMatch(spotify, "spotfy") > 0)
        assertTrue(UniversalSearchUseCase.scoreAppMatch(whatsapp, "watsapp") > 0)
    }

    @Test
    fun `backup payload offline weather cache and new settings round-trip cleanly`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val original = WaveLauncherBackupPayload(
            settings = LauncherSettings(
                themePreset = ThemePreset.DRACULA,
                clockStyle = ClockStyle.STACKED,
                iconSizeDp = 44,
                monochromeIcons = true,
                hideEmptyLetters = true,
                displayAreaTopFraction = 0.12f,
                requireBiometricForHiddenApps = true
            ),
            appMetadata = listOf(
                AppMetadataEntity(
                    componentKey = "com.spotify.music/.MainActivity",
                    packageName = "com.spotify.music",
                    customLabel = "Música",
                    isFavorite = true,
                    favoriteOrder = 0
                )
            )
        )
        val encoded = json.encodeToString(WaveLauncherBackupPayload.serializer(), original)
        val decoded = json.decodeFromString(WaveLauncherBackupPayload.serializer(), encoded)
        assertEquals(ThemePreset.DRACULA, decoded.settings.themePreset)
        assertTrue(decoded.settings.hideEmptyLetters)
        assertEquals(0.12f, decoded.settings.displayAreaTopFraction, 0.001f)
        assertTrue(decoded.settings.requireBiometricForHiddenApps)

        val cachedForecast = WeatherForecast(
            cityLabel = "São Paulo",
            currentTempCelsius = 25,
            feelsLikeCelsius = 26,
            windKmh = 12,
            weatherCode = 0,
            conditionDescription = OpenMeteoApi.describeWmoCode(0),
            isDay = true
        )
        val weatherJson = json.encodeToString(WeatherForecast.serializer(), cachedForecast)
        val decodedWeather = json.decodeFromString(WeatherForecast.serializer(), weatherJson)
        assertEquals(25, decodedWeather.currentTempCelsius)
        assertEquals("Céu limpo", decodedWeather.conditionDescription)
    }

    @Test
    fun `offline clock state formats deterministic hours minutes and date without network`() {
        val sampleInstant = ZonedDateTime.of(2026, 12, 26, 8, 5, 30, 0, ZoneId.of("America/Sao_Paulo"))
        val state = ClockMonitor.computeCurrentClockState(sampleInstant)
        assertEquals(8, state.hour24)
        assertEquals(5, state.minute)
        assertEquals("08", state.hourFormatted)
        assertEquals("05", state.minuteFormatted)
        assertEquals("08:05", state.timeFormatted)
        assertTrue(state.dateFormatted.isNotBlank())
    }

    @Test
    fun `island marker scales status bar flag and telephony mapping serialize cleanly`() {
        assertEquals("5G", SystemStatusMonitor.mapTelephonyNetworkType(android.telephony.TelephonyManager.NETWORK_TYPE_NR))
        assertEquals("4G", SystemStatusMonitor.mapTelephonyNetworkType(android.telephony.TelephonyManager.NETWORK_TYPE_LTE))

        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val settings = LauncherSettings(
            hideStatusBarOnHome = true,
            showBatteryInIsland = true,
            showNetworkInIsland = true,
            showMobileSignalInIsland = true,
            clockSizeScale = 1.35f,
            dateSizeScale = 1.15f,
            weatherSizeScale = 1.10f,
            batterySizeScale = 1.25f,
            networkSizeScale = 1.20f,
            mobileSignalSizeScale = 1.30f
        )
        val raw = json.encodeToString(LauncherSettings.serializer(), settings)
        val decoded = json.decodeFromString(LauncherSettings.serializer(), raw)
        assertTrue(decoded.hideStatusBarOnHome)
        assertTrue(decoded.showBatteryInIsland)
        assertTrue(decoded.showNetworkInIsland)
        assertTrue(decoded.showMobileSignalInIsland)
        assertEquals(1.35f, decoded.clockSizeScale, 0.001f)
        assertEquals(1.25f, decoded.batterySizeScale, 0.001f)
        assertEquals(1.30f, decoded.mobileSignalSizeScale, 0.001f)
    }

    @Test
    fun `built-in widgets resolve by provider key and sentinel id`() {
        assertEquals(
            BuiltInWidgetType.DEVICE_STATUS,
            BuiltInWidgetType.fromProviderOrNull("builtin:DEVICE_STATUS")
        )
        assertEquals(
            BuiltInWidgetType.QUICK_NOTES,
            BuiltInWidgetType.fromPopupWidgetIdOrNull(-103)
        )
    }
}
