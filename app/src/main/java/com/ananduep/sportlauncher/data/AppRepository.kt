package com.ananduep.sportlauncher.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** One launchable activity, as the All apps screen shows it. */
data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: ImageBitmap?,
) {
    val key: String get() = "$packageName/$activityName"
}

/** Raw entry without an icon, cheap to build. */
private data class RawApp(val label: String, val packageName: String, val activityName: String)

class AppRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager
    private val ownPackage: String = context.packageName

    private fun queryLaunchable(): List<RawApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return try {
            pm.queryIntentActivities(intent, 0)
                .asSequence()
                .filter { it.activityInfo.packageName != ownPackage }
                .map {
                    RawApp(
                        label = it.loadLabel(pm).toString().trim().orEmpty().ifEmpty { it.activityInfo.packageName },
                        packageName = it.activityInfo.packageName,
                        activityName = it.activityInfo.name,
                    )
                }
                .distinctBy { "${it.packageName}/${it.activityName}" }
                .toList()
        } catch (t: Throwable) {
            Log.w(TAG, "queryIntentActivities failed", t)
            emptyList()
        }
    }

    /**
     * Lists every launchable app except ours, sorted by label. Call off the main thread.
     * Icons already in [iconCache] are reused; new ones are loaded and added to it.
     */
    fun loadApps(iconCache: MutableMap<String, ImageBitmap>, iconSizePx: Int): List<AppEntry> {
        return queryLaunchable()
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            .map { raw ->
                val key = "${raw.packageName}/${raw.activityName}"
                val icon = iconCache[key] ?: loadIcon(raw, iconSizePx)?.also { iconCache[key] = it }
                AppEntry(raw.label, raw.packageName, raw.activityName, icon)
            }
    }

    private fun loadIcon(raw: RawApp, sizePx: Int): ImageBitmap? = try {
        pm.getActivityIcon(ComponentName(raw.packageName, raw.activityName))
            .toBitmap(sizePx, sizePx)
            .asImageBitmap()
    } catch (t: Throwable) {
        Log.w(TAG, "icon load failed for ${raw.packageName}", t)
        null
    }

    /**
     * Finds what a tile should open: the configured package if installed, else the first
     * launchable app whose label equals one of the fallback labels (case-insensitive).
     */
    fun resolveTile(tile: TileConfig, knownApps: List<AppEntry>): Intent? {
        tile.packageName?.let { pkg ->
            try {
                pm.getLaunchIntentForPackage(pkg)?.let { return it }
            } catch (t: Throwable) {
                Log.w(TAG, "getLaunchIntentForPackage($pkg) failed", t)
            }
        }
        if (tile.fallbackLabelMatches.isEmpty()) return null

        val candidates: List<Triple<String, String, String>> =
            if (knownApps.isNotEmpty()) knownApps.map { Triple(it.label, it.packageName, it.activityName) }
            else queryLaunchable().map { Triple(it.label, it.packageName, it.activityName) }

        // Respect the order of fallbackLabelMatches: "BT Phone" wins over "Phone".
        for (wanted in tile.fallbackLabelMatches) {
            val hit = candidates.firstOrNull { it.first.equals(wanted.trim(), ignoreCase = true) }
            if (hit != null) return launchIntentFor(hit.second, hit.third)
        }
        return null
    }

    companion object {
        private const val TAG = "AppRepository"

        fun launchIntentFor(packageName: String, activityName: String): Intent =
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(packageName, activityName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
}

/** Starts [intent] and never throws. Shows [failMessage] if it cannot be opened. */
fun Context.startSafely(intent: Intent?, failMessage: String = "Could not open the app"): Boolean {
    if (intent == null) {
        toast(failMessage)
        return false
    }
    return try {
        if (intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK == 0) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        toast(failMessage)
        false
    } catch (e: SecurityException) {
        toast("Not allowed to open this app")
        false
    } catch (t: Throwable) {
        Log.w("startSafely", "launch failed", t)
        toast(failMessage)
        false
    }
}

fun Context.toast(message: String) {
    try {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    } catch (_: Throwable) {
        // Never crash for a toast.
    }
}
