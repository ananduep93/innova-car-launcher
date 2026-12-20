package com.ananduep.sportlauncher.data

import android.content.pm.ApplicationInfo

/** The tabs at the top of All apps (PLAN.md 4.4, phase 5). */
enum class AppTab(val title: String) {
    CAR("Car"),
    MEDIA("Media"),
    ALL("All"),
}

/**
 * Sorts apps into the All apps tabs. Stock head-unit apps are matched by label (their package names
 * differ between firmwares); well-known media apps by package; anything else by the category the app
 * declares. An app can be in Car or Media, and every app is in All.
 */
object AppGroups {
    private val carLabels = setOf(
        "radio", "bt music", "bt phone", "dsp", "carplay", "360 panorama pro", "360 panorama", "aux", "swc",
        "settings", "androidauto", "android auto", "huawei hicar", "hicar", "car", "phonelink", "zlink",
    )
    private val mediaLabels = setOf(
        "music", "video", "youtube", "youtube music", "gallery", "usb video", "spotify", "jiosaavn", "gaana",
        "wynk music", "amazon music", "podcasts", "vlc",
    )
    private val mediaPackages = setOf(
        "com.spotify.music",
        "com.google.android.youtube",
        "com.google.android.apps.youtube.music",
        "com.google.android.apps.photos",
        "com.jio.media.jiobeats",
        "com.gaana",
        "com.bsbportal.music",
        "com.amazon.mp3",
        "org.videolan.vlc",
    )

    fun isCar(app: AppEntry): Boolean = app.label.trim().lowercase() in carLabels

    fun isMedia(app: AppEntry): Boolean {
        if (isCar(app)) return false
        if (app.label.trim().lowercase() in mediaLabels || app.packageName in mediaPackages) return true
        return app.category == ApplicationInfo.CATEGORY_AUDIO ||
            app.category == ApplicationInfo.CATEGORY_VIDEO ||
            app.category == ApplicationInfo.CATEGORY_IMAGE
    }

    fun filter(apps: List<AppEntry>, tab: AppTab): List<AppEntry> = when (tab) {
        AppTab.CAR -> apps.filter(::isCar)
        AppTab.MEDIA -> apps.filter(::isMedia)
        AppTab.ALL -> apps
    }
}
