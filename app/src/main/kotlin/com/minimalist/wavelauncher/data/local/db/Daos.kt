package com.minimalist.wavelauncher.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AppMetadataDao {
    @Query("SELECT * FROM app_metadata")
    fun observeAll(): Flow<List<AppMetadataEntity>>

    @Query("SELECT * FROM app_metadata")
    suspend fun getAllSnapshot(): List<AppMetadataEntity>

    @Query("SELECT * FROM app_metadata WHERE componentKey = :componentKey LIMIT 1")
    suspend fun getByKey(componentKey: String): AppMetadataEntity?

    @Query("SELECT COUNT(*) FROM app_metadata WHERE isFavorite = 1")
    suspend fun countFavorites(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppMetadataEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AppMetadataEntity>)

    @Query("DELETE FROM app_metadata WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("DELETE FROM app_metadata")
    suspend fun clearAll()
}

@Dao
interface PopupFolderDao {
    @Query("SELECT * FROM popup_folders ORDER BY homeOrder ASC")
    fun observeFolders(): Flow<List<PopupFolderEntity>>

    @Query("SELECT * FROM popup_folders ORDER BY homeOrder ASC")
    suspend fun getFoldersSnapshot(): List<PopupFolderEntity>

    @Query("SELECT * FROM folder_members ORDER BY sortOrder ASC")
    fun observeAllMembers(): Flow<List<FolderMemberEntity>>

    @Query("SELECT * FROM folder_members ORDER BY sortOrder ASC")
    suspend fun getMembersSnapshot(): List<FolderMemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: PopupFolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolders(folders: List<PopupFolderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: FolderMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembers(members: List<FolderMemberEntity>)

    @Query("DELETE FROM folder_members WHERE folderId = :folderId AND componentKey = :componentKey")
    suspend fun removeMember(folderId: String, componentKey: String)

    @Query("DELETE FROM folder_members WHERE folderId = :folderId")
    suspend fun clearMembersForFolder(folderId: String)

    @Query("DELETE FROM popup_folders WHERE folderId = :folderId")
    suspend fun deleteFolderById(folderId: String)

    @Transaction
    suspend fun deleteFolderCascade(folderId: String) {
        clearMembersForFolder(folderId)
        deleteFolderById(folderId)
    }

    @Query("DELETE FROM folder_members")
    suspend fun clearAllMembers()

    @Query("DELETE FROM popup_folders")
    suspend fun clearAllFolders()
}

@Dao
interface WidgetStackDao {
    @Query("SELECT * FROM widget_stack_entries ORDER BY stackOrder ASC")
    fun observeStackWidgets(): Flow<List<WidgetEntryEntity>>

    @Query("SELECT * FROM widget_stack_entries ORDER BY stackOrder ASC")
    suspend fun getSnapshot(): List<WidgetEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WidgetEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<WidgetEntryEntity>)

    @Query("DELETE FROM widget_stack_entries WHERE appWidgetId = :appWidgetId")
    suspend fun deleteById(appWidgetId: Int)

    @Query("DELETE FROM widget_stack_entries")
    suspend fun clearAll()
}

@Dao
interface NotificationSummaryDao {
    @Query("SELECT * FROM notification_summary_items ORDER BY postedAt DESC LIMIT 120")
    fun observeSummaryItems(): Flow<List<NotificationSummaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: NotificationSummaryEntity)

    @Query("UPDATE notification_summary_items SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notification_summary_items WHERE notificationKey = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM notification_summary_items")
    suspend fun clearAll()
}

@Dao
interface QuickNoteDao {
    @Query("SELECT * FROM quick_notes ORDER BY isDone ASC, createdAt DESC")
    fun observeNotes(): Flow<List<QuickNoteEntity>>

    @Query("SELECT COUNT(*) FROM quick_notes")
    suspend fun countNotes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: QuickNoteEntity)

    @Query("DELETE FROM quick_notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM quick_notes WHERE isDone = 1")
    suspend fun deleteCompleted()
}
