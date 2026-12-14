package com.minimalist.wavelauncher.data.repository

import com.minimalist.wavelauncher.data.local.db.FolderMemberEntity
import com.minimalist.wavelauncher.data.local.db.PopupFolderDao
import com.minimalist.wavelauncher.data.local.db.PopupFolderEntity
import com.minimalist.wavelauncher.data.local.db.QuickNoteDao
import com.minimalist.wavelauncher.data.local.db.QuickNoteEntity
import com.minimalist.wavelauncher.data.local.db.WidgetEntryEntity
import com.minimalist.wavelauncher.data.local.db.WidgetStackDao
import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.BuiltInWidgetType
import com.minimalist.wavelauncher.domain.model.PopupFolder
import com.minimalist.wavelauncher.domain.model.QuickNoteItem
import com.minimalist.wavelauncher.domain.model.WidgetContainerStyle
import com.minimalist.wavelauncher.domain.model.WidgetStackItem
import com.minimalist.wavelauncher.domain.repository.AppRepository
import com.minimalist.wavelauncher.domain.repository.FolderAndWidgetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FolderAndWidgetRepositoryImpl @Inject constructor(
    private val popupFolderDao: PopupFolderDao,
    private val widgetStackDao: WidgetStackDao,
    private val quickNoteDao: QuickNoteDao,
    private val appRepository: AppRepository
) : FolderAndWidgetRepository {

    override fun observeAllFolders(allAppsFlow: Flow<List<AppItem>>): Flow<List<PopupFolder>> {
        return combine(
            popupFolderDao.observeFolders(),
            popupFolderDao.observeAllMembers(),
            allAppsFlow
        ) { folderEntities, memberEntities, allApps ->
            val appByKey = allApps.associateBy { it.componentKey }
            val membersByFolder = memberEntities.groupBy { it.folderId }

            folderEntities.map { entity ->
                val members = membersByFolder[entity.folderId]
                    .orEmpty()
                    .sortedBy { it.sortOrder }
                    .mapNotNull { appByKey[it.componentKey] }

                val category = runCatching { AnyconCategory.valueOf(entity.iconCategory) }
                    .getOrDefault(AnyconCategory.GENERIC_APP)

                PopupFolder(
                    folderId = entity.folderId,
                    title = entity.title,
                    iconCategory = category,
                    isFavoriteOnHome = entity.isFavoriteOnHome,
                    homeOrder = entity.homeOrder,
                    popupWidgetId = entity.popupWidgetId,
                    linkedAppComponentKey = entity.linkedAppComponentKey,
                    memberApps = members
                )
            }
        }.flowOn(Dispatchers.Default)
    }

    override fun observeHomeFolders(): Flow<List<PopupFolder>> {
        return observeAllFolders(appRepository.observeAllApps()).map { folders ->
            folders.filter { it.isFavoriteOnHome && it.linkedAppComponentKey == null }
                .sortedBy { it.homeOrder }
        }
    }

    override fun observeWidgetStack(): Flow<List<WidgetStackItem>> {
        return widgetStackDao.observeStackWidgets().map { list ->
            list.map {
                val style = runCatching { WidgetContainerStyle.valueOf(it.containerStyle) }
                    .getOrDefault(WidgetContainerStyle.GLASS)
                WidgetStackItem(
                    appWidgetId = it.appWidgetId,
                    providerFlatten = it.providerFlatten,
                    label = it.label,
                    stackOrder = it.stackOrder,
                    heightDp = it.heightDp,
                    containerStyle = style,
                    cornerRadiusDp = it.cornerRadiusDp,
                    paddingDp = it.paddingDp
                )
            }
        }
    }

    override fun observeQuickNotes(): Flow<List<QuickNoteItem>> {
        return quickNoteDao.observeNotes().map { list ->
            list.map {
                QuickNoteItem(
                    id = it.id,
                    text = it.text,
                    isDone = it.isDone,
                    createdAt = it.createdAt
                )
            }
        }
    }

    override suspend fun createDedicatedFolder(
        title: String,
        iconCategory: AnyconCategory,
        memberComponentKeys: List<String>
    ): String {
        val existing = popupFolderDao.getFoldersSnapshot()
        val nextOrder = (existing.maxOfOrNull { it.homeOrder } ?: -1) + 1
        val folderId = "folder_${UUID.randomUUID().toString().take(8)}"
        popupFolderDao.upsertFolder(
            PopupFolderEntity(
                folderId = folderId,
                title = title.trim().ifBlank { "Pasta" },
                iconCategory = iconCategory.name,
                isFavoriteOnHome = true,
                homeOrder = nextOrder,
                linkedAppComponentKey = null
            )
        )
        setFolderMembers(folderId, memberComponentKeys)
        return folderId
    }

    override suspend fun getOrCreateLinkedAppFolder(app: AppItem): String {
        val existing = popupFolderDao.getFoldersSnapshot()
            .firstOrNull { it.linkedAppComponentKey == app.componentKey }
        if (existing != null) return existing.folderId

        val folderId = "app_popup_${app.packageName}_${app.className.hashCode()}"
        popupFolderDao.upsertFolder(
            PopupFolderEntity(
                folderId = folderId,
                title = app.displayName,
                iconCategory = app.category.name,
                isFavoriteOnHome = false,
                homeOrder = 0,
                linkedAppComponentKey = app.componentKey
            )
        )
        return folderId
    }

    override suspend fun updateFolderDetails(
        folderId: String,
        title: String,
        iconCategory: AnyconCategory
    ) {
        val existing = popupFolderDao.getFoldersSnapshot().firstOrNull { it.folderId == folderId }
            ?: return
        popupFolderDao.upsertFolder(
            existing.copy(
                title = title.trim().ifBlank { existing.title },
                iconCategory = iconCategory.name
            )
        )
    }

    override suspend fun setFolderMembers(folderId: String, componentKeys: List<String>) {
        popupFolderDao.clearMembersForFolder(folderId)
        val entities = componentKeys.distinct().mapIndexed { index, key ->
            FolderMemberEntity(
                folderId = folderId,
                componentKey = key,
                sortOrder = index
            )
        }
        if (entities.isNotEmpty()) {
            popupFolderDao.upsertMembers(entities)
        }
    }

    override suspend fun setFolderPopupWidget(folderId: String, appWidgetId: Int?) {
        val existing = popupFolderDao.getFoldersSnapshot().firstOrNull { it.folderId == folderId }
            ?: return
        popupFolderDao.upsertFolder(existing.copy(popupWidgetId = appWidgetId))
    }

    override suspend fun deleteFolder(folderId: String) {
        popupFolderDao.deleteFolderCascade(folderId)
    }

    override suspend fun addWidgetToStack(
        appWidgetId: Int,
        providerFlatten: String,
        label: String,
        heightDp: Int
    ) {
        val snapshot = widgetStackDao.getSnapshot()
        val nextOrder = (snapshot.maxOfOrNull { it.stackOrder } ?: -1) + 1
        widgetStackDao.upsert(
            WidgetEntryEntity(
                appWidgetId = appWidgetId,
                providerFlatten = providerFlatten,
                label = label,
                stackOrder = nextOrder,
                heightDp = heightDp.coerceIn(96, 380)
            )
        )
    }

    override suspend fun addBuiltInWidgetToStack(type: BuiltInWidgetType): Int {
        val snapshot = widgetStackDao.getSnapshot()
        val existingIds = snapshot.map { it.appWidgetId }.toSet()
        var candidateId = type.popupSentinelId
        while (candidateId in existingIds) {
            candidateId -= 10
        }
        val nextOrder = (snapshot.maxOfOrNull { it.stackOrder } ?: -1) + 1
        widgetStackDao.upsert(
            WidgetEntryEntity(
                appWidgetId = candidateId,
                providerFlatten = type.providerKey,
                label = type.title,
                stackOrder = nextOrder,
                heightDp = type.defaultHeightDp
            )
        )
        return candidateId
    }

    override suspend fun replaceWidgetInStack(
        oldAppWidgetId: Int,
        newAppWidgetId: Int,
        providerFlatten: String,
        label: String,
        heightDp: Int
    ) {
        val snapshot = widgetStackDao.getSnapshot()
        val old = snapshot.firstOrNull { it.appWidgetId == oldAppWidgetId }
        val order = old?.stackOrder ?: ((snapshot.maxOfOrNull { it.stackOrder } ?: -1) + 1)
        widgetStackDao.deleteById(oldAppWidgetId)
        widgetStackDao.upsert(
            WidgetEntryEntity(
                appWidgetId = newAppWidgetId,
                providerFlatten = providerFlatten,
                label = label,
                stackOrder = order,
                heightDp = heightDp.coerceIn(96, 380),
                containerStyle = old?.containerStyle ?: WidgetContainerStyle.GLASS.name,
                cornerRadiusDp = old?.cornerRadiusDp ?: 22,
                paddingDp = old?.paddingDp ?: 4
            )
        )
    }

    override suspend fun updateStackWidgetHeight(appWidgetId: Int, heightDp: Int) {
        val existing = widgetStackDao.getSnapshot().firstOrNull { it.appWidgetId == appWidgetId }
            ?: return
        widgetStackDao.upsert(existing.copy(heightDp = heightDp.coerceIn(96, 380)))
    }

    override suspend fun updateStackWidgetStyle(
        appWidgetId: Int,
        containerStyle: WidgetContainerStyle,
        cornerRadiusDp: Int,
        paddingDp: Int
    ) {
        val existing = widgetStackDao.getSnapshot().firstOrNull { it.appWidgetId == appWidgetId }
            ?: return
        widgetStackDao.upsert(
            existing.copy(
                containerStyle = containerStyle.name,
                cornerRadiusDp = cornerRadiusDp.coerceIn(0, 36),
                paddingDp = paddingDp.coerceIn(0, 24)
            )
        )
    }

    override suspend fun moveWidgetInStack(appWidgetId: Int, moveEarlier: Boolean) {
        val list = widgetStackDao.getSnapshot().sortedBy { it.stackOrder }.toMutableList()
        val idx = list.indexOfFirst { it.appWidgetId == appWidgetId }
        if (idx == -1) return
        val targetIdx = if (moveEarlier) idx - 1 else idx + 1
        if (targetIdx !in list.indices) return
        val tmp = list[idx]
        list[idx] = list[targetIdx]
        list[targetIdx] = tmp
        widgetStackDao.upsertAll(
            list.mapIndexed { newIdx, item -> item.copy(stackOrder = newIdx) }
        )
    }

    override suspend fun removeWidgetFromStack(appWidgetId: Int) {
        widgetStackDao.deleteById(appWidgetId)
    }

    override suspend fun addQuickNote(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        quickNoteDao.upsert(QuickNoteEntity(text = cleaned))
    }

    override suspend fun toggleQuickNote(note: QuickNoteItem) {
        quickNoteDao.upsert(
            QuickNoteEntity(
                id = note.id,
                text = note.text,
                isDone = !note.isDone,
                createdAt = note.createdAt
            )
        )
    }

    override suspend fun deleteQuickNote(noteId: Long) {
        quickNoteDao.deleteById(noteId)
    }
}
