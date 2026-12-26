package com.minimalist.wavelauncher

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minimalist.wavelauncher.data.system.AppWidgetHostManager
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.AvailableWidgetProvider
import com.minimalist.wavelauncher.domain.model.WidgetBindTarget
import com.minimalist.wavelauncher.ui.home.HomeScreen
import com.minimalist.wavelauncher.ui.home.HomeViewModel
import com.minimalist.wavelauncher.ui.theme.WaveLauncherTheme
import com.minimalist.wavelauncher.ui.util.BiometricAuthHelper
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val homeViewModel: HomeViewModel by viewModels()

    private data class PendingWidgetBinding(
        val appWidgetId: Int,
        val target: WidgetBindTarget,
        val provider: AvailableWidgetProvider
    )

    private var pendingWidget: PendingWidgetBinding? = null

    private val bindWidgetPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = pendingWidget ?: return@registerForActivityResult
        if (result.resultCode == Activity.RESULT_OK) {
            proceedAfterWidgetBound(pending)
        } else {
            homeViewModel.widgetHostManager.deleteWidgetId(pending.appWidgetId)
            pendingWidget = null
        }
    }

    private val calendarPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        homeViewModel.refreshWeatherAndAgenda()
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        homeViewModel.systemStatusMonitor.refreshSnapshotNow()
        homeViewModel.refreshWeatherAndAgenda()
    }

    private val phoneStatePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        homeViewModel.systemStatusMonitor.startListening()
        homeViewModel.systemStatusMonitor.refreshSnapshotNow()
    }

    private val optionalPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        homeViewModel.refreshWeatherAndAgenda()
    }

    private val defaultHomeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        homeViewModel.refreshSystemState()
    }

    private val importFontLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            homeViewModel.importCustomFontFromUri(uri)
        }
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            homeViewModel.exportBackupToUri(uri)
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            homeViewModel.importBackupFromUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
            val clockState by homeViewModel.clockMonitor.clockState.collectAsStateWithLifecycle()
            val systemStatus by homeViewModel.systemStatusMonitor.statusState.collectAsStateWithLifecycle()

            val shouldHideStatusOnHome =
                (uiState.settings.hideStatusBarOnHome || uiState.settings.hideStatusBar) &&
                    !uiState.isSettingsOpen &&
                    uiState.settings.onboardingCompleted
            val shouldHideNav = uiState.settings.hideNavigationBar && !uiState.isSettingsOpen

            LaunchedEffect(shouldHideStatusOnHome, shouldHideNav) {
                applySystemBarVisibility(
                    hideStatus = shouldHideStatusOnHome,
                    hideNav = shouldHideNav
                )
            }

            WaveLauncherTheme(
                settings = uiState.settings,
                wallpaperPrimaryAccent = uiState.wallpaperContrast.primaryAccent,
                isBrightWallpaper = uiState.wallpaperContrast.isBrightWallpaper
            ) {
                HomeScreen(
                    uiState = uiState,
                    clockState = clockState,
                    systemStatus = systemStatus,
                    onRefreshClockNow = homeViewModel.clockMonitor::refreshNow,
                    onRequestPhoneStatePermission = {
                        phoneStatePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                    },
                    widgetHostManager = homeViewModel.widgetHostManager,
                    getCachedIcon = homeViewModel::getCachedIcon,
                    loadIconAsync = homeViewModel::loadIconAsync,
                    onWaveSymbolSelected = homeViewModel::onWaveSymbolSelected,
                    onResetToFavorites = homeViewModel::resetToHomeFavorites,
                    onOpenSearch = homeViewModel::openUniversalSearch,
                    onCloseSearch = homeViewModel::closeUniversalSearch,
                    onSearchQueryChange = homeViewModel::onSearchQueryChange,
                    onLaunchApp = ::handleAppLaunchWithOptionalBiometric,
                    onLaunchShortcut = homeViewModel::onLaunchShortcut,
                    onOpenAppPopup = homeViewModel::openAppPopup,
                    onOpenFolderPopup = homeViewModel::openFolderPopup,
                    onDismissPopup = homeViewModel::dismissPopup,
                    onSavePopupMembers = homeViewModel::saveGroupedAppsForActivePopup,
                    onDeleteActiveDedicatedFolder = homeViewModel::deleteActiveDedicatedFolder,
                    onOpenCreateFolder = { homeViewModel.setShowCreateFolderDialog(true) },
                    onDismissCreateFolder = { homeViewModel.setShowCreateFolderDialog(false) },
                    onCreateDedicatedFolder = homeViewModel::createDedicatedFolder,
                    onOpenWidgetPicker = homeViewModel::openWidgetPicker,
                    onCloseWidgetPicker = homeViewModel::closeWidgetPicker,
                    onWidgetProviderChosen = ::initiateWidgetBinding,
                    onBuiltInWidgetChosen = homeViewModel::selectBuiltInWidget,
                    onOpenWidgetManager = homeViewModel::openWidgetManager,
                    onCloseWidgetManager = homeViewModel::closeWidgetManager,
                    onResizeStackWidget = homeViewModel::resizeStackWidget,
                    onUpdateStackWidgetStyle = homeViewModel::updateStackWidgetContainerStyle,
                    onMoveStackWidget = homeViewModel::moveStackWidget,
                    onReconfigureWidget = { appWidgetId ->
                        homeViewModel.widgetHostManager.startConfigureActivity(
                            activity = this@MainActivity,
                            appWidgetId = appWidgetId,
                            isReconfigure = true
                        )
                    },
                    onUpdateWidgetStackGlobalSettings = homeViewModel::updateWidgetStackGlobalSettings,
                    onRemoveStackWidget = homeViewModel::removeStackWidget,
                    onRemoveActivePopupWidget = homeViewModel::removeActivePopupWidget,
                    onAddQuickNote = homeViewModel::addQuickNote,
                    onToggleQuickNote = homeViewModel::toggleQuickNote,
                    onDeleteQuickNote = homeViewModel::deleteQuickNote,
                    onToggleFlashlight = homeViewModel::toggleFlashlight,
                    onFloatingButtonTap = homeViewModel::onFloatingButtonTap,
                    onFloatingButtonSwipeUp = homeViewModel::onFloatingButtonSwipeUp,
                    onSetShowFloatingButtonConfig = homeViewModel::setShowFloatingButtonConfig,
                    onSaveFloatingButtonConfig = homeViewModel::saveFloatingButtonActions,
                    onSetShowHomeQuickMenu = homeViewModel::setShowHomeQuickMenu,
                    onSetShowWeatherAgendaModal = homeViewModel::setShowWeatherAgendaModal,
                    onRefreshWeatherAndAgenda = homeViewModel::refreshWeatherAndAgenda,
                    onToggleWeatherAutoLocation = homeViewModel::setWeatherAutoLocation,
                    onSearchWeatherCity = homeViewModel::searchWeatherCities,
                    onSelectManualWeatherCity = homeViewModel::selectManualWeatherCity,
                    onRequestCalendarPermission = {
                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    },
                    onRequestLocationPermission = {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    onRequestAllOptionalPermissions = {
                        optionalPermissionsLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_CALENDAR,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.READ_CONTACTS
                            )
                        )
                    },
                    onOpenNotificationAccessSettings = ::openNotificationListenerSettings,
                    onOpenUsageAccessSettings = ::openUsageAccessSettings,
                    onRequestDefaultLauncherRole = ::promptSetDefaultHomeLauncher,
                    onOpenNotification = homeViewModel::openNotification,
                    onDismissNotification = homeViewModel::dismissNotification,
                    onSendInlineReply = homeViewModel::sendInlineReply,
                    onClearNotificationSummary = homeViewModel::clearNotificationSummary,
                    onOpenPackageByName = homeViewModel::openPackageByPackageName,
                    onMediaPlayPause = homeViewModel::toggleMediaPlayPause,
                    onMediaNext = homeViewModel::skipMediaNext,
                    onMediaPrevious = homeViewModel::skipMediaPrevious,
                    onOpenMediaPlayer = homeViewModel::openActiveMediaApp,
                    onDismissMediaCard = homeViewModel::dismissMediaCard,
                    onConfirmUsageBreakerFiveMin = homeViewModel::confirmUsageBreakerFiveMinutes,
                    onDismissUsageBreaker = homeViewModel::dismissUsageBreaker,
                    onSetShowSettings = homeViewModel::setShowSettings,
                    onUpdateSettings = homeViewModel::updateLauncherSettings,
                    onCompleteOnboarding = homeViewModel::completeOnboarding,
                    onReopenOnboarding = homeViewModel::reopenOnboarding,
                    onImportCustomFont = {
                        importFontLauncher.launch(
                            arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "*/*")
                        )
                    },
                    onExportBackupJson = {
                        exportBackupLauncher.launch("wave-launcher-backup.json")
                    },
                    onImportBackupJson = {
                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onOpenAppManagement = homeViewModel::openAppManagement,
                    onDismissAppManagement = homeViewModel::dismissAppManagement,
                    onToggleFavorite = homeViewModel::toggleFavorite,
                    onMoveFavorite = homeViewModel::moveFavorite,
                    onRenameApp = homeViewModel::renameApp,
                    onToggleHidden = homeViewModel::toggleHidden,
                    onChangeCustomIcon = homeViewModel::changeCustomIcon,
                    onToggleNoisyMuted = homeViewModel::toggleNoisyMuted,
                    onToggleDistraction = homeViewModel::toggleDistraction,
                    onOpenAppInfo = homeViewModel::openAppInfo,
                    onUninstallApp = homeViewModel::uninstallApp,
                    onOpenDisplayAreaEditor = homeViewModel::openDisplayAreaEditor,
                    onCommitDisplayArea = homeViewModel::commitDisplayAreaBounds,
                    onOpenClockIslandEditor = homeViewModel::openClockIslandEditor,
                    onCommitClockIsland = homeViewModel::commitClockIslandOffset,
                    homeResetEvents = homeViewModel.homeResetEvents,
                    onDoubleTapEmptyHome = homeViewModel::onDoubleTapEmptyHome,
                    onDismissLockAccessibilityPrompt = homeViewModel::dismissLockAccessibilityPrompt,
                    onOpenAccessibilitySettings = ::openAccessibilitySettings,
                    onClearRecentSearches = homeViewModel::clearRecentSearchApps,
                    onAuthenticateHiddenApps = { onAuthenticated ->
                        BiometricAuthHelper.authenticateForHiddenApps(
                            activity = this@MainActivity,
                            onAuthenticated = onAuthenticated
                        )
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        homeViewModel.clockMonitor.startListening()
        homeViewModel.systemStatusMonitor.startListening()
        homeViewModel.widgetHostManager.startListening()
    }

    override fun onResume() {
        super.onResume()
        homeViewModel.clockMonitor.refreshNow()
        homeViewModel.systemStatusMonitor.refreshSnapshotNow()
        homeViewModel.refreshSystemState()
    }

    override fun onStop() {
        super.onStop()
        homeViewModel.widgetHostManager.stopListening()
        homeViewModel.systemStatusMonitor.stopListening()
        homeViewModel.clockMonitor.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) {
            homeViewModel.resetToHomeFavorites()
        }
    }

    private fun handleAppLaunchWithOptionalBiometric(
        app: AppItem,
        sourceBounds: android.graphics.Rect?,
        launchOptions: Bundle?
    ) {
        val currentSettings = homeViewModel.uiState.value.settings
        if (app.isHidden && currentSettings.requireBiometricForHiddenApps) {
            BiometricAuthHelper.authenticateForHiddenApps(
                activity = this,
                title = "Abrir ${app.displayName}",
                subtitle = "Aplicativo oculto protegido por biometria",
                onAuthenticated = {
                    homeViewModel.onLaunchApp(app, sourceBounds, launchOptions)
                }
            )
        } else {
            homeViewModel.onLaunchApp(app, sourceBounds, launchOptions)
        }
    }

    private fun openAccessibilitySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    @Deprecated("Required by AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AppWidgetHostManager.REQUEST_CONFIGURE_WIDGET) {
            val pending = pendingWidget ?: return
            pendingWidget = null
            if (resultCode == Activity.RESULT_OK) {
                homeViewModel.finalizeWidgetBinding(
                    target = pending.target,
                    appWidgetId = pending.appWidgetId,
                    provider = pending.provider
                )
            } else {
                // Clean up orphan appWidgetId if user cancels configuration
                homeViewModel.widgetHostManager.deleteWidgetId(pending.appWidgetId)
            }
        } else if (requestCode == AppWidgetHostManager.REQUEST_RECONFIGURE_WIDGET) {
            // Existing widget reconfigured in place; do NOT delete on cancel
            homeViewModel.refreshSystemState()
        }
    }

    private fun promptSetDefaultHomeLauncher() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                val roleIntent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                defaultHomeRoleLauncher.launch(roleIntent)
                return
            }
        }
        runCatching {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    private fun openNotificationListenerSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    private fun openUsageAccessSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    }

    private fun initiateWidgetBinding(target: WidgetBindTarget, provider: AvailableWidgetProvider) {
        val hostManager = homeViewModel.widgetHostManager
        val appWidgetId = hostManager.allocateWidgetId()
        val pending = PendingWidgetBinding(
            appWidgetId = appWidgetId,
            target = target,
            provider = provider
        )
        pendingWidget = pending

        if (hostManager.tryBindWidget(appWidgetId, provider.providerFlatten)) {
            proceedAfterWidgetBound(pending)
        } else {
            val permIntent = hostManager.createBindPermissionIntent(appWidgetId, provider.providerFlatten)
            if (permIntent != null) {
                bindWidgetPermissionLauncher.launch(permIntent)
            } else {
                hostManager.deleteWidgetId(appWidgetId)
                pendingWidget = null
            }
        }
    }

    private fun proceedAfterWidgetBound(pending: PendingWidgetBinding) {
        val hostManager = homeViewModel.widgetHostManager
        if (hostManager.needsConfiguration(pending.appWidgetId)) {
            val launched = hostManager.startConfigureActivity(
                activity = this,
                appWidgetId = pending.appWidgetId,
                isReconfigure = false
            )
            if (!launched) {
                pendingWidget = null
                homeViewModel.finalizeWidgetBinding(
                    target = pending.target,
                    appWidgetId = pending.appWidgetId,
                    provider = pending.provider
                )
            }
        } else {
            pendingWidget = null
            homeViewModel.finalizeWidgetBinding(
                target = pending.target,
                appWidgetId = pending.appWidgetId,
                provider = pending.provider
            )
        }
    }

    private fun applySystemBarVisibility(hideStatus: Boolean, hideNav: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideStatus) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
        if (hideNav) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
    }
}
