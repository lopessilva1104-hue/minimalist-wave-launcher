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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.domain.model.AdaptiveIconShape
import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.ui.components.AnyconVectorBadge

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppManagementSheet(
    app: AppItem,
    onDismiss: () -> Unit,
    onToggleFavorite: (AppItem) -> Unit,
    onMoveFavorite: (AppItem, Boolean) -> Unit,
    onRename: (AppItem, String?) -> Unit,
    onToggleHidden: (AppItem) -> Unit,
    onChangeCustomIcon: (AppItem, String?) -> Unit,
    onToggleNoisyMuted: (AppItem) -> Unit,
    onToggleDistraction: (AppItem) -> Unit,
    onOpenPopupEditor: ((AppItem) -> Unit)? = null,
    onAssignPopupWidget: ((AppItem) -> Unit)? = null,
    onOpenAppInfo: (AppItem) -> Unit,
    onUninstall: (AppItem) -> Unit
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var showIconDialog by remember { mutableStateOf(false) }
    var renameText by remember(app.componentKey) { mutableStateOf(app.displayName) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = app.displayName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()

            SheetActionRow(
                icon = if (app.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                title = if (app.isFavorite) "Remover dos Favoritos" else "Adicionar aos Favoritos",
                onClick = {
                    onToggleFavorite(app)
                    onDismiss()
                }
            )

            if (app.isFavorite) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { onMoveFavorite(app, true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Subir na lista")
                    }
                    TextButton(
                        onClick = { onMoveFavorite(app, false) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Descer na lista")
                    }
                }
            }

            if (onOpenPopupEditor != null) {
                SheetActionRow(
                    icon = Icons.Outlined.FolderOpen,
                    title = "Configurar Pop-up (Atalhos & Apps Agrupados)",
                    onClick = {
                        onDismiss()
                        onOpenPopupEditor(app)
                    }
                )
            }

            if (onAssignPopupWidget != null) {
                SheetActionRow(
                    icon = Icons.Outlined.Widgets,
                    title = if (app.popupWidgetId != null) "Trocar / Remover Pop-up Widget" else "Anexar Pop-up Widget (Swipe Direita)",
                    onClick = {
                        onDismiss()
                        onAssignPopupWidget(app)
                    }
                )
            }

            SheetActionRow(
                icon = Icons.Outlined.Edit,
                title = "Renomear aplicativo",
                onClick = { showRenameDialog = true }
            )

            SheetActionRow(
                icon = Icons.Outlined.Palette,
                title = "Trocar ícone individual",
                onClick = { showIconDialog = true }
            )

            SheetActionRow(
                icon = if (app.isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                title = if (app.isHidden) "Mostrar novamente na lista A–Z" else "Ocultar da lista alfabética",
                onClick = {
                    onToggleHidden(app)
                    onDismiss()
                }
            )

            SheetActionRow(
                icon = Icons.Outlined.NotificationsOff,
                title = if (app.isNoisyMuted) "Remover do Resumo de Notificações" else "Agrupar no Resumo de Notificações",
                onClick = {
                    onToggleNoisyMuted(app)
                    onDismiss()
                }
            )

            SheetActionRow(
                icon = Icons.Outlined.HourglassEmpty,
                title = if (app.isDistraction) "Desativar Pausa de Uso (Usage Breaker)" else "Marcar para Pausa de Uso (Distração)",
                onClick = {
                    onToggleDistraction(app)
                    onDismiss()
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            SheetActionRow(
                icon = Icons.Outlined.Info,
                title = "Informações do sistema",
                onClick = {
                    onOpenAppInfo(app)
                    onDismiss()
                }
            )

            SheetActionRow(
                icon = Icons.Outlined.DeleteOutline,
                title = "Desinstalar",
                onClick = {
                    onUninstall(app)
                    onDismiss()
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Renomear ${app.systemLabel}") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Nome exibido na tela inicial") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(app, renameText)
                    showRenameDialog = false
                    onDismiss()
                }) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onRename(app, null)
                        showRenameDialog = false
                        onDismiss()
                    }) {
                        Text("Restaurar original")
                    }
                    TextButton(onClick = { showRenameDialog = false }) {
                        Text("Cancelar")
                    }
                }
            }
        )
    }

    if (showIconDialog) {
        AlertDialog(
            onDismissRequest = { showIconDialog = false },
            title = { Text("Ícone individual — ${app.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Escolha um ícone vetorial minimalista (Anycon) ou restaure o ícone padrão/pacote:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnyconCategory.entries.forEach { cat ->
                            val key = "anycon:${cat.name}"
                            FilterChip(
                                selected = app.customIconKey == key,
                                onClick = {
                                    onChangeCustomIcon(app, key)
                                    showIconDialog = false
                                    onDismiss()
                                },
                                label = { Text(cat.name.lowercase().replace('_', ' ')) },
                                leadingIcon = {
                                    AnyconVectorBadge(
                                        category = cat,
                                        sizeDp = 22.dp,
                                        adaptiveShape = AdaptiveIconShape.CIRCLE
                                    )
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChangeCustomIcon(app, null)
                    showIconDialog = false
                    onDismiss()
                }) {
                    Text("Usar padrão / Icon Pack")
                }
            },
            dismissButton = {
                TextButton(onClick = { showIconDialog = false }) {
                    Text("Fechar")
                }
            }
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
