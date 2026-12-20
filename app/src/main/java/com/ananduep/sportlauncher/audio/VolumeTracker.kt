package com.ananduep.sportlauncher.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The media (music) volume, which is what the car's speakers play at on Android head units.
 * [fixed] is true when Android says the volume can't be changed by apps (then only the car's own
 * knob or buttons work). [available] is false if the unit gives no audio service at all.
 */
data class VolumeState(
    val level: Int = 0,
    val max: Int = 15,
    val fixed: Boolean = false,
    val available: Boolean = true,
) {
    val percent: Int get() = if (max <= 0) 0 else (level * 100 + max / 2) / max
}

/**
 * Reads and changes the media volume with AudioManager (no permission needed), and follows changes
 * made with the steering-wheel buttons, the side rail or the unit's own volume bar.
 * [start] in onStart, [stop] in onStop.
 */
class VolumeTracker(context: Context) {
    private val app = context.applicationContext
    private val am: AudioManager? = app.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(read())
    val state: StateFlow<VolumeState> = _state.asStateFlow()

    private var started = false

    private val observer = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean) = refresh()
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
    }

    fun start() {
        if (started) return
        started = true
        try {
            app.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        } catch (t: Throwable) {
            Log.w(TAG, "Volume observer refused", t)
        }
        try {
            // Sent by Android whenever a stream's volume changes. Exported because the system sends it;
            // a fake one only makes us read the real volume again.
            ContextCompat.registerReceiver(
                app,
                receiver,
                IntentFilter(VOLUME_CHANGED_ACTION),
                ContextCompat.RECEIVER_EXPORTED,
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Volume receiver refused", t)
        }
        refresh()
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { app.contentResolver.unregisterContentObserver(observer) }
        runCatching { app.unregisterReceiver(receiver) }
    }

    fun refresh() {
        _state.value = read()
    }

    /** One step up or down, like the car's volume buttons. */
    fun step(up: Boolean) {
        val audio = am ?: return
        try {
            audio.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                0,
            )
        } catch (t: Throwable) {
            // Do Not Disturb or the firmware refused.
            Log.w(TAG, "adjustStreamVolume failed", t)
        }
        refresh()
    }

    /** Set the media volume to [percent] (0..100), rounded to the unit's nearest step. */
    fun setPercent(percent: Int) {
        val audio = am ?: return
        val s = _state.value
        if (!s.available || s.fixed || s.max <= 0) return
        val level = ((percent.coerceIn(0, 100) * s.max + 50) / 100).coerceIn(0, s.max)
        if (level == s.level) return
        try {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)
        } catch (t: Throwable) {
            Log.w(TAG, "setStreamVolume failed", t)
        }
        refresh()
    }

    private fun read(): VolumeState {
        val audio = am ?: return VolumeState(available = false)
        return try {
            VolumeState(
                level = audio.getStreamVolume(AudioManager.STREAM_MUSIC),
                max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                fixed = audio.isVolumeFixed,
            )
        } catch (t: Throwable) {
            VolumeState(available = false)
        }
    }

    private companion object {
        const val TAG = "VolumeTracker"
        const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
    }
}
