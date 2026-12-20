package com.ananduep.sportlauncher.media

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.Rating
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** What the bottom bar shows. [hasAccess] false = Notification access is off. */
data class NowPlaying(
    val hasAccess: Boolean = false,
    val packageName: String? = null,
    val title: String? = null,
    val artist: String? = null,
    /** null = unknown (no session); the play/pause button then shows the combined icon. */
    val playing: Boolean? = null,
    val art: ImageBitmap? = null,
    /** Track length; 0 = unknown (no progress bar). */
    val durationMs: Long = 0,
    /** Position reported by the app at [positionAt] (elapsedRealtime), moving at [rate] while playing. */
    val positionMs: Long = 0,
    val positionAt: Long = 0,
    val rate: Float = 0f,
    /** The player accepts a new position (seek bar can be dragged). */
    val canSeek: Boolean = false,
    /** The player takes a heart (like) rating; [liked] is the current one. */
    val canLike: Boolean = false,
    val liked: Boolean = false,
    /** Up-next list the player shares, if any (at most 50), and the item playing now. */
    val queue: List<QueueEntry> = emptyList(),
    val activeQueueId: Long = -1,
) {
    val hasSession get() = packageName != null

    /** Position now, worked out from the last report: no polling of the music app. */
    fun positionNow(now: Long = SystemClock.elapsedRealtime()): Long {
        val moved = if (playing == true) ((now - positionAt) * rate).toLong() else 0L
        val p = positionMs + moved
        return if (durationMs > 0) p.coerceIn(0, durationMs) else p.coerceAtLeast(0)
    }
}

/** One item of the player's queue. */
data class QueueEntry(val id: Long, val title: String, val subtitle: String?)

/**
 * Follows the active (or most recently playing) media session through callbacks only: no polling.
 * MainActivity calls [start] in onStart and [stop] in onStop (PLAN.md 8).
 */
class NowPlayingTracker(private val context: Context, private val scope: CoroutineScope) {

    private val main = Handler(Looper.getMainLooper())
    private val msm = context.getSystemService(MediaSessionManager::class.java)
    private val _state = MutableStateFlow(NowPlaying(hasAccess = MediaListenerService.hasAccess(context)))
    val state: StateFlow<NowPlaying> = _state.asStateFlow()

    private var started = false
    private var sessionsListenerOn = false
    private val callbacks = mutableMapOf<MediaController, MediaController.Callback>()
    private var current: MediaController? = null

    /** Package -> last time we saw it playing, so a paused session can still be "most recent". */
    private val lastPlaying = mutableMapOf<String, Long>()

    private var artJob: Job? = null
    private var artKey: Any? = null
    // Big enough for the Now Playing screen's album art; still small in memory (at most 480 px).
    private val artSizePx = (300 * context.resources.displayMetrics.density).toInt().coerceIn(96, 480)

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        onSessions(list.orEmpty())
    }

    fun start() {
        started = true
        MediaListenerService.onChange = { if (started) refresh() }
        refresh()
    }

    fun stop() {
        started = false
        MediaListenerService.onChange = null
        detachAll()
        if (sessionsListenerOn) {
            try {
                msm?.removeOnActiveSessionsChangedListener(sessionsListener)
            } catch (_: Throwable) {
            }
            sessionsListenerOn = false
        }
    }

    /** Re-reads access and sessions: on start, after Settings, and when the listener (dis)connects. */
    fun refresh() {
        if (!started) return
        val access = MediaListenerService.hasAccess(context)
        if (!access || msm == null) {
            stopSessions()
            _state.value = NowPlaying(hasAccess = false)
            return
        }
        try {
            val component = MediaListenerService.component(context)
            if (!sessionsListenerOn) {
                msm.addOnActiveSessionsChangedListener(sessionsListener, component, main)
                sessionsListenerOn = true
            }
            onSessions(msm.getActiveSessions(component))
        } catch (e: SecurityException) {
            // Access was just switched off, or the listener is not bound yet: show the access hint.
            Log.w(TAG, "No access to media sessions", e)
            stopSessions()
            _state.value = NowPlaying(hasAccess = false)
        } catch (t: Throwable) {
            Log.w(TAG, "getActiveSessions failed", t)
            _state.value = NowPlaying(hasAccess = true)
        }
    }

    private fun stopSessions() {
        detachAll()
        if (sessionsListenerOn) {
            try {
                msm?.removeOnActiveSessionsChangedListener(sessionsListener)
            } catch (_: Throwable) {
            }
            sessionsListenerOn = false
        }
    }

    private fun onSessions(list: List<MediaController>) {
        if (!started) return
        // Keep one callback per live session; drop callbacks of sessions that went away.
        val tokens = list.map { it.sessionToken }.toSet()
        callbacks.keys.filter { it.sessionToken !in tokens }.forEach { detach(it) }
        for (c in list) {
            if (callbacks.keys.none { it.sessionToken == c.sessionToken }) attach(c)
        }
        pick()
    }

    private fun attach(c: MediaController) {
        val cb = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) = pick()
            override fun onMetadataChanged(metadata: MediaMetadata?) = pick()
            override fun onQueueChanged(queue: MutableList<android.media.session.MediaSession.QueueItem>?) = pick()
            override fun onSessionDestroyed() {
                detach(c)
                pick()
            }
        }
        try {
            c.registerCallback(cb, main)
            callbacks[c] = cb
        } catch (t: Throwable) {
            Log.w(TAG, "registerCallback failed for ${c.packageName}", t)
        }
    }

    private fun detach(c: MediaController) {
        val cb = callbacks.remove(c) ?: return
        try {
            c.unregisterCallback(cb)
        } catch (_: Throwable) {
        }
        if (current?.sessionToken == c.sessionToken) current = null
    }

    private fun detachAll() {
        callbacks.keys.toList().forEach { detach(it) }
        current = null
        artJob?.cancel()
        artKey = null
    }

    /** Playing session first; else the one that played most recently; else Android's top session. */
    private fun pick() {
        if (!started) return
        val live = callbacks.keys.toList()
        val now = SystemClock.elapsedRealtime()
        live.filter { isPlaying(it) }.forEach { lastPlaying[it.packageName] = now }
        val chosen = live.firstOrNull { isPlaying(it) }
            ?: live.maxByOrNull { lastPlaying[it.packageName] ?: Long.MIN_VALUE }
                ?.takeIf { lastPlaying.containsKey(it.packageName) }
            ?: current?.takeIf { c -> live.any { it.sessionToken == c.sessionToken } }
            ?: live.firstOrNull()
        current = chosen
        publish(chosen)
    }

    private fun publish(c: MediaController?) {
        if (c == null) {
            artJob?.cancel()
            artKey = null
            _state.value = NowPlaying(hasAccess = true)
            return
        }
        val md = try {
            c.metadata
        } catch (_: Throwable) {
            null
        }
        val title = md?.text(MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val artist = md?.text(
            MediaMetadata.METADATA_KEY_ARTIST,
            MediaMetadata.METADATA_KEY_ALBUM_ARTIST,
            MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE,
        )
        val bitmap = md?.bitmap()
        val ps = try {
            c.playbackState
        } catch (_: Throwable) {
            null
        }
        val duration = try {
            md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        } catch (_: Throwable) {
            0L
        }
        val key = bitmap?.let { listOf(c.packageName, title, artist, it.width, it.height) }
        val keepArt = key != null && artKey == key
        val next = NowPlaying(
            hasAccess = true,
            packageName = c.packageName,
            title = title,
            artist = artist,
            playing = isPlaying(c),
            art = if (keepArt) _state.value.art else null,
            durationMs = duration.coerceAtLeast(0),
            positionMs = ps?.position?.takeIf { it >= 0 } ?: 0L,
            positionAt = ps?.lastPositionUpdateTime?.takeIf { it > 0 } ?: SystemClock.elapsedRealtime(),
            rate = ps?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
            canSeek = ps != null && (ps.actions and PlaybackState.ACTION_SEEK_TO) != 0L && duration > 0,
            canLike = try {
                c.ratingType == Rating.RATING_HEART &&
                    (ps == null || (ps.actions and PlaybackState.ACTION_SET_RATING) != 0L)
            } catch (_: Throwable) {
                false
            },
            liked = try {
                md?.getRating(MediaMetadata.METADATA_KEY_USER_RATING)?.hasHeart() == true
            } catch (_: Throwable) {
                false
            },
            queue = try {
                c.queue.orEmpty().take(MAX_QUEUE).map { q ->
                    QueueEntry(
                        id = q.queueId,
                        title = q.description.title?.toString().orEmpty().ifBlank { "Track" },
                        subtitle = q.description.subtitle?.toString()?.takeIf { it.isNotBlank() },
                    )
                }
            } catch (_: Throwable) {
                emptyList()
            },
            activeQueueId = ps?.activeQueueItemId ?: -1,
        )
        if (next != _state.value) _state.value = next
        if (!keepArt) loadArt(bitmap, key, c.packageName)
    }

    /** Scales album art to a small thumbnail off the main thread. */
    private fun loadArt(bitmap: Bitmap?, key: Any?, pkg: String) {
        artJob?.cancel()
        artKey = key
        if (bitmap == null) return
        artJob = scope.launch {
            val thumb = withContext(Dispatchers.Default) {
                try {
                    if (bitmap.isRecycled) return@withContext null
                    val scale = artSizePx.toFloat() / maxOf(bitmap.width, bitmap.height)
                    val out = if (scale < 1f) {
                        Bitmap.createScaledBitmap(
                            bitmap,
                            (bitmap.width * scale).toInt().coerceAtLeast(1),
                            (bitmap.height * scale).toInt().coerceAtLeast(1),
                            true,
                        )
                    } else {
                        bitmap
                    }
                    out.asImageBitmap()
                } catch (t: Throwable) {
                    null
                }
            }
            if (artKey == key && _state.value.packageName == pkg) {
                _state.value = _state.value.copy(art = thumb)
            }
        }
    }

    // ---- Controls: active session first, media keys when there is none (phase 1 behaviour) ----

    fun previous() = control({ it.transportControls.skipToPrevious() }) { MediaKeys.previous(context) }

    fun next() = control({ it.transportControls.skipToNext() }) { MediaKeys.next(context) }

    fun playPause() = control({
        if (isPlaying(it)) it.transportControls.pause() else it.transportControls.play()
    }) { MediaKeys.playPause(context) }

    /** Jump to [positionMs] in the current track (only when the player allows it). */
    fun seekTo(positionMs: Long) = control({ it.transportControls.seekTo(positionMs.coerceAtLeast(0)) }) {}

    /** Heart (like) the current track, or take the heart off. */
    fun setLiked(liked: Boolean) = control({ it.transportControls.setRating(Rating.newHeartRating(liked)) }) {}

    /** Play an item from the player's queue. */
    fun playQueueItem(id: Long) = control({ it.transportControls.skipToQueueItem(id) }) {}

    private fun control(action: (MediaController) -> Unit, fallback: () -> Unit) {
        val c = current
        if (c == null) {
            fallback()
            return
        }
        try {
            action(c)
        } catch (t: Throwable) {
            Log.w(TAG, "Transport control failed; using media key", t)
            fallback()
        }
    }

    /**
     * Opens the app that owns the session: its own "session activity" first, then its launcher entry.
     * Returns false when there is no session (the caller then opens the Music tile).
     */
    fun openSessionApp(): Boolean {
        val c = current ?: return false
        try {
            val pi: PendingIntent? = c.sessionActivity
            if (pi != null) {
                pi.send()
                return true
            }
        } catch (_: Throwable) {
        }
        val launch = try {
            context.packageManager.getLaunchIntentForPackage(c.packageName)
        } catch (_: Throwable) {
            null
        } ?: return false
        return try {
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun isPlaying(c: MediaController): Boolean {
        val s = try {
            c.playbackState?.state
        } catch (_: Throwable) {
            null
        }
        return s == PlaybackState.STATE_PLAYING || s == PlaybackState.STATE_BUFFERING ||
            s == PlaybackState.STATE_FAST_FORWARDING || s == PlaybackState.STATE_REWINDING
    }

    private fun MediaMetadata.text(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { k -> getString(k)?.trim()?.takeIf { it.isNotEmpty() } }

    private fun MediaMetadata.bitmap(): Bitmap? = try {
        getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
    } catch (_: Throwable) {
        null
    }

    companion object {
        private const val MAX_QUEUE = 50
        private const val TAG = "NowPlaying"
    }
}
