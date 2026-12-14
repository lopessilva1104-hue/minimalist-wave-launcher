package com.minimalist.wavelauncher.domain.repository

import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.BuiltInWidgetType
import com.minimalist.wavelauncher.domain.model.PopupFolder
import com.minimalist.wavelauncher.domain.model.QuickNoteItem
import com.minimalist.wavelauncher.domain.model.WidgetContainerStyle
import com.minimalist.wavelauncher.domain.model.WidgetStackItem
import kotlinx.coroutines.flow.Flow

interface FolderAndWidgetRepository {
    fun observeHomeFolders(): Flow<List<PopupFolder>>
    fun observeAllFolders(allAppsFlow: Flow<List<AppItem>>): Flow<List<PopupFolder>>
    fun observeWidgetStack(): Flow<List<WidgetStackItem>>
    fun observeQuickNotes(): Flow<List<QuickNoteItem>>

    suspend fun createDedicatedFolder(
        title: String,
        iconCategory: AnyconCategory,
        memberComponentKeys: List<String>
    ): String

    suspend fun getOrCreateLinkedAppFolder(app: AppItem): String
    suspend fun updateFolderDetails(folderId: String, title: String, iconCategory: AnyconCategory)
    suspend fun setFolderMembers(folderId: String, componentKeys: List<String>)
    suspend fun setFolderPopupWidget(folderId: String, appWidgetId: Int?)
    suspend fun deleteFolder(folderId: String)

    suspend fun addWidgetToStack(appWidgetId: Int, providerFlatten: String, label: String, heightDp: Int)
    suspend fun addBuiltInWidgetToStack(type: BuiltInWidgetType): Int
    suspend fun replaceWidgetInStack(oldAppWidgetId: Int, newAppWidgetId: Int, providerFlatten: String, label: String, heightDp: Int)
    suspend fun updateStackWidgetHeight(appWidgetId: Int, heightDp: Int)
    suspend fun updateStackWidgetStyle(
        appWidgetId: Int,
        containerStyle: WidgetContainerStyle,
        cornerRadiusDp: Int,
        paddingDp: Int
    )
    suspend fun moveWidgetInStack(appWidgetId: Int, moveEarlier: Boolean)
    suspend fun removeWidgetFromStack(appWidgetId: Int)

    suspend fun addQuickNote(text: String)
    suspend fun toggleQuickNote(note: QuickNoteItem)
    suspend fun deleteQuickNote(noteId: Long)
}
