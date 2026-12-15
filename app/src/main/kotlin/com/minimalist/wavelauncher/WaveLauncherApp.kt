package com.minimalist.wavelauncher

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.minimalist.wavelauncher.data.worker.WeatherSyncWorker
import com.minimalist.wavelauncher.domain.repository.AppRepository
import com.minimalist.wavelauncher.domain.repository.SettingsRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@HiltAndroidApp
class WaveLauncherApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var appRepository: AppRepository

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val appPreloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        preloadCatalogAndFavoriteIconsAsync()
        WeatherSyncWorker.schedulePeriodicSync(this)
    }

    /**
     * Asynchronously warms up the installed package catalog and rasterizes all Favorite app icons
     * into LruCache on Dispatchers.IO during Application startup so the very first Home frame
     * renders at 120fps without cold icon decode latency.
     */
    private fun preloadCatalogAndFavoriteIconsAsync() {
        appPreloadScope.launch {
            appRepository.refreshCatalog()
            val settings = runCatching { settingsRepository.settings.first() }.getOrNull() ?: return@launch
            val favorites = withTimeoutOrNull(4_000L) {
                appRepository.observeFavoriteApps().first { it.isNotEmpty() }
            }.orEmpty()
            for (fav in favorites) {
                runCatching { appRepository.loadAppIcon(fav, settings) }
            }
        }
    }
}
