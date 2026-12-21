package com.ananduep.sportlauncher.ui.screens

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import com.ananduep.sportlauncher.LauncherViewModel
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.Screen
import com.ananduep.sportlauncher.data.HomeRole
import com.ananduep.sportlauncher.data.startSafely
import com.ananduep.sportlauncher.ui.theme.AllThemes
import com.ananduep.sportlauncher.ui.theme.AppTheme

/** Wi-Fi on? null when the unit doesn't say. Needs only ACCESS_WIFI_STATE (no prompt). */
private fun wifiOn(context: Context): Boolean? = runCatching {
    context.applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled
}.getOrNull()

/** Bluetooth on? null when unknown (Android 12+ may need a permission we don't ask for). */
private fun bluetoothOn(context: Context): Boolean? = runCatching {
    context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled
}.getOrNull()

private fun Context.openPage(action: String, fallback: String = Settings.ACTION_SETTINGS) {
    val first = runCatching { startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    if (!first) startSafely(Intent(fallback), failMessage = "Could not open the car's settings")
}

/**
 * The rows of the car settings screen. Each one opens the car's own page (a launcher can't switch
 * Wi-Fi or Bluetooth itself on Android 10 and newer) or a screen of this launcher.
 */
fun carSettingsSections(
    context: Context,
    vm: LauncherViewModel,
    theme: AppTheme,
    locationOn: Boolean,
    openTile: (String) -> Boolean,
    onPickTopBarLogo: () -> Unit = {},
): List<SettingsSection> {
    val wifi = wifiOn(context)
    val bt = bluetoothOn(context)
    fun onOff(on: Boolean?) = when (on) { true -> "On"; false -> "Off"; null -> "Tap to open" }
    val nextTheme = AllThemes[(AllThemes.indexOf(theme) + 1).mod(AllThemes.size)]
    return listOf(
        SettingsSection(
            "General", R.drawable.ic_tile_settings,
            listOf(
                SettingsRowItem("Wi-Fi", onOff(wifi), R.drawable.ic_wifi, wifi) {
                    context.openPage(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS,
                        Settings.ACTION_WIFI_SETTINGS,
                    )
                },
                SettingsRowItem("Bluetooth", onOff(bt), R.drawable.ic_tile_bluetooth, bt) {
                    context.openPage(Settings.ACTION_BLUETOOTH_SETTINGS)
                },
                SettingsRowItem("Display", "Brightness and screen", R.drawable.ic_tile_video) {
                    context.openPage(Settings.ACTION_DISPLAY_SETTINGS)
                },
                SettingsRowItem("Logo", "Toyota emblem at the top left, or another picture", R.drawable.ic_tile_home) { onPickTopBarLogo() },
                SettingsRowItem("Look", "${theme.name} (tap for ${nextTheme.name})", R.drawable.ic_tile_star) {
                    vm.setTheme(nextTheme)
                },
            ),
        ),
        SettingsSection(
            "Audio", R.drawable.ic_tile_sound,
            listOf(
                SettingsRowItem("Equalizer", "Bass, treble and presets", R.drawable.ic_tile_sound) { vm.show(Screen.Sound) },
                SettingsRowItem("Audio sources", "FM, USB, Bluetooth, AUX and music apps", R.drawable.ic_tile_music) { vm.show(Screen.Audio) },
                SettingsRowItem("Car sound settings", "The car's own sound app", R.drawable.ic_volume_up) {
                    if (!openTile("sound")) context.openPage(Settings.ACTION_SOUND_SETTINGS)
                },
                SettingsRowItem("Android sound", "Volumes and tones", R.drawable.ic_volume_down) {
                    context.openPage(Settings.ACTION_SOUND_SETTINGS)
                },
            ),
        ),
        SettingsSection(
            "Navigation", R.drawable.ic_tile_navigation,
            listOf(
                SettingsRowItem("Location", if (locationOn) "On" else "Off", R.drawable.ic_satellite, locationOn) {
                    context.openPage(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                },
                SettingsRowItem("Maps app", "Open the navigation app", R.drawable.ic_nav_arrow) { openTile("navigation") },
            ),
        ),
        SettingsSection(
            "Apps", R.drawable.ic_apps,
            listOf(
                SettingsRowItem("All apps", "Every app on the unit", R.drawable.ic_apps) { vm.show(Screen.AllApps) },
                SettingsRowItem("Car's original home", "Open the home screen the car came with", R.drawable.ic_tile_home) { HomeRole.openStockHome(context) },
                SettingsRowItem("Home app", "Choose which home screen starts", R.drawable.ic_tile_home) { HomeRole.openHomeSettings(context) },
            ),
        ),
        SettingsSection(
            "About", R.drawable.ic_launcher_foreground,
            listOf(
                SettingsRowItem("Launcher settings", "Shortcuts, gauge, updates (when parked)", R.drawable.ic_edit) { vm.show(Screen.Settings) },
                SettingsRowItem("Android settings", "All of the unit's settings", R.drawable.ic_tile_settings) {
                    context.openPage(Settings.ACTION_SETTINGS)
                },
            ),
        ),
    )
}
