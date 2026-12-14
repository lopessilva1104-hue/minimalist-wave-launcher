package com.minimalist.wavelauncher.ui.modals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.domain.model.AdaptiveIconShape
import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.FloatingActionType
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.PopupFolder
import com.minimalist.wavelauncher.ui.components.AnyconVectorBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateFolderDialog(
    allApps: List<AppItem>,
    onCreate: (title: String, category: AnyconCategory, memberKeys: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AnyconCategory.PRODUCTIVITY) }
    val selectedKeys = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova Pasta Pop-up na Home") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    label = { Text("Nome da pasta (ex: Trabalho, Mídia)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Ícone minimalista:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        AnyconCategory.PRODUCTIVITY,
                        AnyconCategory.COMMUNICATION,
                        AnyconCategory.MUSIC_AUDIO,
                        AnyconCategory.FINANCE,
                        AnyconCategory.GAMING,
                        AnyconCategory.SOCIAL,
                        AnyconCategory.GENERIC_APP
                    ).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.name.take(6)) },
                            leadingIcon = {
                                AnyconVectorBadge(
                                    category = cat,
                                    sizeDp = 18.dp,
                                    adaptiveShape = AdaptiveIconShape.CIRCLE
                                )
                            }
                        )
                    }
                }

                Text("Apps na pasta:", style = MaterialTheme.typography.labelLarge)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                ) {
                    items(allApps.filter { !it.isHidden }, key = { it.componentKey }) { app ->
                        val checked = selectedKeys.contains(app.componentKey)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedKeys.remove(app.componentKey)
                                    else selectedKeys.add(app.componentKey)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (!selectedKeys.contains(app.componentKey)) selectedKeys.add(app.componentKey)
                                    } else {
                                        selectedKeys.remove(app.componentKey)
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(app.displayName, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onCreate(title.ifBlank { "Pasta Pop-up" }, category, selectedKeys.toList())
                onDismiss()
            }) {
                Text("Criar Pasta")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun FloatingButtonConfigDialog(
    settings: LauncherSettings,
    allApps: List<AppItem>,
    folders: List<PopupFolder>,
    onSave: (
        tapAction: FloatingActionType,
        tapTarget: String?,
        swipeAction: FloatingActionType,
        swipeTarget: String?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var editingSwipe by remember { mutableStateOf(false) }
    var tapAction by remember { mutableStateOf(settings.floatingTapAction) }
    var tapTarget by remember { mutableStateOf(settings.floatingTapTargetKey) }
    var swipeAction by remember { mutableStateOf(settings.floatingSwipeUpAction) }
    var swipeTarget by remember { mutableStateOf(settings.floatingSwipeUpTargetKey) }

    val currentAction = if (editingSwipe) swipeAction else tapAction
    val currentTarget = if (editingSwipe) swipeTarget else tapTarget

    fun setCurrent(action: FloatingActionType, target: String? = null) {
        if (editingSwipe) {
            swipeAction = action
            swipeTarget = target
        } else {
            tapAction = action
            tapTarget = target
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Botão Flutuante Wave") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !editingSwipe,
                        onClick = { editingSwipe = false },
                        label = { Text("Toque simples") }
                    )
                    FilterChip(
                        selected = editingSwipe,
                        onClick = { editingSwipe = true },
                        label = { Text("Deslizar p/ cima") }
                    )
                }

                val options = listOf(
                    FloatingActionType.UNIVERSAL_SEARCH to "Busca Universal",
                    FloatingActionType.VOICE_ASSISTANT to "Assistente Digital",
                    FloatingActionType.CAMERA to "Abrir Câmera",
                    FloatingActionType.WEATHER_AGENDA to "Clima e Agenda",
                    FloatingActionType.NOTIFICATION_SUMMARY to "Resumo de Notificações",
                    FloatingActionType.SETTINGS to "Configurações do Wave",
                    FloatingActionType.NONE to "Nenhuma ação"
                )

                options.forEach { (type, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { setCurrent(type, null) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentAction == type,
                            onClick = { setCurrent(type, null) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(label)
                    }
                }

                if (folders.isNotEmpty()) {
                    Text(
                        text = "Ou abrir Pasta Pop-up:",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    folders.forEach { folder ->
                        val selected = currentAction == FloatingActionType.OPEN_FOLDER && currentTarget == folder.folderId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { setCurrent(FloatingActionType.OPEN_FOLDER, folder.folderId) }
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { setCurrent(FloatingActionType.OPEN_FOLDER, folder.folderId) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pasta: ${folder.title}")
                        }
                    }
                }

                if (allApps.isNotEmpty()) {
                    Text(
                        text = "Ou abrir App Favorito:",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    allApps.filter { it.isFavorite }.take(10).forEach { app ->
                        val selected = currentAction == FloatingActionType.OPEN_APP && currentTarget == app.componentKey
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { setCurrent(FloatingActionType.OPEN_APP, app.componentKey) }
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { setCurrent(FloatingActionType.OPEN_APP, app.componentKey) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("App: ${app.displayName}")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(tapAction, tapTarget, swipeAction, swipeTarget)
                onDismiss()
            }) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
