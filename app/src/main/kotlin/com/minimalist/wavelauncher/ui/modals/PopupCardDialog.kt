package com.minimalist.wavelauncher.ui.modals

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SubdirectoryArrowRight
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.minimalist.wavelauncher.data.system.AppWidgetHostManager
import com.minimalist.wavelauncher.domain.model.ActivePopupState
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.AppShortcutItem
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.ui.components.AnyconVectorBadge
import com.minimalist.wavelauncher.ui.components.AppIconImage
import com.minimalist.wavelauncher.ui.components.EmbeddedAndroidWidgetView
import com.minimalist.wavelauncher.ui.theme.rememberLauncherMotion

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PopupCardDialog(
    popup: ActivePopupState,
    allApps: List<AppItem>,
    settings: LauncherSettings,
    widgetHostManager: AppWidgetHostManager,
    getCachedIcon: (AppItem, LauncherSettings) -> ImageBitmap?,
    loadIconAsync: suspend (AppItem, LauncherSettings) -> ImageBitmap?,
    onLaunchApp: (AppItem) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onSaveGroupedApps: (List<String>) -> Unit,
    onPickPopupWidget: () -> Unit,
    onRemovePopupWidget: () -> Unit,
    onDeleteDedicatedFolder: (() -> Unit)? = null,
    customPopupWidgetRenderer: (@Composable (Int) -> Boolean)? = null,
    onDismiss: () -> Unit
) {
    val motion = rememberLauncherMotion(settings.animationSpeed)
    val openProgress = remember { Animatable(if (motion.systemReducedMotion) 1f else 0f) }

    LaunchedEffect(popup.title) {
        if (!motion.systemReducedMotion) {
            openProgress.snapTo(0f)
            openProgress.animateTo(
                targetValue = 1f,
                animationSpec = motion.bouncySpring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    baseStiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    var editingMembers by remember { mutableStateOf(false) }
    var memberFilter by remember { mutableStateOf("") }
    val selectedMemberKeys = remember(popup.groupedApps) {
        mutableStateListOf<String>().apply {
            addAll(popup.groupedApps.map { it.componentKey })
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xF2121A26),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .graphicsLayer {
                    val p = openProgress.value
                    transformOrigin = TransformOrigin(0.18f, 0.5f)
                    val s = 0.82f + (0.18f * p)
                    scaleX = s
                    scaleY = s
                    alpha = p.coerceIn(0f, 1f)
                }
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(28.dp)
                )
        ) {
            if (editingMembers) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Apps agrupados em ${popup.title}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = memberFilter,
                        onValueChange = { memberFilter = it },
                        singleLine = true,
                        placeholder = { Text("Filtrar aplicativos…") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val filtered = remember(allApps, memberFilter) {
                        if (memberFilter.isBlank()) allApps.filter { !it.isHidden }
                        else allApps.filter {
                            !it.isHidden && it.displayName.contains(memberFilter.trim(), ignoreCase = true)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(filtered, key = { it.componentKey }) { candidate ->
                            val checked = selectedMemberKeys.contains(candidate.componentKey)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .clickable {
                                        if (checked) selectedMemberKeys.remove(candidate.componentKey)
                                        else selectedMemberKeys.add(candidate.componentKey)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (!selectedMemberKeys.contains(candidate.componentKey)) {
                                                selectedMemberKeys.add(candidate.componentKey)
                                            }
                                        } else {
                                            selectedMemberKeys.remove(candidate.componentKey)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = candidate.displayName,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { editingMembers = false }) {
                            Text("Cancelar")
                        }
                        TextButton(onClick = {
                            onSaveGroupedApps(selectedMemberKeys.toList())
                            editingMembers = false
                        }) {
                            Text("Salvar grupo")
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (popup.sourceApp != null) {
                                AppIconImage(
                                    app = popup.sourceApp,
                                    settings = settings,
                                    getCachedIcon = getCachedIcon,
                                    loadIconAsync = loadIconAsync,
                                    foregroundTint = Color.White
                                )
                            } else {
                                AnyconVectorBadge(
                                    category = popup.iconCategory,
                                    sizeDp = 38.dp,
                                    adaptiveShape = settings.adaptiveIconShape,
                                    tintColor = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = popup.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row {
                            if (popup.sourceApp != null) {
                                IconButton(onClick = {
                                    onLaunchApp(popup.sourceApp)
                                    onDismiss()
                                }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = "Abrir app",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Fechar pop-up",
                                    tint = Color.White.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }

                    // 1. Embedded Pop-up Widget (Android AppWidgetHostView or Built-in Native Widget)
                    if (popup.popupWidgetId != null) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val handled = customPopupWidgetRenderer?.invoke(popup.popupWidgetId) ?: false
                            if (!handled) {
                                EmbeddedAndroidWidgetView(
                                    appWidgetId = popup.popupWidgetId,
                                    widgetHostManager = widgetHostManager,
                                    heightDp = 160
                                )
                            }
                            IconButton(
                                onClick = onRemovePopupWidget,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remover widget do pop-up",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // 2. Dynamic & Manifest App Shortcuts
                    if (popup.shortcuts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "ATALHOS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                            popup.shortcuts.forEach { shortcut ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onLaunchShortcut(shortcut)
                                            onDismiss()
                                        }
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SubdirectoryArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = shortcut.longLabel.ifBlank { shortcut.shortLabel },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 3. Grouped Apps
                    if (popup.groupedApps.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "APPS AGRUPADOS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                popup.groupedApps.forEach { memberApp ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .clickable {
                                                onLaunchApp(memberApp)
                                                onDismiss()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AppIconImage(
                                            app = memberApp,
                                            settings = settings.copy(iconSizeDp = 28),
                                            getCachedIcon = getCachedIcon,
                                            loadIconAsync = loadIconAsync,
                                            foregroundTint = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = memberApp.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (popup.shortcuts.isEmpty() && popup.groupedApps.isEmpty() && popup.popupWidgetId == null) {
                        Text(
                            text = "Pop-up vazio. Adicione apps agrupados ou embuta um widget neste cartão.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { editingMembers = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (popup.groupedApps.isEmpty()) Icons.Outlined.Add else Icons.Outlined.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Apps")
                        }

                        OutlinedButton(
                            onClick = onPickPopupWidget,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Widgets,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (popup.popupWidgetId == null) "Widget" else "Trocar Widget")
                        }
                    }

                    if (onDeleteDedicatedFolder != null) {
                        TextButton(
                            onClick = {
                                onDeleteDedicatedFolder()
                                onDismiss()
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Excluir Pasta Pop-up", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
