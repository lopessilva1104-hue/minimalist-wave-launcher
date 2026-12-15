package com.minimalist.wavelauncher.data.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.minimalist.wavelauncher.domain.model.AdaptiveIconShape
import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.AppShortcutItem
import com.minimalist.wavelauncher.domain.model.IconStyleMode
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class RawLauncherApp(
    val componentKey: String,
    val packageName: String,
    val className: String,
    val userSerial: Long,
    val userHandle: UserHandle,
    val isWorkProfile: Boolean,
    val systemLabel: String,
    val category: AnyconCategory
)

interface ExternalIconResolver {
    fun loadDrawableOrNull(
        iconPackPackage: String?,
        componentKey: String,
        customIconKey: String?
    ): Drawable?
}

@Singleton
class AppCatalogManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager

    private val _installedApps = MutableStateFlow<List<RawLauncherApp>>(emptyList())
    val installedApps: StateFlow<List<RawLauncherApp>> = _installedApps.asStateFlow()

    @Volatile
    var externalIconResolver: ExternalIconResolver? = null

    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSizeKb = (maxMemoryKb / 8).coerceAtLeast(8 * 1024)

    private val iconCache = object : LruCache<String, ImageBitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
        }
    }

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            invalidateIconCache()
            refreshInstalledApps()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            refreshInstalledApps()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            invalidateIconCache()
            refreshInstalledApps()
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) {
            refreshInstalledApps()
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) {
            refreshInstalledApps()
        }

        override fun onShortcutsChanged(
            packageName: String,
            shortcuts: MutableList<ShortcutInfo>,
            user: UserHandle
        ) {
            // Shortcuts are fetched dynamically on demand with latest state
        }
    }

    init {
        runCatching {
            launcherApps.registerCallback(launcherCallback, Handler(Looper.getMainLooper()))
        }
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        scope.launch {
            val loaded = queryAllLauncherActivities()
            _installedApps.value = loaded
        }
    }

    private fun queryAllLauncherActivities(): List<RawLauncherApp> {
        val myPackage = context.packageName
        val primaryHandle = Process.myUserHandle()
        val primarySerial = runCatching { userManager.getSerialNumberForUser(primaryHandle) }.getOrDefault(0L)
        val profiles = runCatching { userManager.userProfiles }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(primaryHandle)

        val result = ArrayList<RawLauncherApp>(128)
        for (profile in profiles) {
            val serial = runCatching { userManager.getSerialNumberForUser(profile) }.getOrDefault(primarySerial)
            val isWorkOrClone = (profile != primaryHandle && serial != primarySerial)
            val activities: List<LauncherActivityInfo> = runCatching {
                launcherApps.getActivityList(null, profile)
            }.getOrDefault(emptyList())

            for (info in activities) {
                val component = info.componentName ?: continue
                if (component.packageName == myPackage && !isWorkOrClone) continue
                val baseKey = "${component.packageName}/${component.className}"
                val qualifiedKey = if (isWorkOrClone) "${baseKey}#u$serial" else baseKey
                val label = info.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: component.packageName
                val category = AnyconCatalog.inferCategory(component.packageName, info.applicationInfo)
                result.add(
                    RawLauncherApp(
                        componentKey = qualifiedKey,
                        packageName = component.packageName,
                        className = component.className,
                        userSerial = serial,
                        userHandle = profile,
                        isWorkProfile = isWorkOrClone,
                        systemLabel = label,
                        category = category
                    )
                )
            }
        }
        return result.distinctBy { it.componentKey }
    }

    fun invalidateIconCache() {
        synchronized(iconCache) {
            iconCache.evictAll()
        }
    }

    private fun buildCacheKey(app: AppItem, settings: LauncherSettings): String {
        val pack = if (settings.iconStyleMode == IconStyleMode.ICON_PACK) {
            settings.selectedIconPackPackage.orEmpty()
        } else {
            "sys"
        }
        return "${app.componentKey}|${app.userSerial}|$pack|${app.customIconKey.orEmpty()}|${settings.adaptiveIconShape.name}|${settings.iconSizeDp}"
    }

    fun getCachedIcon(app: AppItem, settings: LauncherSettings): ImageBitmap? {
        val key = buildCacheKey(app, settings)
        return synchronized(iconCache) { iconCache.get(key) }
    }

    suspend fun loadIcon(app: AppItem, settings: LauncherSettings): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val key = buildCacheKey(app, settings)
            synchronized(iconCache) { iconCache.get(key) }?.let { return@withContext it }

            val density = context.resources.displayMetrics.density
            val targetPx = (settings.iconSizeDp * density * 1.5f).toInt().coerceIn(72, 256)

            val rawComponentForIconPack = app.componentKey.substringBefore("#u")
            val customOrPackDrawable = externalIconResolver?.loadDrawableOrNull(
                iconPackPackage = if (settings.iconStyleMode == IconStyleMode.ICON_PACK) {
                    settings.selectedIconPackPackage
                } else {
                    null
                },
                componentKey = rawComponentForIconPack,
                customIconKey = app.customIconKey
            )

            val drawable = customOrPackDrawable ?: loadSystemActivityDrawable(app)
                ?: return@withContext null

            val bitmap = rasterizeWithShape(drawable, targetPx, settings.adaptiveIconShape)
                .asImageBitmap()
            synchronized(iconCache) {
                iconCache.put(key, bitmap)
            }
            bitmap
        }

    private fun loadSystemActivityDrawable(app: AppItem): Drawable? {
        val handle = resolveUserHandle(app.userSerial)
        val densityDpi = context.resources.displayMetrics.densityDpi
        val activityInfo = runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(app.packageName, app.className)
            }
            launcherApps.resolveActivity(intent, handle)
        }.getOrNull()

        if (activityInfo != null) {
            runCatching { activityInfo.getBadgedIcon(densityDpi) }.getOrNull()?.let { return it }
        }
        return runCatching {
            context.packageManager.getApplicationIcon(app.packageName)
        }.getOrNull()
    }

    private fun rasterizeWithShape(
        drawable: Drawable,
        sizePx: Int,
        shape: AdaptiveIconShape
    ): Bitmap {
        val raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val rawCanvas = Canvas(raw)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(rawCanvas)

        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val path = buildShapePath(rect, shape)

        canvas.drawPath(path, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(raw, 0f, 0f, paint)
        raw.recycle()
        return output
    }

    private fun buildShapePath(rect: RectF, shape: AdaptiveIconShape): Path {
        val path = Path()
        val w = rect.width()
        when (shape) {
            AdaptiveIconShape.CIRCLE -> {
                path.addOval(rect, Path.Direction.CW)
            }
            AdaptiveIconShape.ROUNDED_SQUARE -> {
                val r = w * 0.22f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            AdaptiveIconShape.SQUIRCLE -> {
                val r = w * 0.34f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            AdaptiveIconShape.TEARDROP -> {
                val rLarge = w * 0.48f
                val rSmall = w * 0.14f
                val radii = floatArrayOf(
                    rLarge, rLarge,
                    rLarge, rLarge,
                    rSmall, rSmall,
                    rLarge, rLarge
                )
                path.addRoundRect(rect, radii, Path.Direction.CW)
            }
        }
        return path
    }

    suspend fun getShortcutsForApp(app: AppItem): List<AppShortcutItem> =
        withContext(Dispatchers.IO) {
            if (!runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)) {
                return@withContext emptyList()
            }
            val handle = resolveUserHandle(app.userSerial)
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(app.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            val infos = runCatching { launcherApps.getShortcuts(query, handle) }
                .getOrNull()
                .orEmpty()

            infos
                .filter { it.isEnabled }
                .sortedWith(compareByDescending<ShortcutInfo> { it.isDynamic }.thenBy { it.rank })
                .take(6)
                .map { info ->
                    val shortLbl = info.shortLabel?.toString().orEmpty()
                    val longLbl = info.longLabel?.toString()?.takeIf { it.isNotBlank() } ?: shortLbl
                    AppShortcutItem(
                        id = info.id,
                        packageName = info.`package`,
                        componentKey = app.componentKey,
                        appLabel = app.displayName,
                        shortLabel = shortLbl.ifBlank { longLbl },
                        longLabel = longLbl.ifBlank { shortLbl },
                        userSerial = app.userSerial,
                        isDynamic = info.isDynamic,
                        rank = info.rank
                    )
                }
        }

    fun launchApp(
        app: AppItem,
        sourceBounds: Rect? = null,
        launchOptions: Bundle? = null
    ): Boolean {
        val handle = resolveUserHandle(app.userSerial)
        val component = ComponentName(app.packageName, app.className)
        return runCatching {
            launcherApps.startMainActivity(component, handle, sourceBounds, launchOptions)
            true
        }.getOrElse {
            if (app.isWorkProfile) return@getOrElse false
            runCatching {
                val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)
                    ?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        sourceBounds?.let { setSourceBounds(it) }
                    }
                if (fallback != null) {
                    context.startActivity(fallback, launchOptions)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem): Boolean {
        if (!runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)) {
            return false
        }
        val handle = resolveUserHandle(shortcut.userSerial)
        return runCatching {
            launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, handle)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(app: AppItem) {
        val handle = resolveUserHandle(app.userSerial)
        val component = ComponentName(app.packageName, app.className)
        runCatching {
            launcherApps.startAppDetailsActivity(component, handle, null, null)
        }.onFailure {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun requestUninstall(app: AppItem) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", app.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun resolveUserHandle(serial: Long): UserHandle {
        return runCatching { userManager.getUserForSerialNumber(serial) }.getOrNull()
            ?: Process.myUserHandle()
    }
}
