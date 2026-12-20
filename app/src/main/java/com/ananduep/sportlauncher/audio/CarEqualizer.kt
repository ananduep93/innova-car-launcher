package com.ananduep.sportlauncher.audio

import android.content.Context
import android.media.audiofx.Equalizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One slider: centre frequency in Hz and level in millibels. */
data class EqBand(val centerHz: Int, val levelMb: Int)

data class EqState(
    /** False when this unit gives apps no system equalizer (then the car's Sound app is the way). */
    val available: Boolean = false,
    val bands: List<EqBand> = emptyList(),
    val minMb: Int = -1500,
    val maxMb: Int = 1500,
    val preset: String? = null,
)

/**
 * Android's system-wide equalizer (audio session 0). Many head units apply their own DSP after it, or
 * ignore it, so the Sound screen always offers the car's own Sound app too. Levels are saved and put
 * back when the launcher starts. Released in [release].
 */
class CarEqualizer(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("equalizer", Context.MODE_PRIVATE)
    private var eq: Equalizer? = null

    private val _state = MutableStateFlow(EqState())
    val state: StateFlow<EqState> = _state.asStateFlow()

    /** Opens the equalizer the first time the Sound screen is shown. */
    fun open() {
        if (eq != null) return
        val e = try {
            @Suppress("DEPRECATION")
            Equalizer(0, 0)
        } catch (t: Throwable) {
            Log.w(TAG, "No system equalizer", t)
            _state.value = EqState(available = false)
            return
        }
        try {
            val range = e.bandLevelRange
            val n = e.numberOfBands.toInt()
            for (i in 0 until n) {
                val saved = prefs.getInt("band_$i", Int.MIN_VALUE)
                if (saved != Int.MIN_VALUE) e.setBandLevel(i.toShort(), saved.coerceIn(range[0].toInt(), range[1].toInt()).toShort())
            }
            e.enabled = true
            eq = e
            _state.value = EqState(
                available = n > 0,
                bands = (0 until n).map { EqBand(e.getCenterFreq(it.toShort()) / 1000, e.getBandLevel(it.toShort()).toInt()) },
                minMb = range[0].toInt(),
                maxMb = range[1].toInt(),
                preset = prefs.getString("preset", null),
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Equalizer setup failed", t)
            runCatching { e.release() }
            _state.value = EqState(available = false)
        }
    }

    fun setBand(index: Int, levelMb: Int) {
        val e = eq ?: return
        val s = _state.value
        val level = levelMb.coerceIn(s.minMb, s.maxMb)
        try {
            e.setBandLevel(index.toShort(), level.toShort())
        } catch (t: Throwable) {
            Log.w(TAG, "setBandLevel failed", t)
            return
        }
        prefs.edit().putInt("band_$index", level).remove("preset").apply()
        _state.value = s.copy(
            bands = s.bands.mapIndexed { i, b -> if (i == index) b.copy(levelMb = level) else b },
            preset = null,
        )
    }

    /** Our own presets, worked out per band from its frequency. */
    fun applyPreset(name: String) {
        val s = _state.value
        if (!s.available) return
        s.bands.forEachIndexed { i, b ->
            val f = b.centerHz
            val mb = when (name) {
                PRESET_BASS -> when {
                    f < 120 -> 800
                    f < 400 -> 500
                    f < 2000 -> 0
                    else -> 100
                }
                PRESET_ROCK -> when {
                    f < 150 -> 500
                    f < 600 -> 200
                    f < 2500 -> -200
                    f < 8000 -> 300
                    else -> 500
                }
                else -> 0
            }
            setBand(i, mb)
        }
        prefs.edit().putString("preset", name).apply()
        _state.value = _state.value.copy(preset = name)
    }

    fun release() {
        runCatching { eq?.release() }
        eq = null
    }

    companion object {
        private const val TAG = "CarEqualizer"
        const val PRESET_BASS = "Bass"
        const val PRESET_FLAT = "Flat"
        const val PRESET_ROCK = "Rock"
    }
}
