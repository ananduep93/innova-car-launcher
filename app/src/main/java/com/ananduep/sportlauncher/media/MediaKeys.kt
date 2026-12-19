package com.ananduep.sportlauncher.media

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent

/**
 * Phase 1 media controls: sends a media key to whatever app currently owns media playback.
 * Phase 4 replaces this with MediaSession controls and keeps this as the fallback.
 */
object MediaKeys {
    fun previous(context: Context) = send(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    fun playPause(context: Context) = send(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun next(context: Context) = send(context, KeyEvent.KEYCODE_MEDIA_NEXT)

    private fun send(context: Context, keyCode: Int) {
        try {
            val audio = context.getSystemService(AudioManager::class.java) ?: return
            val now = SystemClock.uptimeMillis()
            audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        } catch (t: Throwable) {
            Log.w("MediaKeys", "dispatchMediaKeyEvent failed", t)
        }
    }
}
