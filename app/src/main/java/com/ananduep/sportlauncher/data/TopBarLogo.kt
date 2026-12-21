package com.ananduep.sportlauncher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

/** The picture shown at the left of the top bar (null = none). Provided by MainActivity. */
val LocalTopBarLogo = staticCompositionLocalOf<ImageBitmap?> { null }

/**
 * A logo the user picks from the unit (for example a car maker's emblem they have as a PNG) for the
 * left of the top bar. The app ships no logo of its own there; the picked picture is copied into the
 * app's private folder, scaled down, keeping transparency.
 */
object TopBarLogo {
    private const val FILE = "topbar_logo.png"
    private const val MAX_SIZE = 512

    private fun file(context: Context) = File(context.filesDir, FILE)

    fun load(context: Context): ImageBitmap? = runCatching {
        val f = file(context)
        if (!f.isFile) null else BitmapFactory.decodeFile(f.path)?.asImageBitmap()
    }.getOrNull()

    /** Copies the picture at [uri] in. Returns false if it can't be read as an image. Call off the main thread. */
    fun save(context: Context, uri: Uri): Boolean = try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            false
        } else {
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= MAX_SIZE || bounds.outHeight / (sample * 2) >= MAX_SIZE) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            if (decoded == null) {
                false
            } else {
                val scale = minOf(1f, MAX_SIZE.toFloat() / maxOf(decoded.width, decoded.height))
                val bmp = if (scale < 1f) {
                    Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt(), (decoded.height * scale).toInt(), true)
                } else decoded
                val tmp = File(context.filesDir, "$FILE.tmp")
                tmp.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                tmp.renameTo(file(context))
            }
        }
    } catch (t: Throwable) {
        Log.w("TopBarLogo", "could not read the picture", t)
        false
    }

    fun clear(context: Context) {
        file(context).delete()
    }
}
