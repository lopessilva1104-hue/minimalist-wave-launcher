package com.minimalist.wavelauncher

import com.minimalist.wavelauncher.data.local.db.AppMetadataEntity
import com.minimalist.wavelauncher.data.remote.OpenMeteoApi
import com.minimalist.wavelauncher.data.system.WaveLauncherBackupPayload
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.BuiltInWidgetType
import com.minimalist.wavelauncher.domain.model.ClockStyle
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.ThemePreset
import com.minimalist.wavelauncher.domain.usecase.InlineCalculatorUseCase
import com.minimalist.wavelauncher.domain.usecase.WavePhysicsCalculator
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainCoreTest {

    private val calculator = InlineCalculatorUseCase()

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
    fun `wave physics computes smooth peak and ~1_6x crest scale`() {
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
    }

    @Test
    fun `section letter strips accents and groups numbers under hash`() {
        assertEquals("A", AppItem.normalizeSectionLetter("Áudio"))
        assertEquals("C", AppItem.normalizeSectionLetter("Câmera"))
        assertEquals("#", AppItem.normalizeSectionLetter("99 Pop"))
    }

    @Test
    fun `backup payload and theme presets round-trip cleanly`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val original = WaveLauncherBackupPayload(
            settings = LauncherSettings(
                themePreset = ThemePreset.DRACULA,
                clockStyle = ClockStyle.STACKED,
                iconSizeDp = 44,
                monochromeIcons = true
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
        assertEquals(ClockStyle.STACKED, decoded.settings.clockStyle)
        assertTrue(decoded.settings.monochromeIcons)
        assertEquals(1, decoded.appMetadata.size)
        assertEquals("Música", decoded.appMetadata.first().customLabel)
        assertEquals("Céu limpo", OpenMeteoApi.describeWmoCode(0))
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
