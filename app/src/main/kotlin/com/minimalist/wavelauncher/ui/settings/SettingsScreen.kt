package com.minimalist.wavelauncher.ui.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalist.wavelauncher.data.system.InstalledIconPack
import com.minimalist.wavelauncher.domain.model.AdaptiveIconShape
import com.minimalist.wavelauncher.domain.model.AnimationSpeed
import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.ClockStyle
import com.minimalist.wavelauncher.domain.model.FontChoice
import com.minimalist.wavelauncher.domain.model.HomeAlignment
import com.minimalist.wavelauncher.domain.model.IconStyleMode
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.ScrollbarSide
import com.minimalist.wavelauncher.domain.model.TextColorMode
import com.minimalist.wavelauncher.domain.model.ThemeMode
import com.minimalist.wavelauncher.domain.model.ThemePreset
import com.minimalist.wavelauncher.ui.components.AnyconVectorBadge
import com.minimalist.wavelauncher.ui.components.ProClockWeatherAgendaHeader
import com.minimalist.wavelauncher.ui.theme.LocalWaveVisualSpec
import com.minimalist.wavelauncher.ui.theme.ThemePresets
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    hiddenApps: List<AppItem>,
    installedIconPacks: List<InstalledIconPack>,
    hasNotificationAccess: Boolean,
    hasUsageStatsAccess: Boolean,
    hasLockAccessibilityAccess: Boolean = false,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onUnhideApp: (AppItem) -> Unit,
    onLaunchHiddenApp: (AppItem) -> Unit = {},
    onAuthenticateHiddenApps: ((() -> Unit) -> Unit) = { it() },
    onOpenFloatingButtonConfig: () -> Unit,
    onOpenDisplayAreaEditor: () -> Unit = {},
    onOpenClockIslandEditor: () -> Unit = {},
    onImportCustomFont: () -> Unit,
    onExportBackupJson: () -> Unit,
    onImportBackupJson: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit = {},
    onRequestContactsAndCalendarPermissions: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val visualSpec = LocalWaveVisualSpec.current
    val contentFg = if (visualSpec.isLightPreset) Color(0xFF0F172A) else Color.White
    var summaryScheduleDraft by remember(settings.notificationSummaryHoursCsv) {
        mutableStateOf(settings.notificationSummaryHoursCsv)
    }
    var customHexDraft by remember { mutableStateOf("") }
    var hiddenAppsUnlockedInSession by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(visualSpec.overlayBackgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Voltar",
                    tint = contentFg
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "Aparência & Configurações Pro",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = contentFg
                    )
                )
                Text(
                    text = "Preset ativo: ${ThemePresets.labelFor(settings.themePreset)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Real-Time Live Preview Pinned at the Top of Settings!
        SettingsLivePreviewCard(
            settings = settings,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. 1-Click Ready Theme Presets
            SettingsCard(title = "Presets de Tema Prontos (1 Clique)", contentFg = contentFg) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.themePreset == preset,
                            onClick = {
                                onUpdateSettings { current ->
                                    when (preset) {
                                        ThemePreset.MATERIAL_YOU -> current.copy(
                                            themePreset = preset,
                                            dynamicColors = true,
                                            customAccentArgb = null,
                                            textColorMode = TextColorMode.AUTO_WALLPAPER,
                                            autoWallpaperContrast = true
                                        )
                                        ThemePreset.AMOLED_BLACK -> current.copy(
                                            themePreset = preset,
                                            themeMode = ThemeMode.DARK,
                                            customAccentArgb = null,
                                            textColorMode = TextColorMode.WHITE,
                                            autoWallpaperContrast = false,
                                            wallpaperScrimAlpha = 0.78f
                                        )
                                        ThemePreset.GLASSMORPHISM -> current.copy(
                                            themePreset = preset,
                                            customAccentArgb = null,
                                            textColorMode = TextColorMode.WHITE,
                                            blurBackgroundOnOverlays = true,
                                            autoWallpaperContrast = false,
                                            wallpaperScrimAlpha = 0.30f
                                        )
                                        ThemePreset.MINIMAL_LIGHT -> current.copy(
                                            themePreset = preset,
                                            themeMode = ThemeMode.LIGHT,
                                            customAccentArgb = null,
                                            textColorMode = TextColorMode.BLACK,
                                            enableTextShadow = false,
                                            autoWallpaperContrast = false,
                                            wallpaperScrimAlpha = 0.12f
                                        )
                                        ThemePreset.HIGH_CONTRAST -> current.copy(
                                            themePreset = preset,
                                            themeMode = ThemeMode.DARK,
                                            customAccentArgb = null,
                                            textColorMode = TextColorMode.WHITE,
                                            autoWallpaperContrast = false,
                                            wallpaperScrimAlpha = 0.80f
                                        )
                                        else -> current.copy(
                                            themePreset = preset,
                                            customAccentArgb = null,
                                            textColorMode = TextColorMode.AUTO_WALLPAPER,
                                            autoWallpaperContrast = false,
                                            wallpaperScrimAlpha = 0.48f
                                        )
                                    }
                                }
                            },
                            label = { Text(ThemePresets.labelFor(preset)) }
                        )
                    }
                }
            }

            // 2. Colors & Wallpaper Scrim / Blur
            SettingsCard(title = "Cores & Papel de Parede", contentFg = contentFg) {
                Text(
                    text = "Cor de Destaque (Accent):",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = settings.customAccentArgb == null,
                        onClick = { onUpdateSettings { it.copy(customAccentArgb = null) } },
                        label = { Text("Padrão do Tema") }
                    )
                    ThemePresets.ACCENT_SWATCHES.forEach { (_, argb) ->
                        ColorCircleSwatch(
                            color = Color(argb.toInt()),
                            selected = settings.customAccentArgb == argb,
                            onClick = { onUpdateSettings { it.copy(customAccentArgb = argb) } }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = customHexDraft,
                        onValueChange = { customHexDraft = it },
                        singleLine = true,
                        placeholder = { Text("HEX customizado (ex: #FF6B6B)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        parseHexColorOrNull(customHexDraft)?.let { parsed ->
                            onUpdateSettings { it.copy(customAccentArgb = parsed) }
                            customHexDraft = ""
                        }
                    }) {
                        Text("Aplicar")
                    }
                }

                Text(
                    text = "Cor do Texto na Home:",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        TextColorMode.AUTO_WALLPAPER to "Auto (Wallpaper/Tema)",
                        TextColorMode.WHITE to "Branco",
                        TextColorMode.BLACK to "Preto",
                        TextColorMode.CUSTOM to "Customizada"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = settings.textColorMode == mode,
                            onClick = { onUpdateSettings { it.copy(textColorMode = mode) } },
                            label = { Text(label) }
                        )
                    }
                }

                if (settings.textColorMode == TextColorMode.CUSTOM) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ThemePresets.TEXT_SWATCHES.forEach { (_, argb) ->
                            ColorCircleSwatch(
                                color = Color(argb.toInt()),
                                selected = settings.customTextArgb == argb,
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(
                                            textColorMode = TextColorMode.CUSTOM,
                                            customTextArgb = argb
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                SwitchRow(
                    label = "Contraste automático por luminosidade do Wallpaper",
                    checked = settings.autoWallpaperContrast,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoWallpaperContrast = v) } }
                )

                Text(
                    text = "Opacidade do Gradiente / Scrim sobre Wallpaper: ${(settings.wallpaperScrimAlpha * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                Slider(
                    value = settings.wallpaperScrimAlpha.coerceIn(0f, 0.8f),
                    onValueChange = { v ->
                        onUpdateSettings {
                            it.copy(
                                autoWallpaperContrast = false,
                                wallpaperScrimAlpha = v.coerceIn(0f, 0.8f)
                            )
                        }
                    },
                    valueRange = 0f..0.8f
                )

                SwitchRow(
                    label = "Desfoque (Blur) do fundo na lista A–Z, Busca e Pop-ups",
                    checked = settings.blurBackgroundOnOverlays,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(blurBackgroundOnOverlays = v) } }
                )
                SwitchRow(
                    label = "Sombra sutil no texto (melhora leitura em wallpapers coloridos)",
                    checked = settings.enableTextShadow,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(enableTextShadow = v) } }
                )
                SwitchRow(
                    label = "Material You Dinâmico (Android 12+)",
                    checked = settings.dynamicColors,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(dynamicColors = v) } }
                )
            }

            // 3. Layout, Alignment, Density & Typography
            SettingsCard(title = "Layout, Densidade e Tipografia Avançada", contentFg = contentFg) {
                Text(
                    text = "Alinhamento dos Favoritos e Lista:",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        HomeAlignment.START to "Esquerda",
                        HomeAlignment.CENTER to "Centralizado",
                        HomeAlignment.END to "Direita (Canhotos)"
                    ).forEach { (align, label) ->
                        FilterChip(
                            selected = settings.itemAlignment == align,
                            onClick = { onUpdateSettings { it.copy(itemAlignment = align) } },
                            label = { Text(label) }
                        )
                    }
                }

                Text(
                    text = "Lado da Barra Alfabética em Onda:",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ScrollbarSide.RIGHT to "Direita",
                        ScrollbarSide.LEFT to "Esquerda",
                        ScrollbarSide.BOTH to "Ambas",
                        ScrollbarSide.HIDDEN to "Oculta"
                    ).forEach { (side, label) ->
                        FilterChip(
                            selected = settings.scrollbarSide == side,
                            onClick = { onUpdateSettings { it.copy(scrollbarSide = side) } },
                            label = { Text(label) }
                        )
                    }
                }

                SwitchRow(
                    label = "Ocultar letras sem aplicativos na barra lateral",
                    checked = settings.hideEmptyLetters,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hideEmptyLetters = v) } }
                )

                OutlinedButton(
                    onClick = onOpenDisplayAreaEditor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AspectRatio, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Ajustar Área de Exibição (Ao Vivo na Home)")
                }

                Text(
                    text = "Tamanho da Fonte: ${(settings.fontScaleFactor * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                Slider(
                    value = settings.fontScaleFactor,
                    onValueChange = { v -> onUpdateSettings { it.copy(fontScaleFactor = v) } },
                    valueRange = 0.82f..1.35f
                )

                Text(
                    text = "Espaçamento vertical (Densidade): ${settings.itemVerticalSpacingDp} dp",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                Slider(
                    value = settings.itemVerticalSpacingDp.toFloat(),
                    onValueChange = { v ->
                        onUpdateSettings { it.copy(itemVerticalSpacingDp = v.roundToInt().coerceIn(0, 20)) }
                    },
                    valueRange = 0f..20f
                )

                Text(
                    text = "Posição vertical dos Favoritos: ${(settings.favoritesVerticalBias * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.favoritesVerticalBias < 0.2f,
                        onClick = { onUpdateSettings { it.copy(favoritesVerticalBias = 0.12f) } },
                        label = { Text("Topo") }
                    )
                    FilterChip(
                        selected = settings.favoritesVerticalBias in 0.2f..0.48f,
                        onClick = { onUpdateSettings { it.copy(favoritesVerticalBias = 0.36f) } },
                        label = { Text("Centro") }
                    )
                    FilterChip(
                        selected = settings.favoritesVerticalBias > 0.48f,
                        onClick = { onUpdateSettings { it.copy(favoritesVerticalBias = 0.60f) } },
                        label = { Text("Próximo ao Polegar") }
                    )
                }
                Slider(
                    value = settings.favoritesVerticalBias,
                    onValueChange = { v -> onUpdateSettings { it.copy(favoritesVerticalBias = v) } },
                    valueRange = 0.08f..0.72f
                )

                Text(
                    text = "Família de Fonte:",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        FontChoice.DEFAULT_SANS to "Inter / Sans",
                        FontChoice.SPACE_GEOMETRIC to "Space Geometric",
                        FontChoice.JETBRAINS_MONO to "JetBrains Mono",
                        FontChoice.EDITORIAL_SERIF to "Editorial Serif"
                    ).forEach { (choice, label) ->
                        FilterChip(
                            selected = settings.fontChoice == choice,
                            onClick = { onUpdateSettings { it.copy(fontChoice = choice) } },
                            label = { Text(label) }
                        )
                    }
                    if (settings.customFontFilePath != null) {
                        FilterChip(
                            selected = settings.fontChoice == FontChoice.CUSTOM_FILE,
                            onClick = { onUpdateSettings { it.copy(fontChoice = FontChoice.CUSTOM_FILE) } },
                            label = { Text(settings.customFontDisplayName ?: "Fonte Importada") }
                        )
                    }
                }
                OutlinedButton(
                    onClick = onImportCustomFont,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.FontDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Importar fonte .ttf / .otf do armazenamento")
                }
            }

            // 4. Icons, Shapes, Monochrome & Pure Text / Icon-Only
            SettingsCard(title = "Ícones, Formatos & Estilo Monocromático", contentFg = contentFg) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        IconStyleMode.SYSTEM to "Sistema",
                        IconStyleMode.ANYCONS to "Vetores Anycons",
                        IconStyleMode.ICON_PACK to "Icon Pack Externo",
                        IconStyleMode.TEXT_ONLY to "Texto Puro (Ocultar ícones)"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = settings.iconStyleMode == mode,
                            onClick = { onUpdateSettings { it.copy(iconStyleMode = mode) } },
                            label = { Text(label) }
                        )
                    }
                }

                if (settings.iconStyleMode == IconStyleMode.ICON_PACK) {
                    if (installedIconPacks.isEmpty()) {
                        Text(
                            text = "Nenhum Icon Pack externo detectado (suporta pacotes ADW / Nova / Lawnchair).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentFg.copy(alpha = 0.65f)
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            installedIconPacks.forEach { pack ->
                                FilterChip(
                                    selected = settings.selectedIconPackPackage == pack.packageName,
                                    onClick = {
                                        onUpdateSettings { it.copy(selectedIconPackPackage = pack.packageName) }
                                    },
                                    label = { Text(pack.label) }
                                )
                            }
                        }
                    }
                }

                if (settings.iconStyleMode != IconStyleMode.TEXT_ONLY) {
                    SwitchRow(
                        label = "Ícones Monocromáticos / Temáticos (Tint com cor de destaque)",
                        checked = settings.monochromeIcons,
                        contentFg = contentFg,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(monochromeIcons = v) } }
                    )
                    SwitchRow(
                        label = "Ocultar nomes dos apps (Modo somente ícones)",
                        checked = settings.hideAppLabels,
                        contentFg = contentFg,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hideAppLabels = v) } }
                    )

                    Text(
                        text = "Tamanho dos Ícones: ${settings.iconSizeDp} dp",
                        style = MaterialTheme.typography.labelLarge,
                        color = contentFg.copy(alpha = 0.85f)
                    )
                    Slider(
                        value = settings.iconSizeDp.toFloat(),
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(iconSizeDp = v.roundToInt().coerceIn(24, 60)) }
                        },
                        valueRange = 24f..60f
                    )

                    Text(
                        text = "Formato dos Ícones:",
                        style = MaterialTheme.typography.labelLarge,
                        color = contentFg.copy(alpha = 0.85f)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            AdaptiveIconShape.SQUIRCLE to "Squircle",
                            AdaptiveIconShape.CIRCLE to "Círculo",
                            AdaptiveIconShape.ROUNDED_SQUARE to "Quadrado Arredondado",
                            AdaptiveIconShape.TEARDROP to "Gota (Teardrop)"
                        ).forEach { (shape, name) ->
                            FilterChip(
                                selected = settings.adaptiveIconShape == shape,
                                onClick = { onUpdateSettings { it.copy(adaptiveIconShape = shape) } },
                                label = { Text(name) }
                            )
                        }
                    }
                }
            }

            // 5. Clock Styles & Scale
            SettingsCard(title = "Estilos de Relógio, Clima & Agenda", contentFg = contentFg) {
                SwitchRow(
                    label = "Exibir cabeçalho de Relógio no topo",
                    checked = settings.showClockWidget,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showClockWidget = v) } }
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        ClockStyle.MINIMALIST to "Minimalista Clean",
                        ClockStyle.EDITORIAL_BOLD to "Negrito / Editorial",
                        ClockStyle.STACKED to "Empilhado (HH / mm)",
                        ClockStyle.CLASSIC to "Clássico",
                        ClockStyle.HYBRID to "Híbrido",
                        ClockStyle.DOT_MATRIX to "Dot Matrix",
                        ClockStyle.ANALOG to "Analógico Canvas"
                    ).forEach { (style, name) ->
                        FilterChip(
                            selected = settings.clockStyle == style,
                            onClick = { onUpdateSettings { it.copy(clockStyle = style) } },
                            label = { Text(name) }
                        )
                    }
                }

                Text(
                    text = "Tamanho do Relógio: ${(settings.clockScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                Slider(
                    value = settings.clockScale,
                    onValueChange = { v -> onUpdateSettings { it.copy(clockScale = v) } },
                    valueRange = 0.75f..1.40f
                )

                SwitchRow(
                    label = "Mostrar temperatura atual (Open-Meteo)",
                    checked = settings.showWeatherInHeader,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showWeatherInHeader = v) } }
                )
                SwitchRow(
                    label = "Mostrar próximo evento da Agenda",
                    checked = settings.showCalendarInHeader,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showCalendarInHeader = v) } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenClockIslandEditor,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.OpenWith, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Mover Ilha")
                    }
                    OutlinedButton(
                        onClick = onOpenDisplayAreaEditor,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.AspectRatio, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Área da Home")
                    }
                }
            }

            // 6. Animations, Interface & Floating Wave Button
            SettingsCard(title = "Animações, Barras do Sistema & Botão Wave", contentFg = contentFg) {
                Text(
                    text = "Velocidade das Animações:",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentFg.copy(alpha = 0.85f)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AnimationSpeed.SNAPPY to "Rápida / Snappy",
                        AnimationSpeed.NORMAL to "Normal",
                        AnimationSpeed.RELAXED to "Relaxada"
                    ).forEach { (spd, label) ->
                        FilterChip(
                            selected = settings.animationSpeed == spd,
                            onClick = { onUpdateSettings { it.copy(animationSpeed = spd) } },
                            label = { Text(label) }
                        )
                    }
                }

                SwitchRow(
                    label = "Bolha flutuante da letra na Barra em Onda",
                    checked = settings.showWaveBubble,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showWaveBubble = v) } }
                )
                SwitchRow(
                    label = "Ocultar Barra de Status",
                    checked = settings.hideStatusBar,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hideStatusBar = v) } }
                )
                SwitchRow(
                    label = "Ocultar Barra de Navegação",
                    checked = settings.hideNavigationBar,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hideNavigationBar = v) } }
                )
                SwitchRow(
                    label = "Exibir Botão Flutuante Wave",
                    checked = settings.showFloatingButton,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showFloatingButton = v) } }
                )
                if (settings.showFloatingButton) {
                    OutlinedButton(
                        onClick = onOpenFloatingButtonConfig,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Configurar Toque e Swipe do Botão Flutuante")
                    }
                }
            }

            // 6B. Global Home Gestures & Smart Search UX
            SettingsCard(title = "Gestos Globais & Busca Inteligente", contentFg = contentFg) {
                SwitchRow(
                    label = "Deslizar para baixo em área vazia expande Notificações",
                    checked = settings.swipeDownExpandNotifications,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(swipeDownExpandNotifications = v) } }
                )
                SwitchRow(
                    label = "Duplo toque em área vazia para bloquear a tela",
                    checked = settings.doubleTapLockScreen,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(doubleTapLockScreen = v) } }
                )
                if (settings.doubleTapLockScreen) {
                    Text(
                        text = if (hasLockAccessibilityAccess) {
                            "Serviço de bloqueio ativo (preserva digital e reconhecimento facial)."
                        } else {
                            "Requer ativar o serviço minimalista de Acessibilidade do Wave Launcher para bloquear sem desativar a biometria (não lê conteúdo da tela)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = contentFg.copy(alpha = 0.72f)
                    )
                    if (!hasLockAccessibilityAccess) {
                        OutlinedButton(
                            onClick = onOpenAccessibilitySettings,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Ativar Bloqueio em Acessibilidade")
                        }
                    }
                }

                HorizontalDivider(color = contentFg.copy(alpha = 0.1f))

                SwitchRow(
                    label = "Abrir teclado automaticamente ao acionar a Busca",
                    checked = settings.autoFocusSearchKeyboard,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoFocusSearchKeyboard = v) } }
                )
                SwitchRow(
                    label = "Tecla Enter / Buscar abre o 1º resultado da lista",
                    checked = settings.searchEnterLaunchFirst,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(searchEnterLaunchFirst = v) } }
                )
            }

            // 7. Digital Wellbeing & Smart Context
            SettingsCard(title = "Bem-Estar Digital & Sugestões", contentFg = contentFg) {
                SwitchRow(
                    label = "Sugestões contextuais (Fone Bluetooth & Uso)",
                    checked = settings.contextualSuggestionsEnabled,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(contextualSuggestionsEnabled = v) } }
                )
                SwitchRow(
                    label = "Resumo de Notificações agendado",
                    checked = settings.notificationSummaryEnabled,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(notificationSummaryEnabled = v) } }
                )
                if (settings.notificationSummaryEnabled) {
                    OutlinedTextField(
                        value = summaryScheduleDraft,
                        onValueChange = {
                            summaryScheduleDraft = it
                            onUpdateSettings { s -> s.copy(notificationSummaryHoursCsv = it) }
                        },
                        singleLine = true,
                        label = { Text("Horários de entrega (ex: 12:00,19:00)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                SwitchRow(
                    label = "Pausa de Uso (Usage Breaker)",
                    checked = settings.usageBreakerEnabled,
                    contentFg = contentFg,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(usageBreakerEnabled = v) } }
                )
                if (settings.usageBreakerEnabled) {
                    Text(
                        text = "Limite diário antes do lembrete: ${settings.usageBreakerLimitMinutes} min",
                        style = MaterialTheme.typography.labelLarge,
                        color = contentFg.copy(alpha = 0.85f)
                    )
                    Slider(
                        value = settings.usageBreakerLimitMinutes.toFloat(),
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(usageBreakerLimitMinutes = v.roundToInt().coerceIn(5, 180)) }
                        },
                        valueRange = 5f..180f
                    )
                }
            }

            // 8. Hidden Apps Manager + Biometric Protection
            SettingsCard(
                title = "Aplicativos Ocultos & Biometria (${hiddenApps.size})",
                contentFg = contentFg
            ) {
                SwitchRow(
                    label = "Exigir biometria ou PIN para exibir/abrir Apps Ocultos",
                    checked = settings.requireBiometricForHiddenApps,
                    contentFg = contentFg,
                    onCheckedChange = { enable ->
                        if (enable) {
                            onAuthenticateHiddenApps {
                                hiddenAppsUnlockedInSession = true
                                onUpdateSettings { it.copy(requireBiometricForHiddenApps = true) }
                            }
                        } else {
                            onAuthenticateHiddenApps {
                                hiddenAppsUnlockedInSession = false
                                onUpdateSettings { it.copy(requireBiometricForHiddenApps = false) }
                            }
                        }
                    }
                )

                val isLocked = settings.requireBiometricForHiddenApps && !hiddenAppsUnlockedInSession
                if (isLocked) {
                    OutlinedButton(
                        onClick = {
                            onAuthenticateHiddenApps {
                                hiddenAppsUnlockedInSession = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Desbloquear Apps Ocultos (${hiddenApps.size})")
                    }
                } else if (hiddenApps.isEmpty()) {
                    Text(
                        text = "Nenhum aplicativo oculto no momento. Segure em qualquer app na lista para ocultá-lo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = contentFg.copy(alpha = 0.68f)
                    )
                } else {
                    hiddenApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.displayName,
                                color = contentFg,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onLaunchHiddenApp(app) }
                            )
                            Row {
                                TextButton(onClick = { onLaunchHiddenApp(app) }) {
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Abrir")
                                }
                                TextButton(onClick = { onUnhideApp(app) }) {
                                    Icon(Icons.Outlined.Visibility, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reexibir")
                                }
                            }
                        }
                        HorizontalDivider(color = contentFg.copy(alpha = 0.08f))
                    }
                }
            }

            // 9. Launcher Default, Permissions & SAF JSON Backup
            SettingsCard(title = "Sistema, Permissões & Backup JSON", contentFg = contentFg) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onSetDefaultLauncher,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Home, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Launcher Padrão")
                    }
                    OutlinedButton(
                        onClick = onReopenOnboarding,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Onboarding")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasNotificationAccess) "Notificações & Mídia: Ativo" else "Notificações & Mídia: Desativado",
                        color = contentFg,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = onOpenNotificationAccessSettings) {
                        Text(if (hasNotificationAccess) "Gerenciar" else "Ativar")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasUsageStatsAccess) "Estatísticas de Uso: Ativo" else "Estatísticas de Uso: Opcional",
                        color = contentFg,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = onOpenUsageAccessSettings) {
                        Text(if (hasUsageStatsAccess) "Gerenciar" else "Ativar")
                    }
                }

                OutlinedButton(
                    onClick = onRequestContactsAndCalendarPermissions,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Solicitar Agenda, Clima Local e Contatos")
                }

                HorizontalDivider(color = contentFg.copy(alpha = 0.1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onExportBackupJson,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Upload, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Exportar .json")
                    }
                    OutlinedButton(
                        onClick = onImportBackupJson,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Importar .json")
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

/**
 * Interactive real-time mini Home Screen preview reflecting all Theme, Clock, Typography,
 * Icon Shape/Size/Monochrome, Alignment, Density, and Scrim changes live!
 */
@Composable
private fun SettingsLivePreviewCard(
    settings: LauncherSettings,
    modifier: Modifier = Modifier
) {
    val visualSpec = LocalWaveVisualSpec.current
    val fg = visualSpec.resolvedHomeTextColor
    val accent = visualSpec.accentColor

    val sampleWallpaperBrush = remember(settings.themePreset) {
        when (settings.themePreset) {
            ThemePreset.AMOLED_BLACK, ThemePreset.HIGH_CONTRAST -> Brush.linearGradient(
                listOf(Color.Black, Color(0xFF060606))
            )
            ThemePreset.MINIMAL_LIGHT -> Brush.linearGradient(
                listOf(Color(0xFFE0F2FE), Color(0xFFF8FAFC))
            )
            ThemePreset.NORD -> Brush.linearGradient(
                listOf(Color(0xFF2E3440), Color(0xFF434C5E))
            )
            ThemePreset.DRACULA -> Brush.linearGradient(
                listOf(Color(0xFF191A21), Color(0xFF282A36))
            )
            ThemePreset.SEPIA_WARM -> Brush.linearGradient(
                listOf(Color(0xFF261E1A), Color(0xFF3A2D26))
            )
            else -> Brush.linearGradient(
                listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
            )
        }
    }

    val shadow = if (settings.enableTextShadow) {
        Shadow(Color.Black.copy(alpha = 0.48f), Offset(0f, 1.5f), 4f)
    } else null

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(sampleWallpaperBrush)
            .border(1.dp, visualSpec.cardBorderColor, RoundedCornerShape(24.dp))
    ) {
        // Simulated wallpaper contrast scrim
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = settings.wallpaperScrimAlpha.coerceIn(0f, 0.8f) * 0.7f))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (settings.scrollbarSide == ScrollbarSide.LEFT || settings.scrollbarSide == ScrollbarSide.BOTH) {
                MiniWaveEdgePreview(fg = fg, accent = accent)
                Spacer(Modifier.width(10.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy((settings.itemVerticalSpacingDp / 2).coerceAtLeast(2).dp)
            ) {
                if (settings.showClockWidget) {
                    ProClockWeatherAgendaHeader(
                        clockStyle = settings.clockStyle,
                        foregroundColor = fg,
                        accentColor = accent,
                        clockScale = (settings.clockScale * 0.58f).coerceIn(0.42f, 0.85f),
                        enableTextShadow = settings.enableTextShadow,
                        weather = null,
                        nextEvent = null,
                        onOpenWeatherAgenda = {},
                        onLongPressHeader = {}
                    )
                }

                val previewItems = listOf(
                    "Mensagens" to AnyconCategory.COMMUNICATION,
                    "Música" to AnyconCategory.MUSIC_AUDIO,
                    "Navegador" to AnyconCategory.BROWSER
                )
                val rowAlign = when (settings.itemAlignment) {
                    HomeAlignment.START -> Arrangement.Start
                    HomeAlignment.CENTER -> Arrangement.Center
                    HomeAlignment.END -> Arrangement.End
                }
                val iconTint = if (settings.monochromeIcons) accent else fg
                val previewIconSize = (settings.iconSizeDp * 0.65f).dp
                val showIcon = settings.iconStyleMode != IconStyleMode.TEXT_ONLY
                val showLabel = !settings.hideAppLabels || !showIcon

                previewItems.forEach { (name, cat) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = rowAlign,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showIcon && settings.itemAlignment != HomeAlignment.END) {
                            AnyconVectorBadge(
                                category = cat,
                                sizeDp = previewIconSize,
                                adaptiveShape = settings.adaptiveIconShape,
                                tintColor = iconTint
                            )
                            if (showLabel) Spacer(Modifier.width(10.dp))
                        }
                        if (showLabel) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = (13.5f * settings.fontScaleFactor).sp,
                                    color = fg,
                                    shadow = shadow
                                )
                            )
                        }
                        if (showIcon && settings.itemAlignment == HomeAlignment.END) {
                            if (showLabel) Spacer(Modifier.width(10.dp))
                            AnyconVectorBadge(
                                category = cat,
                                sizeDp = previewIconSize,
                                adaptiveShape = settings.adaptiveIconShape,
                                tintColor = iconTint
                            )
                        }
                    }
                }
            }

            if (settings.scrollbarSide == ScrollbarSide.RIGHT || settings.scrollbarSide == ScrollbarSide.BOTH) {
                Spacer(Modifier.width(10.dp))
                MiniWaveEdgePreview(fg = fg, accent = accent)
            }
        }

        Text(
            text = "PREVIEW AO VIVO",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = accent,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun MiniWaveEdgePreview(fg: Color, accent: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf("★", "A", "M", "Z").forEachIndexed { i, sym ->
            Text(
                text = sym,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (i == 0) 11.sp else 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (i == 0) accent else fg.copy(alpha = 0.6f)
                )
            )
        }
    }
}

@Composable
private fun ColorCircleSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = if (color.red * 0.299f + color.green * 0.587f + color.blue * 0.114f > 0.6f) {
                    Color.Black
                } else {
                    Color.White
                },
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun parseHexColorOrNull(raw: String): Long? {
    val clean = raw.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    return runCatching {
        val full = if (clean.length == 6) "FF$clean" else clean
        full.toLong(16)
    }.getOrNull()
}

@Composable
private fun SettingsCard(
    title: String,
    contentFg: Color,
    content: @Composable () -> Unit
) {
    val visualSpec = LocalWaveVisualSpec.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = visualSpec.cardBackgroundColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, visualSpec.cardBorderColor, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            )
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    contentFg: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = contentFg,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
