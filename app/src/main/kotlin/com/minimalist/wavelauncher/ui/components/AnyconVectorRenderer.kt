package com.minimalist.wavelauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.domain.model.AdaptiveIconShape
import com.minimalist.wavelauncher.domain.model.AnyconCategory

fun anyconVectorFor(category: AnyconCategory): ImageVector {
    return when (category) {
        AnyconCategory.COMMUNICATION -> Icons.Outlined.ChatBubbleOutline
        AnyconCategory.SOCIAL -> Icons.Outlined.PeopleOutline
        AnyconCategory.MUSIC_AUDIO -> Icons.Outlined.Headphones
        AnyconCategory.CAMERA_PHOTO -> Icons.Outlined.CameraAlt
        AnyconCategory.VIDEO_MEDIA -> Icons.Outlined.PlayCircleOutline
        AnyconCategory.FINANCE -> Icons.Outlined.AccountBalanceWallet
        AnyconCategory.BROWSER -> Icons.Outlined.Language
        AnyconCategory.CALENDAR_TIME -> Icons.Outlined.CalendarToday
        AnyconCategory.MAPS_TRAVEL -> Icons.Outlined.Explore
        AnyconCategory.PRODUCTIVITY -> Icons.Outlined.CheckCircleOutline
        AnyconCategory.GAMING -> Icons.Outlined.SportsEsports
        AnyconCategory.SHOPPING -> Icons.Outlined.ShoppingBag
        AnyconCategory.SETTINGS_TOOLS -> Icons.Outlined.Settings
        AnyconCategory.HEALTH -> Icons.Outlined.FavoriteBorder
        AnyconCategory.GENERIC_APP -> Icons.Outlined.Apps
    }
}

fun composeShapeFor(adaptiveShape: AdaptiveIconShape, sizeDp: Dp): Shape {
    return when (adaptiveShape) {
        AdaptiveIconShape.CIRCLE -> CircleShape
        AdaptiveIconShape.SQUIRCLE -> RoundedCornerShape(percent = 34)
        AdaptiveIconShape.ROUNDED_SQUARE -> RoundedCornerShape(percent = 22)
        AdaptiveIconShape.TEARDROP -> RoundedCornerShape(
            topStart = sizeDp * 0.48f,
            topEnd = sizeDp * 0.48f,
            bottomEnd = sizeDp * 0.14f,
            bottomStart = sizeDp * 0.48f
        )
    }
}

@Composable
fun AnyconVectorBadge(
    category: AnyconCategory,
    sizeDp: Dp,
    adaptiveShape: AdaptiveIconShape,
    tintColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val shape = composeShapeFor(adaptiveShape, sizeDp)
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(shape)
            .background(tintColor.copy(alpha = 0.14f))
            .border(width = 1.dp, color = tintColor.copy(alpha = 0.28f), shape = shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = anyconVectorFor(category),
            contentDescription = null,
            tint = tintColor,
            modifier = Modifier.size(sizeDp * 0.54f)
        )
    }
}
