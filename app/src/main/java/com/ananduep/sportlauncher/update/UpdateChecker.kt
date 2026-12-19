package com.ananduep.sportlauncher.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/** The newest published GitHub release that has an APK attached. */
data class ReleaseInfo(
    val tag: String,
    val title: String,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val apkSize: Long,
)

/**
 * Reads the latest release of the app's public GitHub repository. No account or token is used:
 * the public API allows 60 requests an hour per IP, far more than one check per start needs.
 */
object UpdateChecker {
    const val REPO = "ananduep93/innova-car-launcher"
    private const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"
    private const val USER_AGENT = "SportLauncher-Updater"

    /** Returns the latest release, or null if there is none or it has no APK. Throws IOException on network errors. */
    suspend fun fetchLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val conn = (URL(LATEST_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            when (val code = conn.responseCode) {
                HttpURLConnection.HTTP_OK -> Unit
                HttpURLConnection.HTTP_NOT_FOUND -> return@withContext null // no releases yet
                else -> throw IOException("GitHub answered $code")
            }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val assets = json.optJSONArray("assets") ?: return@withContext null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val name = a.optString("name")
                if (name.endsWith(".apk", ignoreCase = true) && a.optString("state") == "uploaded") {
                    return@withContext ReleaseInfo(
                        tag = json.optString("tag_name"),
                        title = json.optString("name").ifBlank { json.optString("tag_name") },
                        notes = json.optString("body"),
                        apkName = name,
                        apkUrl = a.optString("browser_download_url"),
                        apkSize = a.optLong("size"),
                    )
                }
            }
            null
        } finally {
            conn.disconnect()
        }
    }

    /** Downloads [release]'s APK to [dest], reporting progress 0..1. Follows GitHub's redirect to its file host. */
    suspend fun download(release: ReleaseInfo, dest: File, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        var url = URL(release.apkUrl)
        var conn: HttpURLConnection
        var redirects = 0
        while (true) {
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/octet-stream")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val next = conn.getHeaderField("Location") ?: throw IOException("Redirect without location")
                conn.disconnect()
                url = URL(url, next)
                if (url.protocol != "https") throw IOException("Refusing non-HTTPS download")
                if (++redirects > 5) throw IOException("Too many redirects")
                continue
            }
            if (code != HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                throw IOException("Download failed ($code)")
            }
            break
        }
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.apkSize
        val tmp = File(dest.parentFile, dest.name + ".part")
        try {
            conn.inputStream.use { input ->
                tmp.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    var lastReported = -1
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        done += n
                        if (total > 0) {
                            val pct = (done * 100 / total).toInt()
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress(pct / 100f)
                            }
                        }
                    }
                }
            }
            if (release.apkSize > 0 && tmp.length() != release.apkSize) {
                throw IOException("Download incomplete")
            }
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) throw IOException("Could not save the update")
        } finally {
            conn.disconnect()
            if (tmp.exists()) tmp.delete()
        }
    }

    /**
     * True if [tag] (e.g. "v0.2.0" or "v0.1.0-phase1") is a higher version than [current]
     * (e.g. "0.1.0-phase1"). Only the dotted numbers count; suffixes like "-phase1" are ignored.
     */
    fun isNewer(tag: String, current: String): Boolean {
        val a = parse(tag) ?: return false
        val b = parse(current) ?: return true
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun parse(v: String): List<Int>? {
        val core = v.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')
        val parts = core.split('.').map { it.toIntOrNull() ?: return null }
        return parts.takeIf { it.isNotEmpty() }
    }
}
