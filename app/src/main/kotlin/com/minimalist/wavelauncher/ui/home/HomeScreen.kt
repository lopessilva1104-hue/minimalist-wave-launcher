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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
import com.minimalist.wavelauncher.ui.components.ClockIslandDragOverlay
import com.minimalist.wavelauncher.ui.components.ContextualSuggestionsCard
import com.minimalist.wavelauncher.ui.components.DisplayAreaDraft
import com.minimalist.wavelauncher.ui.components.DisplayAreaEditorOverlay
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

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
    onUninstallApp: (AppItem) -> Unit,
    onOpenDisplayAreaEditor: () -> Unit = {},
    onCommitDisplayArea: (DisplayAreaDraft, Boolean) -> Unit = { _, _ -> },
    onOpenClockIslandEditor: () -> Unit = {},
    onCommitClockIsland: (Float, Float, Boolean) -> Unit = { _, _, _ -> },
    homeResetEvents: Flow<Unit> = emptyFlow(),
    onDoubleTapEmptyHome: () -> Unit = {},
    onDismissLockAccessibilityPrompt: () -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onAuthenticateHiddenApps: ((() -> Unit) -> Unit) = { it() }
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

    var liveDisplayDraft by remember(
        uiState.isEditingDisplayArea,
        settings.displayAreaTopFraction,
        settings.displayAreaBottomFraction,
        settings.displayAreaStartPaddingDp,
        settings.displayAreaEndPaddingDp,
        settings.syncSidebarWithDisplayArea,
        settings.displayAreaEdgeFade
    ) {
        mutableStateOf(
            DisplayAreaDraft(
                topFraction = settings.displayAreaTopFraction,
                bottomFraction = settings.displayAreaBottomFraction,
                startPaddingDp = settings.displayAreaStartPaddingDp,
                endPaddingDp = settings.displayAreaEndPaddingDp,
                syncSidebar = settings.syncSidebarWithDisplayArea,
                edgeFade = settings.displayAreaEdgeFade
            )
        )
    }

    var liveClockOffsetX by remember(uiState.isEditingClockIsland, settings.clockIslandOffsetXDp) {
        mutableFloatStateOf(settings.clockIslandOffsetXDp)
    }
    var liveClockOffsetY by remember(uiState.isEditingClockIsland, settings.clockIslandOffsetYDp) {
        mutableFloatStateOf(settings.clockIslandOffsetYDp)
    }

    val isInLayoutEditMode = uiState.isEditingDisplayArea || uiState.isEditingClockIsland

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
                    onDoubleClick = if (settings.doubleTapLockScreen && !isInLayoutEditMode) {
                        { onDoubleTapEmptyHome() }
                    } else null,
                    onLongClick = {
                        if (!isInLayoutEditMode) onSetShowHomeQuickMenu(true)
                    }
                )
                .pointerInput(uiState.isSearchOpen, uiState.isSettingsOpen, isInLayoutEditMode, settings.swipeDownExpandNotifications) {
                    if (!uiState.isSearchOpen && !uiState.isSettingsOpen && !isInLayoutEditMode) {
                        detectVerticalDragGestures(
                            onDragStart = { verticalGestureAccum = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                verticalGestureAccum += dragAmount
                                if (verticalGestureAccum < -110f) {
                                    verticalGestureAccum = 0f
                                    change.consume()
                                    onOpenSearch()
                                } else if (verticalGestureAccum > 130f && settings.swipeDownExpandNotifications) {
                                    verticalGestureAccum = 0f
                                    change.consume()
                                    expandSystemNotificationShade(context)
                                }
                            }
                        )
                    }
                }
        ) {
            val baseStartReserveDp = if (settings.scrollbarSide == ScrollbarSide.LEFT || settings.scrollbarSide == ScrollbarSide.BOTH) {
                58
            } else {
                24
            }
            val baseEndReserveDp = if (settings.scrollbarSide == ScrollbarSide.RIGHT || settings.scrollbarSide == ScrollbarSide.BOTH) {
                58
            } else {
                24
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                val safeAreaHeightDp = maxHeight
                val topDisplayPadDp = safeAreaHeightDp * liveDisplayDraft.topFraction
                val bottomDisplayPadDp = safeAreaHeightDp * liveDisplayDraft.bottomFraction
                val startPadding = baseStartReserveDp.dp
                val endPadding = baseEndReserveDp.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = startPadding, end = endPadding, top = 18.dp, bottom = 16.dp)
                ) {
                    Box(
                        modifier = Modifier.offset(
                            x = liveClockOffsetX.dp,
                            y = liveClockOffsetY.dp
                        )
                    ) {
                        if (settings.showClockWidget) {
                            ProClockWeatherAgendaHeader(
                                clockStyle = settings.clockStyle,
                                foregroundColor = foregroundColor,
                                accentColor = accentColor,
                                clockScale = settings.clockScale,
                                enableTextShadow = settings.enableTextShadow,
                                weather = if (settings.showWeatherInHeader) uiState.weatherForecast else null,
                                nextEvent = if (settings.showCalendarInHeader) uiState.upcomingEvents.firstOrNull() else null,
                                onOpenWeatherAgenda = {
                                    if (!isInLayoutEditMode) onSetShowWeatherAgendaModal(true)
                                },
                                onLongPressHeader = {
                                    if (!isInLayoutEditMode) onSetShowHomeQuickMenu(true)
                                }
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
                                text = { Text("Ajustar Área de Exibição") },
                                leadingIcon = { Icon(Icons.Outlined.AspectRatio, contentDescription = null) },
                                onClick = onOpenDisplayAreaEditor
                            )
                            DropdownMenuItem(
                                text = { Text("Posicionar Ilha de Relógio/Clima") },
                                leadingIcon = { Icon(Icons.Outlined.OpenWith, contentDescription = null) },
                                onClick = onOpenClockIslandEditor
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
                    val baseBias = if (liveDisplayDraft.topFraction > 0.02f) {
                        (settings.favoritesVerticalBias * 0.25f).coerceIn(0.01f, 0.25f)
                    } else if (hasTopCards) {
                        (settings.favoritesVerticalBias * 0.35f).coerceIn(0.03f, 0.25f)
                    } else {
                        settings.favoritesVerticalBias.coerceIn(0.05f, 0.75f)
                    }
                    Spacer(modifier = Modifier.weight(baseBias))
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = uiState.selectedSymbol,
                            style = MaterialTheme.typography.headlineMedium.copy(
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
                val isFavoritesMode = uiState.selectedSymbol == "★"

                // Continuous A-Z entries & dynamic letter -> index mapping (no empty headers ever rendered!)
                val (continuousAzEntries, letterToIndexMap) = remember(uiState.visibleAlphabetApps) {
                    buildContinuousAzEntries(uiState.visibleAlphabetApps)
                }
                val favoritesListState = rememberLazyListState()
                val azListState = rememberLazyListState()

                LaunchedEffect(homeResetEvents) {
                    homeResetEvents.collect {
                        runCatching { favoritesListState.animateScrollToItem(0) }
                    }
                }

                LaunchedEffect(uiState.selectedSymbol, letterToIndexMap) {
                    val sym = uiState.selectedSymbol
                    if (sym != "★" && continuousAzEntries.isNotEmpty()) {
                        val targetIdx = resolveTargetIndexForSymbol(sym, letterToIndexMap, continuousAzEntries.size)
                        if (targetIdx >= 0) {
                            azListState.scrollToItem(targetIdx)
                        }
                    }
                }

                AnimatedContent(
                    targetState = isFavoritesMode,
                    transitionSpec = {
                        val direction = if (!targetState) 1 else -1
                        val dur = motion.scaledDuration(140)
                        (fadeIn(tween(dur)) + slideInVertically(tween(dur)) { fullH ->
                            direction * (fullH / 16).coerceIn(14, 42)
                        }) togetherWith (fadeOut(tween((dur * 0.75f).toInt().coerceAtLeast(50))) +
                            slideOutVertically(tween(dur)) { fullH ->
                                -direction * (fullH / 20).coerceIn(10, 32)
                            })
                    },
                    label = "HomeModeTransition",
                    modifier = Modifier
                        .weight(1f)
                        .padding(
                            start = liveDisplayDraft.startPaddingDp.dp,
                            end = liveDisplayDraft.endPaddingDp.dp
                        )
                        .verticalDisplayEdgeFade(
                            enabled = liveDisplayDraft.edgeFade &&
                                (liveDisplayDraft.topFraction > 0.01f || liveDisplayDraft.bottomFraction > 0.01f),
                            fadeHeightDp = 18.dp
                        )
                ) { showFavorites ->
                    if (showFavorites) {
                        val appsForFavorites = uiState.favoriteApps
                        val foldersForFavorites = uiState.homeFolders

                        if (appsForFavorites.isEmpty() && foldersForFavorites.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 24.dp + topDisplayPadDp,
                                        bottom = 24.dp + bottomDisplayPadDp
                                    )
                            ) {
                                Text(
                                    text = "Deslize na barra alfabética à direita para explorar apps, ou segure na tela para abrir Temas & Widgets ★",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = foregroundColor.copy(alpha = 0.72f)
                                )
                            }
                        } else {
                            LazyColumn(
                                state = favoritesListState,
                                contentPadding = PaddingValues(
                                    top = 8.dp + topDisplayPadDp,
                                    bottom = 68.dp + bottomDisplayPadDp
                                ),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(
                                    items = foldersForFavorites,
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
                                    items = appsForFavorites,
                                    key = { _, it -> "fav_${it.componentKey}_${it.userSerial}" }
                                ) { index, app ->
                                    val inlineNotif = uiState.notificationsByPackage[app.packageName]
                                    AppRowItem(
                                        app = app,
                                        settings = settings,
                                        foregroundColor = foregroundColor,
                                        staggerIndex = index,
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
                            }
                        }
                    } else {
                        LazyColumn(
                            state = azListState,
                            contentPadding = PaddingValues(
                                top = 6.dp + topDisplayPadDp,
                                bottom = 72.dp + bottomDisplayPadDp
                            ),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(
                                items = continuousAzEntries,
                                key = { entry ->
                                    when (entry) {
                                        is AzListEntry.LetterHeader -> "hdr_${entry.letter}"
                                        is AzListEntry.AppEntry -> "az_${entry.app.componentKey}_${entry.app.userSerial}"
                                        AzListEntry.SettingsFooter -> "wave_settings_footer"
                                    }
                                },
                                contentType = { entry ->
                                    when (entry) {
                                        is AzListEntry.LetterHeader -> 1
                                        is AzListEntry.AppEntry -> 2
                                        AzListEntry.SettingsFooter -> 3
                                    }
                                }
                            ) { entry ->
                                when (entry) {
                                    is AzListEntry.LetterHeader -> {
                                        Text(
                                            text = entry.letter,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = accentColor
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 2.dp)
                                        )
                                    }
                                    is AzListEntry.AppEntry -> {
                                        val app = entry.app
                                        val inlineNotif = uiState.notificationsByPackage[app.packageName]
                                        AppRowItem(
                                            app = app,
                                            settings = settings,
                                            foregroundColor = foregroundColor,
                                            staggerIndex = -1,
                                            getCachedIcon = getCachedIcon,
                                            loadIconAsync = loadIconAsync,
                                            onClick = { onLaunchApp(app, null, null) },
                                            onClickWithBounds = { rect, opts -> onLaunchApp(app, rect, opts) },
                                            onLongClick = { onOpenAppManagement(app) },
                                            onSwipeRight = { onOpenAppPopup(app) },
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
                                    AzListEntry.SettingsFooter -> {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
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
            }

            val sidebarTopPad = if (liveDisplayDraft.syncSidebar) topDisplayPadDp else 0.dp
            val sidebarBottomPad = if (liveDisplayDraft.syncSidebar) bottomDisplayPadDp else 0.dp

            if (settings.scrollbarSide == ScrollbarSide.RIGHT || settings.scrollbarSide == ScrollbarSide.BOTH) {
                AlphabetWaveScrollbar(
                    symbols = uiState.activeWaveSymbols,
                    selectedSymbol = uiState.selectedSymbol,
                    isLeftEdge = false,
                    showFloatingBubble = settings.showWaveBubble,
                    animationSpeed = settings.animationSpeed,
                    foregroundColor = foregroundColor,
                    accentColor = accentColor,
                    onSymbolSelected = onWaveSymbolSelected,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(top = sidebarTopPad, bottom = sidebarBottomPad)
                )
            }

            if (settings.scrollbarSide == ScrollbarSide.LEFT || settings.scrollbarSide == ScrollbarSide.BOTH) {
                AlphabetWaveScrollbar(
                    symbols = uiState.activeWaveSymbols,
                    selectedSymbol = uiState.selectedSymbol,
                    isLeftEdge = true,
                    showFloatingBubble = settings.showWaveBubble,
                    animationSpeed = settings.animationSpeed,
                    foregroundColor = foregroundColor,
                    accentColor = accentColor,
                    onSymbolSelected = onWaveSymbolSelected,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(top = sidebarTopPad, bottom = sidebarBottomPad)
                )
            }

            if (settings.showFloatingButton && !uiState.isWaveScrubbing && !isInLayoutEditMode) {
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
                        .padding(
                            end = if (settings.scrollbarSide == ScrollbarSide.RIGHT || settings.scrollbarSide == ScrollbarSide.BOTH) 56.dp else 24.dp,
                            bottom = 22.dp
                        )
                )
            }
            }
        }

        // Interactive Display Area Live Editor Overlay
        if (uiState.isEditingDisplayArea) {
            val baseStartReserve = if (settings.scrollbarSide == ScrollbarSide.LEFT || settings.scrollbarSide == ScrollbarSide.BOTH) 58 else 24
            val baseEndReserve = if (settings.scrollbarSide == ScrollbarSide.RIGHT || settings.scrollbarSide == ScrollbarSide.BOTH) 58 else 24
            DisplayAreaEditorOverlay(
                initialDraft = liveDisplayDraft,
                baseStartSidebarReserveDp = baseStartReserve,
                baseEndSidebarReserveDp = baseEndReserve,
                accentColor = accentColor,
                onDraftChangedLive = { updated -> liveDisplayDraft = updated },
                onCommitToStore = { updated ->
                    liveDisplayDraft = updated
                    onCommitDisplayArea(updated, false)
                },
                onSaveAndClose = { finalDraft ->
                    liveDisplayDraft = finalDraft
                    onCommitDisplayArea(finalDraft, true)
                },
                onCancel = {
                    onCommitDisplayArea(liveDisplayDraft, true)
                }
            )
        }

        // Interactive Clock/Weather Island Drag Overlay
        if (uiState.isEditingClockIsland) {
            ClockIslandDragOverlay(
                initialOffsetXDp = liveClockOffsetX,
                initialOffsetYDp = liveClockOffsetY,
                accentColor = accentColor,
                onOffsetChangedLive = { x, y ->
                    liveClockOffsetX = x
                    liveClockOffsetY = y
                },
                onCommitToStore = { x, y ->
                    liveClockOffsetX = x
                    liveClockOffsetY = y
                    onCommitClockIsland(x, y, false)
                },
                onSaveAndClose = { x, y ->
                    liveClockOffsetX = x
                    liveClockOffsetY = y
                    onCommitClockIsland(x, y, true)
                }
            )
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
                recentSearchedApps = uiState.recentSearchedApps,
                recentOrSuggestedApps = uiState.favoriteApps.ifEmpty { uiState.visibleAlphabetApps },
                settings = settings,
                getCachedIcon = getCachedIcon,
                loadIconAsync = loadIconAsync,
                onQueryChange = onSearchQueryChange,
                onLaunchApp = { app -> onLaunchApp(app, null, null) },
                onLaunchAppWithBounds = onLaunchApp,
                onLongPressApp = onOpenAppManagement,
                onLaunchShortcut = onLaunchShortcut,
                onClearRecentSearches = onClearRecentSearches,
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
                hasLockAccessibilityAccess = uiState.hasLockAccessibilityAccess,
                onUpdateSettings = onUpdateSettings,
                onUnhideApp = onToggleHidden,
                onLaunchHiddenApp = { app ->
                    onSetShowSettings(false)
                    onLaunchApp(app, null, null)
                },
                onAuthenticateHiddenApps = onAuthenticateHiddenApps,
                onOpenFloatingButtonConfig = { onSetShowFloatingButtonConfig(true) },
                onOpenDisplayAreaEditor = onOpenDisplayAreaEditor,
                onOpenClockIslandEditor = onOpenClockIslandEditor,
                onImportCustomFont = onImportCustomFont,
                onExportBackupJson = onExportBackupJson,
                onImportBackupJson = onImportBackupJson,
                onSetDefaultLauncher = onRequestDefaultLauncherRole,
                onReopenOnboarding = onReopenOnboarding,
                onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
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

        if (uiState.showLockAccessibilityPrompt) {
            AlertDialog(
                onDismissRequest = onDismissLockAccessibilityPrompt,
                title = { Text("Ativar Bloqueio por Duplo Toque") },
                text = {
                    Text(
                        "Para bloquear a tela preservando o desbloqueio por digital ou reconhecimento facial (Android 9+), ative o serviço minimalista \"Wave Launcher — Bloqueio por Duplo Toque\" em Acessibilidade.\n\nO serviço não lê nenhum conteúdo da sua tela."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onDismissLockAccessibilityPrompt()
                            onOpenAccessibilitySettings()
                        }
                    ) {
                        Text("Abrir Acessibilidade")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissLockAccessibilityPrompt) {
                        Text("Agora não")
                    }
                }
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

private sealed interface AzListEntry {
    data class LetterHeader(val letter: String) : AzListEntry
    data class AppEntry(val app: AppItem) : AzListEntry
    data object SettingsFooter : AzListEntry
}

private fun buildContinuousAzEntries(visibleApps: List<AppItem>): Pair<List<AzListEntry>, Map<String, Int>> {
    if (visibleApps.isEmpty()) {
        return listOf(AzListEntry.SettingsFooter) to emptyMap()
    }
    val bySection = visibleApps.groupBy { it.sectionLetter }
    val entries = ArrayList<AzListEntry>(visibleApps.size + 28)
    val indexMap = LinkedHashMap<String, Int>(28)

    for (c in 'A'..'Z') {
        val letter = c.toString()
        val apps = bySection[letter]
        if (!apps.isNullOrEmpty()) {
            indexMap[letter] = entries.size
            entries.add(AzListEntry.LetterHeader(letter))
            for (app in apps) {
                entries.add(AzListEntry.AppEntry(app))
            }
        }
    }
    val hashApps = bySection["#"]
    if (!hashApps.isNullOrEmpty()) {
        indexMap["#"] = entries.size
        entries.add(AzListEntry.LetterHeader("#"))
        for (app in hashApps) {
            entries.add(AzListEntry.AppEntry(app))
        }
    }
    entries.add(AzListEntry.SettingsFooter)
    return entries to indexMap
}

private fun resolveTargetIndexForSymbol(
    symbol: String,
    letterToIndexMap: Map<String, Int>,
    totalSize: Int
): Int {
    if (totalSize <= 0) return -1
    letterToIndexMap[symbol]?.let { return it.coerceIn(0, totalSize - 1) }
    if (symbol.length == 1 && symbol[0] in 'A'..'Z') {
        for (c in symbol[0]..'Z') {
            letterToIndexMap[c.toString()]?.let { return it.coerceIn(0, totalSize - 1) }
        }
        for (c in symbol[0] downTo 'A') {
            letterToIndexMap[c.toString()]?.let { return it.coerceIn(0, totalSize - 1) }
        }
    }
    return (totalSize - 1).coerceAtLeast(0)
}

private fun Modifier.verticalDisplayEdgeFade(
    enabled: Boolean,
    fadeHeightDp: Dp
): Modifier {
    if (!enabled) return this
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val h = size.height
            if (h > 40f) {
                val fadeFrac = (fadeHeightDp.toPx() / h).coerceIn(0.01f, 0.14f)
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        fadeFrac to Color.Black,
                        (1f - fadeFrac) to Color.Black,
                        1f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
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
