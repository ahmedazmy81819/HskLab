package com.medo.hsklab

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app updater: reads a small version.json from a fixed URL, and when it is
 * newer than the installed APK, downloads the APK and hands it to the system
 * installer. Everything is silent on failure - updating must never get in the
 * way of studying.
 */
object UpdateChecker {

    // Fixed URL of the manifest published with every release.
    const val VERSION_URL =
        "https://raw.githubusercontent.com/ahmedazmy81819/HskLab/main/updates/version.json"

    data class ReleaseNote(val versionCode: Int, val versionName: String, val notes: String)

    data class Update(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
        val notes: String,
        val releases: List<ReleaseNote>
    ) {
        /** Every published release newer than [installed], oldest first. */
        fun historySince(installed: Long): List<ReleaseNote> =
            releases.filter { it.versionCode > installed }.sortedBy { it.versionCode }
    }

    fun installedVersionCode(context: Context): Long = try {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
    } catch (e: Exception) {
        0L
    }

    /** Returns the published update, or null when there is none / no connection. */
    fun fetch(): Update? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(VERSION_URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            val o = JSONObject(raw)
            val releases = mutableListOf<ReleaseNote>()
            val arr = o.optJSONArray("releases")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val r = arr.getJSONObject(i)
                    releases += ReleaseNote(
                        r.optInt("versionCode"),
                        r.optString("versionName"),
                        r.optString("notes")
                    )
                }
            }
            Update(
                versionCode = o.getInt("versionCode"),
                versionName = o.optString("versionName"),
                apkUrl = o.getString("apkUrl"),
                notes = o.optString("notes"),
                releases = releases
            )
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    /** Downloads the APK into cacheDir; returns it, or null on any error. */
    fun download(context: Context, url: String, onProgress: (Int) -> Unit): File? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 5000
            conn.readTimeout = 15000
            val total = conn.contentLength.toLong()
            val out = File(context.cacheDir, "update.apk")
            conn.inputStream.use { input ->
                out.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var read = 0L
                    var n: Int
                    while (input.read(buffer).also { n = it } > 0) {
                        output.write(buffer, 0, n)
                        read += n
                        if (total > 0) onProgress((read * 100 / total).toInt())
                    }
                }
            }
            if (out.length() > 0) out else null
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
