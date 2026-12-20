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
    /** ApplicationInfo.category (audio, video, image...), or -1 when the app declares none. */
    val category: Int = -1,
) {
    val key: String get() = "$packageName/$activityName"
}

/** Raw entry without an icon, cheap to build. */
private data class RawApp(val label: String, val packageName: String, val activityName: String, val category: Int = -1)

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
                        category = it.activityInfo.applicationInfo?.category ?: -1,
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
                AppEntry(raw.label, raw.packageName, raw.activityName, icon, raw.category)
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

    /** Every launchable app except ours, without icons. Cheap enough to call on a tap. */
    fun launchableRefs(): List<AppRef> =
        queryLaunchable().map { AppRef(it.packageName, it.activityName, it.label) }

    /**
     * Finds the stock head-unit apps by label (PLAN.md section 5), case-insensitive, exact match after
     * trimming. Returns lower-case label -> app. Call off the main thread.
     */
    fun discover(): Map<String, AppRef> {
        val apps = launchableRefs()
        return Discovery.allLabels.mapNotNull { wanted ->
            apps.firstOrNull { it.label.trim().equals(wanted.trim(), ignoreCase = true) }
                ?.let { wanted.lowercase() to it }
        }.toMap()
    }

    /** True if [packageName]/[activityName] can still be launched. */
    private fun isLaunchable(packageName: String, activityName: String): Boolean = try {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(packageName, activityName))
        pm.queryIntentActivities(intent, 0).isNotEmpty()
    } catch (_: Throwable) {
        false
    }

    private fun packageLaunchIntent(pkg: String): Intent? = try {
        pm.getLaunchIntentForPackage(pkg)
    } catch (t: Throwable) {
        Log.w(TAG, "getLaunchIntentForPackage($pkg) failed", t)
        null
    }

    /**
     * Finds what a tile should open, or null if nothing matches. Order:
     * 1. the app picked in Edit shortcuts, 2. the default package (only Google Maps has one),
     * 3. the app saved by discovery for each fallback label, 4. a fresh label search.
     */
    fun resolveTile(tile: TileConfig, discovered: Map<String, AppRef>): Intent? {
        tile.packageName?.let { pkg ->
            val act = tile.activityName
            if (act != null && isLaunchable(pkg, act)) return launchIntentFor(pkg, act)
            packageLaunchIntent(pkg)?.let { return it }
        }
        for (wanted in tile.fallbackLabelMatches) {
            val saved = discovered[wanted.lowercase()] ?: continue
            if (isLaunchable(saved.packageName, saved.activityName)) {
                return launchIntentFor(saved.packageName, saved.activityName)
            }
        }
        if (tile.fallbackLabelMatches.isEmpty()) return null
        val apps = launchableRefs()
        // Respect the order of fallbackLabelMatches: "BT Phone" wins over "Phone".
        for (wanted in tile.fallbackLabelMatches) {
            val hit = apps.firstOrNull { it.label.trim().equals(wanted.trim(), ignoreCase = true) }
            if (hit != null) return launchIntentFor(hit.packageName, hit.activityName)
        }
        return null
    }

    /** Label of the app a tile opens now, for the Edit shortcuts screen ("Not found" if none). */
    fun describeTarget(tile: TileConfig, discovered: Map<String, AppRef>): String? {
        val intent = resolveTile(tile, discovered) ?: return null
        val cn = intent.component ?: intent.resolveActivity(pm) ?: return intent.`package`
        return try {
            pm.getActivityInfo(cn, 0).loadLabel(pm).toString()
        } catch (_: Throwable) {
            cn.packageName
        }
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
