package com.ananduep.sportlauncher.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.util.Size
import androidx.core.content.ContextCompat

/** A song saved on the unit or a USB stick. */
data class Song(
    val id: Long,
    val title: String,
    val artist: String?,
    val album: String?,
    val albumId: Long,
    val durationMs: Long,
) {
    val uri: Uri get() = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
}

/**
 * Songs on the unit and USB sticks, from Android's media index (MediaStore). Needs the music/storage
 * permission; playing a song hands it to the car's own music app.
 */
object MusicLibrary {
    private const val TAG = "MusicLibrary"
    private const val MAX_SONGS = 1000

    val permission: String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /** Reads the song list. Call off the main thread. */
    fun load(context: Context): List<Song> {
        if (!hasPermission(context)) return emptyList()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
        )
        val out = ArrayList<Song>()
        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
            )?.use { c ->
                val idI = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val tI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val arI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val alI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val aidI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val dI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                while (c.moveToNext() && out.size < MAX_SONGS) {
                    out += Song(
                        id = c.getLong(idI),
                        title = c.getString(tI)?.takeIf { it.isNotBlank() } ?: "Unknown song",
                        artist = c.getString(arI)?.takeIf { it.isNotBlank() && it != "<unknown>" },
                        album = c.getString(alI)?.takeIf { it.isNotBlank() },
                        albumId = c.getLong(aidI),
                        durationMs = c.getLong(dI),
                    )
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Song list failed", t)
        }
        return out
    }

    /** Small album cover for [song], or null. Call off the main thread. */
    fun cover(context: Context, song: Song, sizePx: Int): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.loadThumbnail(song.uri, Size(sizePx, sizePx), null)
        } else {
            val art = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), song.albumId)
            context.contentResolver.openInputStream(art)?.use { BitmapFactory.decodeStream(it) }
        }
    } catch (_: Throwable) {
        null
    }

    /** Hands [song] to the car's music app to play. */
    fun playIntent(song: Song): Intent =
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(song.uri, "audio/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
}
