package com.minimalist.wavelauncher.ui.home

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.data.system.AppWidgetHostManager
import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.AppShortcutItem
import com.minimalist.wavelauncher.domain.model.AvailableWidgetProvider
import com.minimalist.wavelauncher.domain.model.BuiltInWidgetType
import com.minimalist.wavelauncher.domain.model.FloatingActionType
import com.minimalist.wavelauncher.domain.model.GeocodedCity
import com.minimalist.wavelauncher.domain.model.IconStyleMode
import com.minimalist.wavelauncher.domain.model.InlineAppNotification
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.PopupFolder
import com.minimalist.wavelauncher.domain.model.QuickNoteItem
import com.minimalist.wavelauncher.domain.model.ScrollbarSide
import com.minimalist.wavelauncher.domain.model.WidgetBindTarget
import com.minimalist.wavelauncher.domain.model.WidgetContainerStyle
import com.minimalist.wavelauncher.domain.model.WidgetStackItem
import com.minimalist.wavelauncher.domain.usecase.WavePhysicsCalculator
import com.minimalist.wavelauncher.ui.components.AlphabetWaveScrollbar
import com.minimalist.wavelauncher.ui.components.AppRowItem
import com.minimalist.wavelauncher.ui.components.BuiltInLauncherWidgetView
import com.minimalist.wavelauncher.ui.components.ContextualSuggestionsCard
import com.minimalist.wavelauncher.ui.components.EmbeddedNotificationCard
import com.minimalist.wavelauncher.ui.components.FloatingWaveButton
import com.minimalist.wavelauncher.ui.components.FolderRowItem
import com.minimalist.wavelauncher.ui.components.MediaPlayerCard
import com.minimalist.wavelauncher.ui.components.NotificationSummaryCard
import com.minimalist.wavelauncher.ui.components.ProClockWeatherAgendaHeader
import com.minimalist.wavelauncher.ui.components.WidgetStackPager
import com.minimalist.wavelauncher.ui.modals.AppManagementSheet
import com.minimalist.wavelauncher.ui.modals.CreateFolderDialog
import com.minimalist.wavelauncher.ui.modals.FloatingButtonConfigDialog
import com.minimalist.wavelauncher.ui.modals.PopupCardDialog
import com.minimalist.wavelauncher.ui.modals.UsageBreakerDialog
import com.minimalist.wavelauncher.ui.modals.WeatherAgendaSheet
import com.minimalist.wavelauncher.ui.modals.WidgetManagerSheet
import com.minimalist.wavelauncher.ui.modals.WidgetPickerSheet
import com.minimalist.wavelauncher.ui.onboarding.OnboardingScreen
import com.minimalist.wavelauncher.ui.search.UniversalSearchOverlay
import com.minimalist.wavelauncher.ui.settings.SettingsScreen
import com.minimalist.wavelauncher.ui.theme.LocalWaveVisualSpec
import com.minimalist.wavelauncher.ui.theme.rememberLauncherMotion

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    widgetHostManager: AppWidgetHostManager,
    getCachedIcon: (AppItem, LauncherSettings) -> ImageBitmap?,
    loadIconAsync: suspend (AppItem, LauncherSettings) -> ImageBitmap?,
    onWaveSymbolSelected: (String, Boolean) -> Unit,
    onResetToFavorites: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (AppItem, Rect?, Bundle?) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onOpenAppPopup: (AppItem) -> Unit,
    onOpenFolderPopup: (PopupFolder) -> Unit,
    onDismissPopup: () -> Unit,
    onSavePopupMembers: (List<String>) -> Unit,
    onDeleteActiveDedicatedFolder: () -> Unit,
    onOpenCreateFolder: () -> Unit,
    onDismissCreateFolder: () -> Unit,
    onCreateDedicatedFolder: (String, AnyconCategory, List<String>) -> Unit,
    onOpenWidgetPicker: (WidgetBindTarget) -> Unit,
    onCloseWidgetPicker: () -> Unit,
    onWidgetProviderChosen: (WidgetBindTarget, AvailableWidgetProvider) -> Unit,
    onBuiltInWidgetChosen: (WidgetBindTarget, BuiltInWidgetType) -> Unit,
    onOpenWidgetManager: (WidgetStackItem) -> Unit,
    onCloseWidgetManager: () -> Unit,
    onResizeStackWidget: (Int, Int) -> Unit,
    onUpdateStackWidgetStyle: (Int, WidgetContainerStyle, Int, Int) -> Unit,
    onMoveStackWidget: (Int, Boolean) -> Unit,
    onReconfigureWidget: (Int) -> Unit,
    onUpdateWidgetStackGlobalSettings: (Boolean, Boolean) -> Unit,
    onRemoveStackWidget: (Int) -> Unit,
    onRemoveActivePopupWidget: () -> Unit,
    onAddQuickNote: (String) -> Unit,
    onToggleQuickNote: (QuickNoteItem) -> Unit,
    onDeleteQuickNote: (Long) -> Unit,
    onToggleFlashlight: () -> Unit,
    onFloatingButtonTap: () -> Unit,
    onFloatingButtonSwipeUp: () -> Unit,
    onSetShowFloatingButtonConfig: (Boolean) -> Unit,
    onSaveFloatingButtonConfig: (FloatingActionType, String?, FloatingActionType, String?) -> Unit,
    onSetShowHomeQuickMenu: (Boolean) -> Unit,
    onSetShowWeatherAgendaModal: (Boolean) -> Unit,
    onRefreshWeatherAndAgenda: () -> Unit,
    onToggleWeatherAutoLocation: (Boolean) -> Unit,
    onSearchWeatherCity: (String) -> Unit,
    onSelectManualWeatherCity: (GeocodedCity) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestAllOptionalPermissions: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onRequestDefaultLauncherRole: () -> Unit,
    onOpenNotification: (InlineAppNotification) -> Unit,
    onDismissNotification: (String) -> Unit,
    onSendInlineReply: (InlineAppNotification, String) -> Unit,
    onClearNotificationSummary: () -> Unit,
    onOpenPackageByName: (String) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onOpenMediaPlayer: () -> Unit,
    onDismissMediaCard: () -> Unit,
    onConfirmUsageBreakerFiveMin: () -> Unit,
    onDismissUsageBreaker: () -> Unit,
    onSetShowSettings: (Boolean) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onCompleteOnboarding: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onImportCustomFont: () -> Unit,
    onExportBackupJson: () -> Unit,
    onImportBackupJson: () -> Unit,
    onOpenAppManagement: (AppItem) -> Unit,
    onDismissAppManagement: () -> Unit,
    onToggleFavorite: (AppItem) -> Unit,
    onMoveFavorite: (AppItem, Boolean) -> Unit,
    onRenameApp: (AppItem, String?) -> Unit,
    onToggleHidden: (AppItem) -> Unit,
    onChangeCustomIcon: (AppItem, String?) -> Unit,
    onToggleNoisyMuted: (AppItem) -> Unit,
    onToggleDistraction: (AppItem) -> Unit,
    onOpenAppInfo: (AppItem) -> Unit,
    onUninstallApp: (AppItem) -> Unit
) {
    if (uiState.settingsLoaded && !uiState.settings.onboardingCompleted) {
        OnboardingScreen(
            allApps = uiState.visibleAlphabetApps,
            hasNotificationAccess = uiState.hasNotificationAccess,
            hasCalendarAndLocation = uiState.hasCalendarPermission && uiState.hasLocationPermission,
            hasUsageStats = uiState.hasUsageStatsAccess,
            onToggleFavorite = onToggleFavorite,
            onRequestNotificationAccess = onOpenNotificationAccessSettings,
            onRequestCalendarAndLocation = onRequestAllOptionalPermissions,
            onRequestUsageStats = onOpenUsageAccessSettings,
            onRequestDefaultHomeRole = onRequestDefaultLauncherRole,
            onFinishOnboarding = onCompleteOnboarding
        )
        return
    }

    BackHandler(enabled = uiState.selectedSymbol != "★" && !uiState.isSearchOpen && !uiState.isSettingsOpen) {
        onResetToFavorites()
    }
    BackHandler(enabled = uiState.selectedSymbol == "★" && !uiState.isSearchOpen && !uiState.isSettingsOpen) {
        // Root Home screen never finishes on Back press
    }

    val context = LocalContext.current
    val settings = uiState.settings
    val motion = rememberLauncherMotion(settings.animationSpeed)

    val isOverlayBlurActive = settings.blurBackgroundOnOverlays &&
        (uiState.activePopup != null || uiState.isSearchOpen)

    val blurRadiusPx by animateFloatAsState(
        targetValue = if (isOverlayBlurActive && !motion.systemReducedMotion) 22f else 0f,
        animationSpec = motion.smoothSpring(),
        label = "HomeBackgroundBlur"
    )

    val baseScrimAlpha = if (settings.autoWallpaperContrast) {
        uiState.wallpaperContrast.recommendedScrimAlpha
    } else {
        settings.wallpaperScrimAlpha
    }
    val effectiveScrimAlpha = if (uiState.selectedSymbol != "★" && settings.blurBackgroundOnOverlays) {
        (baseScrimAlpha + 0.18f).coerceAtMost(0.82f)
    } else {
        baseScrimAlpha
    }

    val visualSpec = LocalWaveVisualSpec.current
    val foregroundColor = visualSpec.resolvedHomeTextColor
    val accentColor = visualSpec.accentColor
    val scrimTintBase = if (visualSpec.isLightPreset) Color.White else Color.Black
    var verticalGestureAccum by remember { mutableFloatStateOf(0f) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadiusPx > 0.5f) {
                        renderEffect = AndroidRenderEffect
                            .createBlurEffect(blurRadiusPx, blurRadiusPx, Shader.TileMode.CLAMP)
                            .asComposeRenderEffect()
                    }
                }
                .background(
                    if (visualSpec.isAmoledBlack && effectiveScrimAlpha >= 0.75f) {
                        Brush.verticalGradient(listOf(Color.Black, Color.Black))
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                scrimTintBase.copy(alpha = (effectiveScrimAlpha * 0.9f).coerceIn(0f, 0.88f)),
                                scrimTintBase.copy(alpha = (effectiveScrimAlpha * 0.52f).coerceIn(0f, 0.78f)),
                                scrimTintBase.copy(alpha = (effectiveScrimAlpha * 1.15f).coerceIn(0f, 0.92f))
                            )
                        )
                    }
                )
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (uiState.selectedSymbol != "★") onResetToFavorites()
                    },
                    onLongClick = {
                        onSetShowHomeQuickMenu(true)
                    }
                )
                .pointerInput(uiState.isSearchOpen, uiState.isSettingsOpen) {
                    if (!uiState.isSearchOpen && !uiState.isSettingsOpen) {
                        detectVerticalDragGestures(
                            onDragStart = { verticalGestureAccum = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                verticalGestureAccum += dragAmount
                                if (verticalGestureAccum < -110f) {
                                    verticalGestureAccum = 0f
                                    change.consume()
                                    onOpenSearch()
                                } else if (verticalGestureAccum > 130f) {
                                    verticalGestureAccum = 0f
                                    change.consume()
                                    expandSystemNotificationShade(context)
                                }
                            }
                        )
                    }
                }
        ) {
            val startPadding = if (settings.scrollbarSide == ScrollbarSide.LEFT || settings.scrollbarSide == ScrollbarSide.BOTH) {
                58.dp
            } else {
                24.dp
            }
            val endPadding = if (settings.scrollbarSide == ScrollbarSide.RIGHT || settings.scrollbarSide == ScrollbarSide.BOTH) {
                58.dp
            } else {
                24.dp
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = startPadding, end = endPadding, top = 18.dp, bottom = 16.dp)
            ) {
                Box {
                    if (settings.showClockWidget) {
                        ProClockWeatherAgendaHeader(
                            clockStyle = settings.clockStyle,
                            foregroundColor = foregroundColor,
                            accentColor = accentColor,
                            clockScale = settings.clockScale,
                            enableTextShadow = settings.enableTextShadow,
                            weather = if (settings.showWeatherInHeader) uiState.weatherForecast else null,
                            nextEvent = if (settings.showCalendarInHeader) uiState.upcomingEvents.firstOrNull() else null,
                            onOpenWeatherAgenda = { onSetShowWeatherAgendaModal(true) },
                            onLongPressHeader = { onSetShowHomeQuickMenu(true) }
                        )
                    }

                    DropdownMenu(
                        expanded = uiState.showHomeQuickMenu,
                        onDismissRequest = { onSetShowHomeQuickMenu(false) }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Aparência & Configurações Wave Pro") },
                            leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                            onClick = { onSetShowSettings(true) }
                        )
                        DropdownMenuItem(
                            text = { Text("Adicionar Widget (Integrados & Sistema)") },
                            leadingIcon = { Icon(Icons.Outlined.Widgets, contentDescription = null) },
                            onClick = { onOpenWidgetPicker(WidgetBindTarget.TopStack) }
                        )
                        if (uiState.widgetStack.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Gerenciar Pilha de Widgets") },
                                leadingIcon = { Icon(Icons.Outlined.DashboardCustomize, contentDescription = null) },
                                onClick = { onOpenWidgetManager(uiState.widgetStack.first()) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Clima & Agenda Completa") },
                            leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                            onClick = { onSetShowWeatherAgendaModal(true) }
                        )
                        DropdownMenuItem(
                            text = { Text("Nova Pasta Pop-up na Home") },
                            leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null) },
                            onClick = onOpenCreateFolder
                        )
                        DropdownMenuItem(
                            text = { Text("Botão Flutuante Wave") },
                            leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                            onClick = {
                                onSetShowHomeQuickMenu(false)
                                onSetShowFloatingButtonConfig(true)
                            }
                        )
                    }
                }

                // Widget Stack (supports both 3rd-party Android widgets and Built-in Minimalist Widgets!)
                if (uiState.selectedSymbol == "★" && uiState.widgetStack.isNotEmpty()) {
                    WidgetStackPager(
                        stackItems = uiState.widgetStack,
                        widgetHostManager = widgetHostManager,
                        autoRotate = settings.widgetStackAutoRotate,
                        autoRotateSeconds = settings.widgetStackAutoRotateSeconds,
                        hidePageIndicator = settings.hideWidgetPageIndicator,
                        onAddWidgetToStack = { onOpenWidgetPicker(WidgetBindTarget.TopStack) },
                        onResizeWidget = onResizeStackWidget,
                        onRemoveWidgetFromStack = onRemoveStackWidget,
                        onManageWidget = onOpenWidgetManager,
                        customRenderer = { stackItem ->
                            val builtIn = stackItem.builtInType
                            if (builtIn != null) {
                                BuiltInLauncherWidgetView(
                                    type = builtIn,
                                    heightDp = stackItem.heightDp,
                                    containerStyle = stackItem.containerStyle,
                                    cornerRadiusDp = stackItem.cornerRadiusDp,
                                    paddingDp = stackItem.paddingDp,
                                    weather = uiState.weatherForecast,
                                    upcomingEvents = uiState.upcomingEvents,
                                    deviceStatus = uiState.deviceStatus,
                                    isHeadsetConnected = uiState.isHeadsetConnected,
                                    quickNotes = uiState.quickNotes,
                                    favoriteApps = uiState.favoriteApps,
                                    onOpenWeatherAgenda = { onSetShowWeatherAgendaModal(true) },
                                    onAddQuickNote = onAddQuickNote,
                                    onToggleQuickNote = onToggleQuickNote,
                                    onDeleteQuickNote = onDeleteQuickNote,
                                    onToggleFlashlight = onToggleFlashlight,
                                    onOpenSearch = onOpenSearch,
                                    onOpenLauncherSettings = { onSetShowSettings(true) },
                                    onLaunchApp = { app -> onLaunchApp(app, null, null) }
                                )
                                true
                            } else {
                                false
                            }
                        }
                    )
                }

                // Automatic Media Player Card
                AnimatedVisibility(
                    visible = uiState.selectedSymbol == "★" && uiState.mediaPlayback != null,
                    enter = fadeIn(tween(motion.scaledDuration(180))) +
                        expandVertically(motion.bouncySpring(Spring.DampingRatioLowBouncy)),
                    exit = fadeOut(tween(motion.scaledDuration(140))) + shrinkVertically()
                ) {
                    uiState.mediaPlayback?.let { media ->
                        MediaPlayerCard(
                            media = media,
                            accentColor = accentColor,
                            onOpenPlayer = onOpenMediaPlayer,
                            onPrevious = onMediaPrevious,
                            onPlayPause = onMediaPlayPause,
                            onNext = onMediaNext,
                            onDismiss = onDismissMediaCard
                        )
                    }
                }

                // Contextual Smart Suggestions
                AnimatedVisibility(
                    visible = uiState.selectedSymbol == "★" && uiState.contextualSuggestions != null,
                    enter = fadeIn(tween(motion.scaledDuration(180))) +
                        expandVertically(motion.bouncySpring(Spring.DampingRatioLowBouncy)),
                    exit = fadeOut(tween(motion.scaledDuration(140))) + shrinkVertically()
                ) {
                    uiState.contextualSuggestions?.let { ctxSuggestions ->
                        ContextualSuggestionsCard(
                            suggestions = ctxSuggestions,
                            settings = settings,
                            accentColor = accentColor,
                            getCachedIcon = getCachedIcon,
                            loadIconAsync = loadIconAsync,
                            onLaunchApp = { app -> onLaunchApp(app, null, null) }
                        )
                    }
                }

                // Scheduled Notification Summary Digest Card
                AnimatedVisibility(
                    visible = uiState.selectedSymbol == "★" && uiState.shouldShowSummaryCard,
                    enter = fadeIn(tween(motion.scaledDuration(180))) + expandVertically(),
                    exit = fadeOut(tween(motion.scaledDuration(140))) + shrinkVertically()
                ) {
                    NotificationSummaryCard(
                        items = uiState.summaryDigestItems,
                        scheduleLabel = settings.notificationSummaryHoursCsv,
                        accentColor = accentColor,
                        forceExpanded = uiState.forceExpandSummary,
                        onOpenPackage = onOpenPackageByName,
                        onClearAll = onClearNotificationSummary
                    )
                }

                if (uiState.selectedSymbol == "★") {
                    val hasTopCards = uiState.widgetStack.isNotEmpty() ||
                        uiState.mediaPlayback != null ||
                        uiState.contextualSuggestions != null ||
                        uiState.shouldShowSummaryCard
                    val dynamicBias = if (hasTopCards) {
                        (settings.favoritesVerticalBias * 0.35f).coerceIn(0.03f, 0.25f)
                    } else {
                        settings.favoritesVerticalBias.coerceIn(0.05f, 0.75f)
                    }
                    Spacer(modifier = Modifier.weight(dynamicBias))
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = uiState.selectedSymbol,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = foregroundColor.copy(alpha = 0.14f),
                            modifier = Modifier.clickable { onResetToFavorites() }
                        ) {
                            Text(
                                text = "★ Favoritos",
                                style = MaterialTheme.typography.labelLarge,
                                color = foregroundColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                val notifIndentDp = if (settings.iconStyleMode == IconStyleMode.TEXT_ONLY) 0 else (settings.iconSizeDp + 16)

                AnimatedContent(
                    targetState = uiState.selectedSymbol,
                    transitionSpec = {
                        val initialIdx = WavePhysicsCalculator.symbolIndex(initialState)
                        val targetIdx = WavePhysicsCalculator.symbolIndex(targetState)
                        val direction = if (targetIdx >= initialIdx) 1 else -1
                        val dur = motion.scaledDuration(135)
                        (fadeIn(tween(dur)) + slideInVertically(tween(dur)) { fullH ->
                            direction * (fullH / 16).coerceIn(14, 42)
                        }) togetherWith (fadeOut(tween((dur * 0.75f).toInt().coerceAtLeast(50))) +
                            slideOutVertically(tween(dur)) { fullH ->
                                -direction * (fullH / 20).coerceIn(10, 32)
                            })
                    },
                    label = "DirectionalAppListSymbolTransition",
                    modifier = Modifier.weight(1f)
                ) { symbol ->
                    val appsForSymbol = if (symbol == "★") {
                        uiState.favoriteApps
                    } else {
                        uiState.visibleAlphabetApps.filter { it.sectionLetter == symbol }
                    }
                    val foldersForSymbol = if (symbol == "★") uiState.homeFolders else emptyList()

                    if (appsForSymbol.isEmpty() && foldersForSymbol.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp)
                        ) {
                            Text(
                                text = if (symbol == "★") {
                                    "Deslize na barra alfabética à direita para explorar apps, ou segure na tela para abrir Temas & Widgets ★"
                                } else {
                                    "Nenhum aplicativo em \"$symbol\""
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = foregroundColor.copy(alpha = 0.72f)
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(top = 8.dp, bottom = 68.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(
                                items = foldersForSymbol,
                                key = { "folder_${it.folderId}" }
                            ) { folder ->
                                FolderRowItem(
                                    folder = folder,
                                    settings = settings,
                                    foregroundColor = foregroundColor,
                                    onOpenPopup = { onOpenFolderPopup(folder) },
                                    onLongClick = { onOpenFolderPopup(folder) },
                                    modifier = Modifier.animateItem()
                                )
                            }

                            itemsIndexed(
                                items = appsForSymbol,
                                key = { _, it -> "${symbol}_${it.componentKey}_${it.userSerial}" }
                            ) { index, app ->
                                val inlineNotif = uiState.notificationsByPackage[app.packageName]
                                AppRowItem(
                                    app = app,
                                    settings = settings,
                                    foregroundColor = foregroundColor,
                                    staggerIndex = if (symbol == "★") index else -1,
                                    getCachedIcon = getCachedIcon,
                                    loadIconAsync = loadIconAsync,
                                    onClick = { onLaunchApp(app, null, null) },
                                    onClickWithBounds = { rect, opts -> onLaunchApp(app, rect, opts) },
                                    onLongClick = { onOpenAppManagement(app) },
                                    onSwipeRight = { onOpenAppPopup(app) },
                                    modifier = Modifier.animateItem(),
                                    embeddedContent = if (inlineNotif != null) {
                                        {
                                            EmbeddedNotificationCard(
                                                notification = inlineNotif,
                                                startIndentDp = notifIndentDp,
                                                foregroundColor = foregroundColor,
                                                accentColor = accentColor,
                                                onOpenNotification = { onOpenNotification(inlineNotif) },
                                                onDismissNotification = { onDismissNotification(inlineNotif.key) },
                                                onSendInlineReply = { reply -> onSendInlineReply(inlineNotif, reply) }
                                            )
                                        }
                                    } else null
                                )
                            }

                            if (symbol == "#") {
                                item(key = "wave_settings_entry") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem()
                                            .clickable { onSetShowSettings(true) }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = null,
                                            tint = accentColor
                                        )
                                        Spacer(modifier = Modifier.padding(horizontal = 8.dp))
                                        Text(
                                            text = "Configurações Wave Launcher Pro",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = foregroundColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (settings.scrollbarSide == ScrollbarSide.RIGHT || settings.scrollbarSide == ScrollbarSide.BOTH) {
                AlphabetWaveScrollbar(
                    selectedSymbol = uiState.selectedSymbol,
                    isLeftEdge = false,
                    showFloatingBubble = settings.showWaveBubble,
                    animationSpeed = settings.animationSpeed,
                    foregroundColor = foregroundColor,
                    accentColor = accentColor,
                    onSymbolSelected = onWaveSymbolSelected,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
            }

            if (settings.scrollbarSide == ScrollbarSide.LEFT || settings.scrollbarSide == ScrollbarSide.BOTH) {
                AlphabetWaveScrollbar(
                    selectedSymbol = uiState.selectedSymbol,
                    isLeftEdge = true,
                    showFloatingBubble = settings.showWaveBubble,
                    animationSpeed = settings.animationSpeed,
                    foregroundColor = foregroundColor,
                    accentColor = accentColor,
                    onSymbolSelected = onWaveSymbolSelected,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
            }

            if (settings.showFloatingButton && !uiState.isWaveScrubbing) {
                FloatingWaveButton(
                    tapAction = settings.floatingTapAction,
                    swipeUpAction = settings.floatingSwipeUpAction,
                    animationSpeed = settings.animationSpeed,
                    accentColor = accentColor,
                    onTap = onFloatingButtonTap,
                    onSwipeUp = onFloatingButtonSwipeUp,
                    onLongPressConfigure = { onSetShowFloatingButtonConfig(true) },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(
                            end = if (settings.scrollbarSide == ScrollbarSide.RIGHT || settings.scrollbarSide == ScrollbarSide.BOTH) 56.dp else 24.dp,
                            bottom = 22.dp
                        )
                )
            }
        }

        // Universal Search Overlay
        AnimatedVisibility(
            visible = uiState.isSearchOpen,
            enter = fadeIn(tween(motion.scaledDuration(160))) + slideInVertically(
                animationSpec = motion.bouncySpring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    baseStiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { it / 4 }
            ),
            exit = fadeOut(tween(motion.scaledDuration(130))) + slideOutVertically(targetOffsetY = { it / 5 })
        ) {
            UniversalSearchOverlay(
                searchState = uiState.searchState,
                recentOrSuggestedApps = uiState.favoriteApps.ifEmpty { uiState.visibleAlphabetApps },
                settings = settings,
                getCachedIcon = getCachedIcon,
                loadIconAsync = loadIconAsync,
                onQueryChange = onSearchQueryChange,
                onLaunchApp = { app -> onLaunchApp(app, null, null) },
                onLaunchAppWithBounds = onLaunchApp,
                onLongPressApp = onOpenAppManagement,
                onLaunchShortcut = onLaunchShortcut,
                onOpenLauncherSettings = { onSetShowSettings(true) },
                onDismiss = onCloseSearch
            )
        }

        // Settings Screen Overlay
        AnimatedVisibility(
            visible = uiState.isSettingsOpen,
            enter = fadeIn(tween(motion.scaledDuration(180))) + slideInVertically(initialOffsetY = { it / 6 }),
            exit = fadeOut(tween(motion.scaledDuration(140))) + slideOutVertically(targetOffsetY = { it / 6 })
        ) {
            SettingsScreen(
                settings = settings,
                hiddenApps = uiState.hiddenApps,
                installedIconPacks = uiState.installedIconPacks,
                hasNotificationAccess = uiState.hasNotificationAccess,
                hasUsageStatsAccess = uiState.hasUsageStatsAccess,
                onUpdateSettings = onUpdateSettings,
                onUnhideApp = onToggleHidden,
                onOpenFloatingButtonConfig = { onSetShowFloatingButtonConfig(true) },
                onImportCustomFont = onImportCustomFont,
                onExportBackupJson = onExportBackupJson,
                onImportBackupJson = onImportBackupJson,
                onSetDefaultLauncher = onRequestDefaultLauncherRole,
                onReopenOnboarding = onReopenOnboarding,
                onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                onRequestContactsAndCalendarPermissions = onRequestAllOptionalPermissions,
                onClose = { onSetShowSettings(false) }
            )
        }

        // Right-Swipe Pop-up Card (supports both Android AppWidgetHostView and Built-in Minimalist Widgets!)
        uiState.activePopup?.let { activePopup ->
            PopupCardDialog(
                popup = activePopup,
                allApps = uiState.allApps,
                settings = settings,
                widgetHostManager = widgetHostManager,
                getCachedIcon = getCachedIcon,
                loadIconAsync = loadIconAsync,
                onLaunchApp = { app -> onLaunchApp(app, null, null) },
                onLaunchShortcut = onLaunchShortcut,
                onSaveGroupedApps = onSavePopupMembers,
                onPickPopupWidget = {
                    val target = when {
                        activePopup.sourceApp != null -> WidgetBindTarget.AppPopup(activePopup.sourceApp)
                        activePopup.folder != null -> WidgetBindTarget.FolderPopup(activePopup.folder.folderId)
                        else -> WidgetBindTarget.TopStack
                    }
                    onOpenWidgetPicker(target)
                },
                onRemovePopupWidget = onRemoveActivePopupWidget,
                onDeleteDedicatedFolder = if (activePopup.folder != null && activePopup.folder.linkedAppComponentKey == null) {
                    onDeleteActiveDedicatedFolder
                } else null,
                customPopupWidgetRenderer = { popWidgetId ->
                    val builtIn = BuiltInWidgetType.fromPopupWidgetIdOrNull(popWidgetId)
                    if (builtIn != null) {
                        BuiltInLauncherWidgetView(
                            type = builtIn,
                            heightDp = builtIn.defaultHeightDp,
                            containerStyle = WidgetContainerStyle.GLASS,
                            cornerRadiusDp = 20,
                            paddingDp = 4,
                            weather = uiState.weatherForecast,
                            upcomingEvents = uiState.upcomingEvents,
                            deviceStatus = uiState.deviceStatus,
                            isHeadsetConnected = uiState.isHeadsetConnected,
                            quickNotes = uiState.quickNotes,
                            favoriteApps = uiState.favoriteApps,
                            onOpenWeatherAgenda = {
                                onDismissPopup()
                                onSetShowWeatherAgendaModal(true)
                            },
                            onAddQuickNote = onAddQuickNote,
                            onToggleQuickNote = onToggleQuickNote,
                            onDeleteQuickNote = onDeleteQuickNote,
                            onToggleFlashlight = onToggleFlashlight,
                            onOpenSearch = {
                                onDismissPopup()
                                onOpenSearch()
                            },
                            onOpenLauncherSettings = {
                                onDismissPopup()
                                onSetShowSettings(true)
                            },
                            onLaunchApp = { app ->
                                onDismissPopup()
                                onLaunchApp(app, null, null)
                            }
                        )
                        true
                    } else {
                        false
                    }
                },
                onDismiss = onDismissPopup
            )
        }

        // Weather & Agenda Modal
        if (uiState.showWeatherAgendaModal) {
            WeatherAgendaSheet(
                weather = uiState.weatherForecast,
                events = uiState.upcomingEvents,
                autoLocationEnabled = settings.weatherAutoLocation,
                citySearchResults = uiState.citySearchResults,
                hasCalendarPermission = uiState.hasCalendarPermission,
                onRefresh = onRefreshWeatherAndAgenda,
                onToggleAutoLocation = onToggleWeatherAutoLocation,
                onSearchCityQuery = onSearchWeatherCity,
                onSelectCity = onSelectManualWeatherCity,
                onRequestCalendarPermission = onRequestCalendarPermission,
                onRequestLocationPermission = onRequestLocationPermission,
                onDismiss = { onSetShowWeatherAgendaModal(false) }
            )
        }

        // Usage Breaker Mindful Pause Prompt
        uiState.usageBreakerPrompt?.let { prompt ->
            UsageBreakerDialog(
                prompt = prompt,
                hasUsageStatsPermission = uiState.hasUsageStatsAccess,
                onContinueForFiveMinutes = onConfirmUsageBreakerFiveMin,
                onStayFocused = onDismissUsageBreaker
            )
        }

        // App Management Sheet
        uiState.managingApp?.let { targetApp ->
            AppManagementSheet(
                app = targetApp,
                onDismiss = onDismissAppManagement,
                onToggleFavorite = onToggleFavorite,
                onMoveFavorite = onMoveFavorite,
                onRename = onRenameApp,
                onToggleHidden = onToggleHidden,
                onChangeCustomIcon = onChangeCustomIcon,
                onToggleNoisyMuted = onToggleNoisyMuted,
                onToggleDistraction = onToggleDistraction,
                onOpenPopupEditor = { app -> onOpenAppPopup(app) },
                onAssignPopupWidget = { app -> onOpenWidgetPicker(WidgetBindTarget.AppPopup(app)) },
                onOpenAppInfo = onOpenAppInfo,
                onUninstall = onUninstallApp
            )
        }

        // Professional Tabbed Accordion Widget Picker Bottom Sheet
        uiState.widgetPickerTarget?.let { bindTarget ->
            WidgetPickerSheet(
                providers = uiState.availableWidgets,
                widgetHostManager = widgetHostManager,
                title = when (bindTarget) {
                    WidgetBindTarget.TopStack -> "Adicionar Widget à Pilha"
                    is WidgetBindTarget.ReplaceInStack -> "Substituir Widget na Pilha"
                    is WidgetBindTarget.AppPopup -> "Pop-up Widget — ${bindTarget.app.displayName}"
                    is WidgetBindTarget.FolderPopup -> "Pop-up Widget da Pasta"
                },
                onSelectProvider = { provider ->
                    onCloseWidgetPicker()
                    onWidgetProviderChosen(bindTarget, provider)
                },
                onSelectBuiltInWidget = { builtInType ->
                    onCloseWidgetPicker()
                    onBuiltInWidgetChosen(bindTarget, builtInType)
                },
                onDismiss = onCloseWidgetPicker
            )
        }

        // Widget Stack Manager & Customizer Sheet
        uiState.managingStackWidget?.let { managed ->
            WidgetManagerSheet(
                item = managed,
                totalInStack = uiState.widgetStack.size,
                canReconfigure = widgetHostManager.canReconfigureWidget(managed.appWidgetId),
                settings = settings,
                onResizeHeightLive = { h -> onResizeStackWidget(managed.appWidgetId, h) },
                onUpdateStyle = { st, rad, pad ->
                    onUpdateStackWidgetStyle(managed.appWidgetId, st, rad, pad)
                },
                onMoveInStack = { earlier -> onMoveStackWidget(managed.appWidgetId, earlier) },
                onReplaceWidget = {
                    onOpenWidgetPicker(WidgetBindTarget.ReplaceInStack(managed.appWidgetId))
                },
                onReconfigureWidget = { onReconfigureWidget(managed.appWidgetId) },
                onAddAnotherWidget = { onOpenWidgetPicker(WidgetBindTarget.TopStack) },
                onRemoveWidget = { onRemoveStackWidget(managed.appWidgetId) },
                onUpdateStackSettings = onUpdateWidgetStackGlobalSettings,
                onDismiss = onCloseWidgetManager
            )
        }

        if (uiState.showCreateFolderDialog) {
            CreateFolderDialog(
                allApps = uiState.allApps,
                onCreate = onCreateDedicatedFolder,
                onDismiss = onDismissCreateFolder
            )
        }

        if (uiState.showFloatingButtonConfig) {
            FloatingButtonConfigDialog(
                settings = settings,
                allApps = uiState.allApps,
                folders = uiState.homeFolders,
                onSave = onSaveFloatingButtonConfig,
                onDismiss = { onSetShowFloatingButtonConfig(false) }
            )
        }
    }
}

@SuppressLint("WrongConstant")
private fun expandSystemNotificationShade(context: Context) {
    runCatching {
        val statusBarService = context.getSystemService("statusbar") ?: return
        val statusBarManagerClass = Class.forName("android.app.StatusBarManager")
        val expandMethod = statusBarManagerClass.getMethod("expandNotificationsPanel")
        expandMethod.invoke(statusBarService)
    }
}
