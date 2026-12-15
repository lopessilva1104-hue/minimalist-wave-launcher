package com.minimalist.wavelauncher.data.system

import android.app.Activity
import android.app.ActivityOptions
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.util.LruCache
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.minimalist.wavelauncher.domain.model.AvailableWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

class LauncherAppWidgetHostView(context: Context) : AppWidgetHostView(context) {
    private var downX = 0f
    private var downY = 0f

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(ev.x - downX)
                val dy = abs(ev.y - downY)
                if (dy > dx && dy > 12f) {
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun getErrorView(): View {
        return TextView(context).apply {
            text = "Widget indisponível"
            alpha = 0.65f
            setPadding(24, 24, 24, 24)
        }
    }
}

class LauncherAppWidgetHost(
    context: Context,
    hostId: Int
) : AppWidgetHost(context, hostId) {
    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?
    ): AppWidgetHostView {
        return LauncherAppWidgetHostView(context)
    }
}

@Singleton
class AppWidgetHostManager @Inject constructor(
    @param:ApplicationContext private val appContext: Context
) {
    companion object {
        const val HOST_ID = 2048
        const val REQUEST_CONFIGURE_WIDGET = 4102
        const val REQUEST_RECONFIGURE_WIDGET = 4103
    }

    private val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    private val appWidgetHost = LauncherAppWidgetHost(appContext, HOST_ID)
    private val isListening = AtomicBoolean(false)

    private val previewCache = LruCache<String, ImageBitmap>(48)
    private val pkgIconCache = LruCache<String, ImageBitmap>(64)

    @Synchronized
    fun startListening() {
        if (isListening.compareAndSet(false, true)) {
            runCatching {
                appWidgetHost.startListening()
            }.onFailure {
                isListening.set(false)
            }
        }
    }

    @Synchronized
    fun stopListening() {
        if (isListening.compareAndSet(true, false)) {
            runCatching {
                appWidgetHost.stopListening()
            }
        }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        // Negative IDs belong to built-in native Wave widgets; only positive IDs belong to AppWidgetHost
        if (appWidgetId > 0 && appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
        }
    }

    suspend fun getInstalledProviders(): List<AvailableWidgetProvider> =
        withContext(Dispatchers.IO) {
            val pm = appContext.packageManager
            val density = appContext.resources.displayMetrics.density.coerceAtLeast(1f)
            val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())

            providers.mapNotNull { info ->
                val component = info.provider ?: return@mapNotNull null
                val appLabel = runCatching {
                    val appInfo = pm.getApplicationInfo(component.packageName, 0)
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrDefault(component.packageName)

                val widgetLabel = runCatching { info.loadLabel(pm) }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: component.shortClassName

                val description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { info.loadDescription(appContext)?.toString()?.trim() }
                        .getOrNull()
                        ?.takeIf { it.isNotEmpty() }
                } else null

                val minW = (info.minWidth / density).toInt().coerceAtLeast(72)
                val minH = (info.minHeight / density).toInt().coerceIn(64, 340)

                val cellsW = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
                    info.targetCellWidth
                } else {
                    ((minW + 30) / 70).coerceIn(1, 5)
                }
                val cellsH = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
                    info.targetCellHeight
                } else {
                    ((minH + 30) / 70).coerceIn(1, 5)
                }

                val reconfigurable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    info.configure != null &&
                        (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
                } else {
                    false
                }

                AvailableWidgetProvider(
                    providerFlatten = component.flattenToString(),
                    packageName = component.packageName,
                    appName = appLabel,
                    widgetLabel = widgetLabel,
                    description = description,
                    minWidthDp = minW,
                    minHeightDp = minH,
                    targetCellsWidth = cellsW,
                    targetCellsHeight = cellsH,
                    hasConfigureActivity = info.configure != null,
                    isReconfigurable = reconfigurable
                )
            }.sortedWith(
                compareBy<AvailableWidgetProvider> { it.appName.lowercase() }
                    .thenBy { it.widgetLabel.lowercase() }
            )
        }

    suspend fun loadWidgetPreviewBitmap(providerFlatten: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            synchronized(previewCache) { previewCache.get(providerFlatten) }?.let { return@withContext it }
            val info = findProviderInfo(providerFlatten) ?: return@withContext null
            val densityDpi = appContext.resources.displayMetrics.densityDpi

            val drawable = runCatching { info.loadPreviewImage(appContext, densityDpi) }.getOrNull()
                ?: return@withContext null

            val bmp = rasterizeDrawableScaled(drawable, maxWidthPx = 540, maxHeightPx = 320)?.asImageBitmap()
            if (bmp != null) {
                synchronized(previewCache) { previewCache.put(providerFlatten, bmp) }
            }
            bmp
        }

    suspend fun loadPackageIconBitmap(packageName: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            synchronized(pkgIconCache) { pkgIconCache.get(packageName) }?.let { return@withContext it }
            val drawable = runCatching { appContext.packageManager.getApplicationIcon(packageName) }
                .getOrNull() ?: return@withContext null
            val bmp = rasterizeDrawableScaled(drawable, maxWidthPx = 96, maxHeightPx = 96)?.asImageBitmap()
            if (bmp != null) {
                synchronized(pkgIconCache) { pkgIconCache.put(packageName, bmp) }
            }
            bmp
        }

    private fun rasterizeDrawableScaled(
        drawable: Drawable,
        maxWidthPx: Int,
        maxHeightPx: Int
    ): Bitmap? {
        return runCatching {
            val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 192
            val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 192
            val scale = minOf(
                maxWidthPx.toFloat() / intrinsicW.toFloat(),
                maxHeightPx.toFloat() / intrinsicH.toFloat(),
                1f
            )
            val targetW = (intrinsicW * scale).toInt().coerceAtLeast(24)
            val targetH = (intrinsicH * scale).toInt().coerceAtLeast(24)
            val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, targetW, targetH)
            drawable.draw(canvas)
            bitmap
        }.getOrNull()
    }

    fun findProviderInfo(providerFlatten: String): AppWidgetProviderInfo? {
        val target = ComponentName.unflattenFromString(providerFlatten) ?: return null
        return runCatching {
            appWidgetManager.installedProviders.firstOrNull { it.provider == target }
        }.getOrNull()
    }

    fun getBoundWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        if (appWidgetId <= 0) return null
        return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun tryBindWidget(appWidgetId: Int, providerFlatten: String): Boolean {
        val component = ComponentName.unflattenFromString(providerFlatten) ?: return false
        val info = findProviderInfo(providerFlatten)
        return runCatching {
            if (info != null) {
                appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.profile, component, null)
            } else {
                appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, component)
            }
        }.getOrDefault(false)
    }

    fun createBindPermissionIntent(appWidgetId: Int, providerFlatten: String): Intent? {
        val component = ComponentName.unflattenFromString(providerFlatten) ?: return null
        val info = findProviderInfo(providerFlatten)
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, component)
            if (info != null) {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            }
        }
    }

    fun needsConfiguration(appWidgetId: Int): Boolean {
        val info = getBoundWidgetInfo(appWidgetId) ?: return false
        if (info.configure == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val features = info.widgetFeatures
            val optional = (features and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0 &&
                (features and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
            if (optional) return false
        }
        return true
    }

    fun canReconfigureWidget(appWidgetId: Int): Boolean {
        if (appWidgetId <= 0 || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val info = getBoundWidgetInfo(appWidgetId) ?: return false
        return info.configure != null &&
            (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
    }

    fun startConfigureActivity(
        activity: Activity,
        appWidgetId: Int,
        isReconfigure: Boolean = false
    ): Boolean {
        return runCatching {
            val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                @Suppress("DEPRECATION")
                ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                    .toBundle()
            } else {
                null
            }
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                if (isReconfigure) REQUEST_RECONFIGURE_WIDGET else REQUEST_CONFIGURE_WIDGET,
                options
            )
            true
        }.getOrDefault(false)
    }

    fun createOrUpdateHostView(
        activityContext: Context,
        appWidgetId: Int,
        widthDp: Int,
        heightDp: Int
    ): AppWidgetHostView? {
        val info = getBoundWidgetInfo(appWidgetId) ?: return null
        return runCatching {
            val view = appWidgetHost.createView(activityContext, appWidgetId, info)
            view.setAppWidget(appWidgetId, info)
            updateWidgetOptions(appWidgetId, widthDp, heightDp)
            view
        }.getOrNull()
    }

    fun updateWidgetOptions(appWidgetId: Int, widthDp: Int, heightDp: Int) {
        if (appWidgetId <= 0) return
        runCatching {
            val options = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
            }
            appWidgetManager.updateAppWidgetOptions(appWidgetId, options)
        }
    }
}
