package com.ananduep.sportlauncher.map

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.tan

/**
 * OpenStreetMap map pictures (256 px tiles) for the Navigation screen's preview. Fetched only while
 * that screen is open, two at a time, kept in memory (at most [MAX_TILES]). The map shows where the
 * car is; it does no routing. Credit "© OpenStreetMap contributors" is shown on the map, as OSM asks.
 */
class MapTiles(private val scope: CoroutineScope) {
    private val _tiles = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val tiles: StateFlow<Map<String, ImageBitmap>> = _tiles.asStateFlow()

    private val inFlight = mutableSetOf<String>()
    private val failed = mutableMapOf<String, Long>()
    private val order = ArrayDeque<String>()
    private val gate = Semaphore(2)

    fun request(z: Int, x: Int, y: Int) {
        val n = 1 shl z
        if (y < 0 || y >= n) return
        val wx = ((x % n) + n) % n
        val key = key(z, wx, y)
        if (key in _tiles.value || key in inFlight) return
        val failedAt = failed[key]
        if (failedAt != null && System.currentTimeMillis() - failedAt < RETRY_MS) return
        inFlight += key
        scope.launch(Dispatchers.IO) {
            val img = gate.withPermit { download(z, wx, y) }
            launch(Dispatchers.Main) {
                inFlight -= key
                if (img == null) {
                    failed[key] = System.currentTimeMillis()
                    return@launch
                }
                order.addLast(key)
                val next = _tiles.value.toMutableMap().apply { put(key, img) }
                while (order.size > MAX_TILES) next.remove(order.removeFirst())
                _tiles.value = next
            }
        }
    }

    private fun download(z: Int, x: Int, y: Int): ImageBitmap? {
        val conn = (URL("https://tile.openstreetmap.org/$z/$x/$y.png").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) null
            else conn.inputStream.use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
        } catch (t: Throwable) {
            Log.w("MapTiles", "tile $z/$x/$y failed", t)
            null
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val MAX_TILES = 48
        private const val RETRY_MS = 60_000L
        private const val USER_AGENT = "SportLauncher/0.8 (Android car head-unit launcher)"

        fun key(z: Int, x: Int, y: Int) = "$z/$x/$y"

        /** World pixel position (256 px tiles) of a place at zoom [z]. */
        fun worldPx(lat: Double, lon: Double, z: Int): Pair<Double, Double> {
            val scale = 256.0 * (1 shl z)
            val x = (lon + 180.0) / 360.0 * scale
            val latRad = lat.coerceIn(-85.0, 85.0) * PI / 180.0
            val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
            return x to y
        }
    }
}
