package com.ananduep.sportlauncher.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/** The newest published GitHub release that has an APK attached. */
data class ReleaseInfo(
    val tag: String,
    val title: String,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val apkSize: Long,
    /** Link to the "<apk>.sha256" file the release workflow publishes next to the APK, if there is one. */
    val sha256Url: String? = null,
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
            val uploaded = (0 until assets.length()).map { assets.getJSONObject(it) }
                .filter { it.optString("state") == "uploaded" }
            for (a in uploaded) {
                val name = a.optString("name")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    val sha = uploaded.firstOrNull { it.optString("name").equals("$name.sha256", ignoreCase = true) }
                    return@withContext ReleaseInfo(
                        tag = json.optString("tag_name"),
                        title = json.optString("name").ifBlank { json.optString("tag_name") },
                        notes = json.optString("body"),
                        apkName = name,
                        apkUrl = a.optString("browser_download_url"),
                        apkSize = a.optLong("size"),
                        sha256Url = sha?.optString("browser_download_url")?.ifBlank { null },
                    )
                }
            }
            null
        } finally {
            conn.disconnect()
        }
    }

    /** Opens [link] over HTTPS, following GitHub's redirects to its file host (HTTPS only). */
    private fun openFollowingRedirects(link: String): HttpURLConnection {
        var url = URL(link)
        if (url.protocol != "https") throw IOException("Refusing non-HTTPS download")
        var redirects = 0
        while (true) {
            val conn = (url.openConnection() as HttpURLConnection).apply {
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
            return conn
        }
    }

    /** The SHA-256 the release lists for its APK (64 lower-case hex characters). */
    private fun fetchExpectedSha256(link: String): String {
        val conn = openFollowingRedirects(link)
        try {
            val text = conn.inputStream.bufferedReader().use { r ->
                val buf = CharArray(512)
                val n = r.read(buf)
                if (n <= 0) "" else String(buf, 0, n)
            }
            return Regex("[0-9a-fA-F]{64}").find(text)?.value?.lowercase()
                ?: throw IOException("The release's checksum file is not readable")
        } finally {
            conn.disconnect()
        }
    }

    private fun sha256Of(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Downloads [release]'s APK to [dest], reporting progress 0..1. Follows GitHub's redirect to its file
     * host. When the release has a ".sha256" file, the download must match it, so a download that was
     * cut short or damaged on a weak car connection is never handed to the installer.
     */
    suspend fun download(release: ReleaseInfo, dest: File, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val conn = openFollowingRedirects(release.apkUrl)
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
            release.sha256Url?.let { link ->
                coroutineContext.ensureActive()
                if (sha256Of(tmp) != fetchExpectedSha256(link)) throw IOException("Download damaged (checksum mismatch)")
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
