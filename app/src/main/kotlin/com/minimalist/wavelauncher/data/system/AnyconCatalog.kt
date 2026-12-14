package com.minimalist.wavelauncher.data.system

import android.content.pm.ApplicationInfo
import com.minimalist.wavelauncher.domain.model.AnyconCategory

object AnyconCatalog {

    fun inferCategory(packageName: String, appInfo: ApplicationInfo?): AnyconCategory {
        val pkg = packageName.lowercase()

        when {
            pkg.contains("whatsapp") || pkg.contains("telegram") || pkg.contains("messaging") ||
                pkg.contains("mms") || pkg.contains("sms") || pkg.contains("dialer") ||
                pkg.contains("phone") || pkg.contains("contacts") || pkg.contains("discord") ||
                pkg.contains("signal") || pkg.contains("slack") || pkg.contains("gmail") ||
                pkg.contains("mail") || pkg.contains("outlook") -> return AnyconCategory.COMMUNICATION

            pkg.contains("instagram") || pkg.contains("twitter") || pkg.contains("tiktok") ||
                pkg.contains("facebook") || pkg.contains("reddit") || pkg.contains("threads") ||
                pkg.contains("linkedin") || pkg.contains("bluesky") -> return AnyconCategory.SOCIAL

            pkg.contains("spotify") || pkg.contains("music") || pkg.contains("deezer") ||
                pkg.contains("soundcloud") || pkg.contains("podcast") || pkg.contains("audible") ||
                pkg.contains("tidal") || pkg.contains("shazam") -> return AnyconCategory.MUSIC_AUDIO

            pkg.contains("camera") || pkg.contains("photos") || pkg.contains("gallery") ||
                pkg.contains("lightroom") || pkg.contains("snapseed") -> return AnyconCategory.CAMERA_PHOTO

            pkg.contains("youtube") || pkg.contains("netflix") || pkg.contains("plex") ||
                pkg.contains("primevideo") || pkg.contains("disney") || pkg.contains("twitch") ||
                pkg.contains("vlc") || pkg.contains("video") -> return AnyconCategory.VIDEO_MEDIA

            pkg.contains("bank") || pkg.contains("nubank") || pkg.contains("nu.production") ||
                pkg.contains("inter") || pkg.contains("itau") || pkg.contains("bradesco") ||
                pkg.contains("santander") || pkg.contains("picpay") || pkg.contains("mercadopago") ||
                pkg.contains("wallet") || pkg.contains("pay") || pkg.contains("finance") ||
                pkg.contains("binance") -> return AnyconCategory.FINANCE

            pkg.contains("chrome") || pkg.contains("firefox") || pkg.contains("brave") ||
                pkg.contains("browser") || pkg.contains("opera") || pkg.contains("duckduckgo") ||
                pkg.contains("edge") -> return AnyconCategory.BROWSER

            pkg.contains("calendar") || pkg.contains("deskclock") || pkg.contains("clock") ||
                pkg.contains("alarm") -> return AnyconCategory.CALENDAR_TIME

            pkg.contains("maps") || pkg.contains("waze") || pkg.contains("uber") ||
                pkg.contains("99") || pkg.contains("Booking") || pkg.contains("airbnb") ||
                pkg.contains("navigation") -> return AnyconCategory.MAPS_TRAVEL

            pkg.contains("docs") || pkg.contains("sheets") || pkg.contains("notion") ||
                pkg.contains("obsidian") || pkg.contains("keep") || pkg.contains("notes") ||
                pkg.contains("todo") || pkg.contains("drive") || pkg.contains("files") ||
                pkg.contains("calculator") -> return AnyconCategory.PRODUCTIVITY

            pkg.contains("amazon") || pkg.contains("mercadolivre") || pkg.contains("shopee") ||
                pkg.contains("aliexpress") || pkg.contains("ifood") || pkg.contains("magalu") -> return AnyconCategory.SHOPPING

            pkg.contains("settings") || pkg.contains("vending") || pkg.contains("terminal") ||
                pkg.contains("authenticator") || pkg.contains("bitwarden") -> return AnyconCategory.SETTINGS_TOOLS

            pkg.contains("health") || pkg.contains("fitness") || pkg.contains("strava") ||
                pkg.contains("garmin") -> return AnyconCategory.HEALTH
        }

        return when (appInfo?.category) {
            ApplicationInfo.CATEGORY_GAME -> AnyconCategory.GAMING
            ApplicationInfo.CATEGORY_AUDIO -> AnyconCategory.MUSIC_AUDIO
            ApplicationInfo.CATEGORY_VIDEO -> AnyconCategory.VIDEO_MEDIA
            ApplicationInfo.CATEGORY_IMAGE -> AnyconCategory.CAMERA_PHOTO
            ApplicationInfo.CATEGORY_SOCIAL -> AnyconCategory.SOCIAL
            ApplicationInfo.CATEGORY_MAPS -> AnyconCategory.MAPS_TRAVEL
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> AnyconCategory.PRODUCTIVITY
            else -> AnyconCategory.GENERIC_APP
        }
    }
}
