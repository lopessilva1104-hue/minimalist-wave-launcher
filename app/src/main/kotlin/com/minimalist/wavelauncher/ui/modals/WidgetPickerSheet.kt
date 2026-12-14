package com.minimalist.wavelauncher.ui.modals

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.data.system.AppWidgetHostManager
import com.minimalist.wavelauncher.domain.model.AvailableWidgetProvider
import com.minimalist.wavelauncher.domain.model.BuiltInWidgetType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    providers: List<AvailableWidgetProvider>,
    widgetHostManager: AppWidgetHostManager? = null,
    title: String = "Selecionar Widget",
    onSelectProvider: (AvailableWidgetProvider) -> Unit,
    onSelectBuiltInWidget: ((BuiltInWidgetType) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(if (onSelectBuiltInWidget != null) 0 else 1) }
    val expandedApps = remember { mutableStateMapOf<String, Boolean>() }

    val filteredProviders = remember(providers, filter) {
        val q = filter.trim()
        if (q.isEmpty()) providers
        else providers.filter {
            it.appName.contains(q, ignoreCase = true) ||
                it.widgetLabel.contains(q, ignoreCase = true) ||
                (it.description?.contains(q, ignoreCase = true) == true)
        }
    }

    val groupedByPackage = remember(filteredProviders) {
        filteredProviders.groupBy { it.packageName }.entries.toList()
    }

    val filteredBuiltIns = remember(filter) {
        val q = filter.trim()
        if (q.isEmpty()) BuiltInWidgetType.entries
        else BuiltInWidgetType.entries.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subtitle.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text("Buscar app, widget ou descrição…") },
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Tabs: Built-in Minimalist Widgets vs 3rd-Party Android Widgets Accordion
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (onSelectBuiltInWidget != null) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        leadingIcon = {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Integrados (${filteredBuiltIns.size})") }
                    )
                }
                FilterChip(
                    selected = selectedTab == 1 || onSelectBuiltInWidget == null,
                    onClick = { selectedTab = 1 },
                    leadingIcon = {
                        Icon(Icons.Outlined.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Apps do Sistema (${groupedByPackage.size})") }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
            ) {
                if (selectedTab == 0 && onSelectBuiltInWidget != null) {
                    items(filteredBuiltIns, key = { it.name }) { builtIn ->
                        val icon = when (builtIn) {
                            BuiltInWidgetType.WEATHER_AGENDA -> Icons.Outlined.CalendarMonth
                            BuiltInWidgetType.DEVICE_STATUS -> Icons.Outlined.BatteryChargingFull
                            BuiltInWidgetType.QUICK_NOTES -> Icons.Outlined.Checklist
                            BuiltInWidgetType.QUICK_SHORTCUTS -> Icons.Outlined.FlashOn
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    RoundedCornerShape(20.dp)
                                )
                                .clickable { onSelectBuiltInWidget(builtIn) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = builtIn.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = builtIn.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Adicionar",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else {
                    if (groupedByPackage.isEmpty()) {
                        item {
                            Text(
                                text = "Nenhum widget Android encontrado para a busca atual.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        items(groupedByPackage, key = { it.key }) { (pkg, appWidgets) ->
                            val first = appWidgets.first()
                            val isSearching = filter.isNotBlank()
                            val isExpanded = isSearching || (expandedApps[pkg] == true)

                            AppWidgetAccordionGroup(
                                packageName = pkg,
                                appName = first.appName,
                                widgets = appWidgets,
                                isExpanded = isExpanded,
                                widgetHostManager = widgetHostManager,
                                onToggleExpand = {
                                    expandedApps[pkg] = !(expandedApps[pkg] ?: false)
                                },
                                onSelectProvider = onSelectProvider
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppWidgetAccordionGroup(
    packageName: String,
    appName: String,
    widgets: List<AvailableWidgetProvider>,
    isExpanded: Boolean,
    widgetHostManager: AppWidgetHostManager?,
    onToggleExpand: () -> Unit,
    onSelectProvider: (AvailableWidgetProvider) -> Unit
) {
    var appIcon by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(packageName, widgetHostManager) {
        if (appIcon == null && widgetHostManager != null) {
            appIcon = widgetHostManager.loadPackageIconBitmap(packageName)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        // Accordion Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                val loadedIcon = appIcon
                if (loadedIcon != null) {
                    Image(
                        bitmap = loadedIcon,
                        contentDescription = appName,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = appName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${widgets.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }

        // Expanded Widget Preview Cards
        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                widgets.forEach { provider ->
                    WidgetPreviewCard(
                        provider = provider,
                        appIcon = appIcon,
                        widgetHostManager = widgetHostManager,
                        onSelect = { onSelectProvider(provider) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetPreviewCard(
    provider: AvailableWidgetProvider,
    appIcon: ImageBitmap?,
    widgetHostManager: AppWidgetHostManager?,
    onSelect: () -> Unit
) {
    var previewBitmap by remember(provider.providerFlatten) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(provider.providerFlatten, widgetHostManager) {
        if (previewBitmap == null && widgetHostManager != null) {
            previewBitmap = widgetHostManager.loadWidgetPreviewBitmap(provider.providerFlatten)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onSelect)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.widgetLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${provider.targetCellsWidth} × ${provider.targetCellsHeight} células (${provider.minWidthDp}×${provider.minHeightDp}dp)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (provider.hasConfigureActivity) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Configurável",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Button(onClick = onSelect) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Adicionar")
            }
        }

        // Real Widget Preview Image (or fallback description card)
        val preview = previewBitmap
        if (preview != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp, max = 160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = preview,
                    contentDescription = provider.widgetLabel,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.heightIn(max = 144.dp)
                )
            }
        } else if (!provider.description.isNullOrBlank() || appIcon != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (appIcon != null) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = provider.description ?: "Pré-visualização dinâmica renderizada na tela inicial.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
