package com.minimalist.wavelauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.data.system.ContextualSuggestions
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.ui.theme.LocalWaveVisualSpec

@Composable
fun ContextualSuggestionsCard(
    suggestions: ContextualSuggestions,
    settings: LauncherSettings,
    accentColor: Color,
    getCachedIcon: (AppItem, LauncherSettings) -> ImageBitmap?,
    loadIconAsync: suspend (AppItem, LauncherSettings) -> ImageBitmap?,
    onLaunchApp: (AppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (suggestions.suggestedApps.isEmpty()) return
    val visualSpec = LocalWaveVisualSpec.current
    val fg = visualSpec.resolvedHomeTextColor

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(visualSpec.cardBackgroundColor)
            .border(1.dp, visualSpec.cardBorderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (suggestions.isHeadsetConnected) Icons.Outlined.Headphones else Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = suggestions.reasonLabel,
                style = MaterialTheme.typography.labelLarge,
                color = fg.copy(alpha = 0.88f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            suggestions.suggestedApps.forEach { app ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(fg.copy(alpha = 0.08f))
                        .clickable { onLaunchApp(app) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconImage(
                        app = app,
                        settings = settings.copy(iconSizeDp = 24),
                        getCachedIcon = getCachedIcon,
                        loadIconAsync = loadIconAsync,
                        foregroundTint = fg
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = app.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg
                    )
                }
            }
        }
    }
}
