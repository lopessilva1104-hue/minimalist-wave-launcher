package com.minimalist.wavelauncher.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class WidgetContainerStyle {
    TRANSPARENT,
    GLASS,
    SOLID
}

@Serializable
enum class BuiltInWidgetType(
    val providerKey: String,
    val popupSentinelId: Int,
    val title: String,
    val subtitle: String,
    val defaultHeightDp: Int
) {
    WEATHER_AGENDA(
        providerKey = "builtin:WEATHER_AGENDA",
        popupSentinelId = -101,
        title = "Clima & Agenda Integrados",
        subtitle = "Temperatura atual, previsão rápida e próximos compromissos no tema atual.",
        defaultHeightDp = 158
    ),
    DEVICE_STATUS(
        providerKey = "builtin:DEVICE_STATUS",
        popupSentinelId = -102,
        title = "Status do Dispositivo",
        subtitle = "Gráfico circular de bateria, memória RAM, armazenamento livre e áudio Bluetooth.",
        defaultHeightDp = 148
    ),
    QUICK_NOTES(
        providerKey = "builtin:QUICK_NOTES",
        popupSentinelId = -103,
        title = "Notas Rápidas & Checklist",
        subtitle = "Lista minimalista de tarefas e lembretes salva localmente na tela inicial.",
        defaultHeightDp = 186
    ),
    QUICK_SHORTCUTS(
        providerKey = "builtin:QUICK_SHORTCUTS",
        popupSentinelId = -104,
        title = "Atalhos Rápidos & Favoritos",
        subtitle = "Lanterna, Internet/Wi-Fi, Bluetooth, Busca e contatos/apps rápidos.",
        defaultHeightDp = 144
    );

    companion object {
        fun fromProviderOrNull(providerFlatten: String): BuiltInWidgetType? =
            entries.firstOrNull { it.providerKey == providerFlatten }

        fun fromPopupWidgetIdOrNull(widgetId: Int): BuiltInWidgetType? =
            entries.firstOrNull { it.popupSentinelId == widgetId }
    }
}

@Immutable
data class QuickNoteItem(
    val id: Long,
    val text: String,
    val isDone: Boolean,
    val createdAt: Long
)

@Immutable
data class PopupFolder(
    val folderId: String,
    val title: String,
    val iconCategory: AnyconCategory = AnyconCategory.GENERIC_APP,
    val isFavoriteOnHome: Boolean = true,
    val homeOrder: Int = 0,
    val popupWidgetId: Int? = null,
    val linkedAppComponentKey: String? = null,
    val memberApps: List<AppItem> = emptyList()
)

@Immutable
data class WidgetStackItem(
    val appWidgetId: Int,
    val providerFlatten: String,
    val label: String,
    val stackOrder: Int,
    val heightDp: Int = 152,
    val containerStyle: WidgetContainerStyle = WidgetContainerStyle.GLASS,
    val cornerRadiusDp: Int = 22,
    val paddingDp: Int = 4
) {
    val builtInType: BuiltInWidgetType?
        get() = BuiltInWidgetType.fromProviderOrNull(providerFlatten)
            ?: BuiltInWidgetType.fromPopupWidgetIdOrNull(appWidgetId)
}

@Immutable
data class AvailableWidgetProvider(
    val providerFlatten: String,
    val packageName: String,
    val appName: String,
    val widgetLabel: String,
    val description: String? = null,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val targetCellsWidth: Int = 4,
    val targetCellsHeight: Int = 2,
    val hasConfigureActivity: Boolean = false,
    val isReconfigurable: Boolean = false
)

sealed interface WidgetBindTarget {
    data object TopStack : WidgetBindTarget
    data class ReplaceInStack(val oldAppWidgetId: Int) : WidgetBindTarget
    data class AppPopup(val app: AppItem) : WidgetBindTarget
    data class FolderPopup(val folderId: String) : WidgetBindTarget
}

@Immutable
data class ActivePopupState(
    val title: String,
    val iconCategory: AnyconCategory,
    val sourceApp: AppItem? = null,
    val folder: PopupFolder? = null,
    val shortcuts: List<AppShortcutItem> = emptyList(),
    val groupedApps: List<AppItem> = emptyList(),
    val popupWidgetId: Int? = null
)
