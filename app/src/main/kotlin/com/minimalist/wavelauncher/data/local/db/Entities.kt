package com.minimalist.wavelauncher.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "app_metadata",
    indices = [Index(value = ["packageName"]), Index(value = ["isFavorite"])]
)
data class AppMetadataEntity(
    @PrimaryKey val componentKey: String,
    val packageName: String,
    val customLabel: String? = null,
    val isFavorite: Boolean = false,
    val favoriteOrder: Int = Int.MAX_VALUE,
    val isHidden: Boolean = false,
    val customIconKey: String? = null,
    val popupWidgetId: Int? = null,
    val isNoisyMuted: Boolean = false,
    val isDistraction: Boolean = false
)

@Serializable
@Entity(tableName = "popup_folders")
data class PopupFolderEntity(
    @PrimaryKey val folderId: String,
    val title: String,
    val iconCategory: String = "GENERIC_APP",
    val isFavoriteOnHome: Boolean = true,
    val homeOrder: Int = 0,
    val popupWidgetId: Int? = null,
    val linkedAppComponentKey: String? = null
)

@Serializable
@Entity(
    tableName = "folder_members",
    primaryKeys = ["folderId", "componentKey"],
    indices = [Index(value = ["folderId"])]
)
data class FolderMemberEntity(
    val folderId: String,
    val componentKey: String,
    val sortOrder: Int = 0
)

@Serializable
@Entity(tableName = "widget_stack_entries")
data class WidgetEntryEntity(
    @PrimaryKey val appWidgetId: Int,
    val providerFlatten: String,
    val label: String,
    val stackOrder: Int = 0,
    val heightDp: Int = 152,
    val containerStyle: String = "GLASS",
    val cornerRadiusDp: Int = 22,
    val paddingDp: Int = 4
)

@Entity(
    tableName = "notification_summary_items",
    indices = [Index(value = ["postedAt"]), Index(value = ["packageName"])]
)
data class NotificationSummaryEntity(
    @PrimaryKey val notificationKey: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postedAt: Long,
    val isRead: Boolean = false
)

@Serializable
@Entity(tableName = "quick_notes")
data class QuickNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
