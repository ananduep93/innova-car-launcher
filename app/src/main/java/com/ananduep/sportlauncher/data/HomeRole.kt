package com.ananduep.sportlauncher.data

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log

/** Is Sport Launcher the default Home app, and how to ask Android to make it so. */
object HomeRole {

    /**
     * Android's RoleManager exists only on Android 10 and newer. Many head units say "Android 11" in
     * Settings but run an older Android underneath, so never touch it without this check.
     */
    private fun roleManager(context: Context): RoleManager? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                context.getSystemService(RoleManager::class.java)
            } catch (_: Throwable) {
                null
            }
        } else null

    /** True if this app is the current Home app. */
    fun isDefaultHome(context: Context): Boolean {
        val rm = roleManager(context)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
            return try {
                rm.isRoleHeld(RoleManager.ROLE_HOME)
            } catch (t: Throwable) {
                resolvedHomePackage(context) == context.packageName
            }
        }
        return resolvedHomePackage(context) == context.packageName
    }

    /** The package Android currently opens for HOME (null if it would show a chooser). */
    fun resolvedHomePackage(context: Context): String? = try {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
            ?.takeIf { it != "android" } // "android" = the system chooser, no default set
    } catch (t: Throwable) {
        null
    }

    /**
     * Intent for Android's own "Set Sport Launcher as default home app?" dialog, or null if this
     * device does not offer the Home role (then use [homeSettingsIntents]).
     */
    fun requestRoleIntent(context: Context): Intent? {
        val rm = roleManager(context) ?: return null
        return try {
            if (rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
            } else null
        } catch (t: Throwable) {
            Log.w("HomeRole", "createRequestRoleIntent failed", t)
            null
        }
    }

    /**
     * The car's own home screen (the stock launcher): another app that answers HOME. System apps
     * come first; Android's "FallbackHome" (in Settings) is never picked.
     */
    fun stockHome(context: Context): ComponentName? = try {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        context.packageManager.queryIntentActivities(intent, 0)
            .map { it.activityInfo }
            .filter { it.packageName != context.packageName && it.packageName !in NOT_A_HOME_SCREEN }
            .sortedByDescending { (it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 }
            .firstOrNull()
            ?.let { ComponentName(it.packageName, it.name) }
    } catch (t: Throwable) {
        Log.w("HomeRole", "stockHome lookup failed", t)
        null
    }

    /**
     * "Car home" button: opens the car's original home screen right now. Sport Launcher stays the
     * Home app, so HOME brings it back. If the stock launcher can't be found or opened, opens
     * Android's Home app setting instead.
     */
    fun openStockHome(context: Context) {
        val stock = stockHome(context)
        if (stock != null) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_HOME)
                        .setComponent(stock)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                context.toast("Original home screen. Press HOME for Sport Launcher")
                return
            } catch (t: Throwable) {
                Log.w("HomeRole", "Could not open $stock", t)
            }
        }
        context.toast("Pick the car's original Launcher here")
        openHomeSettings(context)
    }

    private val NOT_A_HOME_SCREEN = setOf("android", "com.android.settings", "com.android.tv.settings")

    /** Settings screens to try, in order, when the role dialog is not available or was refused. */
    fun homeSettingsIntents(): List<Intent> = listOf(
        Intent(Settings.ACTION_HOME_SETTINGS),
        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
    ).onEach { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

    /** Opens the first Home settings screen that exists on this device. */
    fun openHomeSettings(context: Context) {
        for (intent in homeSettingsIntents()) {
            try {
                context.startActivity(intent)
                return
            } catch (_: Throwable) {
                // Try the next one.
            }
        }
        context.toast("Settings could not be opened on this unit")
    }

    /**
     * One line for Settings that explains what Android thinks, to diagnose "not in the Home app list".
     */
    fun diagnostics(context: Context): String {
        val pm = context.packageManager
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val qualifies = try {
            pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                .any { it.activityInfo.packageName == context.packageName }
        } catch (_: Throwable) {
            false
        }
        val rm = roleManager(context)
        val roleAvailable = runCatching { rm?.isRoleAvailable(RoleManager.ROLE_HOME) == true }.getOrDefault(false)
        val current = resolvedHomePackage(context) ?: "none (chooser)"
        return "Home check: qualifies=${if (qualifies) "yes" else "NO"}, " +
            "role available=${if (roleAvailable) "yes" else "no"}, " +
            "default=${if (isDefaultHome(context)) "Sport Launcher" else current}"
    }
}
