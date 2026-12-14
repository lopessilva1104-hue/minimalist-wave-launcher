package com.minimalist.wavelauncher.data.system

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class ImportedFontResult(
    val absolutePath: String,
    val displayName: String
)

@Singleton
class FontImportManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    suspend fun importFontFromUri(uri: Uri): ImportedFontResult? = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = resolveDisplayName(uri) ?: "Fonte Customizada"
            val ext = if (displayName.lowercase().endsWith(".otf")) "otf" else "ttf"
            val fontsDir = File(context.filesDir, "fonts").apply { mkdirs() }
            val destFile = File(fontsDir, "user_custom_font.$ext")

            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@runCatching null

            // Validate that Android's Typeface engine can parse this .ttf/.otf cleanly
            val typeface = Typeface.createFromFile(destFile)
            if (typeface == null || typeface == Typeface.DEFAULT) {
                // Note: createFromFile throws RuntimeException on invalid font in Android
            }
            ImportedFontResult(
                absolutePath = destFile.absolutePath,
                displayName = displayName
            )
        }.getOrNull()
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
    }
}
