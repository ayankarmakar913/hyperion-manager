package io.github.ayankarmakar913.hyperion.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import io.github.ayankarmakar913.hyperion.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class ReleaseInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val htmlUrl: String,
    val apkName: String?,
    val apkUrl: String?,
    val apkSizeBytes: Long,
    val sha256Url: String?,
    val isNewer: Boolean,
)

object UpdateRepository {
    const val REPO_URL = "https://github.com/ayankarmakar913/hyperion-manager"
    const val KERNELS_REPO_URL = "https://github.com/ayankarmakar913/onclite-kernels"
    private const val LATEST_API = "https://api.github.com/repos/ayankarmakar913/hyperion-manager/releases/latest"

    suspend fun checkLatestRelease(): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "HyperionManager/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code == 404) {
                throw IllegalStateException("No published GitHub release found yet.")
            }
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API returned HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val obj = JSONObject(body)
            val tag = obj.optString("tag_name").trim()
            val title = obj.optString("name").ifBlank { tag }
            val notes = obj.optString("body").ifBlank { "(No release notes)" }
            val htmlUrl = obj.optString("html_url").ifBlank { "$REPO_URL/releases" }

            var apkName: String? = null
            var apkUrl: String? = null
            var apkSize = 0L
            var shaUrl: String? = null

            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name")
                    val url = a.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) &&
                        (apkUrl == null || name.contains("HyperionManager", ignoreCase = true))
                    ) {
                        apkName = name
                        apkUrl = url
                        apkSize = a.optLong("size", 0L)
                    }
                }
                if (apkName != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        val name = a.optString("name")
                        if (name.equals("$apkName.sha256", ignoreCase = true)) {
                            shaUrl = a.optString("browser_download_url")
                            break
                        }
                    }
                }
            }

            ReleaseInfo(
                tagName = tag,
                title = title,
                changelog = notes,
                htmlUrl = htmlUrl,
                apkName = apkName,
                apkUrl = apkUrl,
                apkSizeBytes = apkSize,
                sha256Url = shaUrl,
                isNewer = isVersionNewer(remote = tag, local = BuildConfig.VERSION_NAME),
            )
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (fraction: Float, statusText: String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val urlStr = release.apkUrl ?: throw IllegalStateException("No APK asset in release.")
            val fileName = (release.apkName ?: "HyperionManager-update.apk").replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
            val outFile = File(updatesDir, fileName)

            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "HyperionManager/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Download failed (HTTP $code)")
            }
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.apkSizeBytes
            var downloaded = 0L
            val buf = ByteArray(32 * 1024)
            conn.inputStream.use { input ->
                outFile.outputStream().use { output ->
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        downloaded += n
                        val frac = if (total > 0) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else -1f
                        val dlMb = downloaded / (1024.0 * 1024.0)
                        val totMb = if (total > 0) String.format("/%.1f MB", total / (1024.0 * 1024.0)) else ""
                        onProgress(frac, String.format("%.1f%s", dlMb, totMb))
                    }
                }
            }
            conn.disconnect()

            // Verify SHA-256 checksum if published alongside the APK
            val shaUrl = release.sha256Url
            if (!shaUrl.isNullOrBlank()) {
                onProgress(1f, "SHA-256…")
                val expected = runCatching {
                    URL(shaUrl).openStream().bufferedReader().use { it.readText() }
                        .trim().split(Regex("\\s+")).firstOrNull().orEmpty().lowercase()
                }.getOrDefault("")
                if (expected.length == 64) {
                    val actual = sha256(outFile)
                    if (actual != expected) {
                        outFile.delete()
                        throw IllegalStateException("SHA-256 mismatch!\nExpected: $expected\nActual: $actual")
                    }
                }
            }
            outFile
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(32 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun isVersionNewer(remote: String, local: String): Boolean {
        val r = parseParts(remote)
        val l = parseParts(local)
        val len = maxOf(r.size, l.size)
        for (i in 0 until len) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }

    private fun parseParts(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore('-')
        return clean.split('.').map { it.toIntOrNull() ?: 0 }
    }
}
