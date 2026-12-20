package com.ananduep.sportlauncher

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * Opens the real launcher on an emulator, goes through every screen, taps the dock and the main
 * buttons, and saves a screenshot of each step (pulled by CI from the app's files folder). Any crash
 * fails the test it happens in.
 */
@RunWith(AndroidJUnit4::class)
class ScreensUiTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val vm: LauncherViewModel
        get() = ViewModelProvider(compose.activity)[LauncherViewModel::class.java]

    private fun ui(block: () -> Unit) {
        compose.runOnUiThread(block)
        compose.waitForIdle()
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        Thread.sleep(800)
        val bitmap: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = File(compose.activity.getExternalFilesDir(null), "shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tapText(text: String, substring: Boolean = false) {
        compose.onAllNodesWithText(text, substring = substring).onFirst().performClick()
        compose.waitForIdle()
    }

    private fun tapDescription(text: String) {
        compose.onAllNodesWithContentDescription(text).onFirst().performClick()
        compose.waitForIdle()
    }

    private fun closePrompts() = ui {
        vm.dismissHomePrompt()
        vm.markLocationPromptDone()
        vm.setMediaPrompt(false)
    }

    private fun open(screen: Screen) {
        closePrompts()
        ui { vm.show(screen) }
        assertEquals(screen, vm.screen.value)
    }

    @Before
    fun settle() {
        compose.waitForIdle()
        Thread.sleep(1500)
    }

    @Test
    fun a_homeFirstStart() {
        shot("01-home-first-start")
        closePrompts()
        shot("02-home")
        tapDescription("Volume up")
        tapDescription("Volume down")
        shot("03-home-after-volume")
    }

    @Test
    fun b_appsFromDock() {
        closePrompts()
        tapText("Apps")
        assertEquals(Screen.AllApps, vm.screen.value)
        Thread.sleep(2000) // app list loads in the background
        shot("04-apps")
        tapText("Car", substring = true)
        shot("05-apps-car")
        tapText("Home")
        assertEquals(Screen.Home, vm.screen.value)
    }

    @Test
    fun c_phone() {
        closePrompts()
        tapText("Phone")
        assertEquals(Screen.Phone, vm.screen.value)
        listOf("9", "8", "4", "7").forEach { tapText(it) }
        shot("06-phone-typed")
    }

    @Test
    fun d_sound() {
        open(Screen.Sound)
        shot("07-sound")
        tapText("Rock")
        shot("08-sound-rock")
        tapText("Flat")
    }

    @Test
    fun e_carSettings() {
        closePrompts()
        tapText("Settings")
        assertEquals(Screen.CarSettings, vm.screen.value)
        shot("09-settings-general")
        tapText("Audio")
        shot("10-settings-audio")
        tapText("Navigation")
        shot("11-settings-navigation")
        tapText("About")
        shot("12-settings-about")
    }

    @Test
    fun f_library() {
        open(Screen.Library)
        shot("13-library")
    }

    @Test
    fun g_navigation() {
        open(Screen.Navigation)
        shot("14-navigation")
    }

    @Test
    fun h_nowPlayingAndDock() {
        open(Screen.Phone)
        tapText("Music")
        shot("15-music-from-dock")
        open(Screen.Sound)
        tapText("Library")
        assertEquals(Screen.Library, vm.screen.value)
        tapText("Queue")
        shot("16-queue-from-dock")
        open(Screen.Sound)
        tapText("Home")
        assertEquals(Screen.Home, vm.screen.value)
    }

    @Test
    fun i_launcherSettingsAndShortcuts() {
        open(Screen.Settings)
        shot("17-launcher-settings")
        open(Screen.EditShortcuts)
        shot("18-edit-shortcuts")
        open(Screen.Audio)
        shot("19-audio-sources")
    }
}
