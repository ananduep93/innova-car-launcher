package com.ananduep.sportlauncher.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.ananduep.sportlauncher.data.toast
import java.io.File

/**
 * Hands a downloaded APK to Android's PackageInstaller. Android 11 shows its own "Update this app?"
 * screen; Android 12+ can install without it. Android only accepts an APK signed with the same key.
 */
object UpdateInstaller {
    private const val TAG = "UpdateInstaller"
    const val ACTION_INSTALL_STATUS = "com.ananduep.sportlauncher.INSTALL_STATUS"

    /** Whether the user has allowed this app to install updates ("Install unknown apps"). */
    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Opens the "Install unknown apps" switch for this app. */
    fun openInstallPermissionSettings(context: Context) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (t: Throwable) {
            context.toast("Allow \"Install unknown apps\" for Sport Launcher in Android Settings")
        }
    }

    /** Starts the install. Returns false (with a toast) if it could not be started. */
    fun install(context: Context, apk: File): Boolean {
        val installer = context.packageManager.packageInstaller
        // An earlier attempt whose Update screen was closed leaves its session open: drop it first.
        runCatching { installer.mySessions.forEach { installer.abandonSession(it.sessionId) } }
        var sessionId = -1
        return try {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apk.length())
                // Android 12+: an app updating itself, with "Install unknown apps" allowed, may install
                // without the confirm screen. Android still shows it if it decides it must.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }
            sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                apk.inputStream().use { input ->
                    session.openWrite("update.apk", 0, apk.length()).use { out ->
                        input.copyTo(out, 64 * 1024)
                        session.fsync(out)
                    }
                }
                val statusIntent = Intent(context, InstallResultReceiver::class.java).setAction(ACTION_INSTALL_STATUS)
                val pending = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    statusIntent,
                    // Android 12+ requires saying mutable or not; the installer fills in the result extras.
                    PendingIntent.FLAG_UPDATE_CURRENT or
                        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0),
                )
                session.commit(pending.intentSender)
            }
            true
        } catch (t: Throwable) {
            Log.w(TAG, "install failed", t)
            if (sessionId >= 0) runCatching { installer.abandonSession(sessionId) }
            context.toast("Could not start the update")
            false
        }
    }
}

/** Receives PackageInstaller results: shows Android's confirm screen, or explains a failure. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirm != null) {
                    try {
                        context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (t: Throwable) {
                        context.toast("Could not show the update screen")
                    }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> context.toast("Sport Launcher updated")
            PackageInstaller.STATUS_FAILURE_ABORTED -> notDone(context, "Update cancelled. Tap Install update to try again.")
            PackageInstaller.STATUS_FAILURE_CONFLICT,
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE,
            -> notDone(context, "Update refused: it is signed with a different key. Uninstall this build first.")
            PackageInstaller.STATUS_FAILURE_STORAGE -> notDone(context, "Update failed: not enough storage.")
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                Log.w("InstallResultReceiver", "status $status: $msg")
                notDone(context, "Update failed. Tap Install update to try again.")
            }
        }
    }

    private fun notDone(context: Context, message: String) {
        context.toast(message)
        (context.applicationContext as? android.app.Application)?.let { UpdateManager.get(it).onInstallNotDone(message) }
    }
}
