package com.minimalist.wavelauncher.data.system

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable
import androidx.core.content.res.ResourcesCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class InstalledIconPack(
    val packageName: String,
    val label: String
)

/**
 * Discovers installed 3rd-party Android Icon Packs and parses their res/xml/appfilter.xml
 * or assets/appfilter.xml to resolve custom component drawables.
 */
@Singleton
class IconPackManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    appCatalogManager: AppCatalogManager
) : ExternalIconResolver {

    private val parsedAppFilters = ConcurrentHashMap<String, Map<String, String>>()

    init {
        appCatalogManager.externalIconResolver = this
    }

    suspend fun getInstalledIconPacks(): List<InstalledIconPack> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.anddoes.launcher.THEME"
        )
        val packs = LinkedHashMap<String, InstalledIconPack>()
        for (action in actions) {
            val resolved = runCatching {
                pm.queryIntentActivities(Intent(action), 0)
            }.getOrDefault(emptyList())

            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || packs.containsKey(pkg)) continue
                val label = runCatching { info.loadLabel(pm).toString().trim() }
                    .getOrDefault(pkg)
                packs[pkg] = InstalledIconPack(packageName = pkg, label = label.ifBlank { pkg })
            }
        }
        packs.values.sortedBy { it.label.lowercase() }
    }

    override fun loadDrawableOrNull(
        iconPackPackage: String?,
        componentKey: String,
        customIconKey: String?
    ): Drawable? {
        // 1. Check per-app custom icon pack override ("pack:<pkg>:<drawableName>")
        if (!customIconKey.isNullOrBlank() && customIconKey.startsWith("pack:")) {
            val parts = customIconKey.split(':')
            if (parts.size == 3) {
                loadDrawableFromPackByName(parts[1], parts[2])?.let { return it }
            }
        }

        // 2. Check active global icon pack
        val packPkg = iconPackPackage?.takeIf { it.isNotBlank() } ?: return null
        val mapping = getOrParseAppFilter(packPkg)
        val drawableName = mapping[componentKey]
            ?: mapping.entries.firstOrNull { it.key.startsWith("${componentKey.substringBefore('/')}/") }?.value
            ?: return null

        return loadDrawableFromPackByName(packPkg, drawableName)
    }

    private fun loadDrawableFromPackByName(packPackage: String, drawableName: String): Drawable? {
        return runCatching {
            val packRes: Resources = context.packageManager.getResourcesForApplication(packPackage)
            val resId = packRes.getIdentifier(drawableName, "drawable", packPackage)
                .takeIf { it != 0 }
                ?: packRes.getIdentifier(drawableName, "mipmap", packPackage)
            if (resId != 0) {
                ResourcesCompat.getDrawable(packRes, resId, null)
            } else {
                null
            }
        }.getOrNull()
    }

    private fun getOrParseAppFilter(packPackage: String): Map<String, String> {
        parsedAppFilters[packPackage]?.let { return it }

        val parsed = HashMap<String, String>(512)
        runCatching {
            val packRes = context.packageManager.getResourcesForApplication(packPackage)
            val xmlId = packRes.getIdentifier("appfilter", "xml", packPackage)
            if (xmlId != 0) {
                val parser = packRes.getXml(xmlId)
                parseXmlStream(parser, parsed)
            } else {
                packRes.assets.open("appfilter.xml").use { inputStream ->
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(inputStream, "UTF-8")
                    parseXmlStream(parser, parsed)
                }
            }
        }

        parsedAppFilters[packPackage] = parsed
        return parsed
    }

    private fun parseXmlStream(parser: XmlPullParser, outMap: MutableMap<String, String>) {
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                val rawComponent = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!rawComponent.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    // Format: ComponentInfo{com.pkg/com.pkg.MainActivity}
                    val inside = rawComponent
                        .substringAfter('{', "")
                        .substringBefore('}', "")
                        .trim()
                    if (inside.contains('/')) {
                        outMap[inside] = drawable.trim()
                    }
                }
            }
            eventType = parser.next()
        }
    }
}
