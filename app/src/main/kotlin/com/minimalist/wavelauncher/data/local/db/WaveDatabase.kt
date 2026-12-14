package com.minimalist.wavelauncher.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        AppMetadataEntity::class,
        PopupFolderEntity::class,
        FolderMemberEntity::class,
        WidgetEntryEntity::class,
        NotificationSummaryEntity::class,
        QuickNoteEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class WaveDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao
    abstract fun popupFolderDao(): PopupFolderDao
    abstract fun widgetStackDao(): WidgetStackDao
    abstract fun notificationSummaryDao(): NotificationSummaryDao
    abstract fun quickNoteDao(): QuickNoteDao
}
