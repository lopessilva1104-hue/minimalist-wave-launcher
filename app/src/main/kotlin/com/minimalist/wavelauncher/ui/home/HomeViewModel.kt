package com.minimalist.wavelauncher.ui.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.minimalist.wavelauncher.data.system.AppWidgetHostManager
import com.minimalist.wavelauncher.data.system.BackupRestoreManager
import com.minimalist.wavelauncher.data.system.ClockMonitor
import com.minimalist.wavelauncher.data.system.ContextAndUsageManager
import com.minimalist.wavelauncher.data.system.ContextualSuggestions
import com.minimalist.wavelauncher.data.system.DeviceStatusManager
import com.minimalist.wavelauncher.data.system.DeviceStatusSnapshot
import com.minimalist.wavelauncher.data.system.FontImportManager
import com.minimalist.wavelauncher.data.system.IconPackManager
import com.minimalist.wavelauncher.data.system.InstalledIconPack
import com.minimalist.wavelauncher.data.system.NotificationAndMediaBridge
import com.minimalist.wavelauncher.data.system.SystemStatusMonitor
import com.minimalist.wavelauncher.data.system.UsageBreakerPrompt
import com.minimalist.wavelauncher.data.system.WallpaperContrastMonitor
import com.minimalist.wavelauncher.data.system.WallpaperContrastState
import com.minimalist.wavelauncher.data.system.WaveLockAccessibilityService
import com.minimalist.wavelauncher.data.system.WeatherAndCalendarManager
import com.minimalist.wavelauncher.data.worker.WeatherSyncWorker
import com.minimalist.wavelauncher.domain.model.ActivePopupState
import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.AppShortcutItem
import com.minimalist.wavelauncher.domain.model.AvailableWidgetProvider
import com.minimalist.wavelauncher.domain.model.BuiltInWidgetType
import com.minimalist.wavelauncher.domain.model.CalendarEventItem
import com.minimalist.wavelauncher.domain.model.FloatingActionType
import com.minimalist.wavelauncher.domain.model.FontChoice
import com.minimalist.wavelauncher.domain.model.GeocodedCity
import com.minimalist.wavelauncher.domain.model.InlineAppNotification
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.MediaPlaybackState
import com.minimalist.wavelauncher.domain.model.NotificationSummaryDigestItem
import com.minimalist.wavelauncher.domain.model.PopupFolder
import com.minimalist.wavelauncher.domain.model.QuickNoteItem
import com.minimalist.wavelauncher.domain.model.UniversalSearchState
import com.minimalist.wavelauncher.domain.model.WeatherForecast
import com.minimalist.wavelauncher.domain.model.WidgetBindTarget
import com.minimalist.wavelauncher.domain.model.WidgetContainerStyle
import com.minimalist.wavelauncher.domain.model.WidgetStackItem
import com.minimalist.wavelauncher.domain.repository.AppRepository
import com.minimalist.wavelauncher.domain.repository.FolderAndWidgetRepository
import com.minimalist.wavelauncher.domain.repository.SettingsRepository
import com.minimalist.wavelauncher.domain.usecase.UniversalSearchUseCase
import com.minimalist.wavelauncher.domain.usecase.WavePhysicsCalculator
import com.minimalist.wavelauncher.ui.components.DisplayAreaDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

@Immutable
data class HomeUiState(
    val settings: LauncherSettings = LauncherSettings(),
    val settingsLoaded: Boolean = false,
    val allApps: List<AppItem> = emptyList(),
    val visibleAlphabetApps: List<AppItem> = emptyList(),
    val hiddenApps: List<AppItem> = emptyList(),
    val favoriteApps: List<AppItem> = emptyList(),
    val homeFolders: List<PopupFolder> = emptyList(),
    val allFolders: List<PopupFolder> = emptyList(),
    val widgetStack: List<WidgetStackItem> = emptyList(),
    val quickNotes: List<QuickNoteItem> = emptyList(),
    val deviceStatus: DeviceStatusSnapshot = DeviceStatusSnapshot(),
    val isHeadsetConnected: Boolean = false,
    val notificationsByPackage: Map<String, InlineAppNotification> = emptyMap(),
    val summaryDigestItems: List<NotificationSummaryDigestItem> = emptyList(),
    val shouldShowSummaryCard: Boolean = false,
    val forceExpandSummary: Boolean = false,
    val mediaPlayback: MediaPlaybackState? = null,
    val weatherForecast: WeatherForecast? = null,
    val upcomingEvents: List<CalendarEventItem> = emptyList(),
    val citySearchResults: List<GeocodedCity> = emptyList(),
    val wallpaperContrast: WallpaperContrastState = WallpaperContrastState(),
    val contextualSuggestions: ContextualSuggestions? = null,
    val usageBreakerPrompt: UsageBreakerPrompt? = null,
    val installedIconPacks: List<InstalledIconPack> = emptyList(),
    val hasCalendarPermission: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val hasLockAccessibilityAccess: Boolean = false,
    val showLockAccessibilityPrompt: Boolean = false,
    val showWeatherAgendaModal: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isEditingDisplayArea: Boolean = false,
    val isEditingClockIsland: Boolean = false,
    val activeWaveSymbols: List<String> = WavePhysicsCalculator.DEFAULT_SYMBOLS,
    val selectedSymbol: String = WavePhysicsCalculator.SYMBOL_FAVORITES,
    val isWaveScrubbing: Boolean = false,
    val isSearchOpen: Boolean = false,
    val searchState: UniversalSearchState = UniversalSearchState(),
    val recentSearchedApps: List<AppItem> = emptyList(),
    val managingApp: AppItem? = null,
    val managingStackWidget: WidgetStackItem? = null,
    val activePopup: ActivePopupState? = null,
    val widgetPickerTarget: WidgetBindTarget? = null,
    val availableWidgets: List<AvailableWidgetProvider> = emptyList(),
    val showCreateFolderDialog: Boolean = false,
    val showFloatingButtonConfig: Boolean = false,
    val showHomeQuickMenu: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    private val appRepository: AppRepository,
    private val settingsRepository: SettingsRepository,
    private val folderAndWidgetRepository: FolderAndWidgetRepository,
    val widgetHostManager: AppWidgetHostManager,
    val clockMonitor: ClockMonitor,
    val systemStatusMonitor: SystemStatusMonitor,
    private val notificationAndMediaBridge: NotificationAndMediaBridge,
    private val weatherAndCalendarManager: WeatherAndCalendarManager,
    private val iconPackManager: IconPackManager,
    private val wallpaperContrastMonitor: WallpaperContrastMonitor,
    private val contextAndUsageManager: ContextAndUsageManager,
    private val deviceStatusManager: DeviceStatusManager,
    private val fontImportManager: FontImportManager,
    private val backupRestoreManager: BackupRestoreManager,
    private val universalSearchUseCase: UniversalSearchUseCase
) : ViewModel() {

    private sealed interface PopupRef {
        data class ForApp(
            val componentKey: String,
            val shortcuts: List<AppShortcutItem>
        ) : PopupRef

        data class ForFolder(val folderId: String) : PopupRef
    }

    private data class InteractiveState(
        val selectedSymbol: String = WavePhysicsCalculator.SYMBOL_FAVORITES,
        val isWaveScrubbing: Boolean = false,
        val isSearchOpen: Boolean = false,
        val isSettingsOpen: Boolean = false,
        val isEditingDisplayArea: Boolean = false,
        val isEditingClockIsland: Boolean = false,
        val searchState: UniversalSearchState = UniversalSearchState(),
        val managingAppKey: String? = null,
        val managingWidgetId: Int? = null,
        val popupRef: PopupRef? = null,
        val widgetPickerTarget: WidgetBindTarget? = null,
        val availableWidgets: List<AvailableWidgetProvider> = emptyList(),
        val showCreateFolderDialog: Boolean = false,
        val showFloatingButtonConfig: Boolean = false,
        val showHomeQuickMenu: Boolean = false,
        val showWeatherAgendaModal: Boolean = false,
        val forceShowSummary: Boolean = false,
        val weather: WeatherForecast? = null,
        val events: List<CalendarEventItem> = emptyList(),
        val cityResults: List<GeocodedCity> = emptyList(),
        val deviceStatus: DeviceStatusSnapshot = DeviceStatusSnapshot(),
        val contextualSuggestions: ContextualSuggestions? = null,
        val usageBreakerPrompt: UsageBreakerPrompt? = null,
        val installedIconPacks: List<InstalledIconPack> = emptyList(),
        val hasCalendarPerm: Boolean = false,
        val hasLocationPerm: Boolean = false,
        val hasNotifPerm: Boolean = false,
        val hasUsagePerm: Boolean = false,
        val hasLockAccessPerm: Boolean = false,
        val showLockAccessibilityPrompt: Boolean = false
    )

    private val interactive = MutableStateFlow(InteractiveState())
    private val _homeResetEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val homeResetEvents: SharedFlow<Unit> = _homeResetEvents.asSharedFlow()
    private var searchJob: Job? = null
    private var citySearchJob: Job? = null

    private val allAppsFlow = appRepository.observeAllApps()
    private val allFoldersFlow = folderAndWidgetRepository.observeAllFolders(allAppsFlow)

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            settingsRepository.settings,
            allAppsFlow,
            appRepository.observeFavoriteApps()
        ) { s, all, fav -> Triple(s, all, fav) },
        combine(
            allFoldersFlow,
            folderAndWidgetRepository.observeWidgetStack(),
            interactive
        ) { folders, stack, inter -> Triple(folders, stack, inter) },
        combine(
            notificationAndMediaBridge.notificationsByPackage,
            notificationAndMediaBridge.summaryDigestFlow,
            notificationAndMediaBridge.mediaState
        ) { notifs, summary, media -> Triple(notifs, summary, media) },
        combine(
            wallpaperContrastMonitor.contrastState,
            folderAndWidgetRepository.observeQuickNotes(),
            contextAndUsageManager.isAudioHeadsetConnected
        ) { contrast, notes, headset -> Triple(contrast, notes, headset) },
        combine(
            deviceStatusManager.torchEnabled,
            weatherAndCalendarManager.cachedWeatherFlow
        ) { torch, cachedWeather -> torch to cachedWeather }
    ) { (settings, allApps, favorites), (allFolders, widgetStack, inter), (notifs, summaryItems, media), (contrast, quickNotes, headset), (torchOn, cachedWeather) ->
        val visibleAz = allApps.filter { !it.isHidden }
        val hidden = allApps.filter { it.isHidden }
        val homeFolders = allFolders
            .filter { it.isFavoriteOnHome && it.linkedAppComponentKey == null }
            .sortedBy { it.homeOrder }

        val managing = inter.managingAppKey?.let { key ->
            allApps.firstOrNull { it.componentKey == key }
        }
        val managingWidget = inter.managingWidgetId?.let { wid ->
            widgetStack.firstOrNull { it.appWidgetId == wid }
        }

        val resolvedPopup = when (val ref = inter.popupRef) {
            is PopupRef.ForApp -> {
                val app = allApps.firstOrNull { it.componentKey == ref.componentKey }
                if (app != null) {
                    val linkedFolder = allFolders.firstOrNull { it.linkedAppComponentKey == app.componentKey }
                    ActivePopupState(
                        title = app.displayName,
                        iconCategory = app.category,
                        sourceApp = app,
                        folder = linkedFolder,
                        shortcuts = ref.shortcuts,
                        groupedApps = linkedFolder?.memberApps.orEmpty(),
                        popupWidgetId = app.popupWidgetId ?: linkedFolder?.popupWidgetId
                    )
                } else null
            }
            is PopupRef.ForFolder -> {
                val folder = allFolders.firstOrNull { it.folderId == ref.folderId }
                if (folder != null) {
                    ActivePopupState(
                        title = folder.title,
                        iconCategory = folder.iconCategory,
                        sourceApp = null,
                        folder = folder,
                        shortcuts = emptyList(),
                        groupedApps = folder.memberApps,
                        popupWidgetId = folder.popupWidgetId
                    )
                } else null
            }
            null -> null
        }

        val showSummary = settings.notificationSummaryEnabled &&
            summaryItems.isNotEmpty() &&
            isSummaryWindowActive(summaryItems, settings.notificationSummaryHoursCsv, inter.forceShowSummary)

        val activeWaveSymbols = WavePhysicsCalculator.buildActiveSymbols(
            visibleApps = visibleAz,
            hideEmptyLetters = settings.hideEmptyLetters
        )
        val normalizedInterSymbol = if (WavePhysicsCalculator.isFavoritesSymbol(inter.selectedSymbol)) {
            WavePhysicsCalculator.SYMBOL_FAVORITES
        } else {
            inter.selectedSymbol
        }
        val effectiveSymbol = if (
            WavePhysicsCalculator.isFavoritesSymbol(normalizedInterSymbol) ||
            (normalizedInterSymbol in activeWaveSymbols && normalizedInterSymbol != WavePhysicsCalculator.SYMBOL_SEARCH_DOT)
        ) {
            normalizedInterSymbol
        } else {
            WavePhysicsCalculator.SYMBOL_FAVORITES
        }

        val visibleByKey = visibleAz.associateBy { it.componentKey }
        val recentApps = settings.recentSearchedAppKeys.mapNotNull { key ->
            visibleByKey[key]
        }.take(3)

        HomeUiState(
            settings = settings,
            settingsLoaded = true,
            allApps = allApps,
            visibleAlphabetApps = visibleAz,
            hiddenApps = hidden,
            favoriteApps = favorites,
            homeFolders = homeFolders,
            allFolders = allFolders,
            widgetStack = widgetStack,
            quickNotes = quickNotes,
            deviceStatus = inter.deviceStatus.copy(isTorchOn = torchOn),
            isHeadsetConnected = headset,
            notificationsByPackage = notifs,
            summaryDigestItems = summaryItems,
            shouldShowSummaryCard = showSummary,
            forceExpandSummary = inter.forceShowSummary,
            mediaPlayback = media,
            weatherForecast = inter.weather ?: cachedWeather,
            upcomingEvents = inter.events,
            citySearchResults = inter.cityResults,
            wallpaperContrast = contrast,
            contextualSuggestions = if (settings.contextualSuggestionsEnabled) inter.contextualSuggestions else null,
            usageBreakerPrompt = inter.usageBreakerPrompt,
            installedIconPacks = inter.installedIconPacks,
            hasCalendarPermission = inter.hasCalendarPerm,
            hasLocationPermission = inter.hasLocationPerm,
            hasNotificationAccess = inter.hasNotifPerm,
            hasUsageStatsAccess = inter.hasUsagePerm,
            hasLockAccessibilityAccess = inter.hasLockAccessPerm,
            showLockAccessibilityPrompt = inter.showLockAccessibilityPrompt,
            showWeatherAgendaModal = inter.showWeatherAgendaModal,
            isSettingsOpen = inter.isSettingsOpen,
            isEditingDisplayArea = inter.isEditingDisplayArea,
            isEditingClockIsland = inter.isEditingClockIsland,
            activeWaveSymbols = activeWaveSymbols,
            selectedSymbol = effectiveSymbol,
            isWaveScrubbing = inter.isWaveScrubbing,
            isSearchOpen = inter.isSearchOpen,
            searchState = inter.searchState,
            recentSearchedApps = recentApps,
            managingApp = managing,
            managingStackWidget = managingWidget,
            activePopup = resolvedPopup,
            widgetPickerTarget = inter.widgetPickerTarget,
            availableWidgets = inter.availableWidgets,
            showCreateFolderDialog = inter.showCreateFolderDialog,
            showFloatingButtonConfig = inter.showFloatingButtonConfig,
            showHomeQuickMenu = inter.showHomeQuickMenu
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        WeatherSyncWorker.schedulePeriodicSync(appContext)
        observeWeatherConfigChanges()
        observeContextualSignals()
        refreshSystemState()
    }

    private fun observeWeatherConfigChanges() {
        viewModelScope.launch {
            settingsRepository.settings
                .map { Triple(it.weatherAutoLocation, it.weatherLatitude, it.weatherLongitude) }
                .distinctUntilChanged()
                .collect {
                    WeatherSyncWorker.enqueueImmediateSync(appContext)
                    refreshWeatherAndAgenda()
                }
        }
    }

    private fun observeContextualSignals() {
        viewModelScope.launch {
            combine(
                allAppsFlow,
                contextAndUsageManager.isAudioHeadsetConnected
            ) { apps, headset ->
                apps.filter { !it.isHidden } to headset
            }.collect { (visibleApps, headset) ->
                val suggestions = contextAndUsageManager.buildContextualSuggestions(
                    allVisibleApps = visibleApps,
                    headsetConnected = headset
                )
                interactive.update { it.copy(contextualSuggestions = suggestions) }
            }
        }
    }

    fun refreshSystemState() {
        clockMonitor.refreshNow()
        systemStatusMonitor.refreshSnapshotNow()
        wallpaperContrastMonitor.refreshWallpaperColors()
        refreshPermissionFlags()
        refreshWeatherAndAgenda()
        viewModelScope.launch {
            val packs = iconPackManager.getInstalledIconPacks()
            val status = deviceStatusManager.readSnapshot()
            val visibleApps = uiState.value.visibleAlphabetApps
            val suggestions = contextAndUsageManager.buildContextualSuggestions(
                allVisibleApps = visibleApps,
                headsetConnected = contextAndUsageManager.isAudioHeadsetConnected.value
            )
            interactive.update {
                it.copy(
                    installedIconPacks = packs,
                    deviceStatus = status,
                    contextualSuggestions = suggestions
                )
            }
        }
    }

    fun refreshPermissionFlags() {
        val hasCal = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        val hasLoc = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasNotif = notificationAndMediaBridge.isNotificationAccessEnabled()
        val hasUsage = contextAndUsageManager.hasUsageStatsPermission()
        val hasLockAcc = WaveLockAccessibilityService.isServiceEnabled(appContext)

        interactive.update {
            it.copy(
                hasCalendarPerm = hasCal,
                hasLocationPerm = hasLoc,
                hasNotifPerm = hasNotif,
                hasUsagePerm = hasUsage,
                hasLockAccessPerm = hasLockAcc
            )
        }
    }

    fun refreshWeatherAndAgenda() {
        refreshPermissionFlags()
        viewModelScope.launch {
            val currentSettings = uiState.value.settings
            val weather = weatherAndCalendarManager.loadWeather(currentSettings)
            val events = weatherAndCalendarManager.queryUpcomingCalendarEvents(daysAhead = 7)
            val status = deviceStatusManager.readSnapshot()
            interactive.update {
                it.copy(
                    weather = weather ?: it.weather,
                    events = events,
                    deviceStatus = status
                )
            }
        }
    }

    private fun isSummaryWindowActive(
        items: List<NotificationSummaryDigestItem>,
        hoursCsv: String,
        forceShow: Boolean
    ): Boolean {
        if (forceShow) return true
        val oldestMillis = items.minOfOrNull { it.postedAt } ?: return false
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val nowMillis = System.currentTimeMillis()

        val scheduledSlotsMillis = hoursCsv.split(',')
            .mapNotNull { token ->
                val parts = token.trim().split(':')
                if (parts.size == 2) {
                    val h = parts[0].toIntOrNull()
                    val m = parts[1].toIntOrNull()
                    if (h != null && m != null && h in 0..23 && m in 0..59) {
                        today.atTime(LocalTime.of(h, m)).atZone(zone).toInstant().toEpochMilli()
                    } else null
                } else null
            }

        if (scheduledSlotsMillis.isEmpty()) return true
        return scheduledSlotsMillis.any { slotMillis ->
            nowMillis >= slotMillis && oldestMillis <= slotMillis
        }
    }

    fun getCachedIcon(app: AppItem, settings: LauncherSettings): ImageBitmap? =
        appRepository.getCachedAppIcon(app, settings)

    suspend fun loadIconAsync(app: AppItem, settings: LauncherSettings): ImageBitmap? =
        appRepository.loadAppIcon(app, settings)

    fun onWaveSymbolSelected(symbol: String, isScrubbing: Boolean) {
        if (symbol == WavePhysicsCalculator.SYMBOL_SEARCH_DOT) {
            interactive.update { it.copy(isWaveScrubbing = isScrubbing) }
            if (!isScrubbing) {
                openUniversalSearch()
            }
            return
        }
        val normalized = if (WavePhysicsCalculator.isFavoritesSymbol(symbol)) {
            WavePhysicsCalculator.SYMBOL_FAVORITES
        } else {
            symbol
        }
        interactive.update {
            it.copy(
                selectedSymbol = normalized,
                isWaveScrubbing = isScrubbing
            )
        }
    }

    fun resetToHomeFavorites() {
        searchJob?.cancel()
        interactive.update { cur ->
            cur.copy(
                selectedSymbol = WavePhysicsCalculator.SYMBOL_FAVORITES,
                isWaveScrubbing = false,
                isSearchOpen = false,
                isSettingsOpen = false,
                isEditingDisplayArea = false,
                isEditingClockIsland = false,
                searchState = UniversalSearchState(),
                managingAppKey = null,
                managingWidgetId = null,
                popupRef = null,
                widgetPickerTarget = null,
                showCreateFolderDialog = false,
                showFloatingButtonConfig = false,
                showHomeQuickMenu = false,
                showWeatherAgendaModal = false,
                showLockAccessibilityPrompt = false,
                usageBreakerPrompt = null
            )
        }
        _homeResetEvents.tryEmit(Unit)
    }

    fun onDoubleTapEmptyHome() {
        if (!uiState.value.settings.doubleTapLockScreen) return
        if (!WaveLockAccessibilityService.isSupportedOnDevice()) {
            Toast.makeText(appContext, "Bloqueio nativo requer Android 9+", Toast.LENGTH_SHORT).show()
            return
        }
        val locked = WaveLockAccessibilityService.tryLockScreen()
        if (!locked) {
            interactive.update { it.copy(showLockAccessibilityPrompt = true) }
        }
    }

    fun dismissLockAccessibilityPrompt() {
        interactive.update { it.copy(showLockAccessibilityPrompt = false) }
    }

    fun clearRecentSearchApps() {
        updateLauncherSettings { it.copy(recentSearchedAppKeys = emptyList()) }
    }

    // Built-in Quick Notes & Flashlight Actions
    fun addQuickNote(text: String) {
        viewModelScope.launch { folderAndWidgetRepository.addQuickNote(text) }
    }

    fun toggleQuickNote(note: QuickNoteItem) {
        viewModelScope.launch { folderAndWidgetRepository.toggleQuickNote(note) }
    }

    fun deleteQuickNote(noteId: Long) {
        viewModelScope.launch { folderAndWidgetRepository.deleteQuickNote(noteId) }
    }

    fun toggleFlashlight() {
        val ok = deviceStatusManager.toggleFlashlight()
        if (!ok) {
            Toast.makeText(appContext, "Lanterna indisponível neste dispositivo", Toast.LENGTH_SHORT).show()
        }
    }

    // Settings, Onboarding, Font Import & SAF Backup/Restore
    fun setShowSettings(show: Boolean) {
        interactive.update {
            it.copy(
                isSettingsOpen = show,
                isEditingDisplayArea = if (show) false else it.isEditingDisplayArea,
                isEditingClockIsland = if (show) false else it.isEditingClockIsland,
                showHomeQuickMenu = false,
                isSearchOpen = false
            )
        }
        if (show) refreshSystemState()
    }

    fun openDisplayAreaEditor() {
        interactive.update {
            it.copy(
                selectedSymbol = WavePhysicsCalculator.SYMBOL_FAVORITES,
                isEditingDisplayArea = true,
                isEditingClockIsland = false,
                isSettingsOpen = false,
                isSearchOpen = false,
                showHomeQuickMenu = false
            )
        }
    }

    fun commitDisplayAreaBounds(draft: DisplayAreaDraft, closeAfter: Boolean = false) {
        if (closeAfter) {
            interactive.update { it.copy(isEditingDisplayArea = false) }
        }
        updateLauncherSettings {
            it.copy(
                displayAreaTopFraction = draft.topFraction,
                displayAreaBottomFraction = draft.bottomFraction,
                displayAreaStartPaddingDp = draft.startPaddingDp,
                displayAreaEndPaddingDp = draft.endPaddingDp,
                syncSidebarWithDisplayArea = draft.syncSidebar,
                displayAreaEdgeFade = draft.edgeFade
            )
        }
    }

    fun openClockIslandEditor() {
        interactive.update {
            it.copy(
                selectedSymbol = WavePhysicsCalculator.SYMBOL_FAVORITES,
                isEditingClockIsland = true,
                isEditingDisplayArea = false,
                isSettingsOpen = false,
                isSearchOpen = false,
                showHomeQuickMenu = false
            )
        }
    }

    fun commitClockIslandOffset(offsetXDp: Float, offsetYDp: Float, closeAfter: Boolean = false) {
        if (closeAfter) {
            interactive.update { it.copy(isEditingClockIsland = false) }
        }
        updateLauncherSettings {
            it.copy(
                clockIslandOffsetXDp = offsetXDp,
                clockIslandOffsetYDp = offsetYDp
            )
        }
    }

    fun updateLauncherSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch {
            val before = uiState.value.settings
            settingsRepository.updateSettings(transform)
            val after = transform(before)
            if (before.iconStyleMode != after.iconStyleMode ||
                before.selectedIconPackPackage != after.selectedIconPackPackage ||
                before.adaptiveIconShape != after.adaptiveIconShape ||
                before.iconSizeDp != after.iconSizeDp
            ) {
                appRepository.invalidateIconCache()
            }
        }
    }

    fun completeOnboarding() {
        updateLauncherSettings { it.copy(onboardingCompleted = true) }
    }

    fun reopenOnboarding() {
        interactive.update { it.copy(isSettingsOpen = false) }
        updateLauncherSettings { it.copy(onboardingCompleted = false) }
    }

    fun importCustomFontFromUri(uri: Uri) {
        viewModelScope.launch {
            val imported = fontImportManager.importFontFromUri(uri)
            if (imported != null) {
                settingsRepository.updateSettings {
                    it.copy(
                        fontChoice = FontChoice.CUSTOM_FILE,
                        customFontFilePath = imported.absolutePath,
                        customFontDisplayName = imported.displayName
                    )
                }
                Toast.makeText(appContext, "Fonte aplicada: ${imported.displayName}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(appContext, "Arquivo de fonte inválido (.ttf/.otf)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val ok = backupRestoreManager.exportBackupToUri(uri)
            val msg = if (ok) "Backup exportado com sucesso!" else "Falha ao exportar backup"
            Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val ok = backupRestoreManager.importBackupFromUri(uri)
            if (ok) {
                appRepository.invalidateIconCache()
                Toast.makeText(appContext, "Backup restaurado com sucesso!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(appContext, "Arquivo de backup inválido", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Weather & Agenda Modal
    fun setShowWeatherAgendaModal(show: Boolean) {
        interactive.update { it.copy(showWeatherAgendaModal = show, showHomeQuickMenu = false) }
        if (show) refreshWeatherAndAgenda()
    }

    fun setWeatherAutoLocation(auto: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(weatherAutoLocation = auto) }
            refreshWeatherAndAgenda()
        }
    }

    fun searchWeatherCities(query: String) {
        citySearchJob?.cancel()
        citySearchJob = viewModelScope.launch {
            val cities = weatherAndCalendarManager.searchCities(query)
            interactive.update { it.copy(cityResults = cities) }
        }
    }

    fun selectManualWeatherCity(city: GeocodedCity) {
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(
                    weatherAutoLocation = false,
                    weatherManualCity = city.name,
                    weatherLatitude = city.latitude,
                    weatherLongitude = city.longitude
                )
            }
            interactive.update { it.copy(cityResults = emptyList()) }
            refreshWeatherAndAgenda()
        }
    }

    // Inline Notifications & Summary Actions
    fun openNotification(notification: InlineAppNotification) {
        notificationAndMediaBridge.openNotificationContent(notification)
    }

    fun dismissNotification(notificationKey: String) {
        notificationAndMediaBridge.dismissNotification(notificationKey)
    }

    fun sendInlineReply(notification: InlineAppNotification, text: String) {
        val ok = notificationAndMediaBridge.sendInlineReply(notification, text)
        if (!ok) {
            Toast.makeText(appContext, "Não foi possível enviar a resposta", Toast.LENGTH_SHORT).show()
        }
    }

    fun clearNotificationSummary() {
        viewModelScope.launch {
            notificationAndMediaBridge.clearSummaryDigest()
            interactive.update { it.copy(forceShowSummary = false) }
        }
    }

    fun openPackageByPackageName(packageName: String) {
        val match = uiState.value.allApps.firstOrNull { it.packageName == packageName }
        if (match != null) {
            onLaunchApp(match)
        }
    }

    // Media Controls
    fun toggleMediaPlayPause() = notificationAndMediaBridge.toggleMediaPlayPause()
    fun skipMediaNext() = notificationAndMediaBridge.skipMediaNext()
    fun skipMediaPrevious() = notificationAndMediaBridge.skipMediaPrevious()
    fun openActiveMediaApp() = notificationAndMediaBridge.openActiveMediaApp()
    fun dismissMediaCard() = notificationAndMediaBridge.dismissMediaPlayerCard()

    // Universal Search
    fun openUniversalSearch() {
        interactive.update {
            it.copy(
                isSearchOpen = true,
                searchState = UniversalSearchState(),
                popupRef = null,
                showHomeQuickMenu = false
            )
        }
    }

    fun closeUniversalSearch() {
        searchJob?.cancel()
        interactive.update {
            it.copy(
                isSearchOpen = false,
                searchState = UniversalSearchState()
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        interactive.update {
            it.copy(searchState = it.searchState.copy(query = query))
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val apps = uiState.value.visibleAlphabetApps
            val computed = universalSearchUseCase.execute(query, apps)
            interactive.update { state ->
                if (state.isSearchOpen && state.searchState.query == query) {
                    state.copy(searchState = computed)
                } else {
                    state
                }
            }
        }
    }

    // App Launch + Usage Breaker Check
    fun onLaunchApp(
        app: AppItem,
        sourceBounds: Rect? = null,
        launchOptions: Bundle? = null
    ) {
        val settings = uiState.value.settings
        if (settings.usageBreakerEnabled && app.isDistraction) {
            viewModelScope.launch {
                val prompt = contextAndUsageManager.evaluateUsageBreakerIfNeeded(
                    app = app,
                    usageBreakerEnabled = true,
                    limitMinutes = settings.usageBreakerLimitMinutes
                )
                if (prompt != null) {
                    interactive.update { it.copy(usageBreakerPrompt = prompt) }
                } else {
                    performDirectLaunch(app, sourceBounds, launchOptions)
                }
            }
        } else {
            performDirectLaunch(app, sourceBounds, launchOptions)
        }
    }

    private fun performDirectLaunch(
        app: AppItem,
        sourceBounds: Rect? = null,
        launchOptions: Bundle? = null
    ) {
        val launchedFromSearch = interactive.value.isSearchOpen
        val activeQuery = interactive.value.searchState.query
        appRepository.launchApp(app, sourceBounds, launchOptions)
        if (launchedFromSearch) {
            if (!app.isHidden && activeQuery.isNotBlank()) {
                updateLauncherSettings { current ->
                    val nextRecents = (listOf(app.componentKey) +
                        current.recentSearchedAppKeys.filterNot { it == app.componentKey })
                        .take(3)
                    current.copy(recentSearchedAppKeys = nextRecents)
                }
            }
            closeUniversalSearch()
        }
    }

    fun confirmUsageBreakerFiveMinutes() {
        val prompt = interactive.value.usageBreakerPrompt ?: return
        contextAndUsageManager.grantFiveMinuteGrace(prompt.app.packageName)
        interactive.update { it.copy(usageBreakerPrompt = null) }
        performDirectLaunch(prompt.app)
    }

    fun dismissUsageBreaker() {
        interactive.update { it.copy(usageBreakerPrompt = null) }
    }

    fun onLaunchShortcut(shortcut: AppShortcutItem) {
        appRepository.launchShortcut(shortcut)
        if (interactive.value.isSearchOpen) {
            closeUniversalSearch()
        }
    }

    // Pop-ups
    fun openAppPopup(app: AppItem) {
        interactive.update {
            it.copy(popupRef = PopupRef.ForApp(app.componentKey, emptyList()))
        }
        viewModelScope.launch {
            val shortcuts = appRepository.getShortcutsForApp(app)
            interactive.update { cur ->
                val ref = cur.popupRef
                if (ref is PopupRef.ForApp && ref.componentKey == app.componentKey) {
                    cur.copy(popupRef = ref.copy(shortcuts = shortcuts))
                } else {
                    cur
                }
            }
        }
    }

    fun openFolderPopup(folder: PopupFolder) {
        interactive.update {
            it.copy(popupRef = PopupRef.ForFolder(folder.folderId))
        }
    }

    fun dismissPopup() {
        interactive.update { it.copy(popupRef = null) }
    }

    fun saveGroupedAppsForActivePopup(memberKeys: List<String>) {
        val currentPopup = uiState.value.activePopup ?: return
        viewModelScope.launch {
            val folderId = when {
                currentPopup.folder != null -> currentPopup.folder.folderId
                currentPopup.sourceApp != null -> folderAndWidgetRepository.getOrCreateLinkedAppFolder(currentPopup.sourceApp)
                else -> return@launch
            }
            folderAndWidgetRepository.setFolderMembers(folderId, memberKeys)
        }
    }

    fun createDedicatedFolder(
        title: String,
        category: AnyconCategory,
        memberKeys: List<String>
    ) {
        viewModelScope.launch {
            folderAndWidgetRepository.createDedicatedFolder(title, category, memberKeys)
        }
    }

    fun deleteActiveDedicatedFolder() {
        val folder = uiState.value.activePopup?.folder ?: return
        if (folder.linkedAppComponentKey != null) return
        viewModelScope.launch {
            folder.popupWidgetId?.let { widgetHostManager.deleteWidgetId(it) }
            folderAndWidgetRepository.deleteFolder(folder.folderId)
            dismissPopup()
        }
    }

    fun setShowCreateFolderDialog(show: Boolean) {
        interactive.update { it.copy(showCreateFolderDialog = show, showHomeQuickMenu = false) }
    }

    fun setShowHomeQuickMenu(show: Boolean) {
        interactive.update { it.copy(showHomeQuickMenu = show) }
    }

    // Widgets (Top Stack, Built-in Native Widgets, Replacement & Pop-up Widgets)
    fun openWidgetPicker(target: WidgetBindTarget) {
        interactive.update { it.copy(widgetPickerTarget = target, showHomeQuickMenu = false) }
        viewModelScope.launch {
            val providers = widgetHostManager.getInstalledProviders()
            interactive.update { it.copy(availableWidgets = providers) }
        }
    }

    fun closeWidgetPicker() {
        interactive.update { it.copy(widgetPickerTarget = null) }
    }

    fun openWidgetManager(item: WidgetStackItem) {
        interactive.update {
            it.copy(managingWidgetId = item.appWidgetId, showHomeQuickMenu = false)
        }
    }

    fun closeWidgetManager() {
        interactive.update { it.copy(managingWidgetId = null) }
    }

    fun selectBuiltInWidget(target: WidgetBindTarget, type: BuiltInWidgetType) {
        viewModelScope.launch {
            when (target) {
                WidgetBindTarget.TopStack -> {
                    folderAndWidgetRepository.addBuiltInWidgetToStack(type)
                    refreshWeatherAndAgenda()
                }
                is WidgetBindTarget.ReplaceInStack -> {
                    widgetHostManager.deleteWidgetId(target.oldAppWidgetId)
                    val snapshot = uiState.value.widgetStack
                    val existingIds = snapshot.map { it.appWidgetId }.toSet()
                    var newId = type.popupSentinelId
                    while (newId in existingIds && newId != target.oldAppWidgetId) {
                        newId -= 10
                    }
                    folderAndWidgetRepository.replaceWidgetInStack(
                        oldAppWidgetId = target.oldAppWidgetId,
                        newAppWidgetId = newId,
                        providerFlatten = type.providerKey,
                        label = type.title,
                        heightDp = type.defaultHeightDp
                    )
                }
                is WidgetBindTarget.AppPopup -> {
                    target.app.popupWidgetId?.let { widgetHostManager.deleteWidgetId(it) }
                    appRepository.setAppPopupWidgetId(target.app, type.popupSentinelId)
                }
                is WidgetBindTarget.FolderPopup -> {
                    val existing = uiState.value.allFolders.firstOrNull { it.folderId == target.folderId }
                    existing?.popupWidgetId?.let { widgetHostManager.deleteWidgetId(it) }
                    folderAndWidgetRepository.setFolderPopupWidget(target.folderId, type.popupSentinelId)
                }
            }
        }
    }

    fun finalizeWidgetBinding(
        target: WidgetBindTarget,
        appWidgetId: Int,
        provider: AvailableWidgetProvider
    ) {
        viewModelScope.launch {
            when (target) {
                WidgetBindTarget.TopStack -> {
                    folderAndWidgetRepository.addWidgetToStack(
                        appWidgetId = appWidgetId,
                        providerFlatten = provider.providerFlatten,
                        label = provider.widgetLabel,
                        heightDp = provider.minHeightDp.coerceIn(124, 260)
                    )
                }
                is WidgetBindTarget.ReplaceInStack -> {
                    if (target.oldAppWidgetId != appWidgetId) {
                        widgetHostManager.deleteWidgetId(target.oldAppWidgetId)
                    }
                    folderAndWidgetRepository.replaceWidgetInStack(
                        oldAppWidgetId = target.oldAppWidgetId,
                        newAppWidgetId = appWidgetId,
                        providerFlatten = provider.providerFlatten,
                        label = provider.widgetLabel,
                        heightDp = provider.minHeightDp.coerceIn(124, 260)
                    )
                }
                is WidgetBindTarget.AppPopup -> {
                    target.app.popupWidgetId?.let { oldId ->
                        if (oldId != appWidgetId) widgetHostManager.deleteWidgetId(oldId)
                    }
                    appRepository.setAppPopupWidgetId(target.app, appWidgetId)
                }
                is WidgetBindTarget.FolderPopup -> {
                    val existing = uiState.value.allFolders.firstOrNull { it.folderId == target.folderId }
                    existing?.popupWidgetId?.let { oldId ->
                        if (oldId != appWidgetId) widgetHostManager.deleteWidgetId(oldId)
                    }
                    folderAndWidgetRepository.setFolderPopupWidget(target.folderId, appWidgetId)
                }
            }
        }
    }

    fun resizeStackWidget(appWidgetId: Int, newHeightDp: Int) {
        widgetHostManager.updateWidgetOptions(appWidgetId, widthDp = 320, heightDp = newHeightDp)
        viewModelScope.launch {
            folderAndWidgetRepository.updateStackWidgetHeight(appWidgetId, newHeightDp)
        }
    }

    fun updateStackWidgetContainerStyle(
        appWidgetId: Int,
        style: WidgetContainerStyle,
        cornerRadiusDp: Int,
        paddingDp: Int
    ) {
        viewModelScope.launch {
            folderAndWidgetRepository.updateStackWidgetStyle(
                appWidgetId = appWidgetId,
                containerStyle = style,
                cornerRadiusDp = cornerRadiusDp,
                paddingDp = paddingDp
            )
        }
    }

    fun moveStackWidget(appWidgetId: Int, moveEarlier: Boolean) {
        viewModelScope.launch {
            folderAndWidgetRepository.moveWidgetInStack(appWidgetId, moveEarlier)
        }
    }

    fun updateWidgetStackGlobalSettings(autoRotate: Boolean, hideIndicator: Boolean) {
        updateLauncherSettings {
            it.copy(
                widgetStackAutoRotate = autoRotate,
                hideWidgetPageIndicator = hideIndicator
            )
        }
    }

    fun removeStackWidget(appWidgetId: Int) {
        viewModelScope.launch {
            widgetHostManager.deleteWidgetId(appWidgetId)
            folderAndWidgetRepository.removeWidgetFromStack(appWidgetId)
        }
    }

    fun removeActivePopupWidget() {
        val popup = uiState.value.activePopup ?: return
        val widgetId = popup.popupWidgetId ?: return
        viewModelScope.launch {
            widgetHostManager.deleteWidgetId(widgetId)
            if (popup.sourceApp != null) {
                appRepository.setAppPopupWidgetId(popup.sourceApp, null)
            }
            if (popup.folder != null) {
                folderAndWidgetRepository.setFolderPopupWidget(popup.folder.folderId, null)
            }
        }
    }

    // Floating Wave Button
    fun setShowFloatingButtonConfig(show: Boolean) {
        interactive.update { it.copy(showFloatingButtonConfig = show) }
    }

    fun saveFloatingButtonActions(
        tapAction: FloatingActionType,
        tapTarget: String?,
        swipeAction: FloatingActionType,
        swipeTarget: String?
    ) {
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(
                    floatingTapAction = tapAction,
                    floatingTapTargetKey = tapTarget,
                    floatingSwipeUpAction = swipeAction,
                    floatingSwipeUpTargetKey = swipeTarget
                )
            }
        }
    }

    fun onFloatingButtonTap() {
        val s = uiState.value.settings
        executeFloatingAction(s.floatingTapAction, s.floatingTapTargetKey)
    }

    fun onFloatingButtonSwipeUp() {
        val s = uiState.value.settings
        executeFloatingAction(s.floatingSwipeUpAction, s.floatingSwipeUpTargetKey)
    }

    private fun executeFloatingAction(action: FloatingActionType, targetKey: String?) {
        when (action) {
            FloatingActionType.UNIVERSAL_SEARCH -> openUniversalSearch()
            FloatingActionType.VOICE_ASSISTANT -> {
                val voiceIntent = Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { appContext.startActivity(voiceIntent) }.onFailure {
                    val assistIntent = Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { appContext.startActivity(assistIntent) }.onFailure {
                        Toast.makeText(appContext, "Assistente não encontrado", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            FloatingActionType.CAMERA -> {
                val camIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { appContext.startActivity(camIntent) }.onFailure {
                    val fallback = Intent(MediaStore.ACTION_IMAGE_CAPTURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { appContext.startActivity(fallback) }
                }
            }
            FloatingActionType.WEATHER_AGENDA -> setShowWeatherAgendaModal(true)
            FloatingActionType.NOTIFICATION_SUMMARY -> {
                if (uiState.value.summaryDigestItems.isEmpty()) {
                    Toast.makeText(appContext, "Nenhuma notificação retida no resumo", Toast.LENGTH_SHORT).show()
                } else {
                    interactive.update { it.copy(forceShowSummary = !it.forceShowSummary) }
                }
            }
            FloatingActionType.SETTINGS -> setShowSettings(true)
            FloatingActionType.OPEN_APP -> {
                val targetApp = uiState.value.allApps.firstOrNull { it.componentKey == targetKey }
                if (targetApp != null) onLaunchApp(targetApp) else openUniversalSearch()
            }
            FloatingActionType.OPEN_FOLDER -> {
                val targetFolder = uiState.value.allFolders.firstOrNull { it.folderId == targetKey }
                if (targetFolder != null) openFolderPopup(targetFolder)
            }
            FloatingActionType.NONE -> Unit
        }
    }

    // App Management (Long Press)
    fun openAppManagement(app: AppItem) {
        interactive.update { it.copy(managingAppKey = app.componentKey) }
    }

    fun dismissAppManagement() {
        interactive.update { it.copy(managingAppKey = null) }
    }

    fun toggleFavorite(app: AppItem) {
        viewModelScope.launch { appRepository.setFavorite(app, !app.isFavorite) }
    }

    fun moveFavorite(app: AppItem, moveUp: Boolean) {
        viewModelScope.launch { appRepository.moveFavorite(app, moveUp) }
    }

    fun renameApp(app: AppItem, customName: String?) {
        viewModelScope.launch { appRepository.setCustomLabel(app, customName) }
    }

    fun toggleHidden(app: AppItem) {
        viewModelScope.launch { appRepository.setHidden(app, !app.isHidden) }
    }

    fun changeCustomIcon(app: AppItem, iconKey: String?) {
        viewModelScope.launch { appRepository.setCustomIconKey(app, iconKey) }
    }

    fun toggleNoisyMuted(app: AppItem) {
        viewModelScope.launch {
            appRepository.setNoisyMuted(app, !app.isNoisyMuted)
            notificationAndMediaBridge.syncAllActiveNotifications()
        }
    }

    fun toggleDistraction(app: AppItem) {
        viewModelScope.launch { appRepository.setDistraction(app, !app.isDistraction) }
    }

    fun openAppInfo(app: AppItem) = appRepository.openAppInfo(app)
    fun uninstallApp(app: AppItem) = appRepository.requestUninstall(app)
}
