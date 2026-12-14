package com.minimalist.wavelauncher.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.minimalist.wavelauncher.domain.model.FontChoice
import java.io.File

fun resolveLauncherFontFamily(
    choice: FontChoice,
    customFontFilePath: String?
): FontFamily {
    return when (choice) {
        FontChoice.DEFAULT_SANS -> FontFamily.SansSerif
        FontChoice.SPACE_GEOMETRIC -> FontFamily(Typeface.create("sans-serif-medium", Typeface.NORMAL))
        FontChoice.JETBRAINS_MONO -> FontFamily.Monospace
        FontChoice.EDITORIAL_SERIF -> FontFamily.Serif
        FontChoice.CUSTOM_FILE -> {
            val file = customFontFilePath?.let { File(it) }
            if (file != null && file.exists() && file.canRead()) {
                runCatching { FontFamily(Typeface.createFromFile(file)) }
                    .getOrDefault(FontFamily.SansSerif)
            } else {
                FontFamily.SansSerif
            }
        }
    }
}

fun buildLauncherTypography(
    fontFamily: FontFamily,
    scaleFactor: Float = 1.0f
): Typography {
    val s = scaleFactor.coerceIn(0.8f, 1.4f)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Light,
            fontSize = (56f * s).sp,
            lineHeight = (62f * s).sp,
            letterSpacing = (-1.2).sp
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Light,
            fontSize = (42f * s).sp,
            lineHeight = (48f * s).sp,
            letterSpacing = (-0.5).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (26f * s).sp,
            lineHeight = (32f * s).sp
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (20f * s).sp,
            lineHeight = (26f * s).sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (17f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * s).sp,
            lineHeight = (19f * s).sp
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = 0.3.sp
        )
    )
}
